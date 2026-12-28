package fi.dy.masa.litematica.legacy.client;

import org.lwjgl.input.Keyboard;

import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumMovingObjectType;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraftforge.event.ForgeSubscribe;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import fi.dy.masa.litematica.legacy.LegacyConfig;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.Placement;

/** Client-side stick tool for manipulating the active schematic placement. */
public final class PlacementToolController {
    private static final double AIR_PLACEMENT_DISTANCE = 8.0D;
    private static final String[] MODE_NAMES = { "", "Выделение", "Размещённые голограммы", "Заполнение", "Замена блока", "Вставка схемы в мир", "Вставка схемы в мир по сетке", "Перемещение", "Удаление", "Перестроение" };

    @ForgeSubscribe
    public void interact(PlayerInteractEvent event) {
        if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || event.action == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK) {
            Minecraft client = Minecraft.getMinecraft();
            if (client.thePlayer != null && event.entityPlayer == client.thePlayer) {
                SchematicRenderer.requestWorldRefresh();
                if (event.action == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK) SchematicRenderer.watchWorldBlock(event.x, event.y, event.z);
            }
        }
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK && event.action != PlayerInteractEvent.Action.LEFT_CLICK_BLOCK) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || event.entityPlayer != mc.thePlayer || !isTool(mc.thePlayer.getCurrentEquippedItem())) return;
        if (event.action == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK && handleToolLeftClick(mc)) {
            event.setCanceled(true);
            return;
        }
        if (LegacyConfig.toolMode == 1) {
            if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
                LegacyLitematica.selection.setSecond(event.x, event.y, event.z);
                event.setCanceled(true);
            }
            return;
        }
        if (LegacyConfig.toolMode != 7 || event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) return;
        Placement placement = LegacyLitematica.placements.getSelected();
        if (placement == null) return;
        if (mc.thePlayer.isSneaking()) {
            placement.rotation = (placement.rotation + 1) & 3;
        } else if (controlDown()) {
            placement.mirrored = !placement.mirrored;
        } else {
            placement.x = event.x; placement.y = event.y; placement.z = event.z;
            switch (event.face) {
            case 0: placement.y--; break; case 1: placement.y++; break;
            case 2: placement.z--; break; case 3: placement.z++; break;
            case 4: placement.x--; break; case 5: placement.x++; break;
            default: break;
            }
        }
        LegacyLitematica.placements.save();
        event.setCanceled(true);
    }
    public static boolean isHoldingTool(Minecraft minecraft) { return minecraft != null && minecraft.thePlayer != null && isTool(minecraft.thePlayer.getCurrentEquippedItem()); }
    /** Handles the primary tool action from the raw mouse event before vanilla consumes left click. */
    public static boolean handleToolLeftClick(Minecraft minecraft) {
        if (!isHoldingTool(minecraft)) return false;
        if (LegacyConfig.toolMode == 1) {
            MovingObjectPosition target = minecraft.objectMouseOver;
            if (target == null || target.typeOfHit != EnumMovingObjectType.TILE) return false;
            LegacyLitematica.selection.setFirst(target.blockX, target.blockY, target.blockZ);
            SchematicRenderer.requestWorldRefresh();
            return true;
        }
        if (LegacyConfig.toolMode == 2) {
            Placement placement = LegacyLitematica.placements.getSelected();
            if (placement == null) return false;
            MovingObjectPosition target = minecraft.objectMouseOver;
            if (target != null && target.typeOfHit == EnumMovingObjectType.TILE) {
                placement.x=target.blockX;
                placement.y=target.blockY;
                placement.z=target.blockZ;
                switch (target.sideHit) {
                case 0: placement.y--; break;
                case 1: placement.y++; break;
                case 2: placement.z--; break;
                case 3: placement.z++; break;
                case 4: placement.x--; break;
                case 5: placement.x++; break;
                default: break;
                }
            } else {
                // Air clicks are intentional: put the placement at a stable
                // point in the crosshair direction, then Alt+wheel can nudge
                // it precisely one block at a time.
                Vec3 look = minecraft.thePlayer.getLookVec();
                placement.x=(int)Math.floor(minecraft.thePlayer.posX + look.xCoord * AIR_PLACEMENT_DISTANCE);
                placement.y=(int)Math.floor(minecraft.thePlayer.posY + minecraft.thePlayer.getEyeHeight() + look.yCoord * AIR_PLACEMENT_DISTANCE);
                placement.z=(int)Math.floor(minecraft.thePlayer.posZ + look.zCoord * AIR_PLACEMENT_DISTANCE);
            }
            LegacyLitematica.placements.save();
            SchematicRenderer.requestWorldRefresh();
            return true;
        }
        return false;
    }
    public static String modeName(int mode) { return mode >= 1 && mode < MODE_NAMES.length ? MODE_NAMES[mode] : MODE_NAMES[1]; }
    public static void changeMode(int direction) { LegacyConfig.toolMode=((LegacyConfig.toolMode-1+(direction>0?1:8))%9)+1; LegacyConfig.save(); }
    /** Alt + wheel: shift the selected placement along the axis the player looks at. */
    public static void nudgeSelected(Minecraft minecraft, int direction) {
        if (minecraft == null || minecraft.thePlayer == null) return;
        Placement placement=LegacyLitematica.placements.getSelected(); if(placement==null)return;
        float pitch=minecraft.thePlayer.rotationPitch, yaw=minecraft.thePlayer.rotationYaw;
        if (pitch > 55F) placement.y -= direction;
        else if (pitch < -55F) placement.y += direction;
        else { int side=(int)Math.floor((yaw * 4F / 360F) + .5D) & 3; if(side==0) placement.z+=direction; else if(side==1) placement.x-=direction; else if(side==2) placement.z-=direction; else placement.x+=direction; }
        LegacyLitematica.placements.save();
    }
    private static boolean isTool(ItemStack stack) { return stack != null && stack.itemID == Item.stick.itemID; }
    private static boolean controlDown() { return Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL); }
}

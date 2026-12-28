package fi.dy.masa.litematica.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import fi.dy.masa.litematica.legacy.LegacyConfig;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.Placement;
import fi.dy.masa.litematica.legacy.SchematicData.BlockCell;

/** Middle-click picker for a visible ghost block. */
public final class GhostBlockPicker {
    private static final double PICK_DISTANCE = 128.0D;
    private GhostBlockPicker() { }

    /** Returns true only when the crosshair actually intersects a rendered ghost block. */
    public static boolean pick(Minecraft minecraft) {
        if (minecraft == null || minecraft.theWorld == null || minecraft.thePlayer == null ||
            !LegacyConfig.schematicRendering || LegacyLitematica.placements == null) return false;
        EntityPlayer player = minecraft.thePlayer;
        Vec3 start = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3 look = player.getLookVec();
        Vec3 end = start.addVector(look.xCoord * PICK_DISTANCE, look.yCoord * PICK_DISTANCE, look.zCoord * PICK_DISTANCE);
        BlockCell closest = null;
        double closestDistance = Double.MAX_VALUE;
        for (Placement placement : LegacyLitematica.placements.getPlacements()) {
            if (!placement.enabled || placement.data.isEmpty()) continue;
            for (BlockCell cell : placement.data.blocks) {
                int x = placement.worldX(cell.x, cell.z), y = placement.y + cell.y, z = placement.worldZ(cell.x, cell.z);
                if (!LegacyConfig.isLayerVisible(x, y, z) || minecraft.theWorld.getBlockId(x, y, z) != 0) continue;
                MovingObjectPosition hit = rayTraceGhost(cell, placement, x, y, z, start, end);
                if (hit == null) continue;
                double distance = start.squareDistanceTo(hit.hitVec);
                if (distance < closestDistance) { closest = cell; closestDistance = distance; }
            }
        }
        if (closest == null) return false;
        ItemStack wanted = stackFor(closest);
        // A hit on a ghost must always consume the middle-click. Falling
        // through to vanilla pick-block when no compatible inventory item
        // exists can make 1.6.4 pick a stale world target (and crash).
        if (wanted == null) return true;
        int targetSlot = player.inventory.currentItem;
        ItemStack[] inventory = player.inventory.mainInventory;
        // Match vanilla pick-block behaviour: an existing matching stack in
        // the hotbar is selected, never duplicated or swapped out.
        for (int index = 0; index < 9; ++index) {
            if (matches(inventory[index], wanted)) {
                player.inventory.currentItem = index;
                minecraft.playerController.updateController();
                return true;
            }
        }
        if (player.capabilities.isCreativeMode) {
            player.inventory.mainInventory[targetSlot] = wanted;
            minecraft.playerController.sendSlotPacket(wanted, 36 + targetSlot);
            return true;
        }
        // There was no hotbar copy, so pull the matching inventory stack to
        // the currently selected slot as before.
        for (int index = 9; index < inventory.length; ++index) {
            ItemStack existing = inventory[index];
            if (existing == null || !matches(existing, wanted)) continue;
            if (index != targetSlot) {
                // Mode 2 is vanilla's hotbar-swap click. It informs the server,
                // unlike editing the client inventory directly.
                int containerSlot = index < 9 ? 36 + index : index;
                minecraft.playerController.windowClick(player.inventoryContainer.windowId, containerSlot, targetSlot, 2, player);
            }
            return true;
        }
        // Survival mode: the required item is not available. Do nothing, but
        // do not let vanilla pick the block behind the hologram.
        return true;
    }

    /**
     * A stair consists of two half-height boxes, not a full cube. The old
     * picker used one 1x1x1 box for every ghost, so clicking the empty half of
     * a stair still selected it. Keep the real 1.6 stair geometry here.
     */
    private static MovingObjectPosition rayTraceGhost(BlockCell cell, Placement placement, int x, int y, int z, Vec3 start, Vec3 end) {
        if (!isStair(cell.id)) return AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1).calculateIntercept(start, end);
        int metadata = placement.transformedMeta(cell.id, cell.meta);
        boolean upsideDown = (metadata & 4) != 0;
        MovingObjectPosition first = box(x, upsideDown ? y + 0.5D : y, z, x + 1, upsideDown ? y + 1 : y + 0.5D, z + 1, start, end);
        double low = upsideDown ? y : y + 0.5D, high = upsideDown ? y + 0.5D : y + 1;
        int facing = metadata & 3;
        MovingObjectPosition second;
        if (facing == 0) second = box(x + 0.5D, low, z, x + 1, high, z + 1, start, end);
        else if (facing == 1) second = box(x, low, z, x + 0.5D, high, z + 1, start, end);
        else if (facing == 2) second = box(x, low, z + 0.5D, x + 1, high, z + 1, start, end);
        else second = box(x, low, z, x + 1, high, z + 0.5D, start, end);
        if (first == null) return second;
        if (second == null) return first;
        return start.squareDistanceTo(first.hitVec) <= start.squareDistanceTo(second.hitVec) ? first : second;
    }

    private static MovingObjectPosition box(double x0, double y0, double z0, double x1, double y1, double z1, Vec3 start, Vec3 end) {
        return AxisAlignedBB.getBoundingBox(x0, y0, z0, x1, y1, z1).calculateIntercept(start, end);
    }

    private static boolean isStair(int id) {
        return id == 53 || id == 67 || id == 108 || id == 109 || id == 114 || id == 128 || id == 134 || id == 135 || id == 136 || id == 156;
    }

    private static ItemStack stackFor(BlockCell cell) {
        int id = cell.id, meta = cell.meta;
        // Block IDs with a distinct inventory item in 1.6.4.
        if (id == 26) return new ItemStack(Item.bed.itemID, 1, 0);
        if (id == 64) return new ItemStack(Item.doorWood.itemID, 1, 0);
        if (id == 71) return new ItemStack(Item.doorIron.itemID, 1, 0);
        if (id == 63 || id == 68) return new ItemStack(Item.sign.itemID, 1, 0);
        if (id == 118) return new ItemStack(118, 1, 0); // water/lava level is not an item variant
        if (id == 91) return new ItemStack(91, 1, 0); // jack-o-lantern item, without facing metadata
        // Wall torch data is mounting direction, not an inventory variant.
        if (id == 50) return new ItemStack(50, 1, 0);
        if (id == 75 || id == 76) return new ItemStack(76, 1, 0);
        if (id == 93 || id == 94) return new ItemStack(356, 1, 0); // repeater item
        if (id == 55) return new ItemStack(331, 1, 0); // redstone dust item
        if (id == 149 || id == 150) return new ItemStack(404, 1, 0); // comparator item
        // Stair metadata is only facing/upside-down state. It is not an item
        // variant, so keeping it made the hotbar search miss a valid stair
        // and vanilla then picked the solid block behind the hologram.
        if (isStair(id)) return new ItemStack(id, 1, 0);
        if (id == 44 || id == 126) return new ItemStack(id, 1, meta & 7); // slab half is not an item state
        if (id == 34) { id = 33; meta = 0; } // piston head has no inventory item
        return id > 0 && id < Item.itemsList.length && Item.itemsList[id] != null ? new ItemStack(id, 1, meta) : null;
    }

    private static boolean matches(ItemStack existing, ItemStack wanted) {
        if (existing == null || wanted == null) return false;
        if (existing.itemID != wanted.itemID) return false;
        // Exact damage preserves colours, wood species and stone variants.
        return existing.getItemDamage() == wanted.getItemDamage();
    }
}

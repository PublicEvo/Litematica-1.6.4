package fi.dy.masa.litematica.legacy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.ForgeSubscribe;
import fi.dy.masa.litematica.legacy.LegacyConfig;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.Placement;
import fi.dy.masa.litematica.legacy.SelectionState;

/** Compact status panel equivalent to Litematica's stick-tool HUD. */
public final class ToolHudRenderer {
    @ForgeSubscribe
    public void render(RenderGameOverlayEvent.Text event) {
        Minecraft mc=Minecraft.getMinecraft();
        if (!PlacementToolController.isHoldingTool(mc) || mc.currentScreen != null) return;
        ScaledResolution resolution=event.resolution;
        int x=3;
        if(LegacyConfig.toolMode==1) {
            int y=resolution.getScaledHeight()-89;
            drawSelection(mc,x,y);
            mc.fontRenderer.drawStringWithShadow("Режим ["+LegacyConfig.toolMode+"/9]: "+PlacementToolController.modeName(LegacyConfig.toolMode),x,y+55,0xFF55FF55);
        } else {
            int y=resolution.getScaledHeight()-34;
            drawPlacement(mc,x,y);
            mc.fontRenderer.drawStringWithShadow("Режим ["+LegacyConfig.toolMode+"/9]: "+PlacementToolController.modeName(LegacyConfig.toolMode),x,y+11,0xFF55FF55);
        }
    }
    private static void drawSelection(Minecraft mc,int x,int y){
        SelectionState s=LegacyLitematica.selection;
        mc.fontRenderer.drawStringWithShadow("Регион [Простой режим]: Unnamed",x,y,0xFFFFFFFF);
        int px=mc.thePlayer==null?0:(int)Math.floor(mc.thePlayer.posX),py=mc.thePlayer==null?0:(int)Math.floor(mc.thePlayer.posY),pz=mc.thePlayer==null?0:(int)Math.floor(mc.thePlayer.posZ);
        mc.fontRenderer.drawStringWithShadow("Привязка: "+px+", "+py+", "+pz+" [Нет] - Компоненты: 1",x,y+11,0xFF55FF55);
        mc.fontRenderer.drawStringWithShadow("Компонент: Unnamed",x,y+22,0xFF55FF55);
        String bounds=s.firstSet&&s.secondSet?(s.maxX()-s.minX()+1)+"x"+(s.maxY()-s.minY()+1)+"x"+(s.maxZ()-s.minZ()+1)+" — угол1: "+s.x1+", "+s.y1+", "+s.z1+", угол2: "+s.x2+", "+s.y2+", "+s.z2:"Нет";
        mc.fontRenderer.drawStringWithShadow("Габариты: "+bounds,x,y+33,0xFFFFFFFF);
        mc.fontRenderer.drawStringWithShadow("Режим выделения: Углы",x,y+44,0xFFFFFFFF);
    }
    private static void drawPlacement(Minecraft mc,int x,int y){
        Placement p=LegacyLitematica.placements.getSelected();
        mc.fontRenderer.drawStringWithShadow("Голограмма: "+(p==null?"<нет>":p.getDisplayName()),x,y,0xFFFFFFFF);
    }
}

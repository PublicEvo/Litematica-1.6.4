package fi.dy.masa.litematica.legacy.client;

import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.ForgeSubscribe;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.Placement;

/** Wireframe boundaries for every enabled schematic placement. */
public final class PlacementBoundaryRenderer {
    @ForgeSubscribe public void render(RenderWorldLastEvent event) {
        if (Minecraft.getMinecraft().theWorld == null || LegacyLitematica.placements == null) return;
        GL11.glPushMatrix();
        GL11.glTranslated(-RenderManager.renderPosX, -RenderManager.renderPosY, -RenderManager.renderPosZ);
        GL11.glDisable(GL11.GL_TEXTURE_2D); GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND); GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_DEPTH_TEST); GL11.glDepthMask(false); GL11.glLineWidth(2.0F);
        int selected=LegacyLitematica.placements.getSelectedIndex(), index=0;
        for (Placement p : LegacyLitematica.placements.getPlacements()) {
            if (p.enabled && !p.data.isEmpty()) draw(p,index==selected);
            index++;
        }
        GL11.glLineWidth(1.0F); GL11.glDepthMask(true); GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_BLEND); GL11.glEnable(GL11.GL_CULL_FACE); GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glPopMatrix();
    }
    private static void draw(Placement p,boolean selected) {
        int[] xs={p.worldX(p.data.minX,p.data.minZ),p.worldX(p.data.minX,p.data.maxZ),p.worldX(p.data.maxX,p.data.minZ),p.worldX(p.data.maxX,p.data.maxZ)};
        int[] zs={p.worldZ(p.data.minX,p.data.minZ),p.worldZ(p.data.minX,p.data.maxZ),p.worldZ(p.data.maxX,p.data.minZ),p.worldZ(p.data.maxX,p.data.maxZ)};
        int minX=xs[0],maxX=xs[0],minZ=zs[0],maxZ=zs[0];for(int i=1;i<4;i++){minX=Math.min(minX,xs[i]);maxX=Math.max(maxX,xs[i]);minZ=Math.min(minZ,zs[i]);maxZ=Math.max(maxZ,zs[i]);}
        double x0=minX-0.01,x1=maxX+1.01,y0=p.y+p.data.minY-0.01,y1=p.y+p.data.maxY+1.01,z0=minZ-0.01,z1=maxZ+1.01;
        Tessellator t=Tessellator.instance;t.startDrawing(GL11.GL_LINES);t.setColorRGBA(selected?235:50,selected?50:160,selected?235:255,220);
        edge(t,x0,y0,z0,x1,y0,z0);edge(t,x0,y0,z1,x1,y0,z1);edge(t,x0,y1,z0,x1,y1,z0);edge(t,x0,y1,z1,x1,y1,z1);
        edge(t,x0,y0,z0,x0,y0,z1);edge(t,x1,y0,z0,x1,y0,z1);edge(t,x0,y1,z0,x0,y1,z1);edge(t,x1,y1,z0,x1,y1,z1);
        edge(t,x0,y0,z0,x0,y1,z0);edge(t,x1,y0,z0,x1,y1,z0);edge(t,x0,y0,z1,x0,y1,z1);edge(t,x1,y0,z1,x1,y1,z1);t.draw();
    }
    private static void edge(Tessellator t,double x1,double y1,double z1,double x2,double y2,double z2){t.addVertex(x1,y1,z1);t.addVertex(x2,y2,z2);}
}

package fi.dy.masa.litematica.legacy.client;

import org.lwjgl.opengl.GL11;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.ForgeSubscribe;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.SelectionState;
import fi.dy.masa.litematica.legacy.LegacyConfig;

/** Renders the two area corners and the selected volume while using the stick tool. */
public final class SelectionOverlayRenderer {
    @ForgeSubscribe public void render(RenderWorldLastEvent event) {
        Minecraft mc=Minecraft.getMinecraft();SelectionState s=LegacyLitematica.selection;
        if(mc.theWorld==null || s==null || (!s.firstSet&&!s.secondSet))return;
        GL11.glPushMatrix();GL11.glTranslated(-RenderManager.renderPosX,-RenderManager.renderPosY,-RenderManager.renderPosZ);
        GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glDisable(GL11.GL_CULL_FACE);GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);GL11.glDisable(GL11.GL_DEPTH_TEST);GL11.glDepthMask(false);
        Tessellator t=Tessellator.instance;
        if(s.firstSet&&s.secondSet){int c=LegacyConfig.selectionColor;t.startDrawingQuads();t.setColorRGBA((c>>16)&255,(c>>8)&255,c&255,(c>>>24)&255);boxFaces(t,s.minX(),s.minY(),s.minZ(),s.maxX()+1,s.maxY()+1,s.maxZ()+1);t.draw();lines(t,s.minX(),s.minY(),s.minZ(),s.maxX()+1,s.maxY()+1,s.maxZ()+1,(c>>16)&255,(c>>8)&255,c&255,Math.min(255,(c>>>24)*4));}
        if(s.firstSet)lines(t,s.x1,s.y1,s.z1,s.x1+1,s.y1+1,s.z1+1,75,210,255,255);
        if(s.secondSet)lines(t,s.x2,s.y2,s.z2,s.x2+1,s.y2+1,s.z2+1,255,90,220,255);
        GL11.glDepthMask(true);GL11.glEnable(GL11.GL_DEPTH_TEST);GL11.glDisable(GL11.GL_BLEND);GL11.glEnable(GL11.GL_CULL_FACE);GL11.glEnable(GL11.GL_TEXTURE_2D);GL11.glPopMatrix();
    }
    private static void boxFaces(Tessellator t,double x0,double y0,double z0,double x1,double y1,double z1){quad(t,x0,y0,z0,x1,y0,z0,x1,y0,z1,x0,y0,z1);quad(t,x0,y1,z0,x0,y1,z1,x1,y1,z1,x1,y1,z0);quad(t,x0,y0,z0,x0,y1,z0,x1,y1,z0,x1,y0,z0);quad(t,x1,y0,z1,x1,y1,z1,x0,y1,z1,x0,y0,z1);quad(t,x0,y0,z1,x0,y1,z1,x0,y1,z0,x0,y0,z0);quad(t,x1,y0,z0,x1,y0,z0,x1,y1,z0,x1,y1,z0);}
    private static void lines(Tessellator t,double x0,double y0,double z0,double x1,double y1,double z1,int r,int g,int b,int a){GL11.glLineWidth(2F);t.startDrawing(GL11.GL_LINES);t.setColorRGBA(r,g,b,a);edge(t,x0,y0,z0,x1,y0,z0);edge(t,x1,y0,z0,x1,y0,z1);edge(t,x1,y0,z1,x0,y0,z1);edge(t,x0,y0,z1,x0,y0,z0);edge(t,x0,y1,z0,x1,y1,z0);edge(t,x1,y1,z0,x1,y1,z1);edge(t,x1,y1,z1,x0,y1,z1);edge(t,x0,y1,z1,x0,y1,z0);edge(t,x0,y0,z0,x0,y1,z0);edge(t,x1,y0,z0,x1,y1,z0);edge(t,x1,y0,z1,x1,y1,z1);edge(t,x0,y0,z1,x0,y1,z1);t.draw();GL11.glLineWidth(1F);}
    private static void edge(Tessellator t,double ax,double ay,double az,double bx,double by,double bz){t.addVertex(ax,ay,az);t.addVertex(bx,by,bz);}
    private static void quad(Tessellator t,double ax,double ay,double az,double bx,double by,double bz,double cx,double cy,double cz,double dx,double dy,double dz){t.addVertex(ax,ay,az);t.addVertex(bx,by,bz);t.addVertex(cx,cy,cz);t.addVertex(dx,dy,dz);}
}

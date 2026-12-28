package fi.dy.masa.litematica.legacy.client;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.ForgeSubscribe;
import fi.dy.masa.litematica.legacy.LegacyConfig;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.Placement;
import fi.dy.masa.litematica.legacy.SchematicData.BlockCell;

/**
 * The 1.6 equivalent of Litematica's verifier overlay. It compares the
 * imported legacy-compatible state to the real world every frame, so the
 * colour changes immediately after the player places/breaks a block.
 */
public final class VerifierOverlayRenderer {
    @ForgeSubscribe
    public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!LegacyConfig.verifierOverlay || mc.theWorld == null || LegacyLitematica.placements == null) return;
        GL11.glPushMatrix();
        GL11.glTranslated(-RenderManager.renderPosX, -RenderManager.renderPosY, -RenderManager.renderPosZ);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        if (LegacyConfig.overlayThroughBlocks) GL11.glDisable(GL11.GL_DEPTH_TEST);
        // Shift the translucent comparison faces slightly toward the camera.
        // Rendering coplanar with the ghost texture causes depth flicker.
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glPolygonOffset(-1.0F, -12.0F);
        GL11.glDepthMask(false);

        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (Placement placement : LegacyLitematica.placements.getPlacements()) {
            if (!placement.enabled) continue;
            // The safety budget belongs to one placement, not the whole
            // manager. Otherwise the first loaded schematic consumes every
            // slot and all subsequently loaded schematics get no highlights.
            int count = 0;
            for (BlockCell cell : placement.data.blocks) {
                int x = placement.worldX(cell.x, cell.z);
                int y = placement.y + cell.y;
                int z = placement.worldZ(cell.x, cell.z);
                if (!LegacyConfig.isLayerVisible(x, y, z)) continue;
                // Never cap required/missing/wrong cells. The previous cap
                // made the remaining layers of a large schematic silently
                // lose their verifier colours. The budget below only limits
                // the optional scan for extra world blocks in schematic air.
                int actual = mc.theWorld.getBlockId(x, y, z);
                int color;
                if (actual == cell.id && mc.theWorld.getBlockMetadata(x, y, z) == placement.transformedMeta(cell.id, cell.meta)) {
                    // Matching blocks need no coloured overlay. Drawing an
                    // extra translucent cube on top of the ghost causes the
                    // texture/depth conflict visible while building.
                    continue;
                } else {
                    color = actual == 0 ? LegacyConfig.missingColor : LegacyConfig.wrongColor;
                }
                colour(t, color);
                cube(t, x, y, z);
            }
            // Mark blocks that exist where the imported schematic has air.
            // The loader retains the occupied bounds, so this remains bounded
            // even for a schematic positioned far from the world origin.
            for (int ly = placement.data.minY; ly <= placement.data.maxY && count < LegacyConfig.maxVerifierBlocks; ly++) {
                for (int lx = placement.data.minX; lx <= placement.data.maxX && count < LegacyConfig.maxVerifierBlocks; lx++) {
                    for (int lz = placement.data.minZ; lz <= placement.data.maxZ && count < LegacyConfig.maxVerifierBlocks; lz++) {
                        if (placement.data.hasBlockAt(lx, ly, lz)) continue;
                        int x = placement.worldX(lx, lz), y = placement.y + ly, z = placement.worldZ(lx, lz);
                        if (!LegacyConfig.isLayerVisible(x, y, z)) continue;
                        count++;
                        if (mc.theWorld.getBlockId(x, y, z) != 0) {
                            colour(t, LegacyConfig.wrongColor);
                            cube(t, x, y, z);
                        }
                    }
                }
            }
        }
        t.draw();
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        if (LegacyConfig.overlayThroughBlocks) GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glPopMatrix();
    }

    private static void colour(Tessellator t, int argb) {
        t.setColorRGBA((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (argb >>> 24) & 255);
    }
    private static void cube(Tessellator t, double x, double y, double z) {
        // The polygon offset above keeps this very small outward expansion
        // stable without bleeding visibly into adjacent block textures.
        double a = -0.0015D, x0=x+a, y0=y+a, z0=z+a, x1=x+1-a, y1=y+1-a, z1=z+1-a;
        quad(t,x0,y0,z0,x1,y0,z0,x1,y0,z1,x0,y0,z1);
        quad(t,x0,y1,z0,x0,y1,z1,x1,y1,z1,x1,y1,z0);
        quad(t,x0,y0,z0,x0,y1,z0,x1,y1,z0,x1,y0,z0);
        quad(t,x1,y0,z1,x1,y1,z1,x0,y1,z1,x0,y0,z1);
        quad(t,x0,y0,z1,x0,y1,z1,x0,y1,z0,x0,y0,z0);
        quad(t,x1,y0,z0,x1,y1,z0,x1,y1,z1,x1,y0,z1);
    }
    private static void quad(Tessellator t,double ax,double ay,double az,double bx,double by,double bz,double cx,double cy,double cz,double dx,double dy,double dz) {
        t.addVertex(ax,ay,az); t.addVertex(bx,by,bz); t.addVertex(cx,cy,cz); t.addVertex(dx,dy,dz);
    }
}

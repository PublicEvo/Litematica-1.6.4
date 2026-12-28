package fi.dy.masa.litematica.legacy.client;

import java.util.HashMap;
import java.util.Map;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/** Renders selected post-1.6 full-cube blocks with embedded modern textures. */
final class ModernBlockRenderer {
    private static final Map<String, Boolean> TEXTURE_EXISTS = new HashMap<String, Boolean>();

    private ModernBlockRenderer() { }

    public static boolean supports(String blockName) {
        if (blockName == null || !blockName.startsWith("minecraft:")) return false;
        String name = blockName.substring("minecraft:".length());
        return !"air".equals(name) && !"cave_air".equals(name) && !"void_air".equals(name) &&
               !isModelBlock(name) && hasEmbeddedTexture(name);
    }

    /**
     * Binding a missing ResourceLocation makes Minecraft show the magenta/black
     * "missing texture" image.  Check the copy embedded in this jar first and
     * fall back to the legacy preview block when there is no matching PNG.
     */
    static boolean hasEmbeddedTexture(String name) {
        Boolean known = TEXTURE_EXISTS.get(name);
        if (known != null) return known.booleanValue();

        boolean found = false;
        try {
            ResourceLocation location = new ResourceLocation("litematica", "textures/modern/" + name + ".png");
            found = Minecraft.getMinecraft().getResourceManager().getResource(location) != null;
        } catch (Exception ignored) {
            found = false;
        }
        TEXTURE_EXISTS.put(name, Boolean.valueOf(found));
        return found;
    }
    public static void render(String blockName, double x, double y, double z) {
        String name = normalize(blockName);
        ResourceLocation texture = new ResourceLocation("litematica", "textures/modern/" + name + ".png");
        Minecraft.getMinecraft().renderEngine.bindTexture(texture);
        Tessellator t = Tessellator.instance;
        // The preview cube intentionally has no model-specific face culling.
        // Its source texture can still be seen from every normal viewing angle.
        GL11.glDisable(GL11.GL_CULL_FACE);
        t.startDrawingQuads();
        t.setColorRGBA_F(1.0F, 1.0F, 1.0F, 1.0F);
        // Bottom and top
        face(t, x, y, z, x + 1, y, z + 1, 0); face(t, x, y + 1, z, x + 1, y + 1, z + 1, 1);
        // North, south, west and east
        face(t, x, y, z, x + 1, y + 1, z, 2); face(t, x, y, z + 1, x + 1, y + 1, z + 1, 3);
        face(t, x, y, z, x, y + 1, z + 1, 4); face(t, x + 1, y, z, x + 1, y + 1, z + 1, 5);
        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);
    }
    private static String normalize(String name) {
        return name.substring("minecraft:".length());
    }
    /** These need a true block-model renderer, not a textured cube. */
    private static boolean isModelBlock(String name) {
        return name.indexOf("stairs") >= 0 || name.indexOf("slab") >= 0 || name.indexOf("fence") >= 0 ||
               name.indexOf("wall") >= 0 || name.indexOf("door") >= 0 || name.indexOf("trapdoor") >= 0 ||
               name.indexOf("pane") >= 0 || name.indexOf("rail") >= 0 || name.indexOf("torch") >= 0 ||
               name.indexOf("button") >= 0 || name.indexOf("pressure_plate") >= 0 || name.indexOf("carpet") >= 0 ||
               name.indexOf("flower") >= 0 || name.indexOf("sapling") >= 0 || name.indexOf("crop") >= 0 ||
               name.indexOf("plant") >= 0 || name.indexOf("coral") >= 0 || name.indexOf("vine") >= 0 ||
               name.indexOf("lichen") >= 0 || name.indexOf("roots") >= 0 ||
               name.indexOf("water") >= 0 || name.indexOf("lava") >= 0 || name.indexOf("leaves") >= 0;
    }
    private static void face(Tessellator t, double x1, double y1, double z1, double x2, double y2, double z2, int direction) {
        if (direction == 0 || direction == 1) {
            t.addVertexWithUV(x1, y1, z1, 0, 0); t.addVertexWithUV(x2, y1, z1, 1, 0);
            t.addVertexWithUV(x2, y1, z2, 1, 1); t.addVertexWithUV(x1, y1, z2, 0, 1);
        } else if (direction == 2 || direction == 3) {
            t.addVertexWithUV(x1, y1, z1, 0, 1); t.addVertexWithUV(x2, y1, z1, 1, 1);
            t.addVertexWithUV(x2, y2, z1, 1, 0); t.addVertexWithUV(x1, y2, z1, 0, 0);
        } else {
            t.addVertexWithUV(x1, y1, z1, 0, 1); t.addVertexWithUV(x1, y1, z2, 1, 1);
            t.addVertexWithUV(x1, y2, z2, 1, 0); t.addVertexWithUV(x1, y2, z1, 0, 0);
        }
    }
}

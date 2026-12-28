package fi.dy.masa.litematica.legacy.client;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.lwjgl.opengl.GL11;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;

/**
 * Small 1.6-compatible baker for vanilla 1.21 blockstate/model JSON.
 *
 * It deliberately reads the model assets embedded in this mod (namespace
 * litematica), not the assets of whatever Minecraft version happens to run.
 * It covers variant and multipart blockstates, parent inheritance, texture
 * variables, cuboid elements, and state/model rotations.  That is the part of
 * the modern rendering format which determines actual block geometry.
 */
final class ModernModelRenderer {
    private static final Map<String, Selection> SELECTIONS = new HashMap<String, Selection>();
    private static final Map<String, ModelData> MODELS = new HashMap<String, ModelData>();
    private static final Selection NO_SELECTION = new Selection();

    private ModernModelRenderer() { }

    public static boolean supports(String blockName, Map<String, String> properties) {
        return isModelBlock(blockName) && selection(blockName, properties) != NO_SELECTION;
    }

    public static void render(String blockName, Map<String, String> properties, double x, double y, double z) {
        Selection selection = selection(blockName, properties);
        if (selection == NO_SELECTION) return;
        for (int i = 0; i < selection.parts.size(); i++) {
            Part part = selection.parts.get(i);
            drawModel(part.model, part.xRotation, part.yRotation, x, y, z);
        }
    }

    private static Selection selection(String blockName, Map<String, String> properties) {
        String key = blockName + '|' + propertyKey(properties);
        Selection known = SELECTIONS.get(key);
        if (known != null) return known;
        Selection result = loadSelection(blockName, properties);
        SELECTIONS.put(key, result);
        return result;
    }

    private static Selection loadSelection(String blockName, Map<String, String> properties) {
        if (blockName == null || !blockName.startsWith("minecraft:")) return NO_SELECTION;
        JsonObject blockstate = readObject("blockstates/" + blockName.substring("minecraft:".length()) + ".json");
        if (blockstate == null) return NO_SELECTION;
        Selection result = new Selection();
        JsonObject variants = object(blockstate, "variants");
        if (variants != null) {
            for (Entry<String, JsonElement> entry : variants.entrySet()) {
                if (matchesVariant(entry.getKey(), properties)) {
                    addApply(result, entry.getValue());
                    break;
                }
            }
        }
        JsonArray multipart = array(blockstate, "multipart");
        if (multipart != null) {
            for (int i = 0; i < multipart.size(); i++) {
                JsonObject rule = multipart.get(i).getAsJsonObject();
                if (matchesWhen(object(rule, "when"), properties)) addApply(result, rule.get("apply"));
            }
        }
        return result.parts.isEmpty() ? NO_SELECTION : result;
    }

    /** A weighted model array is deterministic here: the first entry is used. */
    private static void addApply(Selection target, JsonElement apply) {
        if (apply == null || apply.isJsonNull()) return;
        if (apply.isJsonArray()) {
            JsonArray choices = apply.getAsJsonArray();
            if (choices.size() > 0) addApply(target, choices.get(0));
            return;
        }
        JsonObject value = apply.getAsJsonObject();
        String id = string(value, "model");
        if (id == null) return;
        ModelData model = loadModel(id, new ArrayList<String>());
        if (model != null && model.elements != null) target.parts.add(new Part(model, number(value, "x"), number(value, "y")));
    }

    private static ModelData loadModel(String id, List<String> loading) {
        id = normalizeModel(id);
        ModelData cached = MODELS.get(id);
        if (cached != null) return cached == ModelData.MISSING ? null : cached;
        if (loading.contains(id)) return null;
        loading.add(id);
        JsonObject source = readObject("models/" + id + ".json");
        if (source == null) { MODELS.put(id, ModelData.MISSING); return null; }
        ModelData parent = null;
        String parentId = string(source, "parent");
        if (parentId != null) parent = loadModel(parentId, loading);
        ModelData model = new ModelData();
        if (parent != null) model.textures.putAll(parent.textures);
        JsonObject textures = object(source, "textures");
        if (textures != null) {
            for (Entry<String, JsonElement> entry : textures.entrySet()) model.textures.put(entry.getKey(), entry.getValue().getAsString());
        }
        model.elements = source.has("elements") ? array(source, "elements") : parent == null ? null : parent.elements;
        MODELS.put(id, model);
        loading.remove(loading.size() - 1);
        return model;
    }

    private static void drawModel(ModelData model, int xRotation, int yRotation, double x, double y, double z) {
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5D, y + 0.5D, z + 0.5D);
        if (yRotation != 0) GL11.glRotatef((float)yRotation, 0.0F, 1.0F, 0.0F);
        if (xRotation != 0) GL11.glRotatef((float)xRotation, 1.0F, 0.0F, 0.0F);
        GL11.glTranslated(-0.5D, -0.5D, -0.5D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        for (int index = 0; index < model.elements.size(); index++) {
            JsonObject element = model.elements.get(index).getAsJsonObject();
            JsonArray from = array(element, "from");
            JsonArray to = array(element, "to");
            if (from == null || to == null) continue;
            GL11.glPushMatrix();
            JsonObject rotation = object(element, "rotation");
            if (rotation != null) rotateElement(rotation);
            JsonObject faces = object(element, "faces");
            // The outer transform already places this model in the world;
            // element vertices must remain block-local or translations double.
            if (faces != null) drawFaces(model, faces, from, to, 0, 0, 0);
            GL11.glPopMatrix();
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }

    private static void rotateElement(JsonObject rotation) {
        JsonArray origin = array(rotation, "origin");
        if (origin == null) return;
        float ox = origin.get(0).getAsFloat() / 16.0F, oy = origin.get(1).getAsFloat() / 16.0F, oz = origin.get(2).getAsFloat() / 16.0F;
        GL11.glTranslatef(ox, oy, oz);
        String axis = string(rotation, "axis");
        float angle = decimal(rotation, "angle");
        float rescale = 1.0F;
        if (rotation.has("rescale") && rotation.get("rescale").getAsBoolean() && angle != 0.0F) {
            rescale = (float)(1.0D / Math.cos(Math.toRadians(Math.abs(angle))));
        }
        if ("x".equals(axis)) GL11.glRotatef(angle, 1, 0, 0);
        else if ("y".equals(axis)) GL11.glRotatef(angle, 0, 1, 0);
        else if ("z".equals(axis)) GL11.glRotatef(angle, 0, 0, 1);
        if ("x".equals(axis)) GL11.glScalef(1, rescale, rescale);
        else if ("y".equals(axis)) GL11.glScalef(rescale, 1, rescale);
        else if ("z".equals(axis)) GL11.glScalef(rescale, rescale, 1);
        GL11.glTranslatef(-ox, -oy, -oz);
    }

    private static void drawFaces(ModelData model, JsonObject faces, JsonArray from, JsonArray to, double bx, double by, double bz) {
        for (Entry<String, JsonElement> entry : faces.entrySet()) {
            JsonObject face = entry.getValue().getAsJsonObject();
            String texture = resolveTexture(model, string(face, "texture"));
            // Never bind a non-existent texture: Minecraft renders that as the
            // magenta/black missing-texture square.
            if (texture == null || !ModernBlockRenderer.hasEmbeddedTexture(texture)) continue;
            Minecraft.getMinecraft().renderEngine.bindTexture(new ResourceLocation("litematica", "textures/modern/" + texture + ".png"));
            float[] uv = uv(face);
            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            tessellator.setColorRGBA_F(1, 1, 1, 1);
            face(tessellator, entry.getKey(), from, to, bx, by, bz, uv, number(face, "rotation"));
            tessellator.draw();
        }
    }

    private static void face(Tessellator t, String direction, JsonArray f, JsonArray to, double bx, double by, double bz, float[] uv, int rotation) {
        double x0 = bx + f.get(0).getAsFloat() / 16.0D, y0 = by + f.get(1).getAsFloat() / 16.0D, z0 = bz + f.get(2).getAsFloat() / 16.0D;
        double x1 = bx + to.get(0).getAsFloat() / 16.0D, y1 = by + to.get(1).getAsFloat() / 16.0D, z1 = bz + to.get(2).getAsFloat() / 16.0D;
        if ("down".equals(direction)) {
            vertex(t, x0,y0,z0,uv,0,rotation); vertex(t, x1,y0,z0,uv,1,rotation); vertex(t, x1,y0,z1,uv,2,rotation); vertex(t, x0,y0,z1,uv,3,rotation);
        } else if ("up".equals(direction)) {
            vertex(t, x0,y1,z0,uv,0,rotation); vertex(t, x1,y1,z0,uv,1,rotation); vertex(t, x1,y1,z1,uv,2,rotation); vertex(t, x0,y1,z1,uv,3,rotation);
        } else if ("north".equals(direction) || "south".equals(direction)) {
            double z = "north".equals(direction) ? z0 : z1;
            vertex(t,x0,y0,z,uv,3,rotation); vertex(t,x1,y0,z,uv,2,rotation); vertex(t,x1,y1,z,uv,1,rotation); vertex(t,x0,y1,z,uv,0,rotation);
        } else {
            double xx = "west".equals(direction) ? x0 : x1;
            vertex(t,xx,y0,z0,uv,3,rotation); vertex(t,xx,y0,z1,uv,2,rotation); vertex(t,xx,y1,z1,uv,1,rotation); vertex(t,xx,y1,z0,uv,0,rotation);
        }
    }
    /** Applies the per-face 0/90/180/270-degree UV rotation from the model. */
    private static void vertex(Tessellator t, double x, double y, double z, float[] uv, int corner, int rotation) {
        int index = (corner + ((rotation / 90) & 3)) & 3;
        float u = (index == 0 || index == 3) ? uv[0] : uv[2];
        float v = (index == 0 || index == 1) ? uv[1] : uv[3];
        t.addVertexWithUV(x, y, z, u, v);
    }
    private static float[] uv(JsonObject face) {
        JsonArray source = array(face, "uv");
        if (source == null) return new float[] { 0, 0, 1, 1 };
        return new float[] { source.get(0).getAsFloat()/16, source.get(1).getAsFloat()/16, source.get(2).getAsFloat()/16, source.get(3).getAsFloat()/16 };
    }

    private static String resolveTexture(ModelData model, String value) {
        int guard = 0;
        while (value != null && value.startsWith("#") && guard++ < 16) value = model.textures.get(value.substring(1));
        if (value == null) return null;
        int colon = value.indexOf(':'); if (colon >= 0) value = value.substring(colon + 1);
        return value.startsWith("block/") ? value.substring("block/".length()) : value;
    }

    private static boolean matchesVariant(String key, Map<String, String> properties) {
        if (key.length() == 0) return true;
        String[] terms = key.split(",");
        for (int i = 0; i < terms.length; i++) { int equal = terms[i].indexOf('='); if (equal < 0 || !matches(properties, terms[i].substring(0,equal), terms[i].substring(equal+1))) return false; }
        return true;
    }
    private static boolean matchesWhen(JsonObject when, Map<String, String> properties) {
        if (when == null) return true;
        if (when.has("OR")) { JsonArray all = when.getAsJsonArray("OR"); for (int i=0;i<all.size();i++) if (matchesWhen(all.get(i).getAsJsonObject(), properties)) return true; return false; }
        if (when.has("AND")) { JsonArray all = when.getAsJsonArray("AND"); for (int i=0;i<all.size();i++) if (!matchesWhen(all.get(i).getAsJsonObject(), properties)) return false; return true; }
        for (Entry<String, JsonElement> entry : when.entrySet()) if (!matches(properties, entry.getKey(), entry.getValue().getAsString())) return false;
        return true;
    }
    private static boolean matches(Map<String, String> p, String name, String options) {
        String value = p == null ? null : p.get(name); if (value == null) return false;
        String[] accepted = options.split("\\|"); for (int i=0;i<accepted.length;i++) if (value.equals(accepted[i])) return true;
        return false;
    }
    private static boolean isModelBlock(String id) {
        if (id == null || !id.startsWith("minecraft:")) return false;
        String n = id.substring("minecraft:".length());
        return n.indexOf("stairs")>=0 || n.indexOf("slab")>=0 || n.indexOf("fence")>=0 || n.indexOf("wall")>=0 || n.indexOf("door")>=0 || n.indexOf("trapdoor")>=0 || n.indexOf("pane")>=0 || n.indexOf("rail")>=0 || n.indexOf("torch")>=0 || n.indexOf("button")>=0 || n.indexOf("pressure_plate")>=0 || n.indexOf("carpet")>=0 || n.indexOf("flower")>=0 || n.indexOf("sapling")>=0 || n.indexOf("crop")>=0 || n.indexOf("plant")>=0 || n.indexOf("coral")>=0 || n.indexOf("vine")>=0 || n.indexOf("lichen")>=0 || n.indexOf("roots")>=0 || n.indexOf("water")>=0 || n.indexOf("lava")>=0 || n.indexOf("leaves")>=0 || n.indexOf("bars")>=0 || n.indexOf("ladder")>=0 || n.indexOf("sign")>=0 || n.indexOf("lantern")>=0 || n.indexOf("chain")>=0 || n.indexOf("candle")>=0 || n.indexOf("bed")>=0 || n.indexOf("chest")>=0 || n.indexOf("hopper")>=0 || n.indexOf("lectern")>=0 || n.indexOf("campfire")>=0 || n.indexOf("cauldron")>=0 || n.indexOf("piston")>=0 || n.indexOf("anvil")>=0 || n.indexOf("beacon")>=0 || n.indexOf("brewing")>=0 || n.indexOf("shulker")>=0 || n.indexOf("skull")>=0 || n.indexOf("head")>=0 || n.indexOf("bamboo")>=0 || n.indexOf("dripstone")>=0 || n.indexOf("sculk")>=0;
    }
    private static String propertyKey(Map<String, String> p) { if (p == null || p.isEmpty()) return ""; String[] names=p.keySet().toArray(new String[p.size()]); java.util.Arrays.sort(names); String out=""; for(int i=0;i<names.length;i++) out+=names[i]+"="+p.get(names[i])+";"; return out; }
    private static String normalizeModel(String id) { int colon=id.indexOf(':'); if(colon>=0) id=id.substring(colon+1); return id.startsWith("block/") ? id : "block/"+id; }
    private static JsonObject readObject(String path) { InputStream in=null; try { in=Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation("litematica",path)).getInputStream(); return new JsonParser().parse(new InputStreamReader(in,"UTF-8")).getAsJsonObject(); } catch (Exception ignored) { return null; } finally { if(in!=null) try { in.close(); } catch(Exception ignored) { } } }
    private static JsonObject object(JsonObject o,String n) { return o.has(n)&&o.get(n).isJsonObject()?o.getAsJsonObject(n):null; }
    private static JsonArray array(JsonObject o,String n) { return o.has(n)&&o.get(n).isJsonArray()?o.getAsJsonArray(n):null; }
    private static String string(JsonObject o,String n) { return o.has(n)?o.get(n).getAsString():null; }
    private static int number(JsonObject o,String n) { return o.has(n)?o.get(n).getAsInt():0; }
    private static float decimal(JsonObject o,String n) { return o.has(n)?o.get(n).getAsFloat():0.0F; }

    private static final class Selection { final List<Part> parts=new ArrayList<Part>(); }
    private static final class Part { final ModelData model; final int xRotation,yRotation; Part(ModelData m,int x,int y){model=m;xRotation=x;yRotation=y;} }
    private static final class ModelData { static final ModelData MISSING=new ModelData(); final Map<String,String> textures=new HashMap<String,String>(); JsonArray elements; }
}

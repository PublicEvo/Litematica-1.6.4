package fi.dy.masa.litematica.legacy;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;
import java.util.HashMap;
import java.util.Map;
import java.util.Enumeration;

/** Persisted client settings used by the legacy equivalents of Configs/Hotkeys. */
public final class LegacyConfig {
    private static File file;
    public static boolean schematicRendering = true;
    public static boolean verifierOverlay;
    public static boolean verifierCorrectBlocks;
    public static boolean toolEnabled = true;
    public static boolean overlayThroughBlocks;
    public static int missingColor = 0x8000A8FF;
    public static int wrongColor = 0x90FF3030;
    public static int correctColor = 0x6030FF50;
    public static int selectionColor = 0x30FFFFFF;
    public static int maxVerifierBlocks = 20000;
    /** 0 = all, 1 = one, 2 = range, 3 = below, 4 = above. */
    public static int layerMode;
    /** 0 = X, 1 = Y, 2 = Z. */
    public static int layerAxis = 1;
    public static int layerMin;
    public static int layerMax;
    /** Original tool selector: 1..9, matching the HUD shown while holding the stick. */
    public static int toolMode = 1;
    private static final Map<String, String> hotkeys = new HashMap<String, String>();

    private LegacyConfig() { }
    public static void initialize(File configFile) { file = configFile; load(); }
    public static void load() {
        if (file == null || !file.isFile()) return;
        Properties p = new Properties();
        try {
            FileInputStream in = new FileInputStream(file); p.load(in); in.close();
            schematicRendering = bool(p, "schematicRendering", schematicRendering);
            verifierOverlay = bool(p, "verifierOverlay", verifierOverlay);
            verifierCorrectBlocks = bool(p, "verifierCorrectBlocks", verifierCorrectBlocks);
            toolEnabled = bool(p, "toolEnabled", toolEnabled);
            overlayThroughBlocks = bool(p, "overlayThroughBlocks", overlayThroughBlocks);
            missingColor = integer(p, "missingColor", missingColor);
            wrongColor = integer(p, "wrongColor", wrongColor);
            correctColor = integer(p, "correctColor", correctColor);
            selectionColor = integer(p, "selectionColor", selectionColor);
            maxVerifierBlocks = Math.max(1000, integer(p, "maxVerifierBlocks", maxVerifierBlocks));
            toolMode = Math.max(1, Math.min(9, integer(p, "toolMode", toolMode)));
            layerMode = Math.max(0, Math.min(4, integer(p, "layerMode", layerMode)));
            layerAxis = Math.max(0, Math.min(2, integer(p, "layerAxis", layerAxis)));
            layerMin = integer(p, "layerMin", layerMin);
            layerMax = integer(p, "layerMax", layerMax);
            hotkeys.clear();
            Enumeration<?> names = p.propertyNames();
            while (names.hasMoreElements()) {
                String name = String.valueOf(names.nextElement());
                if (name.startsWith("hotkey.")) hotkeys.put(name.substring(7), p.getProperty(name));
            }
        } catch (Exception ignored) { }
    }
    public static void save() {
        if (file == null) return;
        Properties p = new Properties();
        p.setProperty("schematicRendering", String.valueOf(schematicRendering));
        p.setProperty("verifierOverlay", String.valueOf(verifierOverlay));
        p.setProperty("verifierCorrectBlocks", String.valueOf(verifierCorrectBlocks));
        p.setProperty("toolEnabled", String.valueOf(toolEnabled));
        p.setProperty("overlayThroughBlocks", String.valueOf(overlayThroughBlocks));
        p.setProperty("missingColor", String.valueOf(missingColor));
        p.setProperty("wrongColor", String.valueOf(wrongColor));
        p.setProperty("correctColor", String.valueOf(correctColor));
        p.setProperty("selectionColor", String.valueOf(selectionColor));
        p.setProperty("maxVerifierBlocks", String.valueOf(maxVerifierBlocks));
        p.setProperty("toolMode", String.valueOf(toolMode));
        p.setProperty("layerMode", String.valueOf(layerMode));
        p.setProperty("layerAxis", String.valueOf(layerAxis));
        p.setProperty("layerMin", String.valueOf(layerMin));
        p.setProperty("layerMax", String.valueOf(layerMax));
        for (Map.Entry<String, String> entry : hotkeys.entrySet()) p.setProperty("hotkey." + entry.getKey(), entry.getValue());
        try { FileOutputStream out = new FileOutputStream(file); p.store(out, "Litematica Legacy settings"); out.close(); } catch (Exception ignored) { }
    }
    private static boolean bool(Properties p, String k, boolean d) { return Boolean.parseBoolean(p.getProperty(k, String.valueOf(d))); }
    private static int integer(Properties p, String k, int d) { try { return Integer.parseInt(p.getProperty(k, String.valueOf(d))); } catch (Exception e) { return d; } }
    public static String hotkey(String name, String defaultValue) {
        String value = hotkeys.get(name);
        return value == null ? defaultValue : value;
    }
    public static void setHotkey(String name, String value) { hotkeys.put(name, value == null ? "NONE" : value); save(); }
    /** Shared render/verifier layer predicate. Coordinates are world coordinates. */
    public static boolean isLayerVisible(int x, int y, int z) {
        if (layerMode == 0) return true;
        int coordinate = layerAxis == 0 ? x : (layerAxis == 2 ? z : y);
        if (layerMode == 1) return coordinate == layerMin;
        if (layerMode == 2) return coordinate >= Math.min(layerMin, layerMax) && coordinate <= Math.max(layerMin, layerMax);
        return layerMode == 3 ? coordinate <= layerMin : coordinate >= layerMin;
    }
}

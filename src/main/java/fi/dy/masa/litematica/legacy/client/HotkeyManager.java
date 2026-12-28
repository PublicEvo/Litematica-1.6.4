package fi.dy.masa.litematica.legacy.client;

import java.util.HashMap;
import java.util.Map;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import fi.dy.masa.litematica.legacy.LegacyConfig;

/** Parses the configurable Litematica-style key combinations and fires once per press. */
public final class HotkeyManager {
    private static final Map<String, Boolean> PREVIOUS = new HashMap<String, Boolean>();
    private HotkeyManager() { }
    public static boolean pressed(String action, String defaultValue) {
        boolean down = isDown(LegacyConfig.hotkey(action, defaultValue));
        Boolean old = PREVIOUS.put(action, Boolean.valueOf(down));
        return down && (old == null || !old.booleanValue());
    }
    /** Returns whether every part of the saved binding is currently held. */
    public static boolean isDown(String binding) {
        if (binding == null || binding.length() == 0 || "NONE".equals(binding)) return false;
        String[] parts = binding.trim().toUpperCase().split("\\s*\\+\\s*");
        for (String part : parts) if (!partDown(part.trim())) return false;
        return true;
    }
    private static boolean partDown(String part) {
        if (part.startsWith("BUTTON_")) {
            try { return Mouse.isButtonDown(Integer.parseInt(part.substring(7)) - 1); } catch (Exception ignored) { return false; }
        }
        if ("PAGE_UP".equals(part)) return Keyboard.isKeyDown(Keyboard.KEY_PRIOR);
        if ("PAGE_DOWN".equals(part)) return Keyboard.isKeyDown(Keyboard.KEY_NEXT);
        int key = Keyboard.getKeyIndex(part);
        return key != Keyboard.KEY_NONE && Keyboard.isKeyDown(key);
    }
}

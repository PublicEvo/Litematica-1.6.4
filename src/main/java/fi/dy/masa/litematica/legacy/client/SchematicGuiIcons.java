package fi.dy.masa.litematica.legacy.client;

import java.io.File;

/** Coordinates from the original Litematica Icons enum in gui_widgets.png. */
final class SchematicGuiIcons {
    private SchematicGuiIcons() { }
    public static int fileIconV(File file) {
        if (file == null) return 0;
        String name = file.getName().toLowerCase();
        return name.endsWith(".schem") || name.endsWith(".schematic") || name.endsWith(".nbt") ? 12 : 0;
    }
}

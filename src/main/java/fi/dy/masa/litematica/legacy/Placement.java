package fi.dy.masa.litematica.legacy;

import java.io.File;

public final class Placement {
    public final File file;
    public final SchematicData data;
    public boolean enabled = true;
    public String name;
    public boolean locked;
    public boolean ignoreEntities;
    public int x, y, z;
    /** Quarter-turns clockwise around Y; applied around the placement origin. */
    public int rotation;
    public boolean mirrored;

    public Placement(File file, SchematicData data) {
        this.file = file;
        this.data = data;
    }

    public String getDisplayName() { return this.name != null && this.name.length() > 0 ? this.name : this.data.name; }

    public int worldX(int localX, int localZ) {
        if (this.mirrored) localX = -localX;
        switch (this.rotation & 3) {
        case 1: return this.x - localZ;
        case 2: return this.x - localX;
        case 3: return this.x + localZ;
        default: return this.x + localX;
        }
    }
    public int worldZ(int localX, int localZ) {
        if (this.mirrored) localX = -localX;
        switch (this.rotation & 3) {
        case 1: return this.z + localX;
        case 2: return this.z - localZ;
        case 3: return this.z - localX;
        default: return this.z + localZ;
        }
    }

    /**
     * Rotates the direction stored in legacy block metadata together with the
     * placement.  Coordinates were already transformed above, but leaving a
     * stair's metadata untouched made every rotated/mirrored placement show
     * its steps pointing in the original direction.
     */
    public int transformedMeta(int blockId, int metadata) {
        if (isStair(blockId)) return (metadata & ~3) | stairDirection(transform(metadata & 3, 0));
        // Wall torches use east=1, west=2, south=3, north=4; metadata 5
        // is a standing torch and has no horizontal direction to rotate.
        if (blockId == 50 || blockId == 75 || blockId == 76) {
            int facing = metadata & 7;
            if (facing >= 1 && facing <= 4) return (metadata & ~7) | torchDirection(transform(facing, 1));
        }
        if (blockId == 69) {
            int base = metadata & 7;
            if (base >= 1 && base <= 4) return (metadata & ~7) | torchDirection(transform(base, 1));
            // The remaining floor/ceiling values encode an axis. A quarter
            // turn swaps that axis, while an X mirror leaves it unchanged.
            if ((this.rotation & 1) != 0) {
                if (base == 5) return (metadata & ~7) | 6;
                if (base == 6) return (metadata & ~7) | 5;
                if (base == 0) return (metadata & ~7) | 7;
                if (base == 7) return (metadata & ~7) | 0;
            }
        }
        // Ladders store north=2, south=3, west=4, east=5.
        if (blockId == 65 && metadata >= 2 && metadata <= 5) return sideDirection(transform(metadata, 2));
        // Chest facing uses the same north/south/west/east encoding as a
        // ladder. Without this a rotated placement moved the chest but left
        // its front pointing at the old direction.
        if ((blockId == 54 || blockId == 130 || blockId == 146) && metadata >= 2 && metadata <= 5) return sideDirection(transform(metadata, 2));
        return metadata;
    }

    /** Applies the same mirror/quarter-turn operation as worldX/worldZ. */
    private int transform(int value, int encoding) {
        int dx = encoding == 0 ? (value == 0 ? 1 : value == 1 ? -1 : 0) :
                 encoding == 1 ? (value == 1 ? 1 : value == 2 ? -1 : 0) : (value == 5 ? 1 : value == 4 ? -1 : 0);
        int dz = encoding == 0 ? (value == 2 ? 1 : value == 3 ? -1 : 0) :
                 encoding == 1 ? (value == 3 ? 1 : value == 4 ? -1 : 0) : (value == 3 ? 1 : value == 2 ? -1 : 0);
        if (this.mirrored) dx = -dx;
        for (int turn = this.rotation & 3; turn > 0; --turn) {
            int oldX = dx;
            dx = -dz;
            dz = oldX;
        }
        return encoding == 0 ? (dx > 0 ? 0 : dx < 0 ? 1 : dz > 0 ? 2 : 3) :
               encoding == 1 ? (dx > 0 ? 1 : dx < 0 ? 2 : dz > 0 ? 3 : 4) : (dx > 0 ? 5 : dx < 0 ? 4 : dz > 0 ? 3 : 2);
    }

    private static int stairDirection(int direction) { return direction; }
    private static int torchDirection(int direction) { return direction; }
    private static int sideDirection(int direction) { return direction; }

    private static boolean isStair(int id) {
        return id == 53 || id == 67 || id == 108 || id == 109 || id == 114 ||
               id == 128 || id == 134 || id == 135 || id == 136 || id == 156;
    }
}

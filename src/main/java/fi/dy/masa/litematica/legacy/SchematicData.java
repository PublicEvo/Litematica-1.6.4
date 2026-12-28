package fi.dy.masa.litematica.legacy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

/** Immutable imported schematic data. Coordinates are relative to a placement. */
public final class SchematicData {
    public final String name;
    public final List<BlockCell> blocks = new ArrayList<BlockCell>();
    private final Set<String> nonAirPositions = new HashSet<String>();
    public int minX;
    public int minY;
    public int minZ;
    public int maxX;
    public int maxY;
    public int maxZ;

    public SchematicData(String name) {
        this.name = name;
        this.minX = this.minY = this.minZ = Integer.MAX_VALUE;
        this.maxX = this.maxY = this.maxZ = Integer.MIN_VALUE;
    }

    public void add(int x, int y, int z, int id, int meta, String originalName) {
        this.add(x, y, z, id, meta, originalName, Collections.<String, String>emptyMap());
    }
    public void add(int x, int y, int z, int id, int meta, String originalName, Map<String, String> properties) {
        if (id <= 0) return;
        this.blocks.add(new BlockCell(x, y, z, id, meta, originalName, properties));
        this.nonAirPositions.add(key(x, y, z));
        this.minX = Math.min(this.minX, x);
        this.minY = Math.min(this.minY, y);
        this.minZ = Math.min(this.minZ, z);
        this.maxX = Math.max(this.maxX, x);
        this.maxY = Math.max(this.maxY, y);
        this.maxZ = Math.max(this.maxZ, z);
    }

    public boolean isEmpty() { return this.blocks.isEmpty(); }
    /** Used by the verifier to find an extra real-world block in an air cell. */
    public boolean hasBlockAt(int x, int y, int z) { return this.nonAirPositions.contains(key(x, y, z)); }
    private static String key(int x, int y, int z) { return x + "," + y + "," + z; }

    public static final class BlockCell {
        public final int x, y, z, id, meta;
        /** Retained for diagnostics and future modern-texture renderer. */
        public final String originalName;
        public final Map<String, String> properties;
        public BlockCell(int x, int y, int z, int id, int meta, String originalName, Map<String, String> properties) {
            this.x = x; this.y = y; this.z = z;
            this.id = id; this.meta = meta; this.originalName = originalName; this.properties = properties;
        }
    }
}

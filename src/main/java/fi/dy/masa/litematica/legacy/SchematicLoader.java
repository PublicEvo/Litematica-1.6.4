package fi.dy.masa.litematica.legacy;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

/** Imports the two formats needed by the legacy client without using newer Minecraft NBT classes. */
public final class SchematicLoader {
    private SchematicLoader() {}
    public static SchematicData load(File file) throws IOException {
        Map<String, Object> root = NbtReader.read(file);
        if (root.containsKey("Regions")) return loadLitematic(file, root);
        if (root.containsKey("Palette") && root.containsKey("BlockData")) return loadSpongeSchem(file, root);
        if (root.containsKey("palette") && root.containsKey("blocks")) return loadStructureNbt(file, root);
        if (root.containsKey("Blocks")) return loadClassic(file, root);
        throw new IOException("Неизвестный формат схемы");
    }
    private static SchematicData loadClassic(File file, Map<String, Object> root) throws IOException {
        int width = number(root.get("Width")), height = number(root.get("Height")), length = number(root.get("Length"));
        byte[] blocks = (byte[]) root.get("Blocks"), data = (byte[]) root.get("Data"), add = (byte[]) root.get("AddBlocks");
        if (blocks == null || data == null || blocks.length != width * height * length) throw new IOException("Invalid classic schematic dimensions");
        SchematicData result = new SchematicData(displayName(file));
        for (int y = 0; y < height; y++) for (int z = 0; z < length; z++) for (int x = 0; x < width; x++) {
            int index = x + z * width + y * width * length;
            int id = blocks[index] & 255;
            if (add != null) id |= ((add[index >> 1] >> ((index & 1) * 4)) & 15) << 8;
            int meta = data[index] & 15;
            // Classic .schematic carries only numeric IDs.  Preserve a modern
            // equivalent name so materials retain their wood/color variants.
            result.add(x, y, z, id, meta, LegacyBlockNames.name(id, meta));
        }
        return result;
    }
    @SuppressWarnings("unchecked")
    private static SchematicData loadLitematic(File file, Map<String, Object> root) throws IOException {
        SchematicData result = new SchematicData(displayName(file));
        Map<String, Object> regions = (Map<String, Object>) root.get("Regions");
        if (regions == null) throw new IOException("Litematic has no Regions compound");
        for (Object rawRegion : regions.values()) {
            Map<String, Object> region = (Map<String, Object>) rawRegion;
            Map<String, Object> position = (Map<String, Object>) region.get("Position");
            Map<String, Object> size = (Map<String, Object>) region.get("Size");
            List<Object> palette = (List<Object>) region.get("BlockStatePalette");
            long[] states = (long[]) region.get("BlockStates");
            if (position == null || size == null || palette == null || states == null) continue;
            int sx = number(size.get("x")), sy = number(size.get("y")), sz = number(size.get("z"));
            int width = Math.abs(sx), height = Math.abs(sy), length = Math.abs(sz);
            int baseX = number(position.get("x")) + (sx < 0 ? sx + 1 : 0);
            int baseY = number(position.get("y")) + (sy < 0 ? sy + 1 : 0);
            int baseZ = number(position.get("z")) + (sz < 0 ? sz + 1 : 0);
            int bits = Math.max(2, ceilLog2(palette.size()));
            for (int y = 0; y < height; y++) for (int z = 0; z < length; z++) for (int x = 0; x < width; x++) {
                int index = x + z * width + y * width * length;
                int paletteIndex = unpack(states, bits, index);
                if (paletteIndex < 0 || paletteIndex >= palette.size()) continue;
                Map<String, Object> state = (Map<String, Object>) palette.get(paletteIndex);
                String name = (String) state.get("Name");
                Map<String, String> properties = stringProperties((Map<String, Object>) state.get("Properties"));
                BlockResolver.ResolvedBlock block = BlockResolver.resolve(name, properties);
                result.add(baseX + x, baseY + y, baseZ + z, block.id, block.meta, name, properties);
            }
        }
        return result;
    }
    /** Sponge .schem v2/v3: a string palette and VarInt-compressed BlockData. */
    @SuppressWarnings("unchecked")
    private static SchematicData loadSpongeSchem(File file, Map<String, Object> root) throws IOException {
        int width = number(root.get("Width")), height = number(root.get("Height")), length = number(root.get("Length"));
        Map<String, Object> palette = (Map<String, Object>) root.get("Palette");
        byte[] packed = (byte[]) root.get("BlockData");
        if (width <= 0 || height <= 0 || length <= 0 || palette == null || packed == null) throw new IOException("Некорректный .schem");
        String[] names = new String[Math.max(1, palette.size())];
        for (Map.Entry<String, Object> entry : palette.entrySet()) { int index=number(entry.getValue()); if(index>=0&&index<names.length) names[index]=entry.getKey(); }
        SchematicData result = new SchematicData(displayName(file)); int cursor=0;
        for (int y=0;y<height;y++) for(int z=0;z<length;z++) for(int x=0;x<width;x++) {
            int[] decoded = readVarInt(packed, cursor); int state=decoded[0]; cursor=decoded[1];
            String encoded=state>=0&&state<names.length&&names[state]!=null?names[state]:"minecraft:air";
            StateSpec spec=parseState(encoded); BlockResolver.ResolvedBlock block=BlockResolver.resolve(spec.name,spec.properties);
            result.add(x,y,z,block.id,block.meta,spec.name,spec.properties);
        }
        return result;
    }
    /** Vanilla Structure Block .nbt: palette entries plus per-block positions. */
    @SuppressWarnings("unchecked")
    private static SchematicData loadStructureNbt(File file, Map<String, Object> root) throws IOException {
        List<Object> palette=(List<Object>)root.get("palette"), blocks=(List<Object>)root.get("blocks");
        if(palette==null||blocks==null) throw new IOException("Некорректный Structure NBT");
        SchematicData result=new SchematicData(displayName(file));
        for(Object raw:blocks){
            Map<String,Object> cell=(Map<String,Object>)raw; int state=number(cell.get("state")); int[] pos=(int[])cell.get("pos");
            if(pos==null||pos.length<3||state<0||state>=palette.size())continue;
            Map<String,Object> entry=(Map<String,Object>)palette.get(state); String name=(String)entry.get("Name");
            Map<String,String> properties=stringProperties((Map<String,Object>)entry.get("Properties")); BlockResolver.ResolvedBlock block=BlockResolver.resolve(name,properties);
            result.add(pos[0],pos[1],pos[2],block.id,block.meta,name,properties);
        }
        return result;
    }
    private static int[] readVarInt(byte[] values,int offset)throws IOException{int value=0,shift=0;while(offset<values.length&&shift<35){int part=values[offset++]&255;value|=(part&127)<<shift;if((part&128)==0)return new int[]{value,offset};shift+=7;}throw new IOException("Некорректные данные .schem");}
    private static StateSpec parseState(String encoded){int open=encoded.indexOf('[');if(open<0)return new StateSpec(encoded,new LinkedHashMap<String,String>());Map<String,String> p=new LinkedHashMap<String,String>();int close=encoded.lastIndexOf(']');String raw=encoded.substring(open+1,close<open?encoded.length():close);for(String pair:raw.split(",")){int eq=pair.indexOf('=');if(eq>0)p.put(pair.substring(0,eq),pair.substring(eq+1));}return new StateSpec(encoded.substring(0,open),p);}
    private static final class StateSpec{private final String name;private final Map<String,String> properties;private StateSpec(String name,Map<String,String> properties){this.name=name;this.properties=properties;}}
    private static int unpack(long[] values, int bits, int index) {
        long bit = (long) index * bits; int start = (int) (bit >> 6), offset = (int) (bit & 63);
        if (start >= values.length) return 0;
        long value = values[start] >>> offset;
        if (offset + bits > 64 && start + 1 < values.length) value |= values[start + 1] << (64 - offset);
        return (int) (value & ((1L << bits) - 1L));
    }
    private static int ceilLog2(int value) { int bits = 0; for (int i = value - 1; i > 0; i >>= 1) bits++; return bits; }
    private static Map<String, String> stringProperties(Map<String, Object> source) {
        Map<String, String> result = new LinkedHashMap<String, String>();
        if (source != null) for (Map.Entry<String, Object> entry : source.entrySet()) result.put(entry.getKey(), String.valueOf(entry.getValue()));
        return result;
    }
    private static int number(Object value) { return value instanceof Number ? ((Number) value).intValue() : 0; }
    private static String displayName(File file) { String n = file.getName(); int dot = n.lastIndexOf('.'); return dot > 0 ? n.substring(0, dot) : n; }
}

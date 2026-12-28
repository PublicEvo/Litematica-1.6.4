package fi.dy.masa.litematica.legacy;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Small NBT reader that also understands tag 12 (LongArray), absent in MC 1.6.4. */
public final class NbtReader {
    private NbtReader() {}
    public static Map<String, Object> read(File file) throws IOException {
        DataInputStream input = new DataInputStream(new GZIPInputStream(new FileInputStream(file)));
        try {
            if (input.readUnsignedByte() != 10) throw new IOException("NBT root is not a compound");
            input.readUTF();
            return readCompound(input);
        } finally { input.close(); }
    }
    private static Map<String, Object> readCompound(DataInputStream input) throws IOException {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        int type;
        while ((type = input.readUnsignedByte()) != 0) result.put(input.readUTF(), readPayload(input, type));
        return result;
    }
    private static Object readPayload(DataInputStream input, int type) throws IOException {
        int i, length;
        switch (type) {
        case 1: return Byte.valueOf(input.readByte()); case 2: return Short.valueOf(input.readShort());
        case 3: return Integer.valueOf(input.readInt()); case 4: return Long.valueOf(input.readLong());
        case 5: return Float.valueOf(input.readFloat()); case 6: return Double.valueOf(input.readDouble());
        case 7: length = input.readInt(); byte[] bytes = new byte[length]; input.readFully(bytes); return bytes;
        case 8: return input.readUTF();
        case 9:
            int elementType = input.readUnsignedByte(); length = input.readInt(); List<Object> list = new ArrayList<Object>(length);
            for (i = 0; i < length; i++) list.add(readPayload(input, elementType)); return list;
        case 10: return readCompound(input);
        case 11:
            length = input.readInt(); int[] ints = new int[length]; for (i = 0; i < length; i++) ints[i] = input.readInt(); return ints;
        case 12:
            length = input.readInt(); long[] longs = new long[length]; for (i = 0; i < length; i++) longs[i] = input.readLong(); return longs;
        default: throw new IOException("Unsupported NBT tag: " + type);
        }
    }
}

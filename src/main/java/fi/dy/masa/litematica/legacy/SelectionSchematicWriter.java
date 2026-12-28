package fi.dy.masa.litematica.legacy;

import java.io.File;
import java.io.FileOutputStream;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;

/** Writes the persistent two-corner selection as a standard classic schematic. */
public final class SelectionSchematicWriter {
    private SelectionSchematicWriter() { }

    public static void write(World world, SelectionState selection, File target) throws Exception {
        if (world == null || !selection.firstSet || !selection.secondSet) throw new IllegalStateException("Задайте оба угла региона");
        int width=selection.maxX()-selection.minX()+1, height=selection.maxY()-selection.minY()+1, length=selection.maxZ()-selection.minZ()+1;
        long cells=(long)width*height*length;
        if (width<=0 || height<=0 || length<=0 || cells>16000000L) throw new IllegalStateException("Размер региона недопустим");
        byte[] blocks=new byte[(int)cells], data=new byte[(int)cells], add=null;
        boolean extended=false;
        for(int y=0;y<height;y++) for(int z=0;z<length;z++) for(int x=0;x<width;x++){
            int index=x+z*width+y*width*length;
            int id=world.getBlockId(selection.minX()+x,selection.minY()+y,selection.minZ()+z);
            blocks[index]=(byte)(id&255);data[index]=(byte)(world.getBlockMetadata(selection.minX()+x,selection.minY()+y,selection.minZ()+z)&15);
            if(id>255){if(add==null)add=new byte[(blocks.length+1)/2];int nibble=(id>>8)&15;if((index&1)==0)add[index>>1]|=nibble;else add[index>>1]|=nibble<<4;extended=true;}
        }
        NBTTagCompound root=new NBTTagCompound();
        root.setShort("Width",(short)width);root.setShort("Height",(short)height);root.setShort("Length",(short)length);root.setString("Materials","Alpha");
        root.setByteArray("Blocks",blocks);root.setByteArray("Data",data);if(extended)root.setByteArray("AddBlocks",add);
        root.setTag("Entities",new NBTTagList());root.setTag("TileEntities",new NBTTagList());
        FileOutputStream out=new FileOutputStream(target);try{CompressedStreamTools.writeCompressed(root,out);}finally{out.close();}
    }
}

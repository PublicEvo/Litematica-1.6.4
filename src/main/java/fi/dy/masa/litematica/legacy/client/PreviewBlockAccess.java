package fi.dy.masa.litematica.legacy.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Vec3Pool;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.ForgeDirection;
import fi.dy.masa.litematica.legacy.Placement;
import fi.dy.masa.litematica.legacy.SchematicData.BlockCell;

/** IBlockAccess backed by a placement so vanilla RenderBlocks renders schematic neighbours correctly. */
final class PreviewBlockAccess implements IBlockAccess {
    private final Map<Long, BlockCell> cells = new HashMap<Long, BlockCell>();
    private final Vec3Pool vectors = new Vec3Pool(300, 2000);
    private final World realWorld;
    private final Placement placement;

    PreviewBlockAccess(Placement placement) {
        this.placement = placement;
        this.realWorld = net.minecraft.client.Minecraft.getMinecraft().theWorld;
        for (BlockCell cell : placement.data.blocks) this.cells.put(key(placement.worldX(cell.x, cell.z), placement.y + cell.y, placement.worldZ(cell.x, cell.z)), cell);
    }
    private BlockCell cell(int x, int y, int z) { return this.cells.get(key(x, y, z)); }
    private static long key(int x, int y, int z) {
        return (((long) x & 0x1fffffL) << 42) | (((long) y & 0x1fffffL) << 21) | ((long) z & 0x1fffffL);
    }
    @Override public int getBlockId(int x, int y, int z) { BlockCell c = cell(x, y, z); return c == null ? 0 : c.id; }
    @Override public int getBlockMetadata(int x, int y, int z) { BlockCell c = cell(x, y, z); return c == null ? 0 : placement.transformedMeta(c.id, c.meta); }
    @Override public TileEntity getBlockTileEntity(int x, int y, int z) { return null; }
    // A hologram is self-lit. Sampling the real world's light here makes a
    // visible layer darken solely because a hidden/adjacent world block is
    // above it, which is particularly obvious on top faces in layer mode.
    @Override public int getLightBrightnessForSkyBlocks(int x, int y, int z, int light) { return 15728880; }
    @Override public float getBrightness(int x, int y, int z, int light) { return 1.0F; }
    @Override public float getLightBrightness(int x, int y, int z) { return 1.0F; }
    @Override public Material getBlockMaterial(int x, int y, int z) { Block b = Block.blocksList[getBlockId(x, y, z)]; return b == null ? Material.air : b.blockMaterial; }
    @Override public boolean isBlockOpaqueCube(int x, int y, int z) { Block b = Block.blocksList[getBlockId(x, y, z)]; return b != null && b.isOpaqueCube(); }
    @Override public boolean isBlockNormalCube(int x, int y, int z) { Block b = Block.blocksList[getBlockId(x, y, z)]; return b != null && b.renderAsNormalBlock(); }
    @Override public boolean isAirBlock(int x, int y, int z) { return getBlockId(x, y, z) == 0; }
    @Override public BiomeGenBase getBiomeGenForCoords(int x, int z) { return BiomeGenBase.plains; }
    @Override public int getHeight() { return 256; }
    @Override public boolean extendedLevelsInChunkCache() { return false; }
    @Override public boolean doesBlockHaveSolidTopSurface(int x, int y, int z) { return isBlockNormalCube(x, y, z); }
    @Override public Vec3Pool getWorldVec3Pool() { return this.vectors; }
    @Override public int isBlockProvidingPowerTo(int x, int y, int z, int side) { return 0; }
    @Override public boolean isBlockSolidOnSide(int x, int y, int z, ForgeDirection side, boolean defaultValue) { return isBlockNormalCube(x, y, z); }
}

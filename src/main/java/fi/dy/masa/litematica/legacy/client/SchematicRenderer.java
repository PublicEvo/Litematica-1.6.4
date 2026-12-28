package fi.dy.masa.litematica.legacy.client;

import java.util.IdentityHashMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.lwjgl.opengl.GL11;
import org.lwjgl.input.Mouse;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelChest;
import net.minecraft.client.model.ModelLargeChest;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.EnumMovingObjectType;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.ForgeSubscribe;
import fi.dy.masa.litematica.legacy.LegacyLitematica;
import fi.dy.masa.litematica.legacy.Placement;
import fi.dy.masa.litematica.legacy.SchematicData.BlockCell;

public final class SchematicRenderer {
    /**
     * A placement is compiled in small independent display lists.  The former
     * single-list safety cap silently dropped every block after #50,000,
     * which looked like a schematic ended after its first few layers.
     */
    private static final int BLOCKS_PER_DISPLAY_LIST = 16384;
    private static final ModelChest CHEST_MODEL = new ModelChest();
    private static final ModelLargeChest LARGE_CHEST_MODEL = new ModelLargeChest();
    private static final ResourceLocation NORMAL_CHEST = new ResourceLocation("textures/entity/chest/normal.png");
    private static final ResourceLocation NORMAL_DOUBLE_CHEST = new ResourceLocation("textures/entity/chest/normal_double.png");
    private static final ResourceLocation TRAPPED_CHEST = new ResourceLocation("textures/entity/chest/trapped.png");
    private static final ResourceLocation TRAPPED_DOUBLE_CHEST = new ResourceLocation("textures/entity/chest/trapped_double.png");
    private static final ResourceLocation ENDER_CHEST = new ResourceLocation("textures/entity/chest/ender.png");
    /** ModelRenderer creates its own OpenGL list on its first render. It must
     * happen outside a schematic display-list build; nesting those lists made
     * chest geometry inherit the first frame's camera matrix. */
    private static boolean chestModelsPrepared;
    /** Delay lets the vanilla world finish a place/break action before the
     * display list is rebuilt with its updated occupied cells. */
    private static int worldRefreshFrames;
    /** Blocks clicked by the player are watched through the actual break. */
    private static final List<WatchedBlock> WATCHED_BLOCKS = new ArrayList<WatchedBlock>();
    private static MiningWatch miningWatch;
    private final Map<Placement, PlacementRenderCache> caches = new IdentityHashMap<Placement, PlacementRenderCache>();

    public static void requestWorldRefresh() {
        worldRefreshFrames = Math.max(worldRefreshFrames, 3);
    }

    /** PlayerInteract fires when mining starts, not when it finishes. */
    public static void watchWorldBlock(int x, int y, int z) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft == null || minecraft.theWorld == null) return;
        int state = stateAt(minecraft, x, y, z);
        for (WatchedBlock watched : WATCHED_BLOCKS) {
            if (watched.x == x && watched.y == y && watched.z == z) { watched.state = state; watched.frames = 200; return; }
        }
        WATCHED_BLOCKS.add(new WatchedBlock(x, y, z, state));
    }

    private static int stateAt(Minecraft minecraft, int x, int y, int z) {
        return minecraft.theWorld.getBlockId(x, y, z) | (minecraft.theWorld.getBlockMetadata(x, y, z) << 12);
    }

    @ForgeSubscribe
    public void render(RenderWorldLastEvent event) {
        if (!fi.dy.masa.litematica.legacy.LegacyConfig.schematicRendering || LegacyLitematica.placements == null || Minecraft.getMinecraft().theWorld == null || Minecraft.getMinecraft().thePlayer == null) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        prepareChestModels();
        if (pollWatchedBlocks(minecraft) || pollActiveMining(minecraft)) worldRefreshFrames = 1;
        if (worldRefreshFrames > 0 && --worldRefreshFrames == 0) clearCaches();
        GL11.glPushMatrix();
        GL11.glTranslated(-RenderManager.renderPosX, -RenderManager.renderPosY, -RenderManager.renderPosZ);
        // Keep normal depth writes: without them every rear/internal face is
        // blended over the front face and the schematic looks inside-out.
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(true);
        for (Placement placement : LegacyLitematica.placements.getPlacements()) {
            if (!placement.enabled || placement.data.isEmpty()) continue;
            PlacementRenderCache cache = this.caches.get(placement);
            if (cache == null) { cache = new PlacementRenderCache(); this.caches.put(placement, cache); }
            if (!cache.matches(placement)) cache.beginBuild(placement);
            // Compile one segment each frame: a large litematic appears
            // progressively without a multi-second render-thread freeze.
            cache.buildNext(placement);
            cache.render();
        }
        GL11.glPopMatrix();
    }

    private static void prepareChestModels() {
        if (chestModelsPrepared) return;
        // Compile ModelRenderer's private box lists off-screen before any
        // PlacementRenderCache begins GL_COMPILE. The call is invisible and
        // only initializes immutable model geometry.
        GL11.glPushMatrix();
        GL11.glTranslatef(0.0F, -4096.0F, 0.0F);
        CHEST_MODEL.chestLid.rotateAngleX = 0.0F;
        CHEST_MODEL.renderAll();
        LARGE_CHEST_MODEL.chestLid.rotateAngleX = 0.0F;
        LARGE_CHEST_MODEL.renderAll();
        GL11.glPopMatrix();
        chestModelsPrepared = true;
    }

    private void clearCaches() {
        for (PlacementRenderCache cache : this.caches.values()) {
            cache.deleteLists();
        }
        this.caches.clear();
    }

    /** Returns true exactly once when the clicked world block was changed/broken. */
    private static boolean pollWatchedBlocks(Minecraft minecraft) {
        boolean changed = false;
        for (Iterator<WatchedBlock> it = WATCHED_BLOCKS.iterator(); it.hasNext();) {
            WatchedBlock watched = it.next();
            if (stateAt(minecraft, watched.x, watched.y, watched.z) != watched.state) { changed = true; it.remove(); }
            else if (--watched.frames <= 0) it.remove();
        }
        return changed;
    }

    /**
     * Forge 1.6.4 can omit a client PlayerInteract event for a completed
     * vanilla break. Track the real left mouse hold as a fallback, retaining
     * the previous target even if the ray instantly moves to a block behind it.
     */
    private static boolean pollActiveMining(Minecraft minecraft) {
        boolean leftDown = Mouse.isButtonDown(0);
        MovingObjectPosition target = minecraft.objectMouseOver;
        boolean hasTarget = target != null && target.typeOfHit == EnumMovingObjectType.TILE;
        boolean changed = false;
        if (miningWatch != null && (!leftDown || !hasTarget || miningWatch.x != target.blockX || miningWatch.y != target.blockY || miningWatch.z != target.blockZ)) {
            if (stateAt(minecraft, miningWatch.x, miningWatch.y, miningWatch.z) != miningWatch.state) changed = true;
            miningWatch = null;
        }
        if (leftDown && hasTarget && miningWatch == null) {
            miningWatch = new MiningWatch(target.blockX, target.blockY, target.blockZ, stateAt(minecraft, target.blockX, target.blockY, target.blockZ));
        }
        if (miningWatch != null && stateAt(minecraft, miningWatch.x, miningWatch.y, miningWatch.z) != miningWatch.state) {
            changed = true;
            miningWatch = null;
        }
        return changed;
    }

    private static final class WatchedBlock {
        final int x, y, z; int state, frames;
        WatchedBlock(int x, int y, int z, int state) { this.x=x; this.y=y; this.z=z; this.state=state; this.frames=200; }
    }

    private static final class MiningWatch {
        final int x, y, z, state;
        MiningWatch(int x, int y, int z, int state) { this.x=x; this.y=y; this.z=z; this.state=state; }
    }

    private static final class PlacementRenderCache {
        private int[] listIds = new int[0];
        private int nextList;
        private int x, y, z, rotation;
        private boolean mirrored;
        private boolean initialized;

        private boolean matches(Placement placement) {
            return this.initialized && this.x == placement.x && this.y == placement.y && this.z == placement.z &&
                   this.rotation == placement.rotation && this.mirrored == placement.mirrored &&
                   this.layerMode == fi.dy.masa.litematica.legacy.LegacyConfig.layerMode &&
                   this.layerAxis == fi.dy.masa.litematica.legacy.LegacyConfig.layerAxis &&
                   this.layerMin == fi.dy.masa.litematica.legacy.LegacyConfig.layerMin && this.layerMax == fi.dy.masa.litematica.legacy.LegacyConfig.layerMax;
        }
        private void beginBuild(Placement placement) {
            deleteLists();
            this.listIds = new int[(placement.data.blocks.size() + BLOCKS_PER_DISPLAY_LIST - 1) / BLOCKS_PER_DISPLAY_LIST];
            this.nextList = 0;
            this.x = placement.x; this.y = placement.y; this.z = placement.z;
            this.rotation = placement.rotation; this.mirrored = placement.mirrored; this.initialized = true;
            this.layerMode=fi.dy.masa.litematica.legacy.LegacyConfig.layerMode;this.layerAxis=fi.dy.masa.litematica.legacy.LegacyConfig.layerAxis;this.layerMin=fi.dy.masa.litematica.legacy.LegacyConfig.layerMin;this.layerMax=fi.dy.masa.litematica.legacy.LegacyConfig.layerMax;
        }
        private void buildNext(Placement placement) {
            if (this.nextList >= this.listIds.length) return;
            int listId = GL11.glGenLists(1);
            if (listId == 0) { ++this.nextList; return; }
            int start = this.nextList * BLOCKS_PER_DISPLAY_LIST;
            int end = Math.min(placement.data.blocks.size(), start + BLOCKS_PER_DISPLAY_LIST);
            GL11.glNewList(listId, GL11.GL_COMPILE);
            renderPlacement(placement, start, end);
            GL11.glEndList();
            this.listIds[this.nextList++] = listId;
        }
        private void render() {
            for (int listId : this.listIds) if (listId != 0) GL11.glCallList(listId);
        }
        private void deleteLists() {
            for (int listId : this.listIds) if (listId != 0) GL11.glDeleteLists(listId, 1);
            this.listIds = new int[0];
            this.nextList = 0;
            this.initialized = false;
        }
        private static void renderPlacement(Placement placement, int start, int end) {
            Minecraft minecraft = Minecraft.getMinecraft();
            Tessellator tessellator = Tessellator.instance;
            PreviewBlockAccess preview = new PreviewBlockAccess(placement);
            RenderBlocks renderer = new RenderBlocks(preview);
            // A filtered layer must retain faces that touch an omitted
            // neighbour. This flag is correct for normal cubes, but it makes
            // 1.6.4's multi-part diode model (repeaters/comparators) submit
            // conflicting quads. It is therefore enabled per cube below.
            renderer.renderAllFaces = false;
            // Do not bake ambient occlusion from hidden schematic/world
            // neighbours into a display list. Hologram faces stay equally
            // readable in every layer mode.
            int ambientOcclusion = minecraft.gameSettings.ambientOcclusion;
            minecraft.gameSettings.ambientOcclusion = 0;
            boolean vanillaBatchOpen = false;
            try {
            for (int index = start; index < end; ++index) {
                BlockCell cell = placement.data.blocks.get(index);
                int x = placement.worldX(cell.x, cell.z);
                int y = placement.y + cell.y;
                int z = placement.worldZ(cell.x, cell.z);
                if (!fi.dy.masa.litematica.legacy.LegacyConfig.isLayerVisible(x, y, z)) continue;
                // Any real block occupies the same depth as a preview model.
                // Leave its texture to the world renderer; the verifier alone
                // marks a wrong block red, avoiding a second flickering model.
                if (minecraft.theWorld.getBlockId(x, y, z) != 0) continue;
                // Every format is converted to a 1.6.4 ID/data pair by the
                // loader. Use the legacy block renderer for all of them: this
                // gives the exact game texture, neighbour connections and
                // shape rules in one texture-atlas batch instead of thousands
                // of modern PNG binds and individual model draw calls.
                Block block = cell.id >= 0 && cell.id < Block.blocksList.length ? Block.blocksList[cell.id] : null;
                if (block != null) {
                    if (!vanillaBatchOpen) {
                        minecraft.renderEngine.bindTexture(TextureMap.locationBlocksTexture);
                        tessellator.startDrawingQuads();
                        vanillaBatchOpen = true;
                    }
                    // BlockStairs normally culls some sub-box faces against
                    // its schematic neighbours. In a filtered layer that can
                    // remove the visible top of a step, so render its parts
                    // explicitly just like we already do for full cubes.
                    renderer.renderAllFaces = (block.getRenderType() == 0 && block.renderAsNormalBlock()) || block instanceof BlockStairs || isChest(block);
                    // Chests are normally drawn by TileEntityRenderer, so
                    // they must leave the atlas batch and use their own model
                    // and entity texture in a hologram display list.
                    if (isChest(block)) {
                        if (vanillaBatchOpen) { tessellator.draw(); vanillaBatchOpen = false; }
                        int chestMeta = preview.getBlockMetadata(x, y, z);
                        if (!isSecondHalfOfDoubleChest(cell.id, chestMeta, preview, x, y, z)) {
                            boolean doubled = isDoubleChest(cell.id, preview, x, y, z);
                            boolean doubleOffset = doubled && ((chestMeta == 2 && isMatchingChest(cell.id, chestMeta, preview, x + 1, y, z)) || (chestMeta == 5 && isMatchingChest(cell.id, chestMeta, preview, x, y, z + 1)));
                            renderChest(minecraft, cell.id, chestMeta, doubled, doubleOffset, x, y, z);
                        }
                    } else renderer.renderBlockByRenderType(block, x, y, z);
                    renderer.renderAllFaces = false;
                }
            }
            if (vanillaBatchOpen) tessellator.draw();
            } finally {
                minecraft.gameSettings.ambientOcclusion = ambientOcclusion;
            }
        }
        private static boolean isChest(Block block) {
            return block != null && (block.blockID == 54 || block.blockID == 130 || block.blockID == 146);
        }
        private static boolean isDoubleChest(int id, PreviewBlockAccess preview, int x, int y, int z) {
            if (id == 130) return false; // Ender chests never merge.
            int metadata = preview.getBlockMetadata(x, y, z);
            // Vanilla chests only merge sideways relative to their front and
            // both halves must face the same direction. The former "any
            // adjacent chest" test falsely turned ordinary neighbouring
            // storage blocks into a large chest.
            if (metadata == 2 || metadata == 3) {
                return isMatchingChest(id, metadata, preview, x - 1, y, z)
                    || isMatchingChest(id, metadata, preview, x + 1, y, z);
            }
            if (metadata == 4 || metadata == 5) {
                return isMatchingChest(id, metadata, preview, x, y, z - 1)
                    || isMatchingChest(id, metadata, preview, x, y, z + 1);
            }
            return false;
        }
        private static boolean isMatchingChest(int id, int metadata, PreviewBlockAccess preview, int x, int y, int z) {
            return preview.getBlockId(x, y, z) == id && preview.getBlockMetadata(x, y, z) == metadata;
        }
        /** Render the half opposite the direction in which ModelLargeChest grows. */
        private static boolean isSecondHalfOfDoubleChest(int id, int metadata, PreviewBlockAccess preview, int x, int y, int z) {
            if (!isDoubleChest(id, preview, x, y, z)) return false;
            // Render a merged chest only from its lower X/Z coordinate.
            // ModelLargeChest grows towards positive local X, so the cell
            // with a negative neighbour is the duplicate that must be skipped.
            if (metadata == 2 || metadata == 3) return isMatchingChest(id, metadata, preview, x - 1, y, z);
            return isMatchingChest(id, metadata, preview, x, y, z - 1);
        }
        private static void renderChest(Minecraft minecraft, int id, int metadata, boolean doubled, boolean doubleOffset, int x, int y, int z) {
            minecraft.renderEngine.bindTexture(id == 146 ? (doubled ? TRAPPED_DOUBLE_CHEST : TRAPPED_CHEST) : id == 130 ? ENDER_CHEST : (doubled ? NORMAL_DOUBLE_CHEST : NORMAL_CHEST));
            float angle = metadata == 2 ? 180.0F : metadata == 4 ? 90.0F : metadata == 5 ? -90.0F : 0.0F;
            GL11.glPushMatrix();
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glTranslated(x, y + 1.0D, z + 1.0D);
            GL11.glScalef(1.0F, -1.0F, -1.0F);
            GL11.glTranslatef(0.5F, 0.5F, 0.5F);
            // ModelLargeChest is not centred on both possible pair anchors.
            // Match TileEntityChestRenderer's two vanilla corrections.
            if (doubleOffset) {
                if (metadata == 2) GL11.glTranslatef(1.0F, 0.0F, 0.0F);
                else GL11.glTranslatef(0.0F, 0.0F, -1.0F);
            }
            GL11.glRotatef(angle, 0.0F, 1.0F, 0.0F);
            GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            if (doubled) {
                // ModelChest is authored with the lid standing upright at 0.
                // Vanilla rotates it -90 degrees when the chest is closed;
                // leaving it at zero made the hologram look lidless.
                LARGE_CHEST_MODEL.chestLid.rotateAngleX = 0.0F;
                LARGE_CHEST_MODEL.renderAll();
            } else {
                CHEST_MODEL.chestLid.rotateAngleX = 0.0F;
                CHEST_MODEL.renderAll();
            }
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
        }
        private int layerMode, layerAxis, layerMin, layerMax;
    }
}

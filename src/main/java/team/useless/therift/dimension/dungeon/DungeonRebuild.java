package team.useless.therift.dimension.dungeon;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.entity.RiftMonster;
import team.useless.therift.dimension.world.GiantTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/**
 * Dungeon rebuilt in place ({@code /rift dungeon rebuild}): the team keeps its world from one version of the plan to the
 * next.
 */
public final class DungeonRebuild {
    private static final TagKey<Block> OLD = TagKey.create(Registries.BLOCK, TheRift.id("dungeon"));

    private DungeonRebuild() {
    }

    public static void begin(ServerLevel level, DungeonSite site) {
        ForestArena.reopen(level, site.toWorld(ForestDungeon.ARENA_X, ForestDungeon.ARENA_Y, ForestDungeon.ARENA_Z));
        CryptArena.dismiss(level, site);
        final DungeonData data = DungeonData.get(level);
        final DungeonData.State state = data.of(site);
        state.sources = 0;
        state.lessons = 0;
        state.turns = null;
        state.open = state.defeated = state.tomb = state.rematch = false;
        state.renewal = new Renewal();
        ForestArena.forget(site);
        DungeonLessons.forget(site);
        data.setDirty();
    }

    /** Blocks the relief is made of, under the plants and trees. */
    static final TagKey<Block> TERRAIN = TagKey.create(Registries.BLOCK, TheRift.id("carver_replaceable"));

    private static int ground(ServerLevel level, int x, int z) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // no higher: it would be a hanging islet
        int y = Math.min(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), DungeonSite.BASE + ForestDungeon.SURFACE + 9);
        while (y > 60 && !level.getBlockState(pos.set(x, y, z)).is(TERRAIN)) {
            y--;
        }
        return y;
    }

    /** By how much the mound raises this column outside the dungeon's bounds. */
    private static int lift(int x, int z) {
        if (DungeonSite.at(x, z) != null) {
            return 0;
        }
        return (int) (Math.floor(GiantTerrain.calmForest(x, z)) - Math.floor(GiantTerrain.naturalForest(x, z)));
    }

    /** Edge of the bounds: the terrain is smoothed over four blocks there, so the step spreads out. */
    private static boolean edge(DungeonSite site, int x, int z) {
        final int d = Math.max(Math.abs(x - site.cx()), Math.abs(z - site.cz()));
        return d > DungeonSite.REACH - 6 && d <= DungeonSite.REACH + 6;
    }

    /**
     * Worlds from before 24 December 2026: the tree's mound stopped dead at the edge of the bounds, as a cliff. The neighbouring
     * ground, with its trees, is raised to the wanted slope. A chunk already sloping is not touched.
     */
    public static void raise(ServerLevel level, DungeonSite site, ChunkPos chunk) {
        level.getChunk(chunk.x, chunk.z);
        final int x0 = chunk.getMinBlockX(), z0 = chunk.getMinBlockZ();
        int lifted = 0, flat = 0;
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                final int lift = lift(x, z);
                if (Math.abs(lift) >= 2) {
                    lifted++;
                    final double height = ground(level, x, z) - Math.floor(GiantTerrain.naturalForest(x, z));
                    flat += Math.abs(height) < Math.abs(height - lift) ? 1 : 0;
                }
            }
        }
        final boolean old = lifted > 0 && flat * 2 > lifted;
        final int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        final BlockState rock = BuiltInRegistries.BLOCK.get(TheRift.id("rift_slate")).defaultBlockState();
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                final int ground = ground(level, x, z), from = ground - 4;
                int lift = old ? lift(x, z) : 0;
                if (edge(site, x, z)) {
                    lift = (int) Math.floor(GiantTerrain.calmForest(x, z)) - ground;
                    lift = lift < 2 || lift > 20 ? 0 : lift;
                }
                if (lift <= 0 || from < 60) {
                    continue;
                }
                // up to the last block before a large void: the tree follows, not the islet above
                int top = ground;
                for (int y = ground + 1; y <= ground + 45 && y - top <= 16; y++) {
                    if (!level.getBlockState(new BlockPos(x, y, z)).isAir()) {
                        top = y;
                    }
                }
                for (int y = top + 1; y >= from; y--) {
                    final BlockPos was = new BlockPos(x, y, z), now = was.above(lift);
                    final BlockState state = level.getBlockState(was);
                    final net.minecraft.world.level.block.entity.BlockEntity entity = level.getBlockEntity(was);
                    final net.minecraft.nbt.CompoundTag tag = entity == null ? null : entity.saveWithoutMetadata(level.registryAccess());
                    if (entity != null) {
                        Clearable.tryClear(entity);
                        level.removeBlockEntity(was);
                    }
                    level.setBlock(now, state, flags);
                    if (tag != null && level.getBlockEntity(now) != null) {
                        level.getBlockEntity(now).loadWithComponents(tag, level.registryAccess());
                    }
                }
                for (int y = from; y < from + lift; y++) {
                    level.setBlock(new BlockPos(x, y, z), rock, flags);
                }
            }
        }
    }

    /** Chunk where the dungeon's rock may go lower than the island. */
    public static boolean deep(DungeonSite site, ChunkPos chunk) {
        for (int i = 0; i <= 16; i += 4) {
            for (int j = 0; j <= 16; j += 4) {
                if (site.underside(chunk.getMinBlockX() + i, chunk.getMinBlockZ() + j) < DungeonSite.BASE + 38) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Underside of the island, within the bounds and around: the rock goes down to the wanted bottom. Before 26 December 2026 it stopped
     * dead at the edge of the bounds. Nothing is removed, and caves are not filled: we start from below, up to the first terrain block.
     */
    public static void deepen(ServerLevel level, DungeonSite site, ChunkPos chunk) {
        level.getChunk(chunk.x, chunk.z);
        final BlockState rock = BuiltInRegistries.BLOCK.get(TheRift.id("rift_slate")).defaultBlockState();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                final int from = (int) Math.ceil(site.underside(x, z)), end = DungeonSite.BASE + ForestDungeon.SURFACE - 16;
                int to = level.getMinBuildHeight();
                while (to < end && level.getBlockState(pos.set(x, to, z)).isAir()) {
                    to++;
                }
                // empty column: outside the island
                for (int y = from; y < to && to < end; y++) {
                    level.setBlock(pos.set(x, y, z), rock, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    public static void chunk(ServerLevel level, DungeonSite site, ChunkPos chunk) {
        chunk(level, site, chunk, true);
    }

    /** @param fill also closes the hollows around the rooms, where an older plan may have been; otherwise the caves of the island stay as they are. */
    static void chunk(ServerLevel level, DungeonSite site, ChunkPos chunk, boolean fill) {
        level.getChunk(chunk.x, chunk.z);
        final int low = DungeonSite.BASE + DungeonPlan.MIN_Y, high = low + DungeonPlan.SIZE_Y;
        final DungeonPlan plan = ForestDungeon.plan(site);
        final BlockState rock = BuiltInRegistries.BLOCK.get(TheRift.id("rift_slate")).defaultBlockState();
        // creatures and items of the old dungeon
        for (RiftMonster monster : level.getEntitiesOfClass(RiftMonster.class,
                new AABB(chunk.getMinBlockX(), low, chunk.getMinBlockZ(), chunk.getMaxBlockX() + 1, high, chunk.getMaxBlockZ() + 1))) {
            if (monster.getY() < DungeonSite.BASE + ForestDungeon.SURFACE) {
                monster.discard();
            }
        }
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                final int lx = site.localX(x, z), lz = site.localZ(x, z);
                final double bottom = site.rockBottom(x, z);
                final int ground = Math.min(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, DungeonSite.BASE + ForestDungeon.SURFACE - 6);
                for (int y = low; y < high; y++) {
                    pos.set(x, y, z);
                    final short code = plan.code(lx, y - DungeonSite.BASE, lz);
                    final BlockState old = level.getBlockState(pos);
                    // the library was here, under the crypts, before 26 December 2026: no books or chest walled up in
                    // the rock
                    final int ly = y - DungeonSite.BASE;
                    final boolean moved = fill && code <= DungeonPlan.SHELL && lx >= 92 && lx <= 118 && lz >= 21 && lz <= 48 && ly >= 6 && ly <= 22 && !old.is(TERRAIN);
                    if (old.hasBlockEntity()) {
                        // emptied before being replaced: nothing drops on the ground
                        if (code != DungeonPlan.NOTHING || fill && old.is(OLD) || moved) {
                            Clearable.tryClear(level.getBlockEntity(pos));
                            level.removeBlockEntity(pos);
                            // a block left as it is would never get its entity back
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        }
                    }
                    // the old plan reached here: filled in
                    if (moved || fill && code == DungeonPlan.NOTHING && y < ground && y >= bottom && (old.isAir() || !old.getFluidState().isEmpty() || old.is(OLD))) {
                        level.setBlock(pos, rock, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
        DungeonStructure.paste(level, site, new BoundingBox(chunk.getMinBlockX(), low, chunk.getMinBlockZ(), chunk.getMaxBlockX(), high, chunk.getMaxBlockZ()),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** Once everything is placed: walls, conduits and bars connect. During placement nothing reacts, otherwise plants dropped as items. */
    public static void join(ServerLevel level, DungeonSite site, ChunkPos chunk) {
        final int low = DungeonSite.BASE + DungeonPlan.MIN_Y, high = low + DungeonPlan.SIZE_Y;
        final DungeonPlan plan = ForestDungeon.plan(site);
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                for (int y = low; y < high; y++) {
                    if (plan.code(site.localX(x, z), y - DungeonSite.BASE, site.localZ(x, z)) == DungeonPlan.NOTHING) {
                        continue;
                    }
                    final BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (state.getBlock() instanceof WallBlock || state.getBlock() instanceof PipeBlock || state.getBlock() instanceof CrossCollisionBlock) {
                        final BlockState joined = Block.updateFromNeighbourShapes(state, level, pos);
                        if (joined != state) {
                            level.setBlock(pos, joined, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                        }
                    }
                }
            }
        }
    }
}

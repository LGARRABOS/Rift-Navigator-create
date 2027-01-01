package team.useless.therift.dimension.world;

import team.useless.therift.dimension.content.MechanicsContent;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Cleans the rift clouds around land that is being rebuilt (the team, 1 January 2027: clouds piled up in the sky of the reefs). A cloud
 * overflows from its chunk; when only that chunk went back to bare terrain, a slice stayed in its neighbour, and each rebuild laid the
 * cloud again above the last slice.
 */
public final class CloudSweep {
    /** Beyond this, it is not a cloud of the generator. */
    private static final int LARGEST = 1500;

    private record Cloud(LongOpenHashSet cells, LongOpenHashSet columns) {
    }

    private CloudSweep() {
    }

    /**
     * Removes the clouds cut by the {@code renewed} chunks, which are bare again, and leaves only the largest of each pile. A cloud that
     * touches another block stays: it may be part of a build. All the {@code chunks} are loaded. Returns the number removed.
     */
    public static int around(ServerLevel level, Collection<ChunkPos> chunks, Set<ChunkPos> renewed, int flags) {
        final LongOpenHashSet left = new LongOpenHashSet();
        for (ChunkPos c : chunks) {
            final LevelChunk chunk = level.getChunk(c.x, c.z);
            for (int i = 0; i < chunk.getSectionsCount(); i++) {
                final LevelChunkSection section = chunk.getSection(i);
                if (section.hasOnlyAir() || !section.maybeHas(CloudSweep::isCloud)) {
                    continue;
                }
                final int y0 = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
                for (int n = 0; n < 4096; n++) {
                    if (isCloud(section.getBlockState(n & 15, n >> 8, n >> 4 & 15))) {
                        left.add(BlockPos.asLong(c.getMinBlockX() + (n & 15), y0 + (n >> 8), c.getMinBlockZ() + (n >> 4 & 15)));
                    }
                }
            }
        }
        final List<Cloud> whole = new ArrayList<>();
        int removed = 0;
        while (!left.isEmpty()) {
            final Cloud cloud = take(left);
            if (cloud.cells.size() > LARGEST || isHeld(level, cloud)) {
                continue;
            }
            if (isCut(cloud, renewed)) {
                erase(level, cloud, flags);
                removed++;
            } else {
                whole.add(cloud);
            }
        }
        whole.sort(Comparator.comparingInt((Cloud c) -> c.cells.size()).reversed());
        final List<Cloud> kept = new ArrayList<>();
        for (Cloud cloud : whole) {
            if (kept.stream().anyMatch(other -> isPiled(cloud, other))) {
                erase(level, cloud, flags);
                removed++;
            } else {
                kept.add(cloud);
            }
        }
        return removed;
    }

    static boolean isCloud(BlockState state) {
        return state.is(MechanicsContent.RIFT_CLOUD.get());
    }

    /** Takes one cloud out of these cells, with all that touches it, corners included. */
    private static Cloud take(LongOpenHashSet left) {
        final Cloud cloud = new Cloud(new LongOpenHashSet(), new LongOpenHashSet());
        final ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        final BlockPos first = BlockPos.of(left.iterator().nextLong());
        left.remove(first.asLong());
        todo.add(first);
        while (!todo.isEmpty()) {
            final BlockPos at = todo.poll();
            cloud.cells.add(at.asLong());
            cloud.columns.add(ChunkPos.asLong(at.getX(), at.getZ()));
            for (BlockPos near : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                if (left.remove(near.asLong())) {
                    todo.add(near.immutable());
                }
            }
        }
        return cloud;
    }

    private static boolean isHeld(ServerLevel level, Cloud cloud) {
        final BlockPos.MutableBlockPos near = new BlockPos.MutableBlockPos();
        for (long cell : cloud.cells) {
            for (Direction d : Direction.values()) {
                near.set(cell).move(d);
                // unloaded: the cloud goes on beyond the area, or may
                if (!level.isLoaded(near) || !level.getBlockState(near).isAir() && !cloud.cells.contains(near.asLong())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isCut(Cloud cloud, Set<ChunkPos> renewed) {
        for (long column : cloud.columns) {
            final int x = ChunkPos.getX(column), z = ChunkPos.getZ(column);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (renewed.contains(new ChunkPos(x + d.getStepX() >> 4, z + d.getStepZ() >> 4))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** One above the other: half of the smaller one at least. */
    private static boolean isPiled(Cloud small, Cloud large) {
        int shared = 0;
        for (long column : small.columns) {
            shared += large.columns.contains(column) ? 1 : 0;
        }
        return shared * 2 >= Math.min(small.columns.size(), large.columns.size());
    }

    private static void erase(ServerLevel level, Cloud cloud, int flags) {
        for (long cell : cloud.cells) {
            level.setBlock(BlockPos.of(cell), Blocks.AIR.defaultBlockState(), flags);
        }
    }
}

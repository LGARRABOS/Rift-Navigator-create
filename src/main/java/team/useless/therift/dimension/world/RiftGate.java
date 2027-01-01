package team.useless.therift.dimension.world;

import team.useless.therift.dimension.content.RiftGatePartBlock;
import team.useless.therift.dimension.content.RiftGateVeilBlock;
import team.useless.therift.dimension.content.TravelContent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Places the rift gate: arch 5 blocks wide, 7 high and 1 deep, following the placement from the Blockbench thread ({@code
 * blockbench/travel/NOTES.md}). The origin is the bottom left corner seen from the front (x = 0, y = 0); the gate faces
 * {@code facing} and extends towards {@code facing.getClockWise()}. Repaired: glowing pillars, active base and keystone,
 * veil in the opening; ruined: cracked and mossy blocks, east pillar and lintel partly fallen, a piece of rubble in front.
 */
public final class RiftGate {
    public static final int WIDTH = 5;
    public static final int HEIGHT = 7;

    private RiftGate() {
    }

    /** Places the gate and returns the number of blocks placed. */
    public static int place(ServerLevel level, BlockPos origin, Direction facing, boolean repaired) {
        Direction right = facing.getClockWise();
        int count = 0;
        // clear space
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                level.setBlock(at(origin, right, x, y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        Supplier<BlockState> stone = () -> TravelContent.RIFT_GATE_STONE.get().defaultBlockState();
        if (repaired) {
            for (Map.Entry<BlockPos, BlockState> e : repaired(origin, facing).entrySet()) {
                level.setBlock(e.getKey(), e.getValue(), Block.UPDATE_ALL);
                count++;
            }
        } else {
            BlockState mossy = TravelContent.RIFT_GATE_STONE_MOSSY.get().defaultBlockState();
            BlockState cracked = TravelContent.RIFT_GATE_STONE_CRACKED.get().defaultBlockState();
            count += set(level, origin, right, 0, 0, mossy);
            count += set(level, origin, right, 1, 0, cracked);
            count += set(level, origin, right, 2, 0, part(TravelContent.RIFT_GATE_SOCLE.get(), facing, false, false));
            count += set(level, origin, right, 3, 0, cracked);
            count += set(level, origin, right, 4, 0, mossy);
            count += set(level, origin, right, 0, 1, stone.get());
            count += set(level, origin, right, 4, 1, stone.get());
            count += set(level, origin, right, 0, 2, cracked);
            count += set(level, origin, right, 4, 2, cracked);
            count += set(level, origin, right, 0, 3, stone.get());
            count += set(level, origin, right, 0, 4, mossy);
            count += set(level, origin, right, 0, 5, stone.get());
            count += set(level, origin, right, 1, 5, part(TravelContent.RIFT_GATE_ARCH.get(), facing, false, false));
            count += set(level, origin, right, 0, 6, stone.get());
            count += set(level, origin, right, 1, 6, stone.get());
            count += set(level, origin, right, 2, 6, part(TravelContent.RIFT_GATE_KEYSTONE.get(), facing, false, false));
            // rubble fallen in front of the gate
            level.setBlock(at(origin, right, 5, 0).relative(facing), mossy, Block.UPDATE_ALL);
            count++;
        }
        return count;
    }

    /** Blocks of the repaired gate; the veil last. */
    public static Map<BlockPos, BlockState> repaired(BlockPos origin, Direction facing) {
        final Direction right = facing.getClockWise();
        final Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        final Supplier<BlockState> stone = () -> TravelContent.RIFT_GATE_STONE.get().defaultBlockState();
        for (int x = 0; x < WIDTH; x++) {
            put(out, origin, right, x, 0, x == 2 ? part(TravelContent.RIFT_GATE_SOCLE.get(), facing, true, false)
                    : stone.get());
            put(out, origin, right, x, 6, x == 2 ? part(TravelContent.RIFT_GATE_KEYSTONE.get(), facing, true, false)
                    : stone.get());
        }
        for (int y = 1; y <= 5; y++) {
            BlockState pillar = y % 2 == 1 ? part(TravelContent.RIFT_GATE_STONE_LIT.get(), facing, false, false) : stone.get();
            put(out, origin, right, 0, y, pillar);
            put(out, origin, right, 4, y, pillar);
        }
        put(out, origin, right, 1, 5, part(TravelContent.RIFT_GATE_ARCH.get(), facing, true, false));
        put(out, origin, right, 3, 5, part(TravelContent.RIFT_GATE_ARCH.get(), facing, true, true));
        BlockState veil = TravelContent.RIFT_GATE_VEIL.get().defaultBlockState()
                .setValue(RiftGateVeilBlock.AXIS, right.getAxis());
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 4; y++) {
                put(out, origin, right, x, y, veil);
            }
        }
        put(out, origin, right, 2, 5, veil);
        return out;
    }

    private static void put(Map<BlockPos, BlockState> out, BlockPos origin, Direction right, int x, int y, BlockState state) {
        out.put(at(origin, right, x, y), state);
    }

    private static BlockPos at(BlockPos origin, Direction right, int x, int y) {
        return origin.relative(right, x).above(y);
    }

    private static int set(ServerLevel level, BlockPos origin, Direction right, int x, int y, BlockState state) {
        level.setBlock(at(origin, right, x, y), state, Block.UPDATE_ALL);
        return 1;
    }

    private static BlockState part(Block block, Direction facing, boolean powered, boolean mirrored) {
        return block.defaultBlockState().setValue(RiftGatePartBlock.FACING, facing)
                .setValue(RiftGatePartBlock.POWERED, powered).setValue(RiftGatePartBlock.MIRRORED, mirrored);
    }
}

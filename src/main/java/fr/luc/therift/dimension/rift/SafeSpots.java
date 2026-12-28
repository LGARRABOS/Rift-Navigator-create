package fr.luc.therift.dimension.rift;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Places ou poser un joueur sans danger : sol plein, deux blocs libres, ni fluide, ni feu, ni bloc qui blesse. */
public final class SafeSpots {

    private SafeSpots() {
    }

    /** Un joueur peut-il se tenir exactement a cet endroit ? */
    public static boolean safe(ServerLevel level, Vec3 at) {
        final BlockPos feet = BlockPos.containing(at);
        if (level.isOutsideBuildHeight(feet.below()) || level.isOutsideBuildHeight(feet.above())
                || !level.getWorldBorder().isWithinBounds(feet)) {
            return false;
        }
        // sol sous les pieds : le bloc du dessous, ou une dalle ou un tapis dans le bloc des pieds
        final BlockPos ground = BlockPos.containing(at.x, at.y - 0.1, at.z);
        final BlockState floor = level.getBlockState(ground);
        if (floor.getCollisionShape(level, ground).isEmpty() || harmful(floor) || !floor.getFluidState().isEmpty()) {
            return false;
        }
        for (BlockPos pos : List.of(feet, feet.above())) {
            final BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty() || harmful(state)) {
                return false;
            }
        }
        return level.noCollision(EntityType.PLAYER.getDimensions().makeBoundingBox(at).deflate(1.0e-4));
    }

    private static boolean harmful(BlockState state) {
        return state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.POINTED_DRIPSTONE) || state.is(BlockTags.PORTALS);
    }

    /** La place sure la plus proche, dans un cube de {@code radius} blocs autour. */
    public static Optional<Vec3> near(ServerLevel level, BlockPos center, int radius) {
        return near(level, center, radius, at -> true);
    }

    /** Du sol tout autour, a peu pres a la meme hauteur : ni bord du vide, ni bloc isole, a {@code margin} blocs de chaque cote. */
    public static boolean steady(ServerLevel level, Vec3 at, int margin) {
        final BlockPos feet = BlockPos.containing(at);
        int missing = (2 * margin + 1) * (2 * margin + 1) / 8;
        for (BlockPos column : BlockPos.betweenClosed(feet.offset(-margin, 0, -margin), feet.offset(margin, 0, margin))) {
            boolean held = false;
            for (int y = 1; y >= -4 && !held; y--) {
                final BlockPos pos = column.above(y);
                held = !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
            }
            if (!held && --missing < 0) {
                return false;
            }
        }
        return true;
    }

    /** Comme {@link #near(ServerLevel, BlockPos, int)}, parmi les places acceptees par {@code wanted}. */
    public static Optional<Vec3> near(ServerLevel level, BlockPos center, int radius, Predicate<Vec3> wanted) {
        final List<BlockPos> spots = new ArrayList<>();
        BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))
                .forEach(pos -> spots.add(pos.immutable()));
        spots.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
        for (BlockPos pos : spots) {
            final BlockPos below = pos.below();
            if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                final Vec3 at = Vec3.atBottomCenterOf(pos);
                if (safe(level, at) && wanted.test(at)) {
                    return Optional.of(at);
                }
            }
        }
        return Optional.empty();
    }

    /** Place sure a la surface, au hasard dans un disque ; sinon la plus proche du centre. */
    public static Optional<Vec3> scattered(ServerLevel level, BlockPos center, int radius) {
        for (int i = 0; i < 24; i++) {
            final double angle = level.random.nextDouble() * Math.PI * 2;
            final double d = radius * Math.sqrt(level.random.nextDouble());
            final BlockPos column = center.offset((int) (Math.cos(angle) * d), 0, (int) (Math.sin(angle) * d));
            final Vec3 at = Vec3.atBottomCenterOf(surface(level, column));
            if (Math.abs(at.y - center.getY()) < 12 && safe(level, at)) {
                return Optional.of(at);
            }
        }
        return near(level, center, 8);
    }

    /** Premier bloc libre au-dessus du sol (sans les feuilles) ; charge le tronçon. */
    public static BlockPos surface(ServerLevel level, BlockPos column) {
        level.getChunk(column.getX() >> 4, column.getZ() >> 4);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
    }
}

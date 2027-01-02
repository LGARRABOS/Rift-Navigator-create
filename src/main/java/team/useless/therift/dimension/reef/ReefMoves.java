package team.useless.therift.dimension.reef;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Pieces of the dungeon that move before the player's eyes: display blocks make the journey, the real blocks are placed on arrival. */
final class ReefMoves {
    /** Block on its way: middle of its underside and angle (degrees) according to progress, 0 to 1. */
    record Piece(BlockState state, DoubleFunction<Vec3> path, DoubleFunction<Float> yaw) {
        static Piece straight(BlockState state, Vec3 from, Vec3 to) {
            return new Piece(state, u -> from.lerp(to, u), u -> 0f);
        }
    }

    private static final class Move {
        final List<Entity> shown = new ArrayList<>();
        final List<Piece> pieces = new ArrayList<>();
        final int ticks;
        final DoubleFunction<?> during;
        final Runnable end;
        int age;
        /** Thrown pieces fly at an even pace: their path already holds the fall. */
        boolean thrown;

        Move(int ticks, @Nullable DoubleFunction<?> during, Runnable end) {
            this.ticks = ticks;
            this.during = during;
            this.end = end;
        }
    }

    private static final Map<String, Move> MOVING = new HashMap<>();

    private ReefMoves() {
    }

    private static String key(ReefSite site, String name) {
        return site.cx() + " " + site.cz() + " " + name;
    }

    static boolean moving(ReefSite site, String name) {
        return MOVING.containsKey(key(site, name));
    }

    static void clear() {
        MOVING.clear();
    }

    /** The dungeon is rebuilt: nothing moves any more. */
    static void stop(ReefSite site) {
        MOVING.entrySet().removeIf(e -> {
            if (!e.getKey().startsWith(site.cx() + " " + site.cz() + " ")) {
                return false;
            }
            e.getValue().shown.forEach(Entity::discard);
            return true;
        });
    }

    static double ease(double u) {
        return u <= 0 ? 0 : u >= 1 ? 1 : u * u * (3 - 2 * u);
    }

    /** @param during called each tick with the smoothed progress; {@code end} places the real blocks */
    static void start(ServerLevel level, ReefSite site, String name, List<Piece> pieces, int ticks, @Nullable DoubleFunction<?> during, Runnable end) {
        final Move move = new Move(ticks, during, end);
        for (Piece piece : pieces) {
            final Vec3 at = piece.path().apply(0);
            final Entity shown = show(level, piece.state(), at, 1, piece.yaw().apply(0));
            if (shown != null) {
                move.pieces.add(piece);
                move.shown.add(shown);
            }
        }
        MOVING.put(key(site, name), move);
    }

    /** Pieces thrown about, smaller than a block, lit like {@code lit}; they crumble where they fall. */
    static void scatter(ServerLevel level, ReefSite site, List<Piece> pieces, Vec3 lit, int ticks) {
        final Move move = new Move(ticks, null, () -> {
            for (Piece piece : pieces) {
                final Vec3 at = piece.path().apply(1);
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, piece.state()), at.x, at.y + 0.2, at.z, 8, 0.2, 0.1, 0.2, 0.05);
            }
        });
        move.thrown = true;
        for (Piece piece : pieces) {
            final Entity shown = show(level, piece.state(), piece.path().apply(0), 0.45f + level.random.nextFloat() * 0.35f, piece.yaw().apply(0), lit);
            if (shown != null) {
                move.pieces.add(piece);
                move.shown.add(shown);
            }
        }
        MOVING.put(key(site, "scatter" + level.getGameTime()), move);
    }

    @Nullable
    static Entity show(ServerLevel level, BlockState state, Vec3 at, float scale, float yaw) {
        return show(level, state, at, scale, yaw, at);
    }

    /** Display block, {@code at} being the middle of its underside; never saved (see {@link ReefGates#register}). */
    @Nullable
    private static Entity show(ServerLevel level, BlockState state, Vec3 at, float scale, float yaw, Vec3 from) {
        final Entity shown = EntityType.BLOCK_DISPLAY.create(level);
        if (shown == null) {
            return null;
        }
        int block = 0, sky = 0;
        for (int h = 0; h < 3; h++) {
            final BlockPos lit = BlockPos.containing(from.x, from.y + h + 0.5, from.z);
            block = Math.max(block, level.getBrightness(LightLayer.BLOCK, lit));
            sky = Math.max(sky, level.getBrightness(LightLayer.SKY, lit));
        }
        final CompoundTag tag = new CompoundTag(), shape = new CompoundTag(), light = new CompoundTag();
        shape.put("translation", floats(-scale / 2, 0, -scale / 2));
        shape.put("scale", floats(scale, scale, scale));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        light.putInt("block", block);
        light.putInt("sky", sky);
        tag.put("block_state", NbtUtils.writeBlockState(state));
        tag.put("transformation", shape);
        tag.put("brightness", light);
        tag.putInt("teleport_duration", 2);
        tag.putFloat("view_range", 3);
        shown.load(tag);
        shown.moveTo(at.x, at.y, at.z, yaw, 0);
        shown.addTag(ReefGates.TAG);
        level.addFreshEntity(shown);
        return shown;
    }

    private static ListTag floats(float... values) {
        final ListTag list = new ListTag();
        for (float value : values) {
            list.add(FloatTag.valueOf(value));
        }
        return list;
    }

    static void tick() {
        for (String key : List.copyOf(MOVING.keySet())) {
            final Move move = MOVING.get(key);
            final double way = ++move.age / (double) move.ticks, u = move.thrown ? way : ease(way);
            for (int i = 0; i < move.shown.size(); i++) {
                final Vec3 at = move.pieces.get(i).path().apply(u);
                move.shown.get(i).setPos(at);
                move.shown.get(i).setYRot(move.pieces.get(i).yaw().apply(u));
            }
            if (move.during != null) {
                move.during.apply(u);
            }
            if (move.age >= move.ticks) {
                MOVING.remove(key);
                move.end.run();
                move.shown.forEach(Entity::discard);
            }
        }
    }
}

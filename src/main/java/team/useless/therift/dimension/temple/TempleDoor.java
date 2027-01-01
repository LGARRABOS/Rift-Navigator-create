package team.useless.therift.dimension.temple;

import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.content.TempleContent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Great door of the mouth (asked by the team, 27 December 2026): its embers light up, the lock sinks into the ground, then the two leaves slide into
 * the wall. What it shows is deduced from the time it opened, like the rest of the decor.
 */
final class TempleDoor {
    static final String EVENT = "entree";
    /** Since the opening: embers, lock, leaves (ticks). */
    private static final int BOLT = 26, BOLT_STEP = 2, STEP = 9, HALF = 5;
    private static final int STILL = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Last state placed; -1: to be checked again. */
    private static int shown = -1;
    private static Map<BlockPos, BlockState> closed;
    private static int middle, bottom, top;

    private TempleDoor() {
    }

    static void forget() {
        shown = -1;
    }

    /**
     * Island from before the great door, as long as {@code /rift temple build} has not been run: the trials added with it are not
     * there.
     */
    static boolean missing(ServerLevel level) {
        final BlockPos key = TempleLayout.get().keystone;
        return RiftWorld.here(level, key) && !level.getBlockState(key).is(TempleContent.keystone());
    }

    private static int slide() {
        return BOLT + (top - bottom + 1) * BOLT_STEP;
    }

    /** Ticks before the way is entirely clear. */
    static int length() {
        blocks();
        return slide() + HALF * STEP;
    }

    private static Map<BlockPos, BlockState> blocks() {
        if (closed == null) {
            final Map<BlockPos, BlockState> out = new HashMap<>(TempleLayout.get().door);
            middle = (int) Math.round(out.keySet().stream().mapToInt(BlockPos::getX).average().orElse(0));
            bottom = out.keySet().stream().mapToInt(BlockPos::getY).min().orElse(0);
            top = out.keySet().stream().mapToInt(BlockPos::getY).max().orElse(0);
            closed = out;
        }
        return closed;
    }

    static void tick(ServerLevel level, TempleData data) {
        final BlockPos key = TempleLayout.get().keystone;
        // island not updated yet: its mouth has no door
        if (!RiftWorld.settled(level, key.getX() >> 4, key.getZ() >> 4) || !level.getBlockState(key).is(TempleContent.keystone())) {
            shown = -1;
            return;
        }
        final long now = level.getGameTime();
        if (!data.has(EVENT)) {
            if (now % 5 == 0) {
                final List<ServerPlayer> near = near(level);
                if (!near.isEmpty()) {
                    TempleScene.entrance(level, near, true);
                }
            }
        } else if (now % 10 == 0) {
            final List<ServerPlayer> late = near(level).stream().filter(p -> !team.useless.therift.dimension.rift.Cinematic.seen(p, team.useless.therift.dimension.rift.Cinematic.Id.ENTRANCE)
                    && !team.useless.therift.dimension.rift.RiftVoice.frozen(p)).toList();
            if (!late.isEmpty()) {
                TempleScene.entrance(level, late, false);
            }
        }
        final Long since = data.events.get(EVENT);
        final int age = since == null || now < since ? -1 : (int) Math.min(now - since, length() + 1);
        final int step = age < 0 ? 0 : age < BOLT ? 1 + age / 3 : age < slide() ? 100 + (age - BOLT) / BOLT_STEP : 200 + (age - slide()) / STEP;
        if (step == shown && now % 40 != 0) {
            return;
        }
        if (age >= 0 && step != shown && shown >= 0) {
            noise(level, step);
        }
        shown = step;
        show(level, step);
    }

    /** In front of the door, on one side or the other. */
    private static List<ServerPlayer> near(ServerLevel level) {
        blocks();
        final Vec3 at = new Vec3(middle + 0.5, bottom, TempleLayout.get().keystone.getZ());
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && Math.abs(p.getX() - at.x) < 8 && Math.abs(p.getY() - at.y) < 7
                && Math.abs(p.getZ() - at.z) < 7).toList();
    }

    private static void show(ServerLevel level, int step) {
        final Map<BlockPos, BlockState> all = blocks();
        final int sunk = step < 100 ? 0 : step < 200 ? step - 99 : 99, open = step < 200 ? 0 : step - 199;
        for (BlockPos p : all.keySet()) {
            final int t = Math.abs(p.getX() - middle), side = Integer.signum(p.getX() - middle);
            final BlockPos from = t == 0 ? p.above(sunk) : p.offset(-side * open, 0, 0);
            BlockState want = t > 0 && t - open < 1 ? null : all.get(from);
            if (want == null) {
                want = Blocks.AIR.defaultBlockState();
            } else if (want.hasProperty(TempleContent.LIT)) {
                // the embers light up from bottom to top
                want = want.setValue(TempleContent.LIT, step >= 100 || step > 0 && from.getY() - bottom < 2 * step);
            }
            final BlockState now = level.getBlockState(p);
            if (now != want && (now.isAir() || all.containsValue(now) || now.hasProperty(TempleContent.LIT))) {
                level.setBlock(p, want, STILL);
            }
        }
    }

    private static void noise(ServerLevel level, int step) {
        final BlockPos at = new BlockPos(middle, bottom + 3, TempleLayout.get().keystone.getZ() - 1);
        if (step < 100) {
            Temple.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.7f, 0.6f + step * 0.05f);
            return;
        }
        if (step == 100) {
            Temple.sound(level, at, SoundContent.DUNGEON_DOOR_OPEN.get(), 3f, 0.6f);
        }
        if (step < 200) {
            Temple.particles(level, ParticleContent.RIFT_DUST_PUFF.get(), new Vec3(middle + 0.5, bottom + 0.2, at.getZ() + 1.2), 2, 0.4, 0.03);
            return;
        }
        Temple.sound(level, at, SoundEvents.GRINDSTONE_USE, 2f, 0.5f);
        for (int side = -1; side <= 1; side += 2) {
            final double x = middle + 0.5 + side * (step - 199);
            level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), x, bottom + 0.3, at.getZ() + 1.1, 8, 0.4, 0.2, 0.3, 0.03);
            level.sendParticles(ParticleContent.TEMPLE_EMBER.get(), x, bottom + 8, at.getZ() + 0.5, 6, 0.1, 4, 0.1, 0.01);
        }
    }
}

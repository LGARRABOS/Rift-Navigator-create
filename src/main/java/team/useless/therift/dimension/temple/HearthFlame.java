package team.useless.therift.dimension.temple;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.DecoContent;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.town.Captives;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The challenge of the temple, part of the end-game quest of the town (the team, January 1st, 2027): a flame taken at the great hearth has to reach the
 * summit without going out. No other fire feeds it, speed eats it, and on the open stairs the rift blows in gusts: whoever crouches shields it with
 * their body. At the summit it sets Idris Vale free. Nothing says so in words.
 */
final class HearthFlame {
    static final String WHO = "vale";
    /** At a walk the way takes about 1 650 ticks. */
    private static final int LIFE = 3200;
    private static final int SAMPLE = 10, GUSTS = 320, WARNS = 30, BLOWS = 100;
    /** Blocks per sample: a run, then a grapple, a fall or a glider; beyond the last one, a teleport. */
    private static final double RUN = 2.5, RUSH = 4.2, GONE = 24;
    private static final double REACH = 190;
    /** Prison of Vale, beside the fire of the summit: floor level, its middle. */
    private static final BlockPos CELL = RiftWorld.ISLAND_ORIGIN.offset(189, 167, 87);
    private static final Direction FACING = Direction.EAST;

    private static final class Bearer {
        Vec3 last;
        double loss = 1;
        int age;

        Bearer(Vec3 last) {
            this.last = last;
        }
    }

    private static final Map<UUID, Bearer> BEARERS = new HashMap<>();

    private HearthFlame() {
    }

    static void forget() {
        BEARERS.clear();
    }

    static boolean isOn(ServerLevel level) {
        return Temple.isFinished(level) && Captives.isQuestOn(level) && !Captives.isFree(level, WHO);
    }

    /** The torch may leave the rooms for the stairs of the mountain. */
    static boolean lends(ServerLevel level, BlockPos pos) {
        return isOn(level) && pos.closerThan(TempleLayout.get().nave, REACH);
    }

    static boolean carries(ServerPlayer player) {
        return BEARERS.containsKey(player.getUUID());
    }

    /** Torch in hand, on a fire: true if this challenge has answered. */
    static boolean use(ServerLevel level, ServerPlayer player, BlockPos pos) {
        if (!isOn(level) || !TempleFlame.holds(player)) {
            return false;
        }
        final TempleLayout plan = TempleLayout.get();
        if (plan.hearth.contains(pos)) {
            TempleFlame.take(level, player, pos);
            BEARERS.put(player.getUUID(), new Bearer(player.position()));
            Temple.sound(level, pos, SoundContent.BRAZIER_LIGHT.get(), 1.5f, 0.8f);
            Temple.particles(level, ParticleContent.TEMPLE_BLAZE.get(), Vec3.atCenterOf(pos).add(0, 0.8, 0), 14, 0.3, 0.05);
            return true;
        }
        if (plan.summit.contains(pos)) {
            if (carries(player)) {
                deliver(level, player, plan);
            } else {
                TempleFlame.refuse(level, pos);
            }
            return true;
        }
        // any other fire would make it another flame
        return carries(player) && !plan.stands.contains(pos);
    }

    private static void deliver(ServerLevel level, ServerPlayer player, TempleLayout plan) {
        final Vec3 fire = Vec3.atCenterOf(plan.summit.get(4));
        BEARERS.clear();
        level.players().stream().filter(TempleFlame::holds).forEach(TempleFlame::give);
        Temple.sound(level, plan.summit.get(4), SoundContent.BRAZIER_LIGHT.get(), 4f, 0.7f);
        Temple.sound(level, plan.summit.get(4), SoundContent.PUZZLE_SOLVED.get(), 2f, 0.8f);
        Temple.particles(level, ParticleContent.TEMPLE_BLAZE.get(), fire.add(0, 1, 0), 60, 1.2, 0.2);
        Temple.particles(level, ParticleContent.TEMPLE_EMBER.get(), fire.add(0, 1.5, 0), 90, 0.9, 0.5);
        Captives.release(level, WHO, CELL, FACING, Vec3.atBottomCenterOf(CELL.relative(FACING, 2)));
        bars(level, false);
        Temple.sound(level, CELL, SoundEvents.CHAIN_BREAK, 2f, 0.7f);
        TheRift.LOGGER.info("Flame of the hearth brought to the summit by {}", player.getGameProfile().getName());
    }

    /** What the flame loses this tick, as a share of its whole life. */
    static float loss(ServerPlayer player) {
        return (float) (BEARERS.get(player.getUUID()).loss / LIFE);
    }

    static void tick(ServerLevel level) {
        final boolean on = isOn(level);
        final long now = level.getGameTime();
        if (now % 20 == 9 && level.hasNearbyAlivePlayer(CELL.getX(), CELL.getY(), CELL.getZ(), 60) && RiftWorld.settled(level, CELL.getX() >> 4, CELL.getZ() >> 4)) {
            bars(level, on);
            if (on) {
                Captives.hold(level, WHO, CELL, FACING);
            }
        }
        if (!on) {
            BEARERS.clear();
            return;
        }
        BEARERS.keySet().removeIf(id -> !(level.getPlayerByUUID(id) instanceof ServerPlayer p) || !TempleFlame.carries(p));
        final TempleLayout plan = TempleLayout.get();
        for (ServerPlayer player : level.players()) {
            final Bearer bearer = BEARERS.get(player.getUUID());
            if (bearer != null) {
                carry(level, player, bearer);
            }
            if (now % 4 == 0 && player.blockPosition().closerThan(plan.nave, REACH)) {
                if (bearer != null) {
                    TempleGuide.column(level, player, plan.summit.get(4), 4, 0.3, REACH);
                } else if (TempleFlame.holds(player)) {
                    TempleGuide.column(level, player, plan.hearth.get(plan.hearth.size() / 2), 2, 0.2, 44);
                } else {
                    plan.stands.forEach(p -> TempleGuide.column(level, player, p, 1, 0.13, 44));
                }
            }
        }
    }

    private static void carry(ServerLevel level, ServerPlayer player, Bearer bearer) {
        final int age = bearer.age++;
        final boolean open = level.canSeeSky(player.blockPosition().above());
        final int gust = (int) (level.getGameTime() % GUSTS) - (GUSTS - BLOWS);
        final boolean blows = open && gust >= WARNS;
        if (age % SAMPLE == SAMPLE - 1) {
            // a run is measured flat: stairs climbed at a walk are not one
            final double far = player.position().distanceTo(bearer.last), flat = player.position().subtract(bearer.last).horizontalDistance();
            bearer.last = player.position();
            bearer.loss = far > GONE ? LIFE : far > RUSH ? 20 : flat > RUN ? 3 : 1;
            if (blows && !player.isCrouching()) {
                bearer.loss = Math.max(bearer.loss, 9);
            }
        }
        if (!open || gust < 0) {
            return;
        }
        final Vec3 wind = new Vec3(-1, -0.05, 0.25).normalize(), at = player.position();
        if (gust == 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_WHIRL, SoundSource.WEATHER, 1.2f, 0.6f);
        } else if (gust == WARNS) {
            level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_SHOOT, SoundSource.WEATHER, 1.5f, 0.5f);
        }
        for (int i = 0; i < (blows ? 5 : 1); i++) {
            final Vec3 p = at.subtract(wind.scale(4)).add((level.random.nextDouble() - 0.5) * 4, level.random.nextDouble() * 2.6, (level.random.nextDouble() - 0.5) * 5);
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 0, wind.x, wind.y, wind.z, blows ? 0.8 : 0.3);
        }
        if (blows && !player.isCrouching() && gust % 6 == 0) {
            Temple.particles(level, ParticleTypes.SMOKE, at.add(player.getLookAngle().multiply(0.5, 0, 0.5)).add(0, 1.2, 0), 4, 0.1, 0.03);
        }
    }

    /** The bars stand only as long as he is behind them. They never replace a block. */
    private static void bars(ServerLevel level, boolean up) {
        final BlockState grate = DecoContent.BRASS_GRATE.get().defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = 0; y <= 3; y++) {
                    if (x == 0 && z == 0 && y < 3) {
                        continue;
                    }
                    final BlockPos pos = CELL.offset(x, y, z);
                    final BlockState now = level.getBlockState(pos);
                    if (up ? now.isAir() && level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(pos)).isEmpty() : now.is(grate.getBlock())) {
                        level.setBlock(pos, up ? grate : air, Block.UPDATE_ALL);
                    }
                }
            }
        }
    }

    /** Nobody takes the bars away. */
    static boolean holds(ServerLevel level, BlockPos pos) {
        return Math.abs(pos.getX() - CELL.getX()) <= 1 && Math.abs(pos.getZ() - CELL.getZ()) <= 1 && pos.getY() >= CELL.getY() && pos.getY() <= CELL.getY() + 3 && isOn(level);
    }
}

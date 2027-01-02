package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.ReefDungeonContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.reef.ReefLessons;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Ball of a lesson room (redone on 1 January 2027, the team: "ugly and badly executed"): it comes out of a mouth, rolls along its gallery above the
 * player it follows, turns towards the room, tips over the edge, falls, then rolls straight to the opposite wall, as the Hermit will.
 */
public final class RollingBoulder extends Entity {
    public static final double RADIUS = 1.19;
    /** It turns above its lane, falls, settles; the lane is red from the moment it turns. */
    private static final int TURN = 16, DROP = 13, SETTLE = 11, AIM = TURN + DROP + SETTLE;
    /** It follows its prey this long at most, and waits this long above it. */
    private static final int FOLLOW = 90, SURE = 6;
    /** From the middle of the gallery to its edge, then to the landing point. */
    private static final double EDGE = 1.4, AHEAD = 3.2;
    private static final double PACE = 0.34, SPEED = 0.62;
    private static final float DAMAGE = 4;

    private Vec3 mouth = Vec3.ZERO, along = Vec3.ZERO, ahead = Vec3.ZERO;
    private double height, first, last, at, pace, wish, lane, speed;
    private DoubleUnaryOperator target = u -> u;
    private Player prey;
    /** Ticks spent above the prey, then since it turned (-1: not yet). */
    private int sure, aimed = -1;
    private final Set<UUID> hit = new HashSet<>();
    /** Client: turns made, in radians. */
    private float turned, turnedBefore;
    /** Client: where the server says it is, and ticks left to get there. */
    private double toX, toY, toZ;
    private float toYaw;
    private int steps;

    public RollingBoulder(EntityType<? extends RollingBoulder> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /**
     * @param mouth where it appears, hidden in the wall, on the floor of the gallery; {@code along} and {@code ahead}: directions of the gallery and
     *              of the lanes; {@code height}: from the gallery to the floor; {@code first}, {@code last}: stretch of the gallery where it may fall,
     *              counted from the mouth; {@code target}: place nearest to this one from where it may fall; {@code lane}: way from the landing point to the wall
     */
    public static RollingBoulder launch(ServerLevel level, Player prey, Vec3 mouth, Vec3 along, Vec3 ahead, double height, double first, double last,
                                        DoubleUnaryOperator target, double lane) {
        final RollingBoulder ball = new RollingBoulder(ReefCreatures.ROLLING_BOULDER.get(), level);
        ball.prey = prey;
        ball.mouth = mouth;
        ball.along = along;
        ball.ahead = ahead;
        ball.height = height;
        ball.first = first;
        ball.last = last;
        ball.target = target;
        ball.lane = lane;
        ball.moveTo(mouth.x, mouth.y, mouth.z, heading(along), 0);
        level.addFreshEntity(ball);
        return ball;
    }

    private static float heading(Vec3 way) {
        return (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90;
    }

    public float turned(float partial) {
        return Mth.lerp(partial, turnedBefore, turned);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            glide();
            return;
        }
        if (aimed < 0) {
            follow(server);
        } else if (++aimed < AIM) {
            fall(server, aimed);
        } else {
            roll(server);
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int ticks) {
        toX = x;
        toY = y;
        toZ = z;
        toYaw = yaw;
        steps = 2;
    }

    /** The ball moves here and not when the packet arrives: otherwise the way made in the tick is always zero, and it slides instead of rolling. */
    private void glide() {
        final double fromX = getX(), fromZ = getZ();
        if (steps > 0) {
            final double share = 1.0 / steps--;
            setPos(Mth.lerp(share, getX(), toX), Mth.lerp(share, getY(), toY), Mth.lerp(share, getZ(), toZ));
            setYRot(Mth.rotLerp((float) share, getYRot(), toYaw));
        }
        final double yaw = Math.toRadians(getYRot() + 90);
        turnedBefore = turned;
        turned += (float) (((getX() - fromX) * Math.cos(yaw) + (getZ() - fromZ) * Math.sin(yaw)) / RADIUS);
    }

    private void follow(ServerLevel server) {
        if (prey.isAlive() && !prey.isRemoved()) {
            wish = prey.position().subtract(mouth).dot(along);
        }
        final double goal = Mth.clamp(target.applyAsDouble(wish), first, last), left = goal - at;
        // it gathers speed, and slows down as it arrives
        pace = Mth.clamp(Mth.clamp(left * 0.16, -PACE, PACE), pace - 0.03, pace + 0.03);
        at += pace;
        setPos(mouth.add(along.scale(at)));
        if (tickCount % 5 == 0 && Math.abs(pace) > 0.06) {
            sound(server, SoundContent.GUARDIAN_STEP.get(), 0.7f + (float) Math.abs(pace), 0.6f);
            dust(server, 4, 0.5, 0);
        }
        sure = Math.abs(left) < 0.25 ? sure + 1 : 0;
        if (at >= first - 0.05 && (sure >= SURE || tickCount > FOLLOW)) {
            aimed = 0;
            final Vec3 from = position().add(ahead.scale(AHEAD)).subtract(0, height, 0), to = from.add(ahead.scale(lane));
            new Telegraph(server, this, from.lerp(to, 0.5), lane).lane(from, to, 1.4, AIM);
            sound(server, net.minecraft.sounds.SoundEvents.GRINDSTONE_USE, 1.6f, 0.5f);
        }
    }

    private void fall(ServerLevel server, int time) {
        final Vec3 edge = mouth.add(along.scale(at));
        if (time <= TURN) {
            final double t = time / (double) TURN, turn = Math.min(1, t * 1.5), turns = turn * turn * (3 - 2 * turn);
            setYRot(Mth.rotLerp((float) turns, heading(along), heading(ahead)));
            // it turns on the spot, then goes over the edge
            final double lean = t < 0.66 ? 0 : (t - 0.66) / 0.34;
            setPos(edge.add(ahead.scale(EDGE * lean * lean)));
            if (time % 4 == 0) {
                dust(server, 8, 0.6, 0);
            }
            return;
        }
        final double t = Math.min(1, (time - TURN) / (double) DROP);
        // one small bounce once on the ground
        final int after = time - TURN - DROP;
        final double bounce = after <= 0 || after >= 8 ? 0 : 0.35 * Math.sin(Math.PI * after / 8.0);
        setPos(edge.add(ahead.scale(Mth.lerp(t, EDGE, AHEAD))).add(0, -height * t * t + bounce, 0));
        if (time == TURN + DROP) {
            sound(server, SoundContent.GUARDIAN_SLAM.get(), 1.6f, 0.9f);
            dust(server, 60, 1, 0.1);
        } else if (after == 8) {
            sound(server, SoundContent.GUARDIAN_STEP.get(), 1.2f, 0.7f);
            dust(server, 16, 0.9, 0.1);
        }
    }

    private void roll(ServerLevel server) {
        speed = Math.min(SPEED, speed + 0.12);
        final Vec3 landing = mouth.add(along.scale(at)).add(ahead.scale(AHEAD)).subtract(0, height, 0);
        setPos(position().add(ahead.scale(speed)));
        if (tickCount % 5 == 0) {
            sound(server, SoundContent.GUARDIAN_STEP.get(), 1f, 0.8f);
        }
        dust(server, 3, 0.5, 0.05);
        for (Player player : server.getEntitiesOfClass(Player.class, getBoundingBox(), p -> !p.isSpectator() && !p.isCreative())) {
            if (hit.add(player.getUUID()) && player.hurt(damageSources().generic(), DAMAGE)) {
                player.setDeltaMovement(ahead.x * 0.9, 0.4, ahead.z * 0.9);
                player.hurtMarked = true;
            }
        }
        if (position().subtract(landing).dot(ahead) >= lane - RADIUS) {
            final Vec3 middle = position().add(0, RADIUS, 0);
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ReefDungeonContent.MOSSY_BRICKS.get().defaultBlockState()),
                    middle.x, middle.y, middle.z, 80, 0.8, 0.8, 0.8, 0.2);
            sound(server, SoundContent.GUARDIAN_SLAM.get(), 1.5f, 1.1f);
            discard();
            ReefLessons.struck(server, position(), ahead);
        }
    }

    private void sound(ServerLevel server, net.minecraft.sounds.SoundEvent what, float volume, float pitch) {
        server.playSound(null, getX(), getY(), getZ(), what, getSoundSource(), volume, pitch);
    }

    private void dust(ServerLevel server, int count, double spread, double speed) {
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ReefDungeonContent.MOSSY_BRICKS.get().defaultBlockState()),
                getX(), getY() + 0.1, getZ(), count, spread, 0.05, spread, speed);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

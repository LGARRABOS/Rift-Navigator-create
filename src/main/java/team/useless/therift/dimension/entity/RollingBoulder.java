package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.reef.ReefLessons;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Stone boulder of a lesson room: it rolls straight to the opposite wall, as the Hermit will. */
public final class RollingBoulder extends Entity {
    /** It falls from its gallery, stays in place for a moment, then rolls. */
    public static final int AIM = 40;
    private static final int DROP = 14;
    private static final double SPEED = 0.62;
    private static final float DAMAGE = 4;

    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private double height;
    private final Set<UUID> hit = new HashSet<>();

    public RollingBoulder(EntityType<? extends RollingBoulder> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void launch(ServerLevel level, Vec3 from, Vec3 to, double height) {
        final RollingBoulder boulder = new RollingBoulder(ReefCreatures.ROLLING_BOULDER.get(), level);
        boulder.from = from;
        boulder.to = to;
        boulder.height = height;
        final float yaw = (float) Math.toDegrees(Math.atan2(to.z - from.z, to.x - from.x)) - 90;
        boulder.moveTo(from.x, from.y + height, from.z, yaw, 0);
        level.addFreshEntity(boulder);
        new Telegraph(level, boulder, from, from.distanceTo(to) / 2 + 1).lane(1.4, AIM);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        if (tickCount < AIM) {
            final double t = Math.min(1, tickCount / (double) DROP);
            setPos(from.x, from.y + height * (1 - t * t), from.z);
            if (tickCount == DROP) {
                server.playSound(null, getX(), getY(), getZ(), SoundContent.GUARDIAN_SLAM.get(), getSoundSource(), 1.6f, 0.9f);
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, team.useless.therift.dimension.content.ReefDungeonContent.MOSSY_BRICKS.get().defaultBlockState()),
                        getX(), getY() + 0.2, getZ(), 50, 1, 0.1, 1, 0.1);
            }
            return;
        }
        final Vec3 way = to.subtract(from).normalize();
        final Vec3 next = position().add(way.scale(SPEED));
        setPos(next);
        if (tickCount % 6 == 0) {
            server.playSound(null, getX(), getY(), getZ(), SoundContent.GUARDIAN_STEP.get(), getSoundSource(), 1f, 0.8f);
        }
        for (Player player : server.getEntitiesOfClass(Player.class, getBoundingBox(), p -> !p.isSpectator() && !p.isCreative())) {
            if (hit.add(player.getUUID()) && player.hurt(damageSources().generic(), DAMAGE)) {
                player.setDeltaMovement(way.x * 0.9, 0.4, way.z * 0.9);
                player.hurtMarked = true;
            }
        }
        if (next.distanceTo(from) >= from.distanceTo(to) - 0.8) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, team.useless.therift.dimension.content.ReefDungeonContent.MOSSY_BRICKS.get().defaultBlockState()),
                    getX(), getY() + 1.2, getZ(), 80, 0.8, 0.8, 0.8, 0.2);
            server.playSound(null, getX(), getY(), getZ(), SoundContent.GUARDIAN_SLAM.get(), getSoundSource(), 1.5f, 1.1f);
            discard();
            ReefLessons.struck(server, to);
        }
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

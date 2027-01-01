package team.useless.therift.dimension.entity;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Empty shell, to be broken: small, crabs heal in it; large, the Lagoon Hermit comes to put it back on. */
public final class ReefShell extends RiftMonster {
    private static final EntityDataAccessor<Boolean> LARGE = SynchedEntityData.defineId(ReefShell.class, EntityDataSerializers.BOOLEAN);
    private static final double SMALL_HEALTH = 16, LARGE_HEALTH = 70;

    public ReefShell(EntityType<? extends ReefShell> type, Level level) {
        super(type, level, new Voice(null, SoundEvents.TURTLE_EGG_CRACK, SoundEvents.TURTLE_EGG_BREAK, 0.7f));
        xpReward = 0;
        setPersistenceRequired();
    }

    public static ReefShell small(ServerLevel level, Vec3 at) {
        return place(level, at, false);
    }

    static ReefShell large(ServerLevel level, Vec3 at) {
        return place(level, at, true);
    }

    private static ReefShell place(ServerLevel level, Vec3 at, boolean large) {
        final ReefShell shell = new ReefShell(ReefCreatures.REEF_SHELL.get(), level);
        shell.entityData.set(LARGE, large);
        shell.getAttribute(Attributes.MAX_HEALTH).setBaseValue(large ? LARGE_HEALTH : SMALL_HEALTH);
        shell.refreshDimensions();
        final float yaw = level.random.nextFloat() * 360;
        shell.moveTo(at.x, at.y, at.z, yaw, 0);
        shell.yBodyRot = yaw;
        shell.yHeadRot = yaw;
        level.addFreshEntity(shell);
        shell.setHealth(shell.getMaxHealth());
        return shell;
    }

    public boolean isLarge() {
        return entityData.get(LARGE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LARGE, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (LARGE.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return super.getDefaultDimensions(pose).scale(isLarge() ? 3.6f : 1);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType type) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || source.getEntity() instanceof RiftMonster;
    }

    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel server && !isRemoved()) {
            final float size = getBbWidth();
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, team.useless.therift.dimension.content.ReefDungeonContent.MOSSY_BRICKS.get().defaultBlockState()),
                    getX(), getY() + getBbHeight() / 2, getZ(), isLarge() ? 120 : 30, size / 3, getBbHeight() / 4, size / 3, 0.2);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }
}

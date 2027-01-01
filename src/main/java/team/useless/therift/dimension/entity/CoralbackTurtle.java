package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.BiomeContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.world.ReefTerrain;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Three-block turtle with a coral garden on its back. It goes from sea to sea: following it leads to water. When hit,
 * it retreats into its shell, where it takes only a quarter of the damage.
 */
public class CoralbackTurtle extends GroundCreature implements ReefCreature {
    public static final int REST = 1, HIDE = 2, EMERGE = 3;
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(CoralbackTurtle.class, EntityDataSerializers.INT);
    private int actionStart, left;
    /** Target sea, and rest remaining once there. */
    @Nullable
    private BlockPos sea;
    private int bathing;

    public CoralbackTurtle(EntityType<? extends CoralbackTurtle> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0);
        setPathfindingMalus(PathType.WATER_BORDER, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) {
            actionStart = tickCount;
        }
    }

    @Override
    public int action() {
        return entityData.get(ACTION);
    }

    @Override
    public int actionStart() {
        return actionStart;
    }

    private void act(int action, int ticks) {
        entityData.set(ACTION, action);
        left = ticks;
    }

    /** Target sea, for tests. */
    @Nullable
    public BlockPos sea() {
        return sea;
    }

    @Override
    public boolean isInWater() {
        return super.isInWater() || ReefCreature.wet(this);
    }

    @Override
    public boolean isEyeInFluid(TagKey<Fluid> tag) {
        return super.isEyeInFluid(tag) || ReefCreature.eyesWet(this, tag);
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Stay());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(5, new Journey());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (action() != 0 && --left <= 0) {
            if (action() == HIDE) {
                act(EMERGE, 20);
            } else {
                act(0, 0);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        final boolean shell = action() == HIDE && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR);
        final boolean hurt = super.hurt(source, shell ? amount * 0.25f : amount);
        if (hurt && isAlive() && !level().isClientSide && source.getEntity() != null) {
            act(HIDE, 100);
        }
        return hurt;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(BiomeContent.GOLDEN_GRASS.get().asItem());
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return ReefCreatures.CORALBACK_TURTLE.get().create(level);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (sea != null) {
            tag.put("sea", NbtUtils.writeBlockPos(sea));
        }
        tag.putInt("bathing", bathing);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        sea = NbtUtils.readBlockPos(tag, "sea").orElse(null);
        bathing = tag.getInt("bathing");
    }

    // provisional sounds
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundContent.CRYSTAL_TURTLE.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.CRYSTAL_TURTLE.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.CRYSTAL_TURTLE.death().get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7f;
    }

    /** Centre of another sea: outside a reef island there is none and the turtle wanders. */
    @Nullable
    private BlockPos anotherSea() {
        BlockPos best = null;
        double depth = 0.12;
        for (int i = 0; i < 60; i++) {
            final double angle = random.nextDouble() * Math.PI * 2, d = 50 + 170 * random.nextDouble();
            final int x = Mth.floor(getX() + Math.cos(angle) * d), z = Mth.floor(getZ() + Math.sin(angle) * d);
            final double t = ReefTerrain.sea(x, z) - d / 600;
            if (t > depth) {
                depth = t;
                final ReefTerrain.Column c = ReefTerrain.at(x, z);
                best = c == null || !c.wet() ? best : new BlockPos(x, c.water(), z);
            }
        }
        return best;
    }

    /** Motionless in its shell or at rest. */
    private final class Stay extends Goal {
        Stay() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return action() != 0;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    /**
     * Goes to the target sea, bathes there for two to four minutes, then looks for another; catches its breath now and
     * then on the way.
     */
    private final class Journey extends Goal {
        private int stuck;
        private double nearest;
        @Nullable
        private Vec3 bath, march;
        private int marching;

        Journey() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (bathing > 0) {
                bathing--;
                if (random.nextInt(200) == 0) {
                    final double angle = random.nextDouble() * Math.PI * 2;
                    final Vec3 to = position().add(Math.cos(angle) * 14, 0, Math.sin(angle) * 14);
                    bath = ReefTerrain.sea(Mth.floor(to.x), Mth.floor(to.z)) > 0.05 ? to : null;
                }
                if (bath != null && isInWater() && distanceToSqr(bath.x, getY(), bath.z) > 4) {
                    swim(bath);
                }
                return;
            }
            if (sea != null && (isInWater() || !onGround())) { // until it has settled on the shore
                swim(Vec3.atBottomCenterOf(sea));
            }
            if (march != null && --marching > 0) {
                getMoveControl().setWantedPosition(march.x, getY(), march.z, 1.0);
                return;
            }
            if (tickCount % 10 != 0) {
                return;
            }
            if (sea == null) {
                sea = anotherSea();
                nearest = Double.MAX_VALUE;
                stuck = 0;
                if (sea == null) {
                    if (getNavigation().isDone() && random.nextInt(12) == 0) {
                        go(DefaultRandomPos.getPos(CoralbackTurtle.this, 12, 5));
                    }
                    return;
                }
            }
            final double far = Math.hypot(sea.getX() - getX(), sea.getZ() - getZ());
            if (far < 12 || isInWater() && ReefTerrain.sea(getBlockX(), getBlockZ()) > 0.12 && far < 40) {
                sea = null;
                bathing = 2400 + random.nextInt(2400);
                return;
            }
            if (far < nearest - 2) {
                nearest = far;
                stuck = 0;
            } else if (++stuck > 160) { // more than a minute without getting closer: another sea
                sea = null;
                return;
            }
            if (stuck > 0 && stuck % 12 == 0 && !isInWater()) {
                // too wide for a path to go down a ledge: it moves straight ahead, one time in three sideways
                final double angle = Math.atan2(sea.getZ() - getZ(), sea.getX() - getX()) + (stuck % 36 == 0 ? random.nextGaussian() * 1.5 : 0);
                getNavigation().stop();
                march = position().add(Math.cos(angle) * 20, 0, Math.sin(angle) * 20);
                marching = 100;
                return;
            }
            if (getNavigation().isDone() && !isInWater()) {
                if (onGround() && !isInWater() && random.nextInt(14) == 0) {
                    act(REST, 100 + random.nextInt(120));
                    return;
                }
                Vec3 to = DefaultRandomPos.getPosTowards(CoralbackTurtle.this, 16, 7, Vec3.atBottomCenterOf(sea), Math.PI / 5);
                go(to != null ? to : DefaultRandomPos.getPosTowards(CoralbackTurtle.this, 12, 7, Vec3.atBottomCenterOf(sea), Math.PI / 2));
            }
        }

        /** In water, straight ahead: pathfinding finds no footing in the middle of a sea. */
        private void swim(Vec3 to) {
            getNavigation().stop();
            getMoveControl().setWantedPosition(to.x, getY(), to.z, 1.8);
            if (horizontalCollision) {
                getJumpControl().jump();
            }
        }

        private void go(@Nullable Vec3 to) {
            if (to != null) {
                getNavigation().moveTo(to.x, to.y, to.z, 1.0);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}

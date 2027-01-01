package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.content.FloraContent;
import team.useless.therift.dimension.content.MechanicsContent;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Cloud bird: pecks at the ground, flies to nearby clouds and perches on them; lays eggs. */
public class CloudBird extends GroundCreature implements FlyingAnimal {
    private int eggTime;
    private Vec3 lastGround;

    public CloudBird(EntityType<? extends CloudBird> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 10, false);
        eggTime = nextEgg();
    }

    private int nextEgg() {
        return 6000 + random.nextInt(6000);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        final FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.4));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.0, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new PerchGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6f));
    }

    @Override
    public boolean isFlying() {
        return !onGround();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!onGround() && getDeltaMovement().y < -0.08 && !isNoGravity()) {
            setDeltaMovement(getDeltaMovement().multiply(1, 0.7, 1)); // comes down flapping its wings
        }
        if (level().isClientSide || !isAlive()) {
            return;
        }
        if (onGround()) {
            lastGround = position();
        } else if (tickCount % 5 == 0 && lastGround != null && navigation.isDone()
                && Flight.floor(level(), getX(), getY(), getZ(), 40) == Flight.NONE) {
            // above the void with no goal: it climbs back to land where it came from
            moveControl.setWantedPosition(lastGround.x, lastGround.y + 1, lastGround.z, 1.5);
        }
        if (!isBaby() && --eggTime <= 0) {
            playSound(SoundEvents.CHICKEN_EGG, 1f, 1.4f);
            spawnAtLocation(RiftCreatures.CLOUD_EGG.get());
            eggTime = nextEgg();
        }
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("eggTime", eggTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("eggTime")) {
            eggTime = tag.getInt("eggTime");
        }
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(FloraContent.SHARD_WHEAT_SEEDS.get());
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return RiftCreatures.CLOUD_BIRD.get().create(level);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundContent.CLOUD_BIRD.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.CLOUD_BIRD.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.CLOUD_BIRD.death().get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        playSound(SoundEvents.CHICKEN_STEP, 0.15f, 1.2f);
    }

    /** From time to time, flies to the top of a cloud less than 20 blocks away. */
    private final class PerchGoal extends Goal {
        private BlockPos perch;

        PerchGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || getRandom().nextInt(reducedTickDelay(300)) != 0) {
                return false;
            }
            for (int i = 0; i < 200; i++) {
                final BlockPos pos = blockPosition().offset(getRandom().nextInt(41) - 20, getRandom().nextInt(33) - 12,
                        getRandom().nextInt(41) - 20);
                if (level().getBlockState(pos).is(MechanicsContent.RIFT_CLOUD.get()) && level().isEmptyBlock(pos.above())
                        && level().isEmptyBlock(pos.above(2))) {
                    perch = pos.above();
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start() {
            navigation.moveTo(perch.getX() + 0.5, perch.getY() + 0.2, perch.getZ() + 0.5, 1.2);
        }

        @Override
        public boolean canContinueToUse() {
            return !navigation.isDone();
        }

        @Override
        public void stop() {
            navigation.stop();
        }
    }
}

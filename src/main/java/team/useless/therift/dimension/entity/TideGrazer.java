package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.BiomeContent;
import team.useless.therift.dimension.content.SoundContent;
import java.util.EnumSet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Sea slug of the shores: in herds, grazes the golden moss (without harming it), gives reef meat. */
public class TideGrazer extends GroundCreature implements ReefCreature {
    public static final int GRAZE = 1;
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(TideGrazer.class, EntityDataSerializers.INT);
    private int actionStart;

    public TideGrazer(EntityType<? extends TideGrazer> type, Level level) {
        super(type, level);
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

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.7));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(5, new Graze());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6f));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(BiomeContent.GOLDEN_GRASS.get().asItem()) || stack.is(BiomeContent.GOLDEN_MOSS_CARPET.get().asItem());
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return ReefCreatures.TIDE_GRAZER.get().create(level);
    }

    // placeholder sounds: it has no voice of its own yet
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundContent.GLEANER.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.GLEANER.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.GLEANER.death().get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        playSound(SoundEvents.SLIME_BLOCK_STEP, 0.1f, 1.2f);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.25f;
    }

    /** Stops and grazes for two to four seconds, only on golden moss. */
    private final class Graze extends Goal {
        private int left;

        Graze() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return getRandom().nextInt(reducedTickDelay(160)) == 0 && onGround()
                    && level().getBlockState(getOnPos()).is(BiomeContent.GOLDEN_MOSS_BLOCK.get());
        }

        @Override
        public void start() {
            left = reducedTickDelay(40 * (1 + getRandom().nextInt(2)));
            getNavigation().stop();
            entityData.set(ACTION, GRAZE);
        }

        @Override
        public boolean canContinueToUse() {
            return --left > 0 && hurtTime == 0;
        }

        @Override
        public void stop() {
            entityData.set(ACTION, 0);
        }
    }
}

package team.useless.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Petrified sentinel: slow and sturdy; its wooden blow knocks back far. */
public class PetrifiedSentinel extends RiftMonster {

    public PetrifiedSentinel(EntityType<? extends PetrifiedSentinel> type, Level level) {
        super(type, level, new Voice(null, SoundEvents.IRON_GOLEM_DAMAGE, SoundEvents.IRON_GOLEM_DEATH, 0.7f));
        xpReward = 8;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        walkerGoals();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.6f, 0.7f);
    }
}

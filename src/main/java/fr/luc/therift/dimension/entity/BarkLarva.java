package fr.luc.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Larve d'ecorce : faible, mais en groupe ; frapper l'une appelle les autres. */
public class BarkLarva extends RiftMonster {

    public BarkLarva(EntityType<? extends BarkLarva> type, Level level) {
        super(type, level, new Voice(SoundEvents.SILVERFISH_AMBIENT, SoundEvents.SILVERFISH_HURT, SoundEvents.SILVERFISH_DEATH, 0.8f));
        xpReward = 2;
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(this,
                net.minecraft.world.entity.player.Player.class, true));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        walkerGoals();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SILVERFISH_STEP, 0.15f, 1f);
    }
}

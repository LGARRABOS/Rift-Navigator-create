package fr.luc.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import fr.luc.therift.dimension.content.SoundContent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Mini golem d'ecorce : le Gardien sylvestre en leve tant qu'il est immortel ({@code ArenaTrial}) ; ils s'effondrent tous
 * quand l'enigme est resolue. Sans butin ni experience, jamais sauvegarde.
 */
public class BarkGolem extends RiftMonster {

    private static final EntityDataAccessor<Boolean> CRUMBLING = SynchedEntityData.defineId(BarkGolem.class, EntityDataSerializers.BOOLEAN);
    private static final int SPAWN_TICKS = 20, CRUMBLE_TICKS = 20;
    /** Cote client : tick du dernier coup et du debut de l'effondrement. */
    public int struckAt = -100, crumbledAt = -1;
    private int crumbling;

    public BarkGolem(EntityType<? extends BarkGolem> type, Level level) {
        super(type, level, new Voice(SoundContent.GOLEM_AMBIENT.get(), SoundContent.GOLEM_HURT.get(), SoundContent.GOLEM_DEATH.get(), 1f));
        xpReward = 0;
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 5, false, false, null));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        walkerGoals();
    }

    public void crumble() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, fr.luc.therift.dimension.dungeon.ForestArena.rubble()),
                    getX(), getY() + 0.6, getZ(), 24, 0.3, 0.4, 0.3, 0.1);
            playSound(SoundContent.GOLEM_DEATH.get(), 1f, 1f);
        }
        setTarget(null);
        setInvulnerable(true);
        entityData.set(CRUMBLING, true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CRUMBLING, false);
    }

    public boolean isCrumbling() {
        return entityData.get(CRUMBLING);
    }

    /** Immobile le temps de sortir de terre, puis de s'effondrer. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || tickCount < SPAWN_TICKS || isCrumbling();
    }

    @Override
    public void tick() {
        super.tick();
        if (!isCrumbling()) {
            return;
        }
        if (level().isClientSide && crumbledAt < 0) {
            crumbledAt = tickCount;
        } else if (!level().isClientSide && ++crumbling >= CRUMBLE_TICKS) {
            discard();
        }
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        level().broadcastEntityEvent(this, (byte) 4);
        return super.doHurtTarget(target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) {
            struckAt = tickCount;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOOD_STEP, 0.3f, 0.7f);
    }
}

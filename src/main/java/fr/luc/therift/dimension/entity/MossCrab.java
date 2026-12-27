package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.content.SoundContent;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Crabe des mousses : il pince, et des qu'il est blesse il court se soigner dans la coquille vide la plus proche. Briser la coquille l'en prive. */
public final class MossCrab extends RiftMonster {
    private static final float FLEES = 0.55f;
    private static final double SEES = 20;

    public MossCrab(EntityType<? extends MossCrab> type, Level level) {
        super(type, level, new Voice(SoundContent.MOSS_CRAB_AMBIENT.get(), SoundEvents.TURTLE_HURT, SoundEvents.TURTLE_DEATH, 1.2f));
    }

    /** Vieux crabe des salles d'apprentissage : assez solide pour qu'on le voie se soigner. */
    public void elder() {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(30);
        getAttribute(Attributes.SCALE).setBaseValue(1.35);
        setHealth(getMaxHealth());
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new Heal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.1, true));
        walkerGoals();
    }

    /** Il court vers une coquille, et y reste tant qu'il n'est pas remis. */
    private final class Heal extends Goal {
        @Nullable
        private ReefShell shell;

        private Heal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (getHealth() > getMaxHealth() * FLEES) {
                return false;
            }
            shell = null;
            for (ReefShell s : level().getEntitiesOfClass(ReefShell.class, getBoundingBox().inflate(SEES, 5, SEES), s -> s.isAlive() && !s.isLarge())) {
                if (shell == null || s.distanceToSqr(MossCrab.this) < shell.distanceToSqr(MossCrab.this)) {
                    shell = s;
                }
            }
            return shell != null;
        }

        @Override
        public boolean canContinueToUse() {
            return shell != null && shell.isAlive() && getHealth() < getMaxHealth();
        }

        @Override
        public void tick() {
            if (distanceToSqr(shell) > 3.2) {
                if (tickCount % 5 == 0) {
                    getNavigation().moveTo(shell, 1.5);
                }
            } else {
                getNavigation().stop();
                if (tickCount % 10 == 0 && level() instanceof ServerLevel server) {
                    heal(2);
                    server.sendParticles(ParticleTypes.HEART, getX(), getY() + 1, getZ(), 2, 0.4, 0.2, 0.4, 0);
                    playSound(SoundEvents.TURTLE_EGG_CRACK, 0.6f, 1.4f);
                }
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    @Override
    public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType type) {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SPIDER_STEP, 0.2f, 1.6f);
    }
}

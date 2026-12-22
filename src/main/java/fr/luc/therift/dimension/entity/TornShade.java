package fr.luc.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Ombre dechiree : saute par de petites failles, toujours vers un sol plein, puis marque un temps avant de frapper. */
public class TornShade extends RiftMonster {
    private static final int REST = 80, SETTLE = 14;
    private static final double JUMP = 14;

    private int rest = REST;
    private int settle;

    public TornShade(EntityType<? extends TornShade> type, Level level) {
        super(type, level, new Voice(SoundEvents.ENDERMAN_AMBIENT, SoundEvents.ENDERMAN_HURT, SoundEvents.ENDERMAN_DEATH, 0.6f));
        xpReward = 8;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        walkerGoals();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        rest--;
        settle--;
        final LivingEntity target = getTarget();
        if (rest <= 0 && target != null && distanceToSqr(target) > 16 && distanceToSqr(target) < 28 * 28) {
            rest = blink(target) ? REST : 10;
        }
    }

    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        return settle <= 0 && super.isWithinMeleeAttackRange(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        final boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide && rest < REST / 2 && source.getEntity() instanceof LivingEntity by) {
            rest = blink(by) ? REST : 10;
        }
        return hurt;
    }

    /** Petit saut vers une place libre pres de la cible (ou dans sa direction, si elle est loin). */
    private boolean blink(LivingEntity target) {
        Vec3 toward = target.position().subtract(position());
        if (toward.length() > JUMP) {
            toward = toward.normalize().scale(JUMP - 3);
        }
        for (int i = 0; i < 16; i++) {
            final double angle = random.nextDouble() * Math.PI * 2, d = 2 + random.nextDouble() * 3;
            final BlockPos feet = landing(BlockPos.containing(getX() + toward.x + Math.cos(angle) * d,
                    getY() + toward.y + 3, getZ() + toward.z + Math.sin(angle) * d));
            if (feet == null) {
                continue;
            }
            final Vec3 to = Vec3.atBottomCenterOf(feet);
            if (to.distanceTo(position()) > JUMP || !level().noCollision(this, getBoundingBox().move(to.subtract(position())))) {
                continue;
            }
            tear(position());
            getNavigation().stop();
            teleportTo(to.x, to.y, to.z);
            tear(to);
            settle = SETTLE;
            return true;
        }
        return false;
    }

    /** Premiere case posee sur un bloc plein, six blocs plus bas au plus ; null au-dessus du vide ou d'un liquide. */
    @org.jetbrains.annotations.Nullable
    private BlockPos landing(BlockPos from) {
        if (!level().hasChunkAt(from)) {
            return null;
        }
        for (int i = 0; i < 7; i++) {
            final BlockPos below = from.below(i + 1);
            final var state = level().getBlockState(below);
            if (state.isFaceSturdy(level(), below, Direction.UP)) {
                return below.above();
            }
            if (!state.getFluidState().isEmpty()) {
                return null;
            }
        }
        return null;
    }

    /** Petite faille dessinee en particules : une fente verticale. */
    private void tear(Vec3 at) {
        final ServerLevel level = (ServerLevel) level();
        final DustParticleOptions dust = new DustParticleOptions(new Vector3f(0.55f, 0.25f, 0.95f), 1.4f);
        for (int i = 0; i < 28; i++) {
            final double a = i / 28.0 * Math.PI * 2;
            final double side = Math.cos(a) * 0.55, yaw = getYRot() * Mth.DEG_TO_RAD;
            level.sendParticles(dust, at.x + Math.cos(yaw) * side, at.y + 1.4 + Math.sin(a) * 1.5, at.z + Math.sin(yaw) * side, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1.4, at.z, 20, 0.15, 0.8, 0.15, 0.03);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, getSoundSource(), 0.8f, 0.5f);
    }
}

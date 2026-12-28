package fr.luc.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Ronce de cristal : enfouie, invisible et intouchable. Elle se glisse sous un joueur proche, le sol fremit une seconde,
 * puis elle jaillit : degats, et deux secondes sans pouvoir bouger s'il n'est pas parti. Elle reste ensuite dehors, a
 * portee de coups, avant de se renfouir.
 */
public class CrystalBramble extends RiftMonster {
    public static final byte BURIED = 0, WARNING = 1, OUT = 2;
    public static final int WARN_TICKS = 20, OUT_TICKS = 140;
    private static final int HOLD_TICKS = 40, REST_TICKS = 60;
    private static final double REACH = 12;
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(CrystalBramble.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> HELD = SynchedEntityData.defineId(CrystalBramble.class, EntityDataSerializers.INT);

    private int ticks = REST_TICKS;
    /** Client : tick ou la phase a change, pour l'animation. */
    private int changedAt;

    public CrystalBramble(EntityType<? extends CrystalBramble> type, Level level) {
        super(type, level, new Voice(null, SoundEvents.AMETHYST_BLOCK_HIT, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.7f));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, BURIED);
        builder.define(HELD, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PHASE.equals(key)) {
            changedAt = tickCount;
        }
    }

    public byte phase() {
        return entityData.get(PHASE);
    }

    /** Ticks depuis le changement de phase, cote client. */
    public float since(float partial) {
        return tickCount - changedAt + partial;
    }

    /** Enracinee : elle ne recule pas. */
    @Override
    public boolean flyTo(Vec3 to) {
        return true;
    }

    private void phase(byte phase, int duration) {
        entityData.set(PHASE, phase);
        ticks = duration;
        if (phase != OUT) {
            entityData.set(HELD, 0);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        final LivingEntity target = getTarget();
        ticks--;
        switch (phase()) {
            case BURIED -> {
                if (ticks <= 0 && target != null && !target.isPassenger() && distanceToSqr(target) < REACH * REACH) {
                    final BlockPos spot = spotUnder(target);
                    if (spot != null) {
                        teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
                        phase(WARNING, WARN_TICKS);
                        playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, 0.5f);
                    }
                }
            }
            case WARNING -> {
                if (ticks <= 0) {
                    burst();
                }
            }
            default -> {
                if (entityData.get(HELD) != 0 && (ticks <= OUT_TICKS - HOLD_TICKS || !(level().getEntity(entityData.get(HELD))
                        instanceof LivingEntity held) || !held.isAlive() || distanceToSqr(held) > 6)) {
                    entityData.set(HELD, 0);
                }
                if (target != null && ticks < OUT_TICKS - HOLD_TICKS && ticks % 25 == 0 && distanceToSqr(target) < 5) {
                    swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    doHurtTarget(target);
                }
                if (ticks <= 0) {
                    phase(BURIED, REST_TICKS);
                    playSound(SoundEvents.GRAVEL_BREAK, 1f, 0.6f);
                }
            }
        }
    }

    private void burst() {
        phase(OUT, OUT_TICKS);
        playSound(SoundEvents.AMETHYST_CLUSTER_PLACE, 1.5f, 0.6f);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.4, 0, 0.4),
                e -> !(e instanceof RiftMonster) && canAttack(e))) {
            doHurtTarget(victim);
            if (victim instanceof Player player && !player.isPassenger() && entityData.get(HELD) == 0) {
                entityData.set(HELD, player.getId());
            }
        }
    }

    /** Case libre au-dessus d'un sol plein, sous la cible (elle peut etre en train de sauter). */
    @Nullable
    private BlockPos spotUnder(LivingEntity target) {
        BlockPos pos = target.blockPosition();
        for (int i = 0; i < 3; i++, pos = pos.below()) {
            if (level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), Direction.UP)
                    && level().getFluidState(pos).isEmpty()) {
                return pos;
            }
        }
        return null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            return;
        }
        if (phase() == WARNING) {
            final BlockState ground = level().getBlockState(getBlockPosBelowThatAffectsMyMovement());
            for (int i = 0; i < 6; i++) {
                final double angle = random.nextDouble() * Math.PI * 2, d = 0.3 + random.nextDouble() * 0.7;
                final double x = getX() + Math.cos(angle) * d, z = getZ() + Math.sin(angle) * d;
                if (!ground.isAir()) {
                    level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, getY() + 0.1, z, 0, 0.3, 0);
                }
                level().addParticle(new DustParticleOptions(new Vector3f(0.95f, 0.4f, 0.9f), 1.3f), x, getY() + 0.15, z, 0, 0.1, 0);
            }
        } else if (entityData.get(HELD) != 0 && level().getEntity(entityData.get(HELD)) instanceof Player held && held.isLocalPlayer()) {
            // le mouvement d'un joueur est calcule chez lui, comme dans une toile d'araignee
            held.makeStuckInBlock(Blocks.COBWEB.defaultBlockState(), new Vec3(0.01, 0.01, 0.01));
        }
    }

    @Override
    public boolean isPickable() {
        return phase() == OUT && super.isPickable();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || phase() != OUT && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity entity) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }
}

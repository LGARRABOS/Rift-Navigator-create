package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.SoundContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Rift moray: body in the rock, head out as long as nobody approaches. It withdraws when a player comes near and bites
 * if one passes within two blocks of its hole; it never leaves the hole to give chase.
 */
public class RiftMoray extends WaterAnimal implements ReefCreature {
    /** Gestures; 0: head out. */
    public static final int SWIM = 1, RETRACT = 2, EMERGE = 3, BITE = 4;
    private static final double WARY = 7, REACH = 2;
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(RiftMoray.class, EntityDataSerializers.INT);
    private int actionStart, clock, rest;
    /** Water block in front of the hole, and side on which the hole opens. */
    @Nullable
    private BlockPos den;
    private Direction side = Direction.NORTH;

    public RiftMoray(EntityType<? extends RiftMoray> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    /**
     * Side from which a moray would come out into this water block (three blocks of rock behind, two of water in front),
     * or null.
     */
    @Nullable
    public static Direction hole(LevelReader level, BlockPos pos) {
        if (!level.getFluidState(pos).is(FluidTags.WATER) || !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
            return null;
        }
        for (Direction out : Direction.Plane.HORIZONTAL) {
            boolean good = level.getFluidState(pos.relative(out)).is(FluidTags.WATER);
            for (int i = 1; i <= 3 && good; i++) {
                final BlockPos rock = pos.relative(out, -i);
                good = level.getBlockState(rock).isSolidRender(level, rock);
            }
            if (good) {
                return out;
            }
        }
        return null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, SWIM);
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

    private void act(int action) {
        entityData.set(ACTION, action);
        clock = 0;
    }

    @Override
    public boolean isNoGravity() {
        return true;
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
    public boolean isPushable() {
        return false;
    }

    private Vec3 mouth() {
        return Vec3.atBottomCenterOf(den).subtract(side.getStepX() * 0.45, -0.1, side.getStepZ() * 0.45);
    }

    private void settle(BlockPos pos, Direction out) {
        den = pos;
        side = out;
        setDeltaMovement(Vec3.ZERO);
        final Vec3 at = mouth();
        moveTo(at.x, at.y, at.z, out.toYRot(), 0);
        yBodyRot = yHeadRot = out.toYRot();
        act(0);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        clock++;
        if (den == null) {
            search();
            return;
        }
        if (tickCount % 20 == 0 && hole(level(), den) != side) { // rock broken or water gone: it looks for another hole
            den = null;
            act(SWIM);
            return;
        }
        final Vec3 at = mouth();
        if (position().distanceToSqr(at) > 1e-4) {
            setPos(at);
        }
        setYRot(side.toYRot());
        yBodyRot = yHeadRot = side.toYRot();
        rest = Math.max(0, rest - 1);
        final Vec3 front = at.add(side.getStepX() * 0.5, 0.3, side.getStepZ() * 0.5);
        final Player near = level().getNearestPlayer(front.x, front.y, front.z, WARY,
                e -> e instanceof Player p && !p.isCreative() && !p.isSpectator() && p.isAlive());
        final double d = near == null ? 99 : Math.sqrt(near.getBoundingBox().distanceToSqr(front));
        switch (action()) {
            case RETRACT -> {
                if (clock >= 10 && d < REACH && rest == 0) {
                    act(BITE);
                } else if (clock >= 60 && near == null) {
                    act(EMERGE);
                }
            }
            case EMERGE -> {
                if (clock >= 16) {
                    act(0);
                }
            }
            case BITE -> {
                if (clock == 5 && d < REACH + 0.4) {
                    near.hurt(damageSources().mobAttack(this), 4);
                    playSound(net.minecraft.sounds.SoundEvents.EVOKER_FANGS_ATTACK, 0.6f, 1.5f);
                }
                if (clock >= 10) {
                    rest = 30;
                    act(RETRACT);
                }
            }
            default -> {
                if (near != null) {
                    act(d < REACH && rest == 0 ? BITE : RETRACT);
                }
            }
        }
    }

    /** Without a hole (egg, broken rock): swims straight to the first hole found within range. */
    private void search() {
        if (action() != SWIM) {
            act(SWIM);
        }
        if (tickCount % 10 != 1) {
            return;
        }
        BlockPos best = null;
        for (int i = 0; i < 80; i++) {
            final BlockPos pos = blockPosition().offset(random.nextInt(17) - 8, random.nextInt(9) - 4, random.nextInt(17) - 8);
            if ((best == null || pos.distSqr(blockPosition()) < best.distSqr(blockPosition())) && level().hasChunkAt(pos) && hole(level(), pos) != null) {
                best = pos;
            }
        }
        if (best == null) {
            setDeltaMovement(getDeltaMovement().add(random.nextGaussian() * 0.02, isInWater() ? 0 : -0.1, random.nextGaussian() * 0.02));
        } else if (best.distSqr(blockPosition()) <= 4) {
            settle(best, hole(level(), best));
        } else {
            setDeltaMovement(Vec3.atCenterOf(best).subtract(position()).normalize().scale(0.18));
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (den == null && isControlledByLocalInstance()) {
            final Vec3 motion = getDeltaMovement();
            noPhysics = false;
            move(MoverType.SELF, motion);
            noPhysics = true;
            if (motion.horizontalDistanceSqr() > 1e-4) {
                setYRot((float) Math.toDegrees(Math.atan2(-motion.x, motion.z)));
                yBodyRot = yHeadRot = getYRot();
            }
        }
        calculateEntityAnimation(false);
    }

    /** Once withdrawn, it cannot be touched. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || action() == RETRACT && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !source.isCreativePlayer();
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (den != null) {
            tag.putLong("den", den.asLong());
            tag.putInt("side", side.get2DDataValue());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("den")) {
            den = BlockPos.of(tag.getLong("den"));
            side = Direction.from2DDataValue(tag.getInt("side"));
            act(0);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.RIFT_FISH.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.RIFT_FISH.death().get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.6f;
    }
}

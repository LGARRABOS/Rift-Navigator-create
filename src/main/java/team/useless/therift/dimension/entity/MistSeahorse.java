package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.SoundContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import static team.useless.therift.dimension.content.ReefContent.*;

/** Large seahorse that floats just above the ground and holds on to corals by its tail. */
public class MistSeahorse extends SkyCreature implements ReefCreature {
    public static final int CLING = 1;
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(MistSeahorse.class, EntityDataSerializers.INT);
    private int actionStart, clinging;
    @Nullable
    private BlockPos perch;

    public MistSeahorse(EntityType<? extends MistSeahorse> type, Level level) {
        super(type, level, 6f, 0.08);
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
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (action() == CLING) {
            if (--clinging <= 0 || hurtTime > 0 || perch == null || !isCoral(level().getBlockState(perch))) {
                entityData.set(ACTION, 0);
                perch = null;
            } else {
                setDeltaMovement(Vec3.atBottomCenterOf(perch.above()).subtract(position()).scale(0.1));
            }
        } else if (perch != null) {
            if (position().distanceToSqr(Vec3.atBottomCenterOf(perch.above())) < 1.5) {
                clinging = 400 + random.nextInt(800);
                entityData.set(ACTION, CLING);
            } else if (!moveControl.hasWanted()) {
                perch = null; // a wall stopped it on the way
            }
        }
    }

    @Override
    protected Vec3 nextTarget() {
        if (action() == CLING) {
            return null;
        }
        perch = random.nextInt(3) == 0 ? coral() : null;
        return perch != null ? Vec3.atBottomCenterOf(perch.above()) : Flight.pick(this, home(), 14, 0.4, 2);
    }

    @Override
    protected int restTicks() {
        return 60;
    }

    static boolean isCoral(BlockState state) {
        final Block block = state.getBlock();
        return List.of(ROSE_CORAL_BLOCK.get(), AMBER_CORAL_BLOCK.get(), TURQUOISE_CORAL_BLOCK.get(), BLEACHED_CORAL_BLOCK.get()).contains(block);
    }

    /** Top of a coral within reach, with room to stay there. */
    @Nullable
    private BlockPos coral() {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 120; i++) {
            pos.set(getBlockX() + random.nextInt(21) - 10, getBlockY() + random.nextInt(9) - 4, getBlockZ() + random.nextInt(21) - 10);
            if (level().hasChunkAt(pos) && isCoral(level().getBlockState(pos))) {
                final BlockPos top = pos.immutable();
                final Vec3 to = Vec3.atBottomCenterOf(top.above());
                if (level().noCollision(this, getType().getDimensions().makeBoundingBox(to)) && level().getFluidState(top.above()).isEmpty()
                        && Flight.clear(this, to)) {
                    return top;
                }
            }
        }
        return null;
    }

    // provisional sounds
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.CLOUD_BIRD.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.CLOUD_BIRD.death().get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7f;
    }
}

package fr.luc.therift.dimension.invasion;

import fr.luc.therift.dimension.client.LoopSounds;
import fr.luc.therift.dimension.content.InvasionContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.rift.RiftView;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Faille d'ou sortent les envahisseurs : une fissure pendant l'alerte, puis grande ouverte. {@link Invasion} la pose et la ferme ; non sauvegardee. */
public class InvasionRift extends Entity implements RiftView {
    public static final float WIDTH = 4f, HEIGHT = 5.6f;
    private static final int CRACKING = 60, FORMING = 50, CLOSING = 24;
    /** 0 fissure, 1 ouverte, 2 se ferme. */
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(InvasionRift.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(InvasionRift.class, EntityDataSerializers.INT);

    private int changedAt;
    private boolean opened;

    public InvasionRift(EntityType<? extends InvasionRift> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static InvasionRift crack(ServerLevel level, Vec3 floor, Vec3 towards, int color) {
        final InvasionRift rift = new InvasionRift(InvasionContent.RIFT.get(), level);
        rift.setPos(floor.x, floor.y + HEIGHT / 2 + 0.2, floor.z);
        rift.setYRot((float) (Mth.atan2(towards.z - floor.z, towards.x - floor.x) * Mth.RAD_TO_DEG) - 90);
        rift.entityData.set(COLOR, color);
        level.addFreshEntity(rift);
        level.playSound(null, rift, SoundContent.RIFT_WARNING.get(), SoundSource.HOSTILE, 4, 0.7f);
        return rift;
    }

    void open() {
        entityData.set(STATE, 1);
        level().playSound(null, this, SoundContent.RIFT_OPEN.get(), SoundSource.HOSTILE, 4, 0.8f);
    }

    void close() {
        if (entityData.get(STATE) != 2) {
            entityData.set(STATE, 2);
            level().playSound(null, this, SoundContent.RIFT_CLOSE.get(), SoundSource.HOSTILE, 3, 0.9f);
        }
    }

    /** Place ou pose le pied ce qui en sort. */
    Vec3 mouth() {
        return position().add(normal().scale(1.2)).subtract(0, HEIGHT / 2 + 0.2, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STATE, 0);
        builder.define(COLOR, 0xB44CFF);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            changedAt = tickCount;
            opened |= entityData.get(STATE) == 1;
        }
    }

    @Override
    public void tick() {
        super.tick();
        final int state = entityData.get(STATE);
        if (level().isClientSide) {
            if (state < 2) {
                LoopSounds.keep(this, SoundContent.RIFT_AMBIENT.get(), SoundSource.HOSTILE, position(), state == 0 ? 0.8f : 1.6f, state == 0 ? 1.3f : 0.85f);
            }
        } else if (state == 2 && tickCount - changedAt >= CLOSING || state < 2 && !Invasion.owns(this)) {
            discard();
        }
    }

    @Override
    public float riftWidth() {
        return WIDTH;
    }

    @Override
    public float riftHeight() {
        return HEIGHT;
    }

    @Override
    public int color() {
        return entityData.get(COLOR);
    }

    @Override
    public Vec3 normal() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    @Override
    public float openness(float partialTick) {
        final int state = entityData.get(STATE);
        final float since = tickCount - changedAt + partialTick;
        if (state == 0 || !opened) {
            return CRACK_END * Mth.clamp((tickCount + partialTick) / CRACKING, 0, 1) * (state == 2 ? Mth.clamp(1 - since / CLOSING, 0, 1) : 1);
        }
        return state == 2 ? 1 : CRACK_END + (1 - CRACK_END) * Mth.clamp(since / FORMING, 0, 1);
    }

    @Override
    public float closing(float partialTick) {
        return entityData.get(STATE) == 2 && opened ? Mth.clamp((tickCount - changedAt + partialTick) / CLOSING, 0, 1) : 0;
    }

    @Override
    public boolean isPreview() {
        return entityData.get(STATE) == 0;
    }

    /** Elle donne sur un autre biome de l'abime, pas sur le monde normal. */
    @Override
    public boolean leadsHome() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return AABB.ofSize(position(), WIDTH + 4, HEIGHT + 4, WIDTH + 4);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 192.0 * 192.0;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

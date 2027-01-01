package team.useless.therift.dimension.temple;

import team.useless.therift.dimension.client.LoopSounds;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.rift.RiftTravel;
import team.useless.therift.dimension.rift.RiftView;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Permanent rift of the broken arch of the summit, facing the altar. It is only the drawing: {@link TempleReturn} places it, puts it back
 * if it is missing (it is not saved) and carries players through.
 */
public class VillageRiftEntity extends Entity implements RiftView {
    static final float WIDTH = 5.6f, HEIGHT = 8.6f;
    /** Length of the opening, in ticks. */
    static final int FORMING = 50;
    /** World time when it opened: it does not open again each time a player comes back. */
    private static final EntityDataAccessor<Long> OPENED = SynchedEntityData.defineId(VillageRiftEntity.class, EntityDataSerializers.LONG);
    /** Passage rifts only ({@link #passage}): size, direction, and game time when they close; 0 for the arch of the summit. */
    private static final EntityDataAccessor<Float> ACROSS = SynchedEntityData.defineId(VillageRiftEntity.class, EntityDataSerializers.FLOAT), TALL = SynchedEntityData.defineId(VillageRiftEntity.class, EntityDataSerializers.FLOAT),
            YAW = SynchedEntityData.defineId(VillageRiftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> CLOSES = SynchedEntityData.defineId(VillageRiftEntity.class, EntityDataSerializers.LONG);
    private static final int CLOSING = 20;
    /** Client: age at the first tick seen here. */
    private int before = -1;

    public VillageRiftEntity(EntityType<? extends VillageRiftEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static void open(ServerLevel level, Vec3 center, long opened) {
        final VillageRiftEntity rift = new VillageRiftEntity(RiftTravel.VILLAGE_RIFT.get(), level);
        rift.setPos(center);
        rift.entityData.set(OPENED, opened);
        level.addFreshEntity(rift);
    }

    /** A small rift that opens, lets someone through and closes by itself. It carries nobody: it is only what people see. @param yaw side it faces */
    public static void passage(ServerLevel level, Vec3 center, float yaw, float width, float height, int ticks) {
        final VillageRiftEntity rift = new VillageRiftEntity(RiftTravel.VILLAGE_RIFT.get(), level);
        rift.setPos(center);
        rift.entityData.set(OPENED, level.getGameTime());
        rift.entityData.set(ACROSS, width);
        rift.entityData.set(TALL, height);
        rift.entityData.set(YAW, yaw);
        rift.entityData.set(CLOSES, level.getGameTime() + ticks);
        level.addFreshEntity(rift);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OPENED, 0L).define(ACROSS, WIDTH).define(TALL, HEIGHT).define(YAW, 90f).define(CLOSES, 0L);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (before < 0) {
                before = (int) Math.clamp(level().getGameTime() - entityData.get(OPENED), 0, FORMING);
            }
            LoopSounds.keep(this, SoundContent.RIFT_AMBIENT.get(), SoundSource.AMBIENT, position(), 0.7f, 1.0f);
        } else if (entityData.get(CLOSES) > 0 && level().getGameTime() > entityData.get(CLOSES) + CLOSING) {
            discard();
        }
    }

    @Override
    public float riftWidth() {
        return entityData.get(ACROSS);
    }

    @Override
    public float riftHeight() {
        return entityData.get(TALL);
    }

    @Override
    public int color() {
        return 0xB44CFF;
    }

    @Override
    public Vec3 normal() {
        return Vec3.directionFromRotation(0, entityData.get(YAW));
    }

    @Override
    public float openness(float partialTick) {
        return before < 0 ? 0 : Math.min(Math.min(1f, (before + tickCount + partialTick) / FORMING), 1 - closing(partialTick));
    }

    @Override
    public float closing(float partialTick) {
        final long closes = entityData.get(CLOSES);
        return closes == 0 ? 0 : Math.clamp((level().getGameTime() + partialTick - closes) / CLOSING, 0f, 1f);
    }

    @Override
    public boolean isBare() {
        return true;
    }

    /** The islands of The Rift are seen in it: it leads to the village. */
    @Override
    public boolean leadsHome() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return AABB.ofSize(position(), riftWidth() + 4, riftHeight() + 4, riftWidth() + 4);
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

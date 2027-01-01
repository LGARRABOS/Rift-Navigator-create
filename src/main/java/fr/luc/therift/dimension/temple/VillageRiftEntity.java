package fr.luc.therift.dimension.temple;

import fr.luc.therift.dimension.client.LoopSounds;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.rift.RiftTravel;
import fr.luc.therift.dimension.rift.RiftView;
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

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OPENED, 0L);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (before < 0) {
                before = (int) Math.clamp(level().getGameTime() - entityData.get(OPENED), 0, FORMING);
            }
            LoopSounds.keep(this, SoundContent.RIFT_AMBIENT.get(), SoundSource.AMBIENT, position(), 0.7f, 1.0f);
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
        return 0xB44CFF;
    }

    @Override
    public Vec3 normal() {
        return new Vec3(-1, 0, 0);
    }

    @Override
    public float openness(float partialTick) {
        return before < 0 ? 0 : Math.min(1f, (before + tickCount + partialTick) / FORMING);
    }

    @Override
    public float closing(float partialTick) {
        return 0;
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
        return AABB.ofSize(position(), 6, HEIGHT + 4, WIDTH + 4);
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

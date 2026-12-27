package fr.luc.therift.dimension.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Poisson-ange des recifs : comme le poisson de faille, en trois robes gardees dans le seau. */
public class ReefAngelfish extends RiftFish {
    public static final int COATS = 3;
    private static final EntityDataAccessor<Integer> COAT = SynchedEntityData.defineId(ReefAngelfish.class, EntityDataSerializers.INT);

    public ReefAngelfish(EntityType<? extends ReefAngelfish> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COAT, 0);
    }

    /** Robe, de 0 a 2. */
    public int coat() {
        return entityData.get(COAT);
    }

    private void coat(int coat) {
        entityData.set(COAT, Mth.clamp(coat, 0, COATS - 1));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData group) {
        coat(random.nextInt(COATS));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(ReefCreatures.REEF_ANGELFISH_BUCKET.get());
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        super.saveToBucketTag(stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> tag.putInt("coat", coat()));
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        super.loadFromBucketTag(tag);
        if (tag.contains("coat")) {
            coat(tag.getInt("coat"));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("coat", coat());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        coat(tag.getInt("coat"));
    }
}

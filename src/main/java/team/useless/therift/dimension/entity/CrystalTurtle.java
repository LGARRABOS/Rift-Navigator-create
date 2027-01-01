package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.content.FloraContent;
import team.useless.therift.dimension.content.ItemContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.IShearable;
import org.jetbrains.annotations.Nullable;

/** Crystal turtle: slow and sturdy; its crystals are cut with shears (shards) and grow back in five minutes. */
public class CrystalTurtle extends GroundCreature implements IShearable {
    private static final EntityDataAccessor<Boolean> CRYSTALS =
            SynchedEntityData.defineId(CrystalTurtle.class, EntityDataSerializers.BOOLEAN);
    private static final int REGROW = 6000;
    private int regrow;

    public CrystalTurtle(EntityType<? extends CrystalTurtle> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CRYSTALS, true);
    }

    public boolean hasCrystals() {
        return entityData.get(CRYSTALS) && !isBaby();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.4));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6f));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && regrow > 0 && --regrow == 0) {
            entityData.set(CRYSTALS, true);
        }
    }

    @Override
    public boolean isShearable(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return isAlive() && hasCrystals();
    }

    @Override
    public List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1f, 1f);
        entityData.set(CRYSTALS, false);
        regrow = REGROW;
        return List.of(new ItemStack(ItemContent.CRYSTAL_SHARD.get(), 1 + random.nextInt(3)));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("regrow", regrow);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        regrow = tag.getInt("regrow");
        entityData.set(CRYSTALS, regrow == 0);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(FloraContent.SHADOW_ROOT.get());
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return RiftCreatures.CRYSTAL_TURTLE.get().create(level);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundContent.CRYSTAL_TURTLE.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.CRYSTAL_TURTLE.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.CRYSTAL_TURTLE.death().get();
    }
}

package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.content.TerrainContent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/** Poisson de faille : en bancs dans l'eau de faille ; se prend au seau d'eau (de faille ou ordinaire) et a la canne. */
public class RiftFish extends AbstractSchoolingFish {

    public RiftFish(EntityType<? extends RiftFish> type, Level level) {
        super(type, level);
    }

    /** L'eau de faille a son propre type de fluide : NeoForge ne la compte pas comme de l'eau pour les entites. */
    @Override
    public boolean isInWater() {
        return super.isInWater() || isInFluidType(TerrainContent.RIFT_WATER_TYPE.get());
    }

    @Override
    public boolean isEyeInFluid(TagKey<Fluid> tag) {
        return super.isEyeInFluid(tag) || tag == FluidTags.WATER && isEyeInFluidType(TerrainContent.RIFT_WATER_TYPE.get());
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        final ItemStack held = player.getItemInHand(hand);
        if (held.is(TerrainContent.RIFT_WATER_BUCKET.get()) && isAlive()) {
            playSound(getPickupSound(), 1f, 1f);
            final ItemStack bucket = getBucketItemStack();
            saveToBucketTag(bucket);
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, bucket, false));
            discard();
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(RiftCreatures.RIFT_FISH_BUCKET.get());
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.COD_FLOP;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundContent.RIFT_FISH.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.RIFT_FISH.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.RIFT_FISH.death().get();
    }
}

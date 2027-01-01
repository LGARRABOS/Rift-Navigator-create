package team.useless.therift.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import team.useless.therift.dimension.dungeon.DungeonRules;
import team.useless.therift.dimension.world.IslandRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bucket of a player or a dispenser: nothing is poured in a dungeon. */
@Mixin(BucketItem.class)
abstract class BucketItemMixin {
    @Inject(method = "emptyContents(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At("HEAD"), cancellable = true)
    private void therift$dungeon(@Nullable Player player, Level level, BlockPos pos, @Nullable BlockHitResult hit, @Nullable ItemStack container,
                                 CallbackInfoReturnable<Boolean> result) {
        if (DungeonRules.refusesLiquid(level, pos, player)) {
            result.setReturnValue(false);
        }
    }

    /** The ponds and channels of Crash Island are not emptied either. */
    @WrapOperation(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/BucketPickup;pickupBlock(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack therift$island(BucketPickup from, @Nullable Player player, LevelAccessor world, BlockPos pos, BlockState state, Operation<ItemStack> original) {
        if (world instanceof Level level && IslandRules.refuses(level, pos, player)) {
            IslandRules.warn(player);
            return ItemStack.EMPTY;
        }
        return original.call(from, player, world, pos, state);
    }
}

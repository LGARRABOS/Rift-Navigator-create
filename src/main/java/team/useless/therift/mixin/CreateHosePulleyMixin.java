package team.useless.therift.mixin;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import team.useless.therift.dimension.dungeon.DungeonRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Create hose pulley: it does not fill a dungeon. */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.fluids.transfer.FluidFillingBehaviour")
abstract class CreateHosePulleyMixin {
    @Inject(method = "tryDeposit", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void therift$dungeon(Fluid fluid, BlockPos root, boolean simulate, CallbackInfoReturnable<Boolean> result) {
        if (DungeonRules.refusesLiquid(((BlockEntityBehaviour) (Object) this).getWorld(), root, null)) {
            result.setReturnValue(false);
        }
    }
}

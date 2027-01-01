package team.useless.therift.mixin;

import team.useless.therift.dimension.dungeon.DungeonRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Open end of a Create pipe: it does not flow in a dungeon. */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.fluids.OpenEndedPipe")
abstract class CreatePipeMixin {
    @Shadow(remap = false)
    private Level world;
    @Shadow(remap = false)
    private BlockPos outputPos;

    @Inject(method = "provideFluidToSpace", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void therift$dungeon(FluidStack fluid, boolean simulate, CallbackInfoReturnable<Boolean> result) {
        if (outputPos != null && DungeonRules.refusesLiquid(world, outputPos, null)) {
            result.setReturnValue(false);
        }
    }
}

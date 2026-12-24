package fr.luc.therift.mixin;

import fr.luc.therift.dimension.dungeon.DungeonRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Foreuse de Create sur une contraption : elle ne perce pas un donjon protege. */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.base.BlockBreakingMovementBehaviour")
abstract class CreateMovingDrillMixin {
    @Inject(method = "canBreak", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void therift$dungeon(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> result) {
        if (DungeonRules.isProtected(level, pos)) {
            result.setReturnValue(false);
        }
    }
}

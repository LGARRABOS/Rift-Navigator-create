package team.useless.therift.mixin;

import team.useless.therift.dimension.dungeon.DungeonRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Create drill and saw placed as blocks: they do not pierce a protected dungeon. */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.base.BlockBreakingKineticBlockEntity")
abstract class CreateDrillMixin {
    @Shadow(remap = false)
    protected BlockPos breakingPos;

    @Inject(method = "canBreak", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void therift$dungeon(BlockState state, float hardness, CallbackInfoReturnable<Boolean> result) {
        final BlockEntity self = (BlockEntity) (Object) this;
        if (breakingPos != null && self.getLevel() != null && DungeonRules.isProtected(self.getLevel(), breakingPos)) {
            result.setReturnValue(false);
        }
    }
}

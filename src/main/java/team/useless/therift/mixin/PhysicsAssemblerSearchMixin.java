package team.useless.therift.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import team.useless.therift.navigation.anchor.AnchorAssembly;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Simulated has its own rule "can this block move?": it does not consult {@code BlockMovementChecks}. */
@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.util.assembly.SimAssemblyContraption")
abstract class PhysicsAssemblerSearchMixin {
    @ModifyReturnValue(method = "movementAllowed", at = @At("RETURN"), require = 0)
    private boolean therift$keepAnchor(boolean allowed, BlockState state, Level level, BlockPos pos) {
        return allowed && AnchorAssembly.movable(state, level, pos);
    }
}

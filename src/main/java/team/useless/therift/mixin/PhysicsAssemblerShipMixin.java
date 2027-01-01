package team.useless.therift.mixin;

import com.simibubi.create.content.contraptions.AssemblyException;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import team.useless.therift.navigation.anchor.AnchorAssembly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A ship is not turned back into blocks on Crash Island: one more reason of Simulated's own check (speed, height, ground). */
@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.physics_assembler.PhysicsAssemblerBlockEntity")
abstract class PhysicsAssemblerShipMixin {
    @Inject(method = "throwDisassemblyExceptions", at = @At("HEAD"), require = 0, remap = false)
    private void therift$island(ServerSubLevel ship, CallbackInfo info) throws AssemblyException {
        AnchorAssembly.checkLanding(ship);
    }
}

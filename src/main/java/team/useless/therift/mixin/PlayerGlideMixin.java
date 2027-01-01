package team.useless.therift.mixin;

import team.useless.therift.dimension.rift.NoFlight;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No elytra gliding in The Rift. NeoForge has no event when gliding starts; stopping it a tick later would make the
 * player shake. Refused both on the client and on the server, so no disagreement between the two.
 */
@Mixin(Player.class)
abstract class PlayerGlideMixin {
    @Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
    private void therift$refuseGlide(CallbackInfoReturnable<Boolean> cir) {
        final Player player = (Player) (Object) this;
        if (NoFlight.grounded(player.level())) {
            NoFlight.explainGlide(player);
            cir.setReturnValue(false);
        }
    }

    /** Mods that start gliding themselves. */
    @Inject(method = "startFallFlying", at = @At("HEAD"), cancellable = true)
    private void therift$refuseForcedGlide(CallbackInfo ci) {
        if (NoFlight.grounded(((Player) (Object) this).level())) {
            ci.cancel();
        }
    }
}

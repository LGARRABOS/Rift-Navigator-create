package fr.luc.therift.mixin;

import fr.luc.therift.dimension.rift.NoFlight;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pas de vol plane dans The Rift. NeoForge n'a pas d'evenement au depart du vol ; l'arreter un tick plus tard ferait
 * trembler le joueur. Refuse a la fois chez le client et au serveur, donc aucun desaccord entre les deux.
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

    /** Mods qui lancent le vol plane eux-memes. */
    @Inject(method = "startFallFlying", at = @At("HEAD"), cancellable = true)
    private void therift$refuseForcedGlide(CallbackInfo ci) {
        if (NoFlight.grounded(((Player) (Object) this).level())) {
            ci.cancel();
        }
    }
}

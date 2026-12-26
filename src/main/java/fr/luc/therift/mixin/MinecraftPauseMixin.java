package fr.luc.therift.mixin;

import fr.luc.therift.dimension.client.SceneCamera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Echap maintenu passe la scene en cours au lieu d'ouvrir le menu. Annuler l'ouverture de l'ecran ne suffit pas : en solo, Minecraft coupe
 * quand meme les sons juste apres.
 */
@Mixin(Minecraft.class)
abstract class MinecraftPauseMixin {
    @Inject(method = "pauseGame", at = @At("HEAD"), cancellable = true)
    private void therift$keepEscape(boolean pauseOnly, CallbackInfo info) {
        if (SceneCamera.keepsEscape()) {
            info.cancel();
        }
    }
}

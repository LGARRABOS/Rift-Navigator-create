package fr.luc.therift.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import fr.luc.therift.dimension.client.SceneCamera;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Pendant une cinematique qui montre un lieu eloigne, dessine aussi ses troncons ({@code rift/SceneView}). Facultatif : un mod de rendu qui
 * remplace cette methode suit deja la camera.
 */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @ModifyExpressionValue(method = "setupRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getX()D"), require = 0)
    private double therift$x(double own) {
        return SceneCamera.middleX(own);
    }

    @ModifyExpressionValue(method = "setupRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getZ()D"), require = 0)
    private double therift$z(double own) {
        return SceneCamera.middleZ(own);
    }
}

package team.useless.therift.mixin;

import team.useless.therift.dimension.client.SceneCamera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Escape held skips the current scene instead of opening the menu. Cancelling the opening of the screen is not enough: in single player,
 * Minecraft still cuts the sounds right after.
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

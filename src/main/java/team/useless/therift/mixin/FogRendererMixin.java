package team.useless.therift.mixin;

import team.useless.therift.dimension.client.SteadyFog;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Puts the mod's fog back after the mods that erase it ({@link SteadyFog}). High priority: applied after them, so run after them when the
 * method exits. Optional: a mod that replaces the whole method must not prevent the game from starting.
 */
@Mixin(value = FogRenderer.class, priority = 2000)
abstract class FogRendererMixin {
    @Inject(method = "setupFog", at = @At("HEAD"), require = 0)
    private static void therift$begin(Camera camera, FogRenderer.FogMode mode, float far, boolean foggy, float partialTick, CallbackInfo info) {
        SteadyFog.begin();
    }

    @Inject(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/ClientHooks;onFogRender(Lnet/minecraft/client/renderer/FogRenderer$FogMode;Lnet/minecraft/world/level/material/FogType;Lnet/minecraft/client/Camera;FFFFLcom/mojang/blaze3d/shaders/FogShape;)V", shift = At.Shift.AFTER), require = 0)
    private static void therift$note(Camera camera, FogRenderer.FogMode mode, float far, boolean foggy, float partialTick, CallbackInfo info) {
        SteadyFog.note();
    }

    @Inject(method = "setupFog", at = @At("RETURN"), require = 0)
    private static void therift$restore(Camera camera, FogRenderer.FogMode mode, float far, boolean foggy, float partialTick, CallbackInfo info) {
        SteadyFog.restore(mode == FogRenderer.FogMode.FOG_TERRAIN);
    }
}

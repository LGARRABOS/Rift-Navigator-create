package fr.luc.therift.mixin;

import fr.luc.therift.dimension.client.SceneCamera;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Aucune banniere par-dessus une cinematique. */
@Mixin(ToastComponent.class)
abstract class ToastComponentMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void therift$hide(GuiGraphics graphics, CallbackInfo info) {
        if (SceneCamera.hidesToasts()) {
            info.cancel();
        }
    }
}

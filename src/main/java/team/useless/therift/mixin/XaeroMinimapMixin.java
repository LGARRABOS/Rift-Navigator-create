package team.useless.therift.mixin;

import team.useless.therift.dimension.client.WakingCompassHud;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Xaero's minimap: like {@link JourneyMapMinimapMixin}. */
@Pseudo
@Mixin(targets = "xaero.hud.minimap.module.MinimapRenderer")
abstract class XaeroMinimapMixin {
    @Inject(method = "render(Lxaero/hud/minimap/module/MinimapSession;Lxaero/hud/render/module/ModuleRenderContext;Lnet/minecraft/client/gui/GuiGraphics;F)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void therift$underCompass(@Coerce Object session, @Coerce Object place, GuiGraphics graphics, float partial, CallbackInfo ci) {
        if (WakingCompassHud.coversXaero(place)) {
            ci.cancel();
        }
    }
}

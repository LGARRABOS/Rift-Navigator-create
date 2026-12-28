package fr.luc.therift.mixin;

import fr.luc.therift.dimension.client.menu.RiftBackdrop;
import fr.luc.therift.dimension.client.menu.RiftMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Derriere les options, la liste des mondes et les autres ecrans sans monde ouvert, le meme decor que l'ecran titre de The Rift. */
@Mixin(Screen.class)
abstract class ScreenPanoramaMixin {
    @Shadow
    public int width;

    @Shadow
    public int height;

    @Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
    private void therift$backdrop(GuiGraphics graphics, float partialTick, CallbackInfo info) {
        if (RiftMenu.active()) {
            RiftBackdrop.draw(graphics, width, height);
            info.cancel();
        }
    }
}

package team.useless.therift.mixin;

import team.useless.therift.dimension.client.menu.RiftBackdrop;
import team.useless.therift.dimension.client.menu.RiftMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Behind the options, the world list and the other screens without an open world, the same scenery as The Rift's title screen. */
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

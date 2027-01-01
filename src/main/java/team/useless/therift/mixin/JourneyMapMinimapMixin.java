package team.useless.therift.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import team.useless.therift.dimension.client.WakingCompassHud;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** JourneyMap minimap: gives way to the waking map if they are in the same place. Optional: otherwise ours is drawn over it. */
@Pseudo
@Mixin(targets = "journeymap.client.ui.minimap.MiniMap")
abstract class JourneyMapMinimapMixin {
    @WrapMethod(method = "drawMap(Lnet/minecraft/client/gui/GuiGraphics;Z)V", require = 0)
    private void therift$underCompass(GuiGraphics graphics, boolean preview, Operation<Void> original) {
        if (preview || !WakingCompassHud.coversJourneyMap(this)) {
            original.call(graphics, preview);
        }
    }
}

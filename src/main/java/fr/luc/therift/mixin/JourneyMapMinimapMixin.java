package fr.luc.therift.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import fr.luc.therift.dimension.client.WakingCompassHud;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Mini-carte de JourneyMap : laisse la place a la carte des eveils si elles sont au meme endroit. Facultatif : sinon la notre se dessine par-dessus. */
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

package fr.luc.therift.navigation.compat.create;

import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.NumericSingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.source.PercentOrProgressBarDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.foundation.gui.ModularGuiLineBuilder;
import fr.luc.therift.navigation.content.RiftGeneratorBlockEntity;
import net.minecraft.network.chat.MutableComponent;

/** Sources du Display Link lues sur le generateur de faille. */
public final class GeneratorSources {

    private GeneratorSources() {
    }

    /** « Charge de la faille » : avancement de la charge en rotation, en pourcentage ou en barre (0 hors charge). */
    public static class Charge extends PercentOrProgressBarDisplaySource {

        @Override
        protected Float getProgress(DisplayLinkContext context) {
            if (!(context.getSourceBlockEntity() instanceof RiftGeneratorBlockEntity generator)) {
                return null;
            }
            if (!generator.isCharging() || generator.chargeRequired() <= 0) {
                return 0f;
            }
            return (float) Math.min(1.0, generator.chargeStored() / generator.chargeRequired());
        }

        @Override
        protected boolean progressBarActive(DisplayLinkContext context) {
            return context.sourceConfig().getInt("Mode") == 1;
        }

        @Override
        public void initConfigurationWidgets(DisplayLinkContext context, ModularGuiLineBuilder builder, boolean isFirstLine) {
            super.initConfigurationWidgets(context, builder, isFirstLine);
            if (!isFirstLine) {
                DisplayTexts.addModeSelector(builder, "generator_charge", "percent", "progress_bar");
            }
        }

        @Override
        protected boolean allowsLabeling(DisplayLinkContext context) {
            return true;
        }

        @Override
        public int getPassiveRefreshTicks() {
            return 20;
        }
    }

    /** « Cellules » : UC disponibles sur la capacite des cellules posees. */
    public static class Cells extends NumericSingleLineDisplaySource {

        @Override
        protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
            if (!(context.getSourceBlockEntity() instanceof RiftGeneratorBlockEntity generator)) {
                return EMPTY_LINE;
            }
            return DisplayTexts.text("generator_cells.line", generator.totalCharge(), generator.totalCapacity());
        }

        @Override
        protected boolean allowsLabeling(DisplayLinkContext context) {
            return true;
        }
    }
}

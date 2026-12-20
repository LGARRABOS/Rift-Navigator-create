package fr.luc.therift.navigation.compat.create;

import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.PercentOrProgressBarDisplaySource;
import com.simibubi.create.foundation.gui.ModularGuiLineBuilder;
import fr.luc.therift.navigation.content.FlywheelBearingBlockEntity;
import fr.luc.therift.navigation.jump.JumpService;
import net.minecraft.network.chat.MutableComponent;

/**
 * « Energie stockee » du palier de volant : trois modes, energie (kSU·s stockes / capacite et pourcentage),
 * pourcentage seul, ou barre de progression.
 */
public class FlywheelEnergySource extends PercentOrProgressBarDisplaySource {

    @Override
    protected Float getProgress(DisplayLinkContext context) {
        if (!(context.getSourceBlockEntity() instanceof FlywheelBearingBlockEntity bearing)) {
            return null;
        }
        final double capacity = bearing.storageCapacity();
        return capacity <= 0 ? 0f : (float) Math.min(1.0, bearing.stored() / capacity);
    }

    @Override
    protected MutableComponent formatNumeric(DisplayLinkContext context, Float progress) {
        if (context.sourceConfig().getInt("Mode") == 0
                && context.getSourceBlockEntity() instanceof FlywheelBearingBlockEntity bearing) {
            return DisplayTexts.text("flywheel_energy.line", JumpService.kilo(bearing.stored()),
                    JumpService.kilo(bearing.storageCapacity()), Math.round(progress * 100));
        }
        return super.formatNumeric(context, progress);
    }

    @Override
    protected boolean progressBarActive(DisplayLinkContext context) {
        return context.sourceConfig().getInt("Mode") == 2;
    }

    @Override
    public void initConfigurationWidgets(DisplayLinkContext context, ModularGuiLineBuilder builder, boolean isFirstLine) {
        super.initConfigurationWidgets(context, builder, isFirstLine);
        if (!isFirstLine) {
            DisplayTexts.addModeSelector(builder, "flywheel_energy", "energy", "percent", "progress_bar");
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

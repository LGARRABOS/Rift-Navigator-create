package fr.luc.therift.navigation.compat.create;

import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.content.AnchorHolder;
import net.minecraft.network.chat.MutableComponent;

/** « Code de l'ancre » : nom et code de l'ancre (T1, T2, vaisseau-mere ou connecteur). */
public class AnchorCodeSource extends SingleLineDisplaySource {

    @Override
    protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        if (!(context.getSourceBlockEntity() instanceof AnchorHolder holder)) {
            return EMPTY_LINE;
        }
        final AnchorRecord record = holder.record();
        if (record == null) {
            return EMPTY_LINE;
        }
        return DisplayTexts.text("console_destination.line", record.name, record.code);
    }

    @Override
    protected boolean allowsLabeling(DisplayLinkContext context) {
        return true;
    }
}

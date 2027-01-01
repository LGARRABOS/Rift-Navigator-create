package team.useless.therift.navigation.compat.create;

import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.content.AnchorHolder;
import net.minecraft.network.chat.MutableComponent;

/** "Anchor code": name and code of the anchor (T1, T2, mothership or connector). */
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

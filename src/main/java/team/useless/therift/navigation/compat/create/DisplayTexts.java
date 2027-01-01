package team.useless.therift.navigation.compat.create;

import com.simibubi.create.foundation.gui.ModularGuiLineBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.List;

/** Common tools of the Display Link sources. */
final class DisplayTexts {

    static final String PREFIX = "therift.display_source.";

    private DisplayTexts() {
    }

    static MutableComponent text(String key, Object... args) {
        return Component.translatable(PREFIX + key, args);
    }

    /** The reason of a jump refusal, without the "Jump impossible: ..." wrapper. */
    static MutableComponent reason(Component message) {
        if (message.getContents() instanceof TranslatableContents tc
                && tc.getKey().equals("message.therift.jump.failed")
                && tc.getArgs().length > 0 && tc.getArgs()[0] instanceof Component inner) {
            return inner.copy();
        }
        return message.copy();
    }

    /**
     * Selector "Show: percentage / progress bar" (field {@code Mode} of the source's config), like Create's fill level.
     * Client side only.
     */
    static void addModeSelector(ModularGuiLineBuilder builder, String source, String... options) {
        builder.addSelectionScrollInput(0, 120, (input, label) -> input
                .forOptions(java.util.Arrays.stream(options)
                        .map(option -> (Component) Component.translatable(PREFIX + source + "." + option))
                        .toList())
                .titled(Component.translatable(PREFIX + source + ".display")), "Mode");
    }

    static List<MutableComponent> lines(MutableComponent... lines) {
        return List.of(lines);
    }
}

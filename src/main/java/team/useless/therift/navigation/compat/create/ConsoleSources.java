package team.useless.therift.navigation.compat.create;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.navigation.content.RiftConsoleBlockEntity;
import team.useless.therift.navigation.content.RiftGeneratorBlockEntity;
import team.useless.therift.navigation.jump.JumpService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Display Link sources read from the navigation console. */
public final class ConsoleSources {

    private ConsoleSources() {
    }

    @Nullable
    private static RiftConsoleBlockEntity console(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof RiftConsoleBlockEntity console
                && console.getLevel() instanceof ServerLevel ? console : null;
    }

    @Nullable
    private static AnchorRecord selected(RiftConsoleBlockEntity console) {
        final MinecraftServer server = console.getLevel().getServer();
        return console.selected() == null || server == null ? null : AnchorRegistry.get(server).get(console.selected());
    }

    private static int distance(RiftConsoleBlockEntity console, AnchorRecord anchor) {
        return JumpService.distance(console.getLevel().getServer(), (ServerLevel) console.getLevel(),
                JumpService.worldPosition(console), anchor);
    }

    /** "Destination": name and code of the selected anchor. */
    public static class Destination extends SingleLineDisplaySource {

        @Override
        protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
            final RiftConsoleBlockEntity console = console(context);
            if (console == null) {
                return EMPTY_LINE;
            }
            final AnchorRecord anchor = selected(console);
            if (anchor == null) {
                return DisplayTexts.text("console_destination.none");
            }
            return DisplayTexts.text("console_destination.line", anchor.name, anchor.code);
        }

        @Override
        protected boolean allowsLabeling(DisplayLinkContext context) {
            return true;
        }
    }

    /**
     * "Jump status": charge in progress (percentage), ready (distance and cost) or reason of the refusal to the
     * selected anchor (cooldown included), with the checks of the console's button.
     */
    public static class Status extends SingleLineDisplaySource {

        @Override
        protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
            final RiftConsoleBlockEntity console = console(context);
            if (console == null) {
                return EMPTY_LINE;
            }
            final RiftGeneratorBlockEntity generator = JumpService.inspect(console).generator();
            if (generator != null && generator.isCharging() && generator.chargeRequired() > 0) {
                final int percent = (int) Math.floor(100 * Math.min(1.0, generator.chargeStored() / generator.chargeRequired()));
                return DisplayTexts.text("console_status.charging", percent);
            }
            final UUID target = console.selected();
            if (target == null) {
                return DisplayTexts.text("console_destination.none");
            }
            final JumpService.Preview preview = JumpService.preview(console.getLevel().getServer(), console, target);
            if (preview.failure() == null) {
                return DisplayTexts.text("console_status.ready", preview.distance(), preview.cost());
            }
            return DisplayTexts.reason(preview.failure());
        }

        @Override
        protected boolean allowsLabeling(DisplayLinkContext context) {
            return true;
        }
    }

    /**
     * "Known anchors": one line per learnt anchor (code, name, distance), from nearest to farthest, as many as the
     * target has lines. The selected anchor is marked.
     */
    public static class KnownAnchors extends DisplaySource {

        private record Entry(AnchorRecord anchor, int distance, boolean selected) {
        }

        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            final RiftConsoleBlockEntity console = console(context);
            if (console == null) {
                return EMPTY;
            }
            final AnchorRegistry registry = AnchorRegistry.get(console.getLevel().getServer());
            final List<Entry> entries = new ArrayList<>();
            for (UUID id : console.knownAnchors()) {
                final AnchorRecord anchor = registry.get(id);
                if (anchor != null) {
                    entries.add(new Entry(anchor, distance(console, anchor), id.equals(console.selected())));
                }
            }
            if (entries.isEmpty()) {
                return List.of(DisplayTexts.text("console_anchors.none"));
            }
            entries.sort(Comparator.comparingInt(Entry::distance));
            final List<MutableComponent> lines = new ArrayList<>();
            for (Entry e : entries) {
                if (lines.size() >= Math.max(1, stats.maxRows())) {
                    break;
                }
                final MutableComponent line = DisplayTexts.text("console_anchors.line", e.anchor().code,
                        e.anchor().name, e.distance());
                lines.add(e.selected() ? Component.literal("> ").append(line).withStyle(ChatFormatting.BOLD)
                        : line);
            }
            return lines;
        }

        @Override
        public int getPassiveRefreshTicks() {
            return 100;
        }
    }
}

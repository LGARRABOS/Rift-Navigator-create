package team.useless.therift.navigation.compat.jade;

import team.useless.therift.navigation.content.RiftConsoleBlockEntity;
import team.useless.therift.navigation.jump.JumpService;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

/** Preview of the jump to the chosen anchor (refusal or cost), for Jade, kept for one second per console. */
final class JumpProblems {

    private record Entry(long tick, @Nullable JumpService.Preview preview) {
    }

    private static final Map<RiftConsoleBlockEntity, Entry> CACHE = new WeakHashMap<>();

    private JumpProblems() {
    }

    @Nullable
    static JumpService.Preview get(ServerLevel level, RiftConsoleBlockEntity console) {
        final long now = level.getServer().getTickCount();
        final Entry entry = CACHE.get(console);
        if (entry != null && now - entry.tick() < 20) {
            return entry.preview();
        }
        // Charge in progress: not a refusal, Jade already shows it on the generator.
        final var generator = JumpService.inspect(console).generator();
        final JumpService.Preview preview = generator != null && generator.isCharging() ? null
                : JumpService.preview(level.getServer(), console, console.selected());
        CACHE.put(console, new Entry(now, preview));
        return preview;
    }
}

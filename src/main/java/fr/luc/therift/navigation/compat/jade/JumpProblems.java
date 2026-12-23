package fr.luc.therift.navigation.compat.jade;

import fr.luc.therift.navigation.content.RiftConsoleBlockEntity;
import fr.luc.therift.navigation.jump.JumpService;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

/** Apercu du saut vers l'ancre choisie (refus ou cout), pour Jade, garde une seconde par console. */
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
        // Charge en cours : pas un refus, Jade l'affiche deja sur le generateur.
        final var generator = JumpService.inspect(console).generator();
        final JumpService.Preview preview = generator != null && generator.isCharging() ? null
                : JumpService.preview(level.getServer(), console, console.selected());
        CACHE.put(console, new Entry(now, preview));
        return preview;
    }
}

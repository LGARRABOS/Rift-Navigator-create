package fr.luc.therift.navigation.compat.jade;

import fr.luc.therift.navigation.content.RiftConsoleBlockEntity;
import fr.luc.therift.navigation.jump.JumpService;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

/** Refus du saut vers l'ancre choisie, pour Jade, garde une seconde par console. */
final class JumpProblems {

    private record Entry(long tick, @Nullable Component failure) {
    }

    private static final Map<RiftConsoleBlockEntity, Entry> CACHE = new WeakHashMap<>();

    private JumpProblems() {
    }

    @Nullable
    static Component get(ServerLevel level, RiftConsoleBlockEntity console) {
        final long now = level.getServer().getTickCount();
        final Entry entry = CACHE.get(console);
        if (entry != null && now - entry.tick() < 20) {
            return entry.failure();
        }
        // Charge en cours : pas un refus, Jade l'affiche deja sur le generateur.
        final var generator = JumpService.inspect(console).generator();
        final Component failure = generator != null && generator.isCharging() ? null
                : JumpService.preview(level.getServer(), console, console.selected()).failure();
        CACHE.put(console, new Entry(now, failure));
        return failure;
    }
}

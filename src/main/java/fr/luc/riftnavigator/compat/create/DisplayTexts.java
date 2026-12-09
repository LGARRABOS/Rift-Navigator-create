package fr.luc.riftnavigator.compat.create;

import com.simibubi.create.foundation.gui.ModularGuiLineBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.List;

/** Outils communs aux sources du Display Link. */
final class DisplayTexts {

    static final String PREFIX = "riftnavigator.display_source.";

    private DisplayTexts() {
    }

    static MutableComponent text(String key, Object... args) {
        return Component.translatable(PREFIX + key, args);
    }

    /** Le motif d'un refus de saut, sans l'enveloppe « Saut impossible : ... ». */
    static MutableComponent reason(Component message) {
        if (message.getContents() instanceof TranslatableContents tc
                && tc.getKey().equals("message.riftnavigator.jump.failed")
                && tc.getArgs().length > 0 && tc.getArgs()[0] instanceof Component inner) {
            return inner.copy();
        }
        return message.copy();
    }

    /**
     * Selecteur « Afficher : pourcentage / barre de progression » (champ {@code Mode} de la config de la source),
     * comme le niveau de remplissage de Create. Cote client seulement.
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

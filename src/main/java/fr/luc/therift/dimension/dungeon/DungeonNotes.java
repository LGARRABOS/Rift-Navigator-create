package fr.luc.therift.dimension.dungeon;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * Carnet du dernier gardien : les seuls indices du donjon, a trouver sur ses pupitres (demande de Luc du 24 decembre 2026 :
 * la voix n'en donne aucun). Textes {@code book.therift.forest_note_<n>.page_<p>} dans {@code tools/make_forest_dungeon.py}.
 */
public final class DungeonNotes {
    /** Page des prisons, sur le Gardien : plus longue que les autres. */
    private static final int GUARDIAN = 5;

    private DungeonNotes() {
    }

    static ItemStack book(int note) {
        final String key = "book.therift.forest_note_" + note;
        final ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        final List<Filterable<Component>> pages = new java.util.ArrayList<>();
        for (int page = 1; page <= (note == GUARDIAN ? 4 : 2); page++) {
            pages.add(Filterable.passThrough(Component.translatable(key + ".page_" + page)));
        }
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("The Last Guardian " + note),
                "The Last Guardian", 0, pages, true));
        book.set(DataComponents.ITEM_NAME, Component.translatable(key + ".title"));
        return book;
    }
}

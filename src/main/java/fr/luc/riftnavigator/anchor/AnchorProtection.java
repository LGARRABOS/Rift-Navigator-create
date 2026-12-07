package fr.luc.riftnavigator.anchor;

import fr.luc.riftnavigator.content.DimensionalAnchorBlock;
import fr.luc.riftnavigator.content.DimensionalAnchorBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Seul le proprietaire d'une ancre peut la casser (ou un operateur en creatif).
 * Les equipes (FTB Teams, Open Parties and Claims) viendront avec la compatibilite.
 */
public final class AnchorProtection {

    private AnchorProtection() {
    }

    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof DimensionalAnchorBlockEntity be)) {
            return;
        }
        final AnchorRecord record = be.record();
        if (record != null && !DimensionalAnchorBlock.canEdit(event.getPlayer(), record)) {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(Component.translatable("message.riftnavigator.anchor.not_owner",
                    record.ownerName).withStyle(ChatFormatting.RED), true);
        }
    }
}

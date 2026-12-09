package fr.luc.riftnavigator.anchor;

import fr.luc.riftnavigator.content.DimensionalAnchorBlock;
import fr.luc.riftnavigator.content.AnchorHolder;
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
        if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof AnchorHolder be)) {
            return;
        }
        final AnchorRecord record = be.record();
        if (record != null && !DimensionalAnchorBlock.canEdit(event.getPlayer(), record)) {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(Component.translatable("message.riftnavigator.anchor.not_owner",
                    record.ownerName).withStyle(ChatFormatting.RED), true);
            return;
        }
        // Ancre de vaisseau-mere ou connecteur cassee par un joueur : la fiche disparait (onRemove ne l'efface pas :
        // Sable retire et repose les blocs a l'assemblage, ce qui changeait le code de l'ancre).
        if (record != null && (record.isMothership() || record.isConnector())
                && event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
            fr.luc.riftnavigator.anchor.AnchorRegistry.get(level.getServer()).remove(record.id);
        }
    }

    /**
     * Pose d'ancre annulee (zone protegee, spawn...) : NeoForge retire le bloc apres l'evenement, mais setPlacedBy
     * avait deja cree la fiche. Sans ce nettoyage, une ancre de vaisseau-mere ou connecteur (dont onRemove garde la
     * fiche) laissait une ancre fantome dans la zone protegee.
     */
    public static void onPlaceCanceled(BlockEvent.EntityPlaceEvent event) {
        if (!event.isCanceled() || fr.luc.riftnavigator.protection.ZoneProtection.simulating()
                || !(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level)
                || !(level.getBlockEntity(event.getPos()) instanceof AnchorHolder be) || be.getAnchorId() == null) {
            return;
        }
        fr.luc.riftnavigator.anchor.AnchorRegistry.get(level.getServer()).remove(be.getAnchorId());
        be.setAnchorId(null);
    }
}

package team.useless.therift.navigation.anchor;

import team.useless.therift.navigation.content.DimensionalAnchorBlock;
import team.useless.therift.navigation.content.AnchorHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Only the owner of an anchor can break it (or an operator in creative). Teams (FTB Teams, Open Parties and Claims)
 * will come with the compatibility.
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
            event.getPlayer().displayClientMessage(Component.translatable("message.therift.anchor.not_owner",
                    record.ownerName).withStyle(ChatFormatting.RED), true);
            return;
        }
        // Mothership or connector anchor broken by a player: the record disappears (onRemove does not erase it: Sable
        // removes and places the blocks again on assembly, which changed the anchor's code).
        if (record != null && (record.isMothership() || record.isConnector())
                && event.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
            team.useless.therift.navigation.anchor.AnchorRegistry.get(level.getServer()).remove(record.id);
        }
    }

    /**
     * Anchor placement cancelled (protected zone, spawn...): NeoForge removes the block after the event, but
     * setPlacedBy had already created the record. Without this cleanup, a mothership or connector anchor (whose record
     * onRemove keeps) left a ghost anchor in the protected zone.
     */
    public static void onPlaceCanceled(BlockEvent.EntityPlaceEvent event) {
        if (!event.isCanceled() || team.useless.therift.navigation.protection.ZoneProtection.simulating()
                || !(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level)
                || !(level.getBlockEntity(event.getPos()) instanceof AnchorHolder be) || be.getAnchorId() == null) {
            return;
        }
        team.useless.therift.navigation.anchor.AnchorRegistry.get(level.getServer()).remove(be.getAnchorId());
        be.setAnchorId(null);
    }
}

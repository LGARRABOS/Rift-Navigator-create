package team.useless.therift.navigation.content;

import team.useless.therift.dimension.content.RiggingContent;
import team.useless.therift.dimension.network.NoticePayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Copying an anchor key: an engraved key clicked on the navigation table engraves one blank key of the inventory; the original stays in hand. */
public final class AnchorKeyCopy {
    private AnchorKeyCopy() {
    }

    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        final Level level = event.getLevel();
        final Player player = event.getEntity();
        final ItemStack key = event.getItemStack();
        if (!key.is(RiftContent.ANCHOR_KEY.get()) || AnchorKeyItem.data(key) == null || player.isSecondaryUseActive() || player.isSpectator()
                || !level.getBlockState(event.getPos()).is(RiggingContent.NAVIGATION.get())) {
            return;
        }
        if (!level.isClientSide) {
            final ItemStack blank = player.getInventory().items.stream().filter(s -> s.is(RiftContent.ANCHOR_KEY.get()) && AnchorKeyItem.data(s) == null).findFirst().orElse(ItemStack.EMPTY);
            if (blank.isEmpty() && !player.hasInfiniteMaterials()) {
                NoticePayload.show(player, "key_blank_needed");
            } else {
                final ItemStack copy = key.copyWithCount(1);
                blank.consume(1, player);
                player.getInventory().placeItemBackInInventory(copy);
                level.playSound(null, event.getPos(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.BLOCKS, 0.8f, 1.2f);
                NoticePayload.show(player, "key_copied");
            }
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }
}

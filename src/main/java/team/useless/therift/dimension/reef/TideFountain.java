package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.network.NoticePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Fountain of tides, behind the Hermit's arena: an item dipped in it is repaired and keeps its enchantments. A shell plate gives
 * back half, a rift crystal a quarter.
 */
public final class TideFountain {
    private TideFountain() {
    }

    public static ItemInteractionResult dip(ItemStack stack, Level level, BlockPos pos, Player player) {
        if (!stack.isDamageableItem()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level instanceof ServerLevel server) || !stack.isDamaged()) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        final boolean plate = player.hasInfiniteMaterials() || take(player, ItemContent.CARAPACE_PLATE.get());
        if (!plate && !take(player, ItemContent.RIFT_CRYSTAL.get())) {
            NoticePayload.show(player, Component.translatable("message.therift.fountain_cost"));
            return ItemInteractionResult.CONSUME;
        }
        stack.setDamageValue(Math.max(0, stack.getDamageValue() - Math.max(1, stack.getMaxDamage() / (plate ? 2 : 4))));
        server.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8f, 1.3f);
        server.playSound(null, pos, SoundContent.PUZZLE_SOLVED.get(), SoundSource.BLOCKS, 0.5f, 1.4f);
        server.sendParticles(ParticleContent.RIFT_DROP.get(), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 30, 0.3, 0.1, 0.3, 0.1);
        return ItemInteractionResult.CONSUME;
    }

    private static boolean take(Player player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            final ItemStack held = player.getInventory().getItem(i);
            if (held.is(item)) {
                held.shrink(1);
                return true;
            }
        }
        return false;
    }
}

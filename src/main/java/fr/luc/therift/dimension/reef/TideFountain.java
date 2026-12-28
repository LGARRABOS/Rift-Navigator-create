package fr.luc.therift.dimension.reef;

import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.network.NoticePayload;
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
 * Fontaine des marees, derriere l'arene de l'Ermite : l'objet trempe dedans se repare en gardant ses enchantements. Une plaque de
 * carapace en rend la moitie, un cristal de faille le quart.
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

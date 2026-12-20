package fr.luc.therift.navigation.content;

import fr.luc.therift.navigation.anchor.AnchorScan;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Objet ancre : se pose normalement ; accroupi, un clic droit scanne l'emplacement au lieu de poser l'ancre
 * (contour fantome du portail d'arrivee et voyants, pendant 10 secondes).
 */
public class AnchorBlockItem extends BlockItem {

    private final int tier;

    public AnchorBlockItem(DimensionalAnchorBlock block, int tier, Properties properties) {
        super(block, properties);
        this.tier = tier;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null || !context.getPlayer().isShiftKeyDown()) {
            return super.useOn(context);
        }
        final Level level = context.getLevel();
        if (level instanceof ServerLevel serverLevel && context.getPlayer() instanceof ServerPlayer player) {
            final BlockPos pos = new BlockPlaceContext(context).getClickedPos();
            PacketDistributor.sendToPlayer(player, AnchorScan.scan(serverLevel, pos, tier));
            level.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.6f, 1.6f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("item.therift.anchor.scan_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}

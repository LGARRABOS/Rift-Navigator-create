package fr.luc.therift.navigation.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Ancre connecteur (tier a part, « 4 ») : un connecteur de faille qui est aussi une ancre (code RFT, cle, acces),
 * orientable sur 6 faces, au sol ou sur un vaisseau-mere. Un vaisseau qui saute vers elle arrive tourne et place pour
 * que son connecteur de faille touche sa face avant, puis s'amarre ({@link fr.luc.therift.navigation.jump.ConnectorDocking}).
 * Clic droit : reglages de l'ancre (pour detacher un vaisseau, clic droit sur son connecteur). Sa fiche n'est effacee
 * que si un joueur la casse ({@link fr.luc.therift.navigation.anchor.AnchorProtection}) : a l'assemblage d'un vaisseau,
 * Sable retire le bloc du monde et le repose dans le plot avec le meme identifiant.
 */
public class ConnectorAnchorBlock extends RiftConnectorBlock {

    public static final MapCodec<ConnectorAnchorBlock> CODEC = simpleCodec(ConnectorAnchorBlock::new);

    public ConnectorAnchorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConnectorAnchorBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        DimensionalAnchorBlock.placed(level, pos, placer, stack);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        return DimensionalAnchorBlock.engrave(stack, level, pos, player, hand);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return DimensionalAnchorBlock.interact(level, pos, player);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.therift.connector_anchor.hint").withStyle(ChatFormatting.GRAY));
    }
}

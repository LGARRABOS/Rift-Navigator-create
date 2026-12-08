package fr.luc.riftnavigator.content;

import com.simibubi.create.content.equipment.wrench.WrenchItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Generateur de faille, un par vaisseau : le « moteur » du saut.
 * <ul>
 *     <li>Clic droit : logements des cellules d'energie et etat de la charge.</li>
 *     <li>Cle de Create : change l'axe (comme un arbre) ; accroupi, ramasse le bloc.</li>
 *     <li>Bloc cinetique de Create : un arbre entre par les deux faces de son axe. Pendant la charge, il emet un
 *     signal redstone de force 15 (pour liberer des volants d'inertie, par exemple).</li>
 * </ul>
 */
public class RiftGeneratorBlock extends RotatedPillarKineticBlock implements IBE<RiftGeneratorBlockEntity> {

    /** Cles des autres mods (tag commun). */
    public static final TagKey<Item> WRENCHES =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "tools/wrench"));

    /** Vrai pendant la charge : le modele change (voir le blockstate). */
    public static final BooleanProperty CHARGING = BooleanProperty.create("charging");

    public RiftGeneratorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(CHARGING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CHARGING);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(AXIS);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    @Override
    public Class<RiftGeneratorBlockEntity> getBlockEntityClass() {
        return RiftGeneratorBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends RiftGeneratorBlockEntity> getBlockEntityType() {
        return RiftContent.GENERATOR_BE.get();
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof RiftGeneratorBlockEntity be && be.isCharging() ? 15 : 0;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        // La cle de Create tourne le generateur (axe de l'arbre) : on laisse l'objet agir.
        if (stack.getItem() instanceof WrenchItem || stack.is(WRENCHES)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(RiftContent.ANCHOR_KEY.get()) && AnchorKeyItem.data(stack) != null) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.riftnavigator.generator.use_console")
                        .withStyle(ChatFormatting.GRAY), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof RiftGeneratorBlockEntity be) {
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, p) -> new GeneratorMenu(id, inventory, be),
                    Component.translatable("gui.riftnavigator.generator.title")), buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof RiftGeneratorBlockEntity be) {
            for (int i = 0; i < be.cells().getSlots(); i++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), be.cells().getStackInSlot(i));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.riftnavigator.rift_generator.hint").withStyle(ChatFormatting.GRAY));
    }
}

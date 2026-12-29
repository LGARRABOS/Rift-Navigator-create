package fr.luc.therift.navigation.content;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import fr.luc.therift.navigation.anchor.AnchorKeyData;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import fr.luc.therift.navigation.network.ServerViews;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * Console de navigation, une par vaisseau : le poste de pilotage du saut.
 * <ul>
 *     <li>Clic droit : ecran de navigation (ancres connues, distance, cout, charge, saut).</li>
 *     <li>Clic droit avec une cle gravee : la console apprend l'ancre ; la cle reste en main.</li>
 * </ul>
 * L'energie vient du generateur de faille du meme vaisseau (rotation et cellules), qui peut etre ailleurs a bord.
 */
public class RiftConsoleBlock extends BaseEntityBlock implements IWrenchable {

    public static final MapCodec<RiftConsoleBlock> CODEC = simpleCodec(RiftConsoleBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    /** Forme du modele (socle, corps, joues en escalier vers l'arriere), face au nord puis tournee. */
    private static final Map<Direction, VoxelShape> SHAPES = BlockShapes.rotations(
            new double[]{0, 0, 0, 16, 3, 16},
            new double[]{0, 3, 1, 16, 10, 15},
            new double[]{0, 10, 5, 16, 12, 15},
            new double[]{0, 12, 10, 16, 14, 15});

    public RiftConsoleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                  CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RiftConsoleBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof RiftConsoleBlockEntity be) {
            be.setOwner(player.getUUID(), player.getGameProfile().getName());
        }
    }

    /** Cle de Create : quart de tour horizontal, quelle que soit la face cliquee (la console reste a plat). */
    @Override
    public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
        return originalState.setValue(FACING, originalState.getValue(FACING).getClockWise());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof WrenchItem || stack.is(RiftGeneratorBlock.WRENCHES)) {
            // La cle de Create tourne la console (IWrenchable) au lieu d'ouvrir l'ecran.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        final AnchorKeyData key = stack.is(RiftContent.ANCHOR_KEY.get()) ? AnchorKeyItem.data(stack) : null;
        if (key == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel) || !(level.getBlockEntity(pos) instanceof RiftConsoleBlockEntity be)) {
            return ItemInteractionResult.FAIL;
        }
        final AnchorRegistry registry = AnchorRegistry.get(serverLevel.getServer());
        final AnchorRecord record = registry.get(key.anchor());
        if (record == null) {
            player.displayClientMessage(Component.translatable("message.therift.console.key_dead", key.name())
                    .withStyle(ChatFormatting.RED), true);
            return ItemInteractionResult.FAIL;
        }
        final boolean added = be.learn(record.id);
        if (player instanceof ServerPlayer pilot) {
            fr.luc.therift.dimension.progress.Milestones.award(pilot, "navigation/route");
        }
        // L'ancre note le vaisseau, pour que son proprietaire puisse l'autoriser en mode prive.
        record.knownShips.put(be.shipId(), be.shipName() + " (" + be.shipCode() + ")");
        registry.setDirty();
        final net.minecraft.world.phys.Vec3 at = dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(level,
                net.minecraft.world.phys.Vec3.atCenterOf(pos));
        level.playSound(null, at.x, at.y, at.z, RiftSounds.CONSOLE_LEARN.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        player.displayClientMessage(Component.translatable(added
                        ? "message.therift.console.learned" : "message.therift.console.already_known",
                record.name, record.code).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof RiftConsoleBlockEntity be) {
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ConsoleMenu(id, inventory, be),
                    Component.translatable("gui.therift.console.title")), buf -> buf.writeBlockPos(pos));
            ServerViews.sendConsole(serverPlayer, be);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.therift.rift_console.hint").withStyle(ChatFormatting.GRAY));
    }
}

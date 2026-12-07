package fr.luc.riftnavigator.content;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * Emetteur de faille : pose a la proue, face vers l'avant. Il fixe le point et l'axe d'ouverture de la faille
 * (utilises au jalon 3) ; pour l'instant le generateur exige seulement sa presence sur le meme vaisseau.
 * La face avant regarde dans la direction ou regarde le joueur qui le pose. La cle de Create le tourne : clic sur
 * une face laterale, rotation autour de cet axe (comme les blocs de Create) ; clic sur l'avant ou l'arriere,
 * demi-tour.
 */
public class RiftEmitterBlock extends BaseEntityBlock implements IWrenchable {

    public static final MapCodec<RiftEmitterBlock> CODEC = simpleCodec(RiftEmitterBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    /** Forme du modele (plaque arriere, corps et ailettes, anneau avant), face au nord puis tournee. */
    private static final Map<Direction, VoxelShape> SHAPES = BlockShapes.rotations(
            new double[]{0, 0, 12, 16, 16, 16},
            new double[]{1, 1, 5, 15, 15, 12},
            new double[]{2, 2, 2, 14, 14, 5});

    public RiftEmitterBlock(Properties properties) {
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
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection());
    }

    @Override
    public BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
        final Direction facing = originalState.getValue(FACING);
        if (facing.getAxis() == targetedFace.getAxis()) {
            return originalState.setValue(FACING, facing.getOpposite());
        }
        return IWrenchable.super.getRotatedBlockState(originalState, targetedFace);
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RiftEmitterBlockEntity(pos, state);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.riftnavigator.rift_emitter.hint").withStyle(ChatFormatting.GRAY));
    }
}

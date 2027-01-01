package team.useless.therift.navigation.content;

import team.useless.therift.dimension.content.RiftCellItem;
import team.useless.therift.dimension.content.CrystalContent;

import com.simibubi.create.content.equipment.wrench.WrenchItem;
import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Cell charger: Create kinetic machine (horizontal shaft going through). A cell placed on top fills up by consuming
 * rift dust and rotation. Right click with a cell or dust to put them in, empty hand to take the cell back. Hoppers and
 * belts: see {@link CellChargerBlockEntity#automation()}.
 */
public class CellChargerBlock extends HorizontalAxisKineticBlock implements IBE<CellChargerBlockEntity> {

    /**
     * Shape of the model (model thread), drawn on the X axis: plates at the ends, body, tray, collar of the slot and
     * electrodes. The Z axis corresponds to the blockstate turned by y 90 (EAST entry of {@link
     * BlockShapes#rotations}).
     */
    private static final java.util.Map<Direction, net.minecraft.world.phys.shapes.VoxelShape> SHAPES =
            BlockShapes.rotations(
                    new double[]{0, 0, 0, 3, 13, 16},
                    new double[]{13, 0, 0, 16, 13, 16},
                    new double[]{3, 0, 1, 13, 11, 15},
                    new double[]{2, 11, 2, 14, 12, 14},
                    new double[]{5, 12, 5, 11, 14, 11},
                    new double[]{2.5, 12, 7, 4.5, 16, 9},
                    new double[]{11.5, 12, 7, 13.5, 16, 9});

    public CellChargerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_AXIS);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(HORIZONTAL_AXIS);
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
            net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.phys.shapes.CollisionContext context) {
        return SHAPES.get(state.getValue(HORIZONTAL_AXIS) == Direction.Axis.X ? Direction.NORTH : Direction.EAST);
    }

    @Override
    public Class<CellChargerBlockEntity> getBlockEntityClass() {
        return CellChargerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CellChargerBlockEntity> getBlockEntityType() {
        return RiftContent.CELL_CHARGER_BE.get();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof WrenchItem || stack.is(RiftGeneratorBlock.WRENCHES)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level.getBlockEntity(pos) instanceof CellChargerBlockEntity be)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.getItem() instanceof RiftCellItem) {
            if (!be.inventory().getStackInSlot(CellChargerBlockEntity.CELL_SLOT).isEmpty()) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                be.inventory().setStackInSlot(CellChargerBlockEntity.CELL_SLOT, stack.split(1));
                be.notifyUpdate();
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(CrystalContent.RIFT_DUST.get())) {
            if (!level.isClientSide) {
                final ItemStack rest = be.inventory().insertItem(CellChargerBlockEntity.DUST_SLOT, stack.copy(), false);
                stack.setCount(rest.getCount());
                be.notifyUpdate();
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CellChargerBlockEntity be)) {
            return InteractionResult.PASS;
        }
        final ItemStack cell = be.inventory().getStackInSlot(CellChargerBlockEntity.CELL_SLOT);
        if (cell.isEmpty()) {
            if (!level.isClientSide) {
                player.displayClientMessage(be.statusLine(), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            player.getInventory().placeItemBackInInventory(cell.copy());
            be.inventory().setStackInSlot(CellChargerBlockEntity.CELL_SLOT, ItemStack.EMPTY);
            be.notifyUpdate();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CellChargerBlockEntity be) {
            for (int i = 0; i < be.inventory().getSlots(); i++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), be.inventory().getStackInSlot(i));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Comparator: fill level of the cell in place (0 without a cell). */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CellChargerBlockEntity be ? be.comparatorSignal() : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.therift.cell_charger.hint").withStyle(ChatFormatting.GRAY));
    }
}

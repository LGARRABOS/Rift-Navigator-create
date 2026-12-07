package fr.luc.riftnavigator.content;

import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Palier de volant d'inertie : un arbre le traverse le long de son axe ; les masses se posent autour, dans le plan
 * perpendiculaire. Un signal redstone le fait restituer l'energie stockee ; un comparateur lit son remplissage.
 */
public class FlywheelBearingBlock extends RotatedPillarKineticBlock implements IBE<FlywheelBearingBlockEntity> {

    public FlywheelBearingBlock(Properties properties) {
        super(properties);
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
    public Class<FlywheelBearingBlockEntity> getBlockEntityClass() {
        return FlywheelBearingBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FlywheelBearingBlockEntity> getBlockEntityType() {
        return RiftContent.FLYWHEEL_BEARING_BE.get();
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
                                   boolean isMoving) {
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FlywheelBearingBlockEntity be) {
            be.refreshSoon();
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FlywheelBearingBlockEntity be ? be.comparatorSignal() : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.riftnavigator.flywheel_bearing.hint").withStyle(ChatFormatting.GRAY));
    }
}

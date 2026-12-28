package fr.luc.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Varech geant des mers des recifs : tige, bulbe lumineux un bloc sur cinq, pointe. Il ne vit que dans l'eau de faille. */
public class GiantKelpBlock extends ReefPlantBlock {
    public enum Part implements StringRepresentable {
        STEM, BULB, TIP;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final MapCodec<GiantKelpBlock> CODEC = simpleCodec(GiantKelpBlock::new);

    public GiantKelpBlock(Properties properties) {
        super(properties, BiomePlantBlock.GRASS);
        registerDefaultState(defaultBlockState().setValue(PART, Part.TIP).setValue(SUBMERGED, true));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PART);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(this) || super.mayPlaceOn(state, level, pos);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return isSource(context.getLevel().getFluidState(context.getClickedPos())) ? defaultBlockState() : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return state.getValue(SUBMERGED) && super.canSurvive(state, level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos,
                                     BlockPos neighborPos) {
        final BlockState next = super.updateShape(state, direction, neighbor, level, pos, neighborPos);
        if (!next.is(this) || direction != Direction.UP) {
            return next;
        }
        if (!neighbor.is(this)) {
            return next.setValue(PART, Part.TIP);
        }
        return next.getValue(PART) != Part.TIP ? next : next.setValue(PART, Math.floorMod(pos.getY(), 5) == 0 ? Part.BULB : Part.STEM);
    }

    @Override
    protected boolean driesOut() {
        return false;
    }
}

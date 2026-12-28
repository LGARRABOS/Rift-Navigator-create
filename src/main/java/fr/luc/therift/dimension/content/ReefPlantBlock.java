package fr.luc.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Corail, anemone ou eponge des recifs, sur terre ou dans l'eau de faille. La propriete {@code waterlogged} de Minecraft ne
 * contient que son eau bleue : {@link #SUBMERGED} contient l'eau de faille.
 */
public class ReefPlantBlock extends BushBlock implements LiquidBlockContainer, BucketPickup {
    public static final BooleanProperty SUBMERGED = BooleanProperty.create("submerged");
    public static final MapCodec<ReefPlantBlock> CODEC = simpleCodec(p -> new ReefPlantBlock(p, BiomePlantBlock.GRASS));

    private final VoxelShape shape;

    public ReefPlantBlock(Properties properties, VoxelShape shape) {
        super(properties);
        this.shape = shape;
        registerDefaultState(defaultBlockState().setValue(SUBMERGED, false));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SUBMERGED);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.isFaceSturdy(level, pos, Direction.UP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    static boolean isSource(FluidState fluid) {
        return fluid.is(TerrainContent.RIFT_WATER.get());
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(SUBMERGED, isSource(context.getLevel().getFluidState(context.getClickedPos())));
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(SUBMERGED) ? TerrainContent.RIFT_WATER.get().getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos,
                                     BlockPos neighborPos) {
        final boolean wet = state.getValue(SUBMERGED);
        if (!canSurvive(state, level, pos)) {
            return wet ? TerrainContent.RIFT_WATER_BLOCK.get().defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }
        if (wet) {
            level.scheduleTick(pos, TerrainContent.RIFT_WATER.get(), TerrainContent.RIFT_WATER.get().getTickDelay(level));
        }
        return state;
    }

    @Override
    protected boolean canBeReplaced(BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return !state.getValue(SUBMERGED) && fluid == TerrainContent.RIFT_WATER.get();
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        if (state.getValue(SUBMERGED) || !isSource(fluid)) {
            return false;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, state.setValue(SUBMERGED, true), 3);
            level.scheduleTick(pos, fluid.getType(), fluid.getType().getTickDelay(level));
        }
        return true;
    }

    @Override
    public ItemStack pickupBlock(@Nullable Player player, LevelAccessor level, BlockPos pos, BlockState state) {
        if (!state.getValue(SUBMERGED) || !driesOut()) {
            return ItemStack.EMPTY;
        }
        level.setBlock(pos, state.setValue(SUBMERGED, false), 3);
        return new ItemStack(TerrainContent.RIFT_WATER_BUCKET.get());
    }

    /** Peut-on lui retirer son eau au seau ? */
    protected boolean driesOut() {
        return true;
    }

    @Override
    public Optional<SoundEvent> getPickupSound() {
        return Optional.of(SoundEvents.BUCKET_FILL);
    }
}

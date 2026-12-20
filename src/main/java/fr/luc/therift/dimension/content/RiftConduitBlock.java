package fr.luc.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import fr.luc.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * Conduit d'energie de faille (niveaux 1 a 3, plus epais a chaque niveau) : se relie comme un cable aux conduits voisins
 * et aux machines du tag {@code therift:rift_machine}. Le transport d'energie viendra avec le Rift Create.
 */
public class RiftConduitBlock extends PipeBlock {
    public static final TagKey<Block> MACHINES = TagKey.create(Registries.BLOCK, TheRift.id("rift_machine"));
    private final float apothem;

    public RiftConduitBlock(float apothem, Properties properties) {
        super(apothem, properties);
        this.apothem = apothem;
        BlockState state = stateDefinition.any();
        for (Direction d : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(d), false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return simpleCodec(p -> new RiftConduitBlock(apothem, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    private static boolean connects(BlockState neighbour) {
        return neighbour.getBlock() instanceof RiftConduitBlock || neighbour.is(MACHINES);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockGetter level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState();
        for (Direction d : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(d), connects(level.getBlockState(pos.relative(d))));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        return state.setValue(PROPERTY_BY_DIRECTION.get(direction), connects(neighbour));
    }
}

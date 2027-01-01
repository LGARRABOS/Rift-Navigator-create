package team.useless.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.dimension.machine.RiftNetworks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * Rift energy conduit (levels 1 to 3, thicker at each level): connects like a cable to neighbouring conduits and to
 * machines of the tag {@code therift:rift_machine}. The throughput of a network is that of its weakest conduit ({@link
 * RiftNetworks}).
 */
public class RiftConduitBlock extends PipeBlock {
    public static final TagKey<Block> MACHINES = TagKey.create(Registries.BLOCK, TheRift.id("rift_machine"));
    private final int tier;

    public RiftConduitBlock(int tier, Properties properties) {
        super((2 + tier) / 16f, properties);
        this.tier = tier;
        BlockState state = stateDefinition.any();
        for (Direction d : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(d), false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return simpleCodec(p -> new RiftConduitBlock(tier, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    /** Throughput in mCU per tick. */
    public int rate() {
        return DimensionConfig.conduitRate(tier);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (!oldState.is(this)) {
            RiftNetworks.changed(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(this)) {
            RiftNetworks.changed(level, pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (DimensionConfig.SPEC.isLoaded()) {
            tooltip.add(Component.translatable("machine.therift.conduit.rate", rate() / 50f).withStyle(ChatFormatting.GRAY));
        }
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

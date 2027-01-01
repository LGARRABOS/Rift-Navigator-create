package team.useless.therift.dimension.abyss;

import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Nerve socket of the factory: the client draws on it a creature asleep, more or less finished. It is only a picture, no creature exists. All
 * is in the block state, so a plan of blocks is enough to place it.
 */
public final class SpecimenBlock extends BaseEntityBlock {
    public static final MapCodec<SpecimenBlock> CODEC = simpleCodec(SpecimenBlock::new);

    /** What grows here, its size and how far above the socket it floats. {@code id} empty = an explorer, with the face of whoever looks. */
    public enum Creature implements StringRepresentable {
        CRAB("moss_crab", 2.1f, 2.6f), URCHIN("rolling_urchin", 2.4f, 2.4f), GOLEM("bark_golem", 2.9f, 1.3f), SENTINEL("petrified_sentinel", 2.2f, 0.7f),
        HERMIT("reef_hermit", 1.35f, 0), GUARDIAN("sylvan_guardian", 1.35f, 0), EXPLORER("", 2.6f, 2.2f),
        /** No such creature in the game yet: only its model is drawn. */
        QUEEN("shard_queen", 1.7f, 0.6f);

        public final String id;
        public final float size;
        public final float lift;

        Creature(String id, float size, float lift) {
            this.id = id;
            this.size = size;
            this.lift = lift;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Creature> CREATURE = EnumProperty.create("creature", Creature.class);
    /** 0 = a small knot of nerves, 1 = bones, 2 = flesh, 3 = finished. */
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    public SpecimenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CREATURE, Creature.EXPLORER).setValue(STAGE, 3).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CREATURE, STAGE, FACING);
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
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected MapCodec<SpecimenBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Socket(pos, state);
    }

    /** Nothing saved: it only gives the client something to draw on. */
    public static final class Socket extends BlockEntity {
        /** Client only: what is drawn, made once. */
        @Nullable
        public Object shown;
        @Nullable
        public Creature shownAs;

        public Socket(BlockPos pos, BlockState state) {
            super(team.useless.therift.dimension.content.AbyssDungeonContent.SOCKET_BE.get(), pos, state);
        }

        public AABB seen() {
            return new AABB(worldPosition).inflate(8, 0, 8).expandTowards(0, 15, 0);
        }
    }
}

package team.useless.therift.dimension.town;

import com.mojang.serialization.MapCodec;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.village.QuarterServices;
import team.useless.therift.dimension.world.RiftWorld;
import team.useless.therift.dimension.world.RiftWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Town management table, in the airship: a click opens the screen, a click with something for the reserve deposits it. The game places it when Varga
 * returns, against a free wall of the refuge, then in the council room as soon as it is ready, so also in an already explored world.
 */
public final class TownDesk extends HorizontalDirectionalBlock implements EntityBlock {
    /** True: a cell of the large council table, and the relief town is drawn on it. */
    public static final BooleanProperty COUNCIL = BooleanProperty.create("council");
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 15, 16);
    private static final int SEARCH = 8;

    public TownDesk(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COUNCIL, false));
    }

    @Override
    protected MapCodec<TownDesk> codec() {
        return simpleCodec(TownDesk::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COUNCIL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(COUNCIL) ? TownTable.SHAPE : SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TownDeskEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer user && !user.isSpectator() && RiftWorld.isRift(level)) {
            use(user, pos, stack);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    static void use(ServerPlayer player, BlockPos pos, ItemStack stack) {
        if (!store(player, pos, stack)) {
            TownView.open(player);
        }
    }

    /** True: what the player was holding went to the reserve. */
    static boolean store(ServerPlayer player, BlockPos pos, ItemStack stack) {
        final TownData data = TownData.get(player.serverLevel());
        if (!data.isAwake()) {
            return false;
        }
        for (Resource resource : Resource.values()) {
            final double paid = Town.deposit(data, resource, stack);
            if (paid > 0) {
                NoticePayload.show(player, "town_stored_" + resource.id(), Math.max(1, Math.round(paid)));
                player.level().playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 1, 0.8f);
                return true;
            }
            if (resource.worth(stack) > 0) {
                NoticePayload.show(player, "town_store_full", Component.translatable("town.therift.screen." + resource.id()));
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ its place

    @Nullable
    static BlockPos place(ServerLevel level) {
        return Placed.get(level).pos;
    }

    /** Places it, or puts it back if it is missing. */
    static void keep(ServerLevel level) {
        final BlockPos center = RiftWorldData.get(level).marker(TheRift.MOD_ID + ":village_spawn").orElse(null);
        if (center == null || !RiftWorld.settled(level, center.getX() >> 4, center.getZ() >> 4) || !QuarterServices.built(level)) {
            return;
        }
        final Placed placed = Placed.get(level);
        final TownPlan.Hall hall = TownPlan.hall(TownData.get(level).site(TownPlan.AIRSHIP).shown);
        if (hall != null && !hall.desk().pos().equals(placed.pos) && RiftWorld.settled(level, hall.desk().pos().getX() >> 4, hall.desk().pos().getZ() >> 4)
                && level.getBlockState(hall.desk().pos()).canBeReplaced()) {
            remove(level);
            put(level, placed, hall.desk().pos(), hall.desk().facing());
        }
        if (placed.pos != null && RiftWorld.here(level, placed.pos)) {
            final BlockState now = level.getBlockState(placed.pos);
            if (now.is(TownContent.DESK.get())) {
                final BlockState wanted = now.setValue(COUNCIL, hall != null && hall.desk().pos().equals(placed.pos) && level.getBlockState(placed.pos.relative(now.getValue(FACING).getOpposite())).is(TownContent.TABLE.get()));
                if (now != wanted) {
                    level.setBlock(placed.pos, wanted, Block.UPDATE_ALL);
                }
                if (level.getBlockEntity(placed.pos) instanceof TownDeskEntity table) {
                    table.show(TownData.get(level));
                }
                return;
            }
            if (!now.canBeReplaced()) {
                return;
            }
        } else if (placed.pos != null) {
            return;
        }
        final BlockPos at = BlockPos.findClosestMatch(center, SEARCH, 1, p -> p.distManhattan(center) > 2 && wall(level, p) != null).map(BlockPos::immutable).orElse(null);
        final Direction back = at == null ? null : wall(level, at);
        if (back == null) {
            return;
        }
        put(level, placed, at, back.getOpposite());
    }

    private static void put(ServerLevel level, Placed placed, BlockPos at, Direction facing) {
        level.setBlock(at, TownContent.DESK.get().defaultBlockState().setValue(FACING, facing), Block.UPDATE_ALL);
        placed.pos = at;
        placed.setDirty();
        TheRift.LOGGER.info("Table de la ville posee en {}", at.toShortString());
    }

    static void remove(ServerLevel level) {
        final Placed placed = Placed.get(level);
        if (placed.pos == null || !RiftWorld.here(level, placed.pos)) {
            // reset far from the village: it will go when a player approaches
            return;
        }
        if (level.getBlockState(placed.pos).is(TownContent.DESK.get())) {
            level.removeBlock(placed.pos, false);
        }
        placed.pos = null;
        placed.setDirty();
    }

    /** Wall to set it against: two empty cells, solid ground, and room to stand in front. */
    @Nullable
    private static Direction wall(ServerLevel level, BlockPos pos) {
        if (!RiftWorld.here(level, pos) || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above()) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
            return null;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            final BlockPos behind = pos.relative(side), front = pos.relative(side.getOpposite());
            if (level.getBlockState(behind).isCollisionShapeFullBlock(level, behind) && Route.standable(level, front) && Route.standable(level, front.relative(side.getOpposite()))
                    && (Route.standable(level, pos.relative(side.getClockWise())) || Route.standable(level, pos.relative(side.getCounterClockWise())))) {
                return side;
            }
        }
        return null;
    }

    private static final class Placed extends SavedData {
        @Nullable
        private BlockPos pos;

        static Placed get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Placed::new, (tag, registries) -> {
                final Placed data = new Placed();
                data.pos = NbtUtils.readBlockPos(tag, "pos").orElse(null);
                return data;
            }, null), "therift_town_desk");
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            if (pos != null) {
                tag.put("pos", NbtUtils.writeBlockPos(pos));
            }
            return tag;
        }
    }
}

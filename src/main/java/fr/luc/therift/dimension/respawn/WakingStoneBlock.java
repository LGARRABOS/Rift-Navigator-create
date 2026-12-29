package fr.luc.therift.dimension.respawn;

import com.mojang.serialization.MapCodec;
import fr.luc.therift.dimension.content.WakingStoneContent;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Un clic en fait le point de reapparition du joueur ({@link WakingStones}). Le blockstate ne dessine que le socle. */
public final class WakingStoneBlock extends BaseEntityBlock {
    public static final MapCodec<WakingStoneBlock> CODEC = simpleCodec(WakingStoneBlock::new);
    /** Posee par le jeu : incassable, tout le monde doit pouvoir s'en servir. */
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    private static final int LIGHT = 13;
    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 3, 16, 2, 13), box(3, 0, 0, 13, 2, 16), box(1, 2, 1, 15, 16, 15), box(4, 16, 4, 12, 20, 12));

    public WakingStoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(NATURAL, false));
    }

    @Override
    protected MapCodec<WakingStoneBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NATURAL);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(NATURAL) ? 0 : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sleeper) {
            WakingStones.wake(sleeper.serverLevel(), pos, state, sleeper);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (placer instanceof ServerPlayer player && !WakingAtlas.useless(player.serverLevel(), pos)) {
            WakingAtlas.made(player.serverLevel(), pos, player, stack.has(DataComponents.CUSTOM_NAME) ? stack.getHoverName().getString() : "");
            WakingAtlas.learn(player, WakingAtlas.key(pos));
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (level instanceof ServerLevel server && !next.is(this) && !state.getValue(NATURAL)) {
            WakingAtlas.unmade(server, pos);
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public Optional<ServerPlayer.RespawnPosAngle> getRespawnPosition(BlockState state, EntityType<?> type, LevelReader level, BlockPos pos, float angle) {
        return RespawnAnchorBlock.findStandUpPosition(type, level, pos).map(at -> {
            final Vec3 to = Vec3.atBottomCenterOf(pos).subtract(at);
            return new ServerPlayer.RespawnPosAngle(at, (float) Mth.wrapDegrees(Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG - 90));
        });
    }

    // Eclaire seulement chez le joueur dont c'est la pierre : le serveur la voit toujours eteinte

    @Override
    public boolean hasDynamicLightEmission(BlockState state) {
        return true;
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return WakingStoneBlockEntity.isMine(level, pos) ? LIGHT : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WakingStoneBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? createTickerHelper(type, WakingStoneContent.STONE_BE.get(), WakingStoneBlockEntity::clientTick) : null;
    }
}

package team.useless.therift.dimension.invasion;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Graft of a captive biome. Planted during an attack, it is quickly torn out by hand; left too long, it takes the quarter. It then holds as long as
 * its chief is alive, then drains under the blows ({@link Siege}). Nothing but a player breaks it.
 */
public class GraftBlock extends Block {
    public enum Hold implements StringRepresentable {
        /** Has just been planted. */ YOUNG,
        /** The quarter is captured, the guards protect it. */ GUARDED,
        /** The quarter is captured, no guards left. */ BARE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Hold> HOLD = EnumProperty.create("hold", Hold.class);
    public static final EnumProperty<Attacker> KIND = EnumProperty.create("kind", Attacker.class, attacker -> !attacker.hunts());
    public static final MapCodec<GraftBlock> CODEC = simpleCodec(GraftBlock::new);
    /** Ticks to tear it out, whatever the tool. */
    private static final float YOUNG_TICKS = 50;
    private static final VoxelShape SMALL = Block.box(3, 0, 3, 13, 14, 13), LARGE = Block.box(1, 0, 1, 15, 16, 15);

    public GraftBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HOLD, Hold.YOUNG).setValue(KIND, Attacker.REEF));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HOLD, KIND);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HOLD) == Hold.YOUNG ? SMALL : LARGE;
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return switch (state.getValue(HOLD)) {
            case YOUNG -> 1 / YOUNG_TICKS;
            // captured: it drains under the blows (attack)
            case GUARDED, BARE -> 0;
        };
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer hitter && state.getValue(HOLD) != Hold.YOUNG) {
            Siege.hit(server, pos.immutable(), hitter, (float) Math.clamp(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 1, 12));
        }
    }

    /** An arrow does less than a blow. */
    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (level instanceof ServerLevel server && projectile.getOwner() instanceof ServerPlayer hitter && state.getValue(HOLD) != Hold.YOUNG) {
            Siege.hit(server, hit.getBlockPos().immutable(), hitter, 4);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        final BlockState out = super.playerWillDestroy(level, pos, state, player);
        if (level instanceof ServerLevel server) {
            Invasion.uprooted(server, pos.immutable());
        }
        return out;
    }
}

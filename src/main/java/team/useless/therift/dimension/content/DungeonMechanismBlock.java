package team.useless.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Dungeon mechanism: broken, repaired, powered ({@link team.useless.therift.dimension.dungeon.DungeonMechanismBlockEntity}).
 * Outside a dungeon, in creative, an empty-handed right click goes to the next state (to see all three states).
 */
public class DungeonMechanismBlock extends Block implements net.minecraft.world.level.block.EntityBlock {
    public static final MapCodec<DungeonMechanismBlock> CODEC = simpleCodec(DungeonMechanismBlock::new);

    public enum State implements StringRepresentable {
        BROKEN("broken"), REPAIRED("repaired"), POWERED("powered");

        private final String name;

        State(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<State> STATE = EnumProperty.create("state", State.class);

    public DungeonMechanismBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STATE, State.BROKEN));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STATE);
    }

    @Override
    public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new team.useless.therift.dimension.dungeon.DungeonMechanismBlockEntity(pos, state);
    }

    @Override
    public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
            Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, e) -> {
            if (e instanceof team.useless.therift.dimension.dungeon.DungeonMechanismBlockEntity mechanism) {
                mechanism.tick();
            }
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!player.getAbilities().instabuild) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            State next = State.values()[(state.getValue(STATE).ordinal() + 1) % State.values().length];
            level.setBlock(pos, state.setValue(STATE, next), Block.UPDATE_ALL);
            level.playSound(null, pos, next == State.POWERED ? SoundEvents.BEACON_POWER_SELECT
                    : SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6f, 1.2f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

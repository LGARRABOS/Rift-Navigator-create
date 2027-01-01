package team.useless.therift.dimension.bench;

import team.useless.therift.dimension.content.FurnitureBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Piece of furniture of the castaways where one works. */
public final class BenchBlock extends FurnitureBlock {
    private final Bench bench;

    public BenchBlock(Properties properties, VoxelShape north, Bench bench) {
        super(properties, north);
        this.bench = bench;
    }

    public Bench bench() {
        return bench;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BenchMenu(id, inventory, bench, pos), getName()), data -> {
                Bench.STREAM_CODEC.encode(data, bench);
                data.writeBlockPos(pos);
            });
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

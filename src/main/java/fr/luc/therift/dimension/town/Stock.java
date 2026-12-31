package fr.luc.therift.dimension.town;

import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Les piles de l'entrepot montent et baissent avec la vraie reserve de la ville, une a la fois. Un bloc de joueur est contourne. */
final class Stock {
    private Stock() {
    }

    static void tick(ServerLevel level, TownData data) {
        final List<BoundingBox> bays = TownPlan.stock();
        final TownData.Site site = data.site(Town.WAREHOUSE);
        for (int i = 0; i < Math.min(bays.size(), Resource.values().length); i++) {
            final BoundingBox bay = bays.get(i);
            if (!RiftWorld.settled(level, bay.minX() >> 4, bay.minZ() >> 4) || !RiftWorld.settled(level, bay.maxX() >> 4, bay.maxZ() >> 4)) {
                continue;
            }
            final List<BlockPos> cells = cells(bay);
            // le sol des cases doit deja etre pose
            final double part = site.shown < 1 ? 0 : Math.min(1, data.reserve[i] / Town.capacity(data));
            final int wanted = part <= 0 ? 0 : Math.max(data.reserve[i] >= 1 ? 1 : 0, (int) Math.floor(part * cells.size()));
            for (int n = 0; n < cells.size(); n++) {
                final BlockPos pos = cells.get(n);
                final BlockState now = level.getBlockState(pos);
                final boolean stocked = now.is(TownContent.STOCK.get());
                if (n < wanted && !stocked && now.canBeReplaced() && !taken(level, pos)) {
                    set(level, pos, TownContent.STOCK.get().defaultBlockState().setValue(StockBlock.KIND, i * StockBlock.LOOKS + look(pos)));
                    break;
                }
                if (n >= wanted && stocked) {
                    // la derniere posee part la premiere
                    for (int last = cells.size() - 1; last >= n; last--) {
                        if (level.getBlockState(cells.get(last)).is(TownContent.STOCK.get())) {
                            set(level, cells.get(last), Blocks.AIR.defaultBlockState());
                            break;
                        }
                    }
                    break;
                }
            }
        }
    }

    /** Aventure remise a neuf : tout part d'un coup la ou c'est charge, le reste a l'approche d'un joueur. */
    static void clear(ServerLevel level) {
        TownPlan.stock().forEach(bay -> cells(bay).stream().filter(p -> RiftWorld.here(level, p) && level.getBlockState(p).is(TownContent.STOCK.get()))
                .forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)));
    }

    /** Du fond vers l'allee et du bas vers le haut, en pente. */
    private static List<BlockPos> cells(BoundingBox bay) {
        final List<BlockPos> out = new ArrayList<>();
        BlockPos.betweenClosedStream(bay).map(BlockPos::immutable).forEach(out::add);
        out.sort(Comparator.<BlockPos>comparingDouble(p -> (p.getY() - bay.minY()) * 1.25 + (bay.maxZ() - p.getZ()) + (p.getY() == bay.minY() ? 0 : look(p.atY(0)) * 0.3)).thenComparing(p -> p));
        return out;
    }

    private static int look(BlockPos pos) {
        return Math.floorMod((pos.getX() * 7 + pos.getY() * 5 + pos.getZ() * 3) * 31 >> 2, StockBlock.LOOKS);
    }

    private static boolean taken(ServerLevel level, BlockPos pos) {
        return !level.isUnobstructed(null, net.minecraft.world.phys.shapes.Shapes.create(new net.minecraft.world.phys.AABB(pos)));
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.5f, 0.8f);
    }
}

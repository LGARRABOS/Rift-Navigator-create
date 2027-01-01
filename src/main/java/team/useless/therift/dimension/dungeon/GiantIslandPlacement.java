package team.useless.therift.dimension.dungeon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import team.useless.therift.dimension.world.GiantIslands;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Placement {@code therift:giant_island}: at the centre of the giant island of each cell of {@link GiantIslands#CELL}
 * blocks. It inherits Minecraft's random placement, the only one {@code /locate structure} can walk through in rings.
 */
public final class GiantIslandPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<GiantIslandPlacement> CODEC =
            com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(i -> i.group(Codec.INT.fieldOf("salt").forGetter(GiantIslandPlacement::saltValue),
                    Codec.BOOL.optionalFieldOf("reef_shore", false).forGetter(p -> p.reefShore)).apply(i, GiantIslandPlacement::new));
    private static final int CELL_CHUNKS = GiantIslands.CELL / 16;

    private final int saltValue;
    /** At the edge of the island, on the site of the reef dungeon, instead of the centre. */
    private final boolean reefShore;

    public GiantIslandPlacement(int salt, boolean reefShore) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0f, salt, Optional.empty(), CELL_CHUNKS, 1, RandomSpreadType.LINEAR);
        this.saltValue = salt;
        this.reefShore = reefShore;
    }

    private int saltValue() {
        return saltValue;
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
        return chunk(GiantIslands.cellX(x * 16), GiantIslands.cellZ(z * 16));
    }

    private ChunkPos chunk(int i, int j) {
        final GiantIslands.Island island = GiantIslands.inCell(i, j);
        final var site = reefShore ? team.useless.therift.dimension.reef.ReefSite.of(island) : null;
        if (site != null) {
            return site.chunk();
        }
        return island == null ? new ChunkPos(GiantIslands.corner(i, j)) : new ChunkPos(island.x() >> 4, island.z() >> 4);
    }

    /** The reef site, at the edge of the island, may fall in the neighbouring cell. */
    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        final int ci = GiantIslands.cellX(x * 16), cj = GiantIslands.cellZ(z * 16);
        for (int i = ci - 1; i <= ci + 1; i++) {
            for (int j = cj - 1; j <= cj + 1; j++) {
                final ChunkPos at = chunk(i, j);
                if (at.x == x && at.z == z) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public StructurePlacementType<?> type() {
        return RiftWorld.GIANT_ISLAND_PLACEMENT.get();
    }
}

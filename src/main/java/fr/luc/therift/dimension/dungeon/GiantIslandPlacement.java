package fr.luc.therift.dimension.dungeon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import fr.luc.therift.dimension.world.GiantIslands;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Placement {@code therift:giant_island} : au centre de l'ile geante de chaque case de {@link GiantIslands#CELL} blocs. Il
 * herite du placement aleatoire de Minecraft, le seul que {@code /locate structure} sache parcourir avec les anneaux.
 */
public final class GiantIslandPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<GiantIslandPlacement> CODEC =
            com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(i -> i.group(Codec.INT.fieldOf("salt").forGetter(GiantIslandPlacement::saltValue),
                    Codec.BOOL.optionalFieldOf("reef_shore", false).forGetter(p -> p.reefShore)).apply(i, GiantIslandPlacement::new));
    private static final int CELL_CHUNKS = GiantIslands.CELL / 16;

    private final int saltValue;
    /** Au bord de l'ile, sur le site du donjon des recifs, au lieu du centre. */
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
        final var site = reefShore ? fr.luc.therift.dimension.reef.ReefSite.of(island) : null;
        if (site != null) {
            return site.chunk();
        }
        return island == null ? new ChunkPos(GiantIslands.corner(i, j)) : new ChunkPos(island.x() >> 4, island.z() >> 4);
    }

    /** Le site des recifs, au bord de l'ile, peut tomber dans la case d'a cote. */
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

package fr.luc.therift.dimension.dungeon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import fr.luc.therift.dimension.world.GiantIslands;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Placement {@code therift:giant_island} : au centre de l'ile geante de chaque case de {@link GiantIslands#CELL} blocs. Il
 * herite du placement aleatoire de Minecraft, le seul que {@code /locate structure} sache parcourir avec les anneaux.
 */
public final class GiantIslandPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<GiantIslandPlacement> CODEC =
            Codec.INT.fieldOf("salt").xmap(GiantIslandPlacement::new, GiantIslandPlacement::saltValue);
    private static final int CELL_CHUNKS = GiantIslands.CELL / 16;

    private final int saltValue;

    public GiantIslandPlacement(int salt) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0f, salt, Optional.empty(), CELL_CHUNKS, 1, RandomSpreadType.LINEAR);
        this.saltValue = salt;
    }

    private int saltValue() {
        return saltValue;
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
        final int i = Math.floorDiv(x, CELL_CHUNKS), j = Math.floorDiv(z, CELL_CHUNKS);
        final GiantIslands.Island island = GiantIslands.inCell(i, j);
        return island == null ? new ChunkPos(i * CELL_CHUNKS, j * CELL_CHUNKS) : new ChunkPos(island.x() >> 4, island.z() >> 4);
    }

    @Override
    public StructurePlacementType<?> type() {
        return RiftWorld.GIANT_ISLAND_PLACEMENT.get();
    }
}

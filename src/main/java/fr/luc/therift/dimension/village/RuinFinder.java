package fr.luc.therift.dimension.village;

import fr.luc.therift.TheRift;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Ruine la plus proche que personne n'a vue. Meme calcul que la generation du monde, mais sans demander aucun troncon et hors du fil du serveur :
 * {@code findNearestMapStructure} le figerait. Seulement les iles ordinaires et les recifs, ouverts a tous.
 */
final class RuinFinder {
    private static final String[] SETS = {"ruins_isles", "ruins_reefs"};
    private static final int REACH = 2000, NEAREST = 180;

    private record Spot(ChunkPos chunk, StructureSet set) {
    }

    private RuinFinder() {
    }

    /** Troncon de la ruine, ou {@link ServiceData#NEVER}. */
    static CompletableFuture<Long> search(ServerLevel level, BlockPos from, Set<Long> found) {
        final Set<Long> known = Set.copyOf(found);
        final var sets = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        final List<StructureSet> wanted = new ArrayList<>();
        for (String name : SETS) {
            sets.getOptional(TheRift.id(name)).ifPresent(wanted::add);
        }
        return CompletableFuture.supplyAsync(() -> nearest(level, from, known, wanted), Util.backgroundExecutor());
    }

    private static long nearest(ServerLevel level, BlockPos from, Set<Long> known, List<StructureSet> sets) {
        final ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        final List<Spot> spots = new ArrayList<>();
        for (StructureSet set : sets) {
            if (!(set.placement() instanceof RandomSpreadStructurePlacement placement)) {
                continue;
            }
            final int cell = placement.spacing(), cells = REACH / 16 / cell;
            for (int i = -cells; i <= cells; i++) {
                for (int j = -cells; j <= cells; j++) {
                    final ChunkPos chunk = placement.getPotentialStructureChunk(state.getLevelSeed(), (from.getX() >> 4) + i * cell, (from.getZ() >> 4) + j * cell);
                    if (flat(chunk, from) > NEAREST && !known.contains(chunk.toLong())) {
                        spots.add(new Spot(chunk, set));
                    }
                }
            }
        }
        spots.sort(Comparator.comparingDouble(spot -> flat(spot.chunk, from)));
        for (Spot spot : spots) {
            if (stands(level, state, spot)) {
                return spot.chunk.toLong();
            }
        }
        return ServiceData.NEVER;
    }

    static double flat(ChunkPos chunk, BlockPos from) {
        return Math.hypot(chunk.getMiddleBlockX() - from.getX(), chunk.getMiddleBlockZ() - from.getZ());
    }

    private static boolean stands(ServerLevel level, ChunkGeneratorStructureState state, Spot spot) {
        final ChunkGenerator generator = level.getChunkSource().getGenerator();
        for (StructureSet.StructureSelectionEntry entry : spot.set.structures()) {
            final var structure = entry.structure().value();
            if (structure.generate(level.registryAccess(), generator, generator.getBiomeSource(), state.randomState(), level.getStructureManager(),
                    state.getLevelSeed(), spot.chunk, 0, level, structure.biomes()::contains).isValid()) {
                return true;
            }
        }
        return false;
    }
}

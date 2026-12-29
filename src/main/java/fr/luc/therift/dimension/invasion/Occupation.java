package fr.luc.therift.dimension.invasion;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.village.Quarter;
import fr.luc.therift.dimension.world.CrashIsland;
import fr.luc.therift.dimension.world.RiftWorld;
import fr.luc.therift.mixin.StructureTemplateAccessor;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Le decor d'un quartier pris : le biome de l'attaquant gagne le sol et les murs depuis la greffe, et repart de la meme facon. Il ne remplace que les
 * blocs restes tels que l'ile les a poses : rien de ce qu'un joueur a bati ou mis dans un coffre n'est touche.
 */
final class Occupation {
    private static final int TAKEN_PER_TICK = 6, FREED_PER_TICK = 16;
    /** Ni mise a jour des voisins : une fleur ou une torche d'a cote tomberait. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private record Change(BlockPos pos, BlockState state) {
    }

    /** Quartiers dont le decor change en ce moment ; pas sauvegarde : une prise coupee par un arret reste incomplete, sans dommage. */
    private static final Map<String, Deque<Change>> GROWING = new HashMap<>();
    private static final Map<String, CompletableFuture<Map<BlockPos, BlockState>>> READING = new HashMap<>();

    private Occupation() {
    }

    static void clear() {
        GROWING.clear();
        READING.clear();
    }

    /** Lit d'avance les tuiles du quartier, hors du fil du serveur (une demi-seconde par tuile). */
    static void prepare(ServerLevel level, Quarter quarter) {
        final StructureTemplateManager manager = level.getStructureManager();
        READING.computeIfAbsent(quarter.id(), id -> CompletableFuture.supplyAsync(() -> read(manager, quarter), Util.backgroundExecutor()));
    }

    private static Map<BlockPos, BlockState> read(StructureTemplateManager manager, Quarter quarter) {
        final Map<BlockPos, BlockState> out = new HashMap<>();
        final BoundingBox box = quarter.box();
        final BlockPos origin = RiftWorld.ISLAND_ORIGIN;
        for (int i = (box.minX() - origin.getX()) / CrashIsland.TILE; i <= (box.maxX() - origin.getX()) / CrashIsland.TILE; i++) {
            for (int j = (box.minZ() - origin.getZ()) / CrashIsland.TILE; j <= (box.maxZ() - origin.getZ()) / CrashIsland.TILE; j++) {
                final StructureTemplate tile = CrashIsland.tileForGeneration(manager, i, j);
                if (tile == null) {
                    continue;
                }
                for (StructureTemplate.StructureBlockInfo block : ((StructureTemplateAccessor) tile).therift$palettes().getFirst().blocks()) {
                    final BlockPos pos = origin.offset(i * CrashIsland.TILE + block.pos().getX(), block.pos().getY(), j * CrashIsland.TILE + block.pos().getZ());
                    if (quarter.contains(pos)) {
                        out.put(pos, block.state());
                    }
                }
            }
        }
        return out;
    }

    /** Le decor commence a pousser des que les tuiles sont lues. */
    static void take(ServerLevel level, Quarter quarter, InvasionData.Hold hold) {
        prepare(level, quarter);
        GROWING.put(quarter.id(), new ArrayDeque<>());
    }

    static void tick(ServerLevel level, InvasionData data) {
        GROWING.entrySet().removeIf(e -> {
            final InvasionData.Hold hold = data.held.get(e.getKey());
            final Quarter quarter = Quarter.byId(e.getKey());
            return hold == null || hold.freed || quarter == null || grown(level, data, quarter, hold, e.getValue());
        });
        data.held.entrySet().removeIf(e -> e.getValue().freed && restored(level, data, e.getKey(), e.getValue()));
    }

    private static boolean grown(ServerLevel level, InvasionData data, Quarter quarter, InvasionData.Hold hold, Deque<Change> left) {
        final CompletableFuture<Map<BlockPos, BlockState>> reading = READING.get(quarter.id());
        if (reading != null) {
            if (!reading.isDone()) {
                return false;
            }
            READING.remove(quarter.id());
            if (reading.isCompletedExceptionally()) {
                TheRift.LOGGER.error("Tuiles du quartier {} illisibles : decor inchange", quarter.id(), reading.exceptionNow());
                return true;
            }
            left.addAll(plan(level, quarter, hold, reading.join()));
        }
        for (int i = 0; i < TAKEN_PER_TICK && !left.isEmpty(); i++) {
            final Change change = left.poll();
            if (!RiftWorld.here(level, change.pos)) {
                continue;
            }
            final BlockState now = level.getBlockState(change.pos);
            // une plante ne pousse que dans une case restee vide, sur un sol qui la porte
            if (change.state.isCollisionShapeFullBlock(level, change.pos) ? now.isAir() || level.getBlockEntity(change.pos) != null
                    : !now.isAir() || !change.state.canSurvive(level, change.pos)) {
                continue;
            }
            hold.originals.put(change.pos, now);
            level.setBlock(change.pos, change.state, QUIET);
            if (i == 0) {
                level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), change.pos.getX() + 0.5, change.pos.getY() + 0.9, change.pos.getZ() + 0.5, 4, 0.4, 0.3, 0.4, 0.02);
            }
        }
        data.setDirty();
        return left.isEmpty();
    }

    /** Ce qui pousse, du plus pres de la greffe au plus loin, en taches de moins en moins serrees. */
    private static List<Change> plan(ServerLevel level, Quarter quarter, InvasionData.Hold hold, Map<BlockPos, BlockState> tiles) {
        final RandomSource random = RandomSource.create(hold.graft.asLong());
        final double reach = Math.max(12, Math.max(quarter.box().getXSpan(), quarter.box().getZSpan()) * 0.6);
        final List<Change> out = new ArrayList<>();
        final net.minecraft.world.level.levelgen.synth.SimplexNoise noise = new net.minecraft.world.level.levelgen.synth.SimplexNoise(random);
        tiles.forEach((pos, state) -> {
            if (state.isAir() || !RiftWorld.here(level, pos) || level.getBlockState(pos) != state || state.hasBlockEntity()
                    || !state.canOcclude() || !state.isCollisionShapeFullBlock(level, pos)) {
                return;
            }
            final double far = Math.sqrt(pos.distSqr(hold.graft)) / reach;
            if (noise.getValue(pos.getX() / 5.0, pos.getY() / 5.0, pos.getZ() / 5.0) * 0.5 + 0.5 < 0.25 + far * 0.55) {
                return;
            }
            final BlockPos above = pos.above();
            final boolean floor = !level.getBlockState(above).canOcclude();
            if (floor) {
                out.add(new Change(pos, hold.attacker.ground(random)));
                if (random.nextInt(4) == 0 && level.getBlockState(above).isAir() && quarter.contains(above) && above.distManhattan(hold.graft) > 1) {
                    out.add(new Change(above, hold.attacker.plant(random)));
                }
                return;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                final BlockPos next = pos.relative(side);
                if (RiftWorld.here(level, next) && !level.getBlockState(next).canOcclude()) {
                    out.add(new Change(pos, hold.attacker.wall(random)));
                    return;
                }
            }
        });
        // le tri est stable : une plante reste derriere le sol qui la porte
        out.sort(Comparator.comparingDouble(change -> Math.floor(Math.sqrt(change.pos.distSqr(hold.graft)) / 2) + (change.state.canOcclude() ? 0 : 0.5)));
        return out;
    }

    /** Rend quelques blocs, du plus loin au plus pres ; vrai quand tout est rendu. */
    private static boolean restored(ServerLevel level, InvasionData data, String id, InvasionData.Hold hold) {
        int done = 0;
        while (!hold.originals.isEmpty() && done < FREED_PER_TICK) {
            final Map.Entry<BlockPos, BlockState> last = hold.originals.lastEntry();
            final BlockPos pos = last.getKey();
            if (!RiftWorld.here(level, pos)) {
                // personne ici : la suite attend
                return false;
            }
            hold.originals.pollLastEntry();
            final BlockState now = level.getBlockState(pos);
            if (Attacker.isGrowth(now) || now.isAir() && !last.getValue().isAir()) {
                level.setBlock(pos, last.getValue().isAir() ? Blocks.AIR.defaultBlockState() : last.getValue(), QUIET);
                if (done == 0) {
                    level.sendParticles(ParticleContent.TEMPLE_SPARK.get(), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 3, 0.4, 0.3, 0.4, 0.02);
                }
            }
            done++;
            data.setDirty();
        }
        if (hold.originals.isEmpty()) {
            TheRift.LOGGER.info("Quartier {} rendu au village", id);
            data.setDirty();
            return true;
        }
        return false;
    }
}

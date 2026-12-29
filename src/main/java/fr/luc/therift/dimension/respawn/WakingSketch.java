package fr.luc.therift.dimension.respawn;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.GiantIslands;
import fr.luc.therift.dimension.world.ReefTerrain;
import fr.luc.therift.dimension.world.RiftSeed;
import fr.luc.therift.dimension.world.RiftWorld;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.concurrent.CompletableFuture;
import java.util.zip.GZIPInputStream;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Ce qu'un explorateur avait deja dessine sur la carte des eveils (demande de Luc, 29 decembre 2026) : toute l'ile de depart et quelques endroits plus loin,
 * les vrais de ce monde. Montre a tous ceux qui ont la carte, sous ce qu'ils ont releve eux-memes ({@link WakingChart#send}). Que du terrain : aucune pierre
 * d'eveil, et rien des biomes fermes.
 * <p>
 * L'ile est la meme partout : elle vient d'un fichier ({@code tools/make_waking_chart.js}). Le reste se calcule une fois par monde, hors du fil du serveur,
 * d'apres le bruit du terrain, sans generer de tronçon.
 */
final class WakingSketch extends SavedData {
    private static final String CRASH = "/data/" + TheRift.MOD_ID + "/waking/crash_island.bin.gz";
    /** Tronçons dessines autour de la terre : le bord de la carte est ronge d'autant ({@code WakingChartArt.explored}). */
    private static final int MARGIN = 5;
    /** Endroits lointains sur des iles ordinaires, en plus de la cote du premier recif. */
    private static final int PLACES = 4, TRIES = 6;
    private static final int X0 = RiftWorld.ISLAND_ORIGIN.getX() >> 4, Z0 = RiftWorld.ISLAND_ORIGIN.getZ() >> 4;
    private static final int WIDE = RiftWorld.ISLAND_SX >> 4, TALL = RiftWorld.ISLAND_SZ >> 4;
    /** Case pas dessinee : hauteur 0, nature 255. */
    private static final byte UNKNOWN = (byte) 255;
    private static final int VOID = Integer.MIN_VALUE;

    private final Map<Long, byte[]> sheets = new HashMap<>();
    private boolean done, working;

    private WakingSketch() {
        final byte[] island = crashIsland();
        for (long at : aroundLand(island)) {
            final int x = ChunkPos.getX(at), z = ChunkPos.getZ(at);
            if (inside(x, z)) {
                final byte[] cells = new byte[8];
                for (int i = 0; i < 4; i++) {
                    System.arraycopy(island, (((z - Z0) * 2 + i / 2) * WIDE * 2 + (x - X0) * 2 + i % 2) * 2, cells, i * 2, 2);
                }
                put(x, z, cells);
            }
        }
    }

    /** Dessins de l'explorateur dans ce monde ; lance le calcul des endroits lointains la premiere fois. Vide hors de The Rift. */
    static Map<Long, byte[]> of(ServerLevel level) {
        if (level.dimension() != RiftWorld.LEVEL) {
            return Map.of();
        }
        final WakingSketch sketch = level.getDataStorage().computeIfAbsent(new Factory<>(WakingSketch::new, (tag, registries) -> {
            final WakingSketch data = new WakingSketch();
            data.done = true;
            for (String key : tag.getAllKeys()) {
                final byte[] cells = WakingChart.inflate(tag.getByteArray(key));
                if (cells == null) {
                    data.done = false;
                    continue;
                }
                data.sheets.merge(Long.parseLong(key), cells, (island, saved) -> {
                    lay(saved, island);
                    return saved;
                });
            }
            return data;
        }, null), "therift_waking_sketch");
        if (!sketch.done && !sketch.working) {
            sketch.working = true;
            sketch.travel(level);
        }
        return sketch.sheets;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        sheets.forEach((key, cells) -> tag.putByteArray(Long.toString(key), WakingChart.deflate(cells)));
        return tag;
    }

    /** Pose sur {@code under} ce que {@code cells} montre. */
    static void lay(byte[] under, byte[] cells) {
        for (int i = 0; i < cells.length; i += 2) {
            if (cells[i + 1] != UNKNOWN) {
                under[i] = cells[i];
                under[i + 1] = cells[i + 1];
            }
        }
    }

    static byte[] blank() {
        final byte[] cells = new byte[WakingChart.SHEET * WakingChart.SHEET * 2];
        for (int i = 1; i < cells.length; i += 2) {
            cells[i] = UNKNOWN;
        }
        return cells;
    }

    /** Quatre cases d'un tronçon, deux octets chacune. */
    private void put(int x, int z, byte[] four) {
        final int half = WakingChart.SHEET / 2;
        final byte[] cells = sheets.computeIfAbsent(ChunkPos.asLong(Math.floorDiv(x, half), Math.floorDiv(z, half)), key -> blank());
        for (int i = 0; i < 4; i++) {
            final int at = ((Math.floorMod(z, half) * 2 + i / 2) * WakingChart.SHEET + Math.floorMod(x, half) * 2 + i % 2) * 2;
            cells[at] = four[i * 2];
            cells[at + 1] = four[i * 2 + 1];
        }
    }

    // --- ile de depart -----------------------------------------------------------------------------------------------

    private static boolean inside(int x, int z) {
        return x >= X0 && z >= Z0 && x < X0 + WIDE && z < Z0 + TALL;
    }

    /** Cases de l'ile, ligne par ligne ; vide si le fichier manque. */
    private static byte[] crashIsland() {
        final byte[] cells = new byte[WIDE * TALL * 8];
        try (InputStream file = WakingSketch.class.getResourceAsStream(CRASH)) {
            if (file == null) {
                throw new IOException("introuvable");
            }
            new GZIPInputStream(file).readNBytes(cells, 0, cells.length);
        } catch (IOException e) {
            TheRift.LOGGER.error("Ile de depart absente de la carte des eveils", e);
        }
        return cells;
    }

    /** Tronçons a {@link #MARGIN} au plus de la terre de l'ile. */
    private static Set<Long> aroundLand(byte[] island) {
        final Set<Long> all = new LinkedHashSet<>();
        for (int i = 0; i < island.length; i += 2) {
            if (island[i] != 0) {
                final int x = X0 + i / 2 % (WIDE * 2) / 2, z = Z0 + i / 2 / (WIDE * 2) / 2;
                for (int a = -MARGIN; a <= MARGIN; a++) {
                    for (int b = -MARGIN; b <= MARGIN; b++) {
                        if (a * a + b * b <= MARGIN * MARGIN) {
                            all.add(ChunkPos.asLong(x + a, z + b));
                        }
                    }
                }
            }
        }
        return all;
    }

    // --- endroits lointains ------------------------------------------------------------------------------------------

    private void travel(ServerLevel level) {
        final long start = Util.getMillis();
        CompletableFuture.supplyAsync(() -> {
            final Surveyor surveyor = new Surveyor(level);
            final Set<Long> wanted = new LinkedHashSet<>(aroundLand(crashIsland()));
            wanted.removeIf(at -> inside(ChunkPos.getX(at), ChunkPos.getZ(at)));
            surveyor.places(wanted);
            final Map<Long, byte[]> drawn = new HashMap<>();
            for (long at : wanted) {
                if (!level.getServer().isRunning()) {
                    return null; // repris au prochain demarrage
                }
                final byte[] four = surveyor.draw(new ChunkPos(at));
                if (four != null) {
                    drawn.put(at, four);
                }
            }
            return drawn;
        }, Util.backgroundExecutor()).whenCompleteAsync((drawn, error) -> {
            if (error != null) {
                TheRift.LOGGER.error("Endroits lointains de la carte des eveils non dessines", error);
            } else if (drawn != null) {
                drawn.forEach((at, four) -> put(ChunkPos.getX(at), ChunkPos.getZ(at), four));
                done = true;
                setDirty();
                TheRift.LOGGER.info("Carte de l'explorateur : {} tronçons en {} ms", drawn.size(), Util.getMillis() - start);
            }
        }, level.getServer());
    }

    /** Lit le terrain que le generateur ferait, sans demander de tronçon : jamais sur le fil du serveur. */
    private static final class Surveyor {
        private final ServerLevel level;
        private final ChunkGenerator generator;
        private final RandomState random;

        Surveyor(ServerLevel level) {
            this.level = level;
            generator = level.getChunkSource().getGenerator();
            random = level.getChunkSource().randomState();
        }

        /** Ajoute les tronçons des endroits visites : la cote du premier recif tournee vers le depart, et des iles ordinaires dans d'autres directions. */
        void places(Collection<Long> wanted) {
            final SplittableRandom dice = new SplittableRandom(RiftSeed.value() ^ 0x3A9C7E);
            final int lx = RiftWorld.LANDING.getX(), lz = RiftWorld.LANDING.getZ();
            final List<Double> taken = new ArrayList<>();
            final GiantIslands.Island reef = firstReef();
            if (reef != null) {
                final double turn = Math.atan2(reef.z() - lz, reef.x() - lx), far = Math.hypot(reef.x() - lx, reef.z() - lz);
                double d = 0;
                while (d < far && reef.depth(lx + Math.cos(turn) * d, lz + Math.sin(turn) * d) < 150) {
                    d += 8;
                }
                blob(wanted, dice, lx + Math.cos(turn) * d, lz + Math.sin(turn) * d, turn + Math.PI / 2);
                taken.add(turn);
            }
            final double first = taken.isEmpty() ? dice.nextDouble(Math.PI * 2) : taken.getFirst();
            for (int k = 1; k <= PLACES; k++) {
                double best = 0, x = 0, z = 0, way = 0;
                for (int n = 0; n < TRIES; n++) {
                    final double turn = first + Math.PI * 2 * (k + dice.nextDouble(-0.28, 0.28)) / (PLACES + 1), c = Math.cos(turn), s = Math.sin(turn);
                    // au-dela de l'ile de depart, plus ou moins loin selon l'endroit
                    double d = dice.nextDouble(210, 520);
                    while (RiftWorld.inIsland((int) (lx + c * (d - 210)), (int) (lz + s * (d - 210)), 0)) {
                        d += 16;
                    }
                    final double land = land(lx + c * d, lz + s * d);
                    if (land > best) {
                        best = land;
                        x = lx + c * d;
                        z = lz + s * d;
                        way = turn;
                    }
                }
                if (best > 0) {
                    blob(wanted, dice, x, z, way + dice.nextDouble(-0.6, 0.6));
                }
            }
        }

        private static GiantIslands.Island firstReef() {
            final BlockPos at = RiftWorld.LANDING;
            GiantIslands.Island best = null;
            double near = 3000;
            for (int i = -2; i <= 2; i++) {
                for (int j = -2; j <= 2; j++) {
                    final GiantIslands.Island island = GiantIslands.inCell(GiantIslands.cellX(at.getX()) + i, GiantIslands.cellZ(at.getZ()) + j);
                    if (island != null && island.kind() == GiantIslands.Kind.REEFS && Math.hypot(island.x() - at.getX(), island.z() - at.getZ()) < near) {
                        near = Math.hypot(island.x() - at.getX(), island.z() - at.getZ());
                        best = island;
                    }
                }
            }
            return best;
        }

        /** Part de terre autour d'un point, 0 a 1 ; 0 pres d'une ile geante. */
        private double land(double cx, double cz) {
            int count = 0;
            for (int i = 0; i < 9; i++) {
                final int x = Mth.floor(cx) + (i % 3 - 1) * 60, z = Mth.floor(cz) + (i / 3 - 1) * 60;
                if (GiantIslands.value(x, z) > GiantIslands.BORDER - 0.2) {
                    return 0;
                }
                count += top(x, z) == VOID ? 0 : 1;
            }
            return count / 9.0;
        }

        /** Tache allongee et irreguliere, comme un releve laisse en plan. */
        private static void blob(Collection<Long> wanted, SplittableRandom dice, double x, double z, double way) {
            final double wide = dice.nextDouble(11, 14), tall = dice.nextDouble(8.5, 10.5), a = dice.nextDouble(Math.PI * 2), b = dice.nextDouble(Math.PI * 2);
            final int cx = Mth.floor(x) >> 4, cz = Mth.floor(z) >> 4;
            for (int i = -16; i <= 16; i++) {
                for (int j = -16; j <= 16; j++) {
                    final double u = i * Math.cos(way) + j * Math.sin(way), v = j * Math.cos(way) - i * Math.sin(way), turn = Math.atan2(v, u);
                    if (Math.hypot(u / wide, v / tall) < 1 + 0.14 * Math.sin(2 * turn + a) + 0.1 * Math.sin(3 * turn + b)) {
                        wanted.add(ChunkPos.asLong(cx + i, cz + j));
                    }
                }
            }
        }

        /**
         * Haut de la terre a quelques blocs pres, ou {@link #VOID}. La densite se lit point par point, tous les 8 blocs puis de plus en plus pres : 2 ms par
         * colonne au lieu de 15 pour un tronçon entier ou {@code getBaseHeight}.
         */
        private int top(int x, int z) {
            for (int y = level.getMaxBuildHeight() - 8; y > level.getMinBuildHeight(); y -= 8) {
                if (solid(x, y, z)) {
                    int low = y, step = 4;
                    for (; step > 0; step /= 2) {
                        low += solid(x, low + step, z) ? step : 0;
                    }
                    return low;
                }
            }
            return VOID;
        }

        private boolean solid(int x, int y, int z) {
            return random.router().finalDensity().compute(new DensityFunction.SinglePointContext(x, y, z)) > 0;
        }

        /** Quatre cases du tronçon, ou {@code null} dans un biome ferme. */
        byte[] draw(ChunkPos pos) {
            final GiantIslands.Island giant = GiantIslands.nearest(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
            if (giant != null && giant.kind() != GiantIslands.Kind.REEFS && giant.value(pos.getMiddleBlockX(), pos.getMiddleBlockZ()) > GiantIslands.BORDER) {
                return null;
            }
            final byte[] four = new byte[8];
            if (RiftWorld.crashClearance(pos.getMiddleBlockX(), pos.getMiddleBlockZ()) < -12) {
                return four; // vide degage autour de l'ile
            }
            for (int i = 0; i < 4; i++) {
                final int x = pos.getMinBlockX() + i % 2 * WakingChart.CELL + WakingChart.CELL / 2, z = pos.getMinBlockZ() + i / 2 * WakingChart.CELL + WakingChart.CELL / 2;
                final ReefTerrain.Column reef = ReefTerrain.at(x, z);
                final boolean exact = reef != null && (reef.t() > ReefTerrain.EXACT || reef.stream() < 9), wet = exact && reef.wet();
                final int y = wet ? reef.water() : top(x, z);
                if (y == VOID) {
                    continue;
                }
                final int kind = WakingChart.BIOMES.indexOf(generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y),
                        QuartPos.fromBlock(z), random.sampler()).unwrapKey().orElse(null));
                four[i * 2] = WakingChart.height(level, y);
                four[i * 2 + 1] = (byte) (Math.max(kind, 0) | (wet ? WakingChart.WATER : 0));
            }
            return four;
        }
    }
}

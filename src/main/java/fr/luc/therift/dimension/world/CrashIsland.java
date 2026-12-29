package fr.luc.therift.dimension.world;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.MachineContent;
import fr.luc.therift.dimension.content.RiftMachineBlock;
import fr.luc.therift.dimension.content.TerrainContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.material.Fluids;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ile de crash de la Dechirure (jalon 6a) : structure faite a la main, decoupee en tuiles de {@link #TILE} x
 * {@link #TILE} colonnes ({@code structure/crash_island/tile_<i>_<j>.nbt}, i le long de x, j le long de z, toute la
 * hauteur dans chaque tuile). Base generee par {@code tools/make_island.js}, retouchee en jeu par Luc.
 * <p>
 * L'air n'est pas enregistre : l'ile se pose dans le vide. Les reperes sont des blocs de structure en mode DATA dont
 * le champ metadata vaut {@code therift:landing_center}, {@code therift:village_spawn} ou
 * {@code therift:condenser} ; {@link #place} les retire et rend leurs positions, sauf en mode retouche.
 * <p>
 * Export : {@link StructureTemplateManager#save} ecrit dans {@code <monde>/generated/therift/structures/}, et ces
 * fichiers passent avant ceux du mod dans ce monde. Pour les garder, les copier dans
 * {@code src/main/resources/data/therift/structure/crash_island/}.
 */
public final class CrashIsland {

    public static final int TILE = 64;
    private static final String PREFIX = "crash_island/tile_";
    public static final String LANDING_CENTER = TheRift.MOD_ID + ":landing_center";
    public static final String CONDENSER = TheRift.MOD_ID + ":condenser";

    private CrashIsland() {
    }

    public record Marker(String id, BlockPos pos) {
    }

    public record Placed(int tiles, Vec3i size, List<Marker> markers) {
    }

    private static ResourceLocation tileId(int i, int j) {
        return ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, PREFIX + i + "_" + j);
    }

    private static Optional<StructureTemplate> tile(StructureTemplateManager manager, int i, int j) {
        return manager.get(tileId(i, j));
    }

    // --- Generation de la dimension (CrashIslandFeature), appelee depuis les fils de generation ---

    /** Tuiles chargees pour la generation (une tuile ~ 115 000 blocs : on en garde peu). */
    private static final int CACHE_SIZE = 8;
    private static final Map<Long, CompletableFuture<StructureTemplate>> GEN_CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, CompletableFuture<StructureTemplate>> eldest) {
            return size() > CACHE_SIZE;
        }
    };
    /** Tronçons deja poses par tuile : la tuile quitte le cache quand ses 16 tronçons sont poses. */
    private static final Map<Long, Integer> GEN_DONE = new HashMap<>();

    private static long key(int i, int j) {
        return ((long) i << 32) | (j & 0xffffffffL);
    }

    /**
     * Tuile (i, j) pour la generation, ou null si elle n'existe pas. Le cache des gabarits du serveur n'est pas
     * utilise (il garderait les 156 tuiles) ; les listes de blocs filtres sont preparees ici, par le seul fil qui lit la
     * tuile, car le gabarit les remplit a la demande dans une table non synchronisee. Lire une tuile prend une demi-seconde :
     * jamais sous un verrou, le fil du serveur l'attendrait ({@link #chunkDone}).
     */
    public static StructureTemplate tileForGeneration(StructureTemplateManager manager, int i, int j) {
        final long key = key(i, j);
        final CompletableFuture<StructureTemplate> mine = new CompletableFuture<>(), known;
        synchronized (CrashIsland.class) {
            known = GEN_CACHE.putIfAbsent(key, mine);
        }
        if (known != null) {
            return known.join();
        }
        try {
            final ResourceLocation id = tileId(i, j);
            final StructureTemplate template = manager.get(id).orElse(null);
            manager.remove(id);
            if (template != null) {
                final StructurePlaceSettings settings = new StructurePlaceSettings();
                template.filterBlocks(BlockPos.ZERO, settings, Blocks.WATER);
                template.filterBlocks(BlockPos.ZERO, settings, TerrainContent.RIFT_WATER_BLOCK.get());
                template.filterBlocks(BlockPos.ZERO, settings, Blocks.STRUCTURE_BLOCK);
            }
            mine.complete(template);
            return template;
        } catch (RuntimeException | Error e) {
            synchronized (CrashIsland.class) {
                GEN_CACHE.remove(key, mine);
            }
            mine.completeExceptionally(e);
            throw e;
        }
    }

    /** Haut de l'ile par colonne de chaque tuile (y relatif, -1 = colonne vide), calcule une fois par tuile. */
    private static final Map<Long, short[]> FOOTPRINT = new ConcurrentHashMap<>();

    private static short[] footprint(StructureTemplateManager manager, int i, int j) {
        final long key = key(i, j);
        short[] top = FOOTPRINT.get(key);
        if (top != null) {
            return top;
        }
        top = new short[TILE * TILE];
        Arrays.fill(top, (short) -1);
        final CompletableFuture<StructureTemplate> cached;
        synchronized (CrashIsland.class) {
            cached = GEN_CACHE.get(key);
        }
        StructureTemplate template = cached == null ? null : cached.join();
        if (cached == null) {
            final ResourceLocation id = tileId(i, j);
            template = manager.get(id).orElse(null);
            manager.remove(id);
        }
        if (template != null) {
            // l'air n'est pas stocke : chaque bloc du gabarit compte
            final ListTag blocks = template.save(new CompoundTag()).getList("blocks", Tag.TAG_COMPOUND);
            for (int k = 0; k < blocks.size(); k++) {
                final ListTag p = blocks.getCompound(k).getList("pos", Tag.TAG_INT);
                final int x = p.getInt(0), y = p.getInt(1), z = p.getInt(2);
                if (x >= 0 && x < TILE && z >= 0 && z < TILE && y > top[z * TILE + x]) {
                    top[z * TILE + x] = (short) y;
                }
            }
        }
        FOOTPRINT.put(key, top);
        return top;
    }

    /**
     * Y du plus haut bloc de l'ile de crash dans la colonne (x, z), d'apres les tuiles (meme pas encore posees), ou
     * {@link Integer#MIN_VALUE} hors de l'ile. Sert aux micro-iles, pour ne jamais toucher l'ile.
     */
    public static int islandTop(StructureTemplateManager manager, int x, int z) {
        final int lx = x - RiftWorld.ISLAND_ORIGIN.getX(), lz = z - RiftWorld.ISLAND_ORIGIN.getZ();
        if (lx < 0 || lz < 0 || lx >= RiftWorld.ISLAND_SX || lz >= RiftWorld.ISLAND_SZ) {
            return Integer.MIN_VALUE;
        }
        final short y = footprint(manager, lx / TILE, lz / TILE)[(lz % TILE) * TILE + lx % TILE];
        return y < 0 ? Integer.MIN_VALUE : RiftWorld.ISLAND_ORIGIN.getY() + y;
    }

    public static synchronized void chunkDone(int i, int j) {
        final long key = key(i, j);
        final int done = GEN_DONE.merge(key, 1, Integer::sum);
        if (done >= (TILE / 16) * (TILE / 16)) {
            GEN_CACHE.remove(key);
            GEN_DONE.remove(key);
        }
    }

    /** Taille de l'ile d'apres les tuiles presentes (0 si aucune). */
    public static Vec3i size(ServerLevel level) {
        final StructureTemplateManager manager = level.getStructureManager();
        int sx = 0, sy = 0, sz = 0;
        for (int i = 0; ; i++) {
            final Optional<StructureTemplate> t = tile(manager, i, 0);
            if (t.isEmpty()) {
                break;
            }
            sx += t.get().getSize().getX();
            sy = Math.max(sy, t.get().getSize().getY());
        }
        for (int j = 0; ; j++) {
            final Optional<StructureTemplate> t = tile(manager, 0, j);
            if (t.isEmpty()) {
                break;
            }
            sz += t.get().getSize().getZ();
        }
        return new Vec3i(sx, sy, sz);
    }

    /** Bloc a la place d'un repere : herbe de l'aire, condensateur en panne de l'atelier, air sinon. */
    static BlockState replacement(String marker) {
        if (marker.equals(LANDING_CENTER)) {
            return TerrainContent.RIFT_GRASS_BLOCK.get().defaultBlockState();
        }
        return marker.equals(CONDENSER) ? MachineContent.RIFT_CONDENSER.get().defaultBlockState()
                .setValue(RiftMachineBlock.Condenser.BROKEN, true) : Blocks.AIR.defaultBlockState();
    }

    /**
     * Pose l'ile avec son coin nord-ouest du bas en {@code origin}. Les blocs deja la et absents de l'ile ne sont pas
     * touches. L'eau recoit un tick pour couler (cascade). Sans {@code keepMarkers}, les blocs de structure des
     * reperes sont retires (herbe pour le centre de l'aire, air pour les autres) ; leurs positions sont rendues.
     */
    public static Placed place(ServerLevel level, BlockPos origin, boolean keepMarkers) {
        final StructureTemplateManager manager = level.getStructureManager();
        final StructurePlaceSettings settings = new StructurePlaceSettings().setIgnoreEntities(false);
        final List<Marker> markers = new ArrayList<>();
        int count = 0;
        int sx = 0, sy = 0, sz = 0;
        for (int i = 0; tile(manager, i, 0).isPresent(); i++) {
            for (int j = 0; ; j++) {
                final Optional<StructureTemplate> t = tile(manager, i, j);
                if (t.isEmpty()) {
                    break;
                }
                final BlockPos at = origin.offset(i * TILE, 0, j * TILE);
                t.get().placeInWorld(level, at, at, settings, level.getRandom(), Block.UPDATE_CLIENTS);
                for (StructureTemplate.StructureBlockInfo info : t.get().filterBlocks(at, settings, Blocks.WATER)) {
                    level.scheduleTick(info.pos(), Fluids.WATER, 1);
                }
                for (StructureTemplate.StructureBlockInfo info
                        : t.get().filterBlocks(at, settings, TerrainContent.RIFT_WATER_BLOCK.get())) {
                    level.scheduleTick(info.pos(), TerrainContent.RIFT_WATER.get(), 1);
                }
                for (StructureTemplate.StructureBlockInfo info : t.get().filterBlocks(at, settings, Blocks.STRUCTURE_BLOCK)) {
                    if (info.nbt() != null && info.nbt().getString("metadata").startsWith(TheRift.MOD_ID + ":")) {
                        final String id = info.nbt().getString("metadata");
                        markers.add(new Marker(id, info.pos()));
                        if (!keepMarkers) {
                            level.setBlock(info.pos(), replacement(id), Block.UPDATE_CLIENTS);
                        }
                    }
                }
                final Vec3i ts = t.get().getSize();
                if (j == 0) {
                    sx += ts.getX();
                }
                if (i == 0) {
                    sz += ts.getZ();
                }
                sy = Math.max(sy, ts.getY());
                // ~20 millions de blocs en tout : ne pas garder les tuiles posees dans le cache du serveur
                manager.remove(tileId(i, j));
                count++;
            }
        }
        return new Placed(count, new Vec3i(sx, sy, sz), markers);
    }

    /**
     * Enregistre la zone {@code origin} .. {@code origin + size} en tuiles, sans l'air ni les entites. Renvoie le
     * nombre de tuiles ecrites.
     */
    public static int export(ServerLevel level, BlockPos origin, Vec3i size) {
        final StructureTemplateManager manager = level.getStructureManager();
        int count = 0;
        for (int i = 0; i * TILE < size.getX(); i++) {
            for (int j = 0; j * TILE < size.getZ(); j++) {
                final Vec3i tileSize = new Vec3i(Math.min(TILE, size.getX() - i * TILE), size.getY(),
                        Math.min(TILE, size.getZ() - j * TILE));
                final ResourceLocation id = tileId(i, j);
                final StructureTemplate template = manager.getOrCreate(id);
                template.fillFromWorld(level, origin.offset(i * TILE, 0, j * TILE), tileSize, false, Blocks.AIR);
                template.setAuthor(TheRift.MOD_ID);
                if (manager.save(id)) {
                    count++;
                }
            }
        }
        return count;
    }
}

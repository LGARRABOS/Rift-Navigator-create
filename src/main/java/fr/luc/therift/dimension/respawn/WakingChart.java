package fr.luc.therift.dimension.respawn;

import fr.luc.therift.dimension.content.WakingStoneContent;
import fr.luc.therift.dimension.world.RiftWorld;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Terrain dessine sur la carte des eveils (demande de Luc, 29 decembre 2026 : « une vraie carte ») : il se releve la ou le joueur passe, d'apres les
 * tronçons deja charges. Dessous, ce qu'un explorateur avait dessine avant lui ({@link WakingSketch}).
 * <p>
 * Une case = 8 x 8 blocs, deux octets : hauteur (0 : vide), puis nature. Une feuille = 64 x 64 cases (512 blocs). Le releve est commun au monde, ce que
 * chacun a vu est a lui (attachement {@code waking_seen}, un bit par tronçon).
 */
public final class WakingChart {
    public static final int CELL = 8, SHEET = 64;
    /** Nature : eau ; sinon rang du biome dans {@link #BIOMES}, ou {@link #COLOR} et la couleur de carte du bloc hors de The Rift. */
    public static final int WATER = 0x80, COLOR = 0x40;
    public static final List<ResourceKey<Biome>> BIOMES = List.of(RiftWorld.ISLES, RiftWorld.CRASH_ISLAND, RiftWorld.REEFS, RiftWorld.PETRIFIED_FOREST,
            RiftWorld.CRYSTAL_FIELDS, RiftWorld.ABYSS);
    private static final int CHUNKS = 32, REACH = 12, PER_SECOND = 48, NEAR = 29;
    /** Feuilles completees depuis le dernier envoi. */
    private static final Map<ServerPlayer, Set<Long>> FRESH = new WeakHashMap<>();
    /** Tronçons autour du joueur, du plus proche au plus lointain. */
    private static final List<int[]> AROUND = new ArrayList<>();

    static {
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                if (x * x + z * z <= REACH * REACH) {
                    AROUND.add(new int[]{x, z});
                }
            }
        }
        AROUND.sort(Comparator.comparingInt(at -> at[0] * at[0] + at[1] * at[1]));
    }

    private WakingChart() {
    }

    /** Releve d'un monde. */
    private static final class Survey extends SavedData {
        final Map<Long, byte[]> sheets = new HashMap<>();

        static Survey get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Survey::new, (tag, registries) -> {
                final Survey data = new Survey();
                for (String key : tag.getAllKeys()) {
                    final byte[] cells = inflate(tag.getByteArray(key));
                    if (cells != null) {
                        data.sheets.put(Long.parseLong(key), cells);
                    }
                }
                return data;
            }, null), "therift_waking_chart");
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            sheets.forEach((key, cells) -> tag.putByteArray(Long.toString(key), deflate(cells)));
            return tag;
        }
    }

    // --- releve ------------------------------------------------------------------------------------------------------

    /** Appele chaque seconde. */
    static void survey(ServerPlayer player) {
        final ServerLevel level = player.serverLevel();
        if (player.isSpectator() || !player.isAlive() || level.dimensionType().hasCeiling()) {
            return;
        }
        WakingSketch.of(level); // pret avant qu'on lui donne la carte
        final CompoundTag all = player.getData(WakingStoneContent.SEEN);
        final String world = level.dimension().location().toString();
        CompoundTag seen = all.getCompound(world);
        Survey survey = null;
        final ChunkPos here = player.chunkPosition();
        final int reach = Math.min(REACH, level.getServer().getPlayerList().getViewDistance());
        int done = 0;
        // tout pres, un tronçon par seconde est releve de nouveau : ce que les joueurs batissent
        final int[] again = AROUND.get(player.tickCount / 20 % NEAR);
        final LevelChunk near = level.getChunkSource().getChunkNow(here.x + again[0], here.z + again[1]);
        if (near != null) {
            WakingDetail.draw(level, near);
        }
        for (int[] at : AROUND) {
            if (at[0] * at[0] + at[1] * at[1] > reach * reach || done >= PER_SECOND) {
                break;
            }
            final int x = here.x + at[0], z = here.z + at[1], bit = Math.floorMod(z, CHUNKS) * CHUNKS + Math.floorMod(x, CHUNKS);
            final long sheet = ChunkPos.asLong(Math.floorDiv(x, CHUNKS), Math.floorDiv(z, CHUNKS));
            final String key = Long.toString(sheet);
            byte[] mask = seen.getByteArray(key);
            if (mask.length > 0 && (mask[bit >> 3] >> (bit & 7) & 1) == 1 && WakingDetail.has(level, x, z)) {
                continue;
            }
            final LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk == null) {
                continue;
            }
            if (survey == null) {
                survey = Survey.get(level);
            }
            WakingDetail.draw(level, chunk);
            draw(level, chunk, survey.sheets.computeIfAbsent(sheet, k -> new byte[SHEET * SHEET * 2]));
            if (mask.length == 0) {
                mask = new byte[CHUNKS * CHUNKS / 8];
                seen.putByteArray(key, mask); // le tableau lui-meme : les bits suivants y vont tout droit
            }
            FRESH.computeIfAbsent(player, k -> new HashSet<>()).add(sheet);
            mask[bit >> 3] |= (byte) (1 << (bit & 7));
            done++;
        }
        if (done > 0) {
            survey.setDirty();
            all.put(world, seen);
            player.setData(WakingStoneContent.SEEN, all);
        }
    }

    private static void draw(ServerLevel level, LevelChunk chunk, byte[] cells) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final int bottom = level.getMinBuildHeight();
        for (int i = 0; i < 16 / CELL; i++) {
            for (int j = 0; j < 16 / CELL; j++) {
                final int x = chunk.getPos().getMinBlockX() + i * CELL + CELL / 2, z = chunk.getPos().getMinBlockZ() + j * CELL + CELL / 2;
                final int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                final int at = (Math.floorMod(Math.floorDiv(z, CELL), SHEET) * SHEET + Math.floorMod(Math.floorDiv(x, CELL), SHEET)) * 2;
                if (y < bottom) {
                    cells[at] = cells[at + 1] = 0;
                    continue;
                }
                final BlockState state = chunk.getBlockState(pos.set(x, y, z));
                int kind = BIOMES.indexOf(level.getBiome(pos).unwrapKey().orElse(null));
                if (kind < 0) {
                    kind = COLOR | state.getMapColor(level, pos).id & 0x3F;
                }
                if (!state.getFluidState().isEmpty()) {
                    kind |= WATER;
                }
                cells[at] = height(level, y);
                cells[at + 1] = (byte) kind;
            }
        }
    }

    static byte height(ServerLevel level, int y) {
        return (byte) Math.clamp((y - level.getMinBuildHeight()) * 255L / level.getHeight(), 1, 255);
    }

    // --- envoi -------------------------------------------------------------------------------------------------------

    static void sendFresh(ServerPlayer player) {
        final Set<Long> fresh = FRESH.get(player);
        if (fresh != null && !fresh.isEmpty()) {
            send(player, Set.copyOf(fresh));
        }
    }

    /** Ce que ce joueur a vu de son monde (seulement ces feuilles, ou toutes si {@code null}), sur ce que l'explorateur avait deja dessine ({@link WakingSketch}), les feuilles les plus proches d'abord. */
    static void send(ServerPlayer player, @org.jetbrains.annotations.Nullable Set<Long> only) {
        FRESH.remove(player);
        final ServerLevel level = player.serverLevel();
        final CompoundTag seen = player.getData(WakingStoneContent.SEEN).getCompound(level.dimension().location().toString());
        final Survey survey = Survey.get(level);
        final Map<Long, byte[]> sketch = WakingSketch.of(level);
        final int size = SHEET * CELL;
        final Set<Long> sheets = new HashSet<>(sketch.keySet());
        seen.getAllKeys().forEach(key -> sheets.add(Long.parseLong(key)));
        if (only != null) {
            sheets.retainAll(only);
        }
        sheets.stream().sorted(Comparator.comparingDouble(sheet -> Math.hypot(
                (ChunkPos.getX(sheet) + 0.5) * size - player.getX(), (ChunkPos.getZ(sheet) + 0.5) * size - player.getZ()))).forEach(sheet -> {
            final byte[] cells = survey.sheets.get(sheet), mask = seen.getByteArray(Long.toString(sheet)), known = sketch.get(sheet);
            final byte[] out = known == null ? WakingSketch.blank() : known.clone();
            for (int i = 0; cells != null && mask.length == CHUNKS * CHUNKS / 8 && i < SHEET * SHEET; i++) {
                final int bit = i / SHEET / 2 * CHUNKS + i % SHEET / 2;
                if ((mask[bit >> 3] >> (bit & 7) & 1) == 1) {
                    out[i * 2] = cells[i * 2];
                    out[i * 2 + 1] = cells[i * 2 + 1];
                }
            }
            PacketDistributor.sendToPlayer(player, new WakingChartPayload(level.dimension().location(), sheet, deflate(out)));
        });
    }

    static byte[] deflate(byte[] cells) {
        final Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        deflater.setInput(cells);
        deflater.finish();
        final ByteArrayOutputStream out = new ByteArrayOutputStream(1024);
        final byte[] part = new byte[2048];
        while (!deflater.finished()) {
            out.write(part, 0, deflater.deflate(part));
        }
        deflater.end();
        return out.toByteArray();
    }

    /** {@code null} si la feuille est illisible. */
    @org.jetbrains.annotations.Nullable
    public static byte[] inflate(byte[] packed) {
        return inflate(packed, SHEET * SHEET * 2);
    }

    @org.jetbrains.annotations.Nullable
    static byte[] inflate(byte[] packed, int size) {
        final Inflater inflater = new Inflater();
        final byte[] cells = new byte[size];
        try {
            inflater.setInput(packed);
            return inflater.inflate(cells) == cells.length ? cells : null;
        } catch (DataFormatException e) {
            return null;
        } finally {
            inflater.end();
        }
    }
}

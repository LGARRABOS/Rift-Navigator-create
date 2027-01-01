package team.useless.therift.dimension.client.menu;

import com.mojang.blaze3d.platform.NativeImage;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.respawn.WakingChart;
import team.useless.therift.dimension.respawn.WakingChartPayload;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;

/** Terrain sheets received for the waking map, kept from one opening to the next in the same world, and their images. */
public final class WakingChartClient {
    private static final Map<Long, byte[]> SHEETS = new HashMap<>();
    /** Images ready, for the current drawing. */
    private static final Map<Long, ResourceLocation> IMAGES = new HashMap<>();
    private static final Map<Long, CompletableFuture<int[]>> PAINTING = new HashMap<>();
    private static final Set<Long> STALE = new HashSet<>();
    private static ResourceLocation world;
    private static Object connection;
    private static boolean night;

    private WakingChartClient() {
    }

    public static void receive(WakingChartPayload payload) {
        final Object now = Minecraft.getInstance().getConnection();
        if (now != connection || !payload.world().equals(world)) {
            clear();
            connection = now;
            world = payload.world();
        }
        final byte[] cells = WakingChart.inflate(payload.cells());
        if (cells == null || java.util.Arrays.equals(cells, SHEETS.get(payload.sheet()))) {
            return;
        }
        SHEETS.put(payload.sheet(), cells);
        WakingDetailClient.stale();
        // neighbours spill over onto each other: undersides of islands, ripples, trees
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                STALE.add(ChunkPos.asLong(ChunkPos.getX(payload.sheet()) + x, ChunkPos.getZ(payload.sheet()) + z));
            }
        }
    }

    /** Empties everything if what is kept comes from another world. */
    static void open() {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() != connection || mc.level == null || !mc.level.dimension().location().equals(world)) {
            clear();
        }
        WakingDetailClient.open(mc.level == null ? null : mc.level.dimension().location());
    }

    static byte[] sheet(long sheet) {
        return SHEETS.get(sheet);
    }

    private static void clear() {
        SHEETS.clear();
        WakingDetailClient.clear();
        STALE.clear();
        PAINTING.clear();
        IMAGES.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        IMAGES.clear();
    }

    /** Every frame: starts and receives the drawings. */
    static Map<Long, ResourceLocation> images(boolean wantNight) {
        if (night != wantNight) {
            night = wantNight;
            PAINTING.clear();
            STALE.addAll(SHEETS.keySet());
        }
        STALE.removeIf(sheet -> {
            if (!SHEETS.containsKey(sheet)) {
                return true;
            }
            if (PAINTING.size() >= 6 && !PAINTING.containsKey(sheet)) {
                return false;
            }
            final byte[][] around = new byte[9][];
            for (int i = 0; i < 9; i++) {
                around[i] = SHEETS.get(ChunkPos.asLong(ChunkPos.getX(sheet) + i % 3 - 1, ChunkPos.getZ(sheet) + i / 3 - 1));
            }
            final int x = ChunkPos.getX(sheet), z = ChunkPos.getZ(sheet);
            final boolean dark = night;
            PAINTING.put(sheet, CompletableFuture.supplyAsync(() -> WakingChartArt.paint(around, x, z, dark), Util.backgroundExecutor()));
            return true;
        });
        PAINTING.entrySet().removeIf(work -> {
            if (!work.getValue().isDone()) {
                return false;
            }
            try {
                upload(work.getKey(), work.getValue().join());
            } catch (RuntimeException e) {
                TheRift.LOGGER.error("Feuille de la carte des eveils non dessinee", e);
            }
            return true;
        });
        return IMAGES;
    }

    private static void upload(long sheet, int[] argb) {
        final NativeImage image = new NativeImage(WakingChart.SHEET, WakingChart.SHEET, false);
        for (int i = 0; i < argb.length; i++) {
            final int c = argb[i];
            image.setPixelRGBA(i % WakingChart.SHEET, i / WakingChart.SHEET, c & 0xFF00FF00 | c >> 16 & 0xFF | (c & 0xFF) << 16);
        }
        final ResourceLocation id = TheRift.id("waking_chart/" + ChunkPos.getX(sheet) + "_" + ChunkPos.getZ(sheet));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        IMAGES.put(sheet, id);
    }
}

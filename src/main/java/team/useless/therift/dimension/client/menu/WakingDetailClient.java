package team.useless.therift.dimension.client.menu;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.respawn.WakingDetail;
import team.useless.therift.dimension.respawn.WakingDetailPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Tiles of the waking map seen up close: requested from the server when they come into view, kept as long as you stay in the same world, and their images.
 */
public final class WakingDetailClient {
    private static final int MOST_IMAGES = 700, PAINTERS = 8;
    private static final Map<Long, byte[]> PLATES = new HashMap<>();
    private static final Map<Long, ResourceLocation> IMAGES = new HashMap<>();
    private static final Map<Long, CompletableFuture<int[]>> PAINTING = new HashMap<>();
    /** Requested since the map was opened; drawn, even if there is nothing to show; seen on this frame. */
    private static final Set<Long> ASKED = new HashSet<>(), PAINTED = new HashSet<>(), SHOWN = new HashSet<>();
    private static final List<WakingDetailPayload.Wanted> WANTED = new ArrayList<>();
    private static ResourceLocation world;
    private static boolean night;

    private WakingDetailClient() {
    }

    public static void receive(WakingDetailPayload payload) {
        final byte[] columns = WakingDetail.inflate(payload.columns());
        if (columns == null || !payload.world().equals(world)) {
            return;
        }
        PLATES.put(payload.plate(), columns);
        // shadows and rock spill onto the neighbours
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                PAINTED.remove(ChunkPos.asLong(ChunkPos.getX(payload.plate()) + x, ChunkPos.getZ(payload.plate()) + z));
            }
        }
    }

    static void open(@Nullable ResourceLocation now) {
        ASKED.clear();
        world = now;
    }

    /** The tiles shown on the last frame will be requested again: the terrain may have filled in. */
    static void again() {
        ASKED.removeAll(SHOWN);
    }

    static void clear() {
        PLATES.clear();
        PAINTING.clear();
        PAINTED.clear();
        ASKED.clear();
        IMAGES.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        IMAGES.clear();
    }

    /** The 8-block cells have changed in these sheets. */
    static void stale() {
        PAINTED.clear();
    }

    /** At the start of every close-up frame. */
    static void begin(boolean wantNight) {
        if (night != wantNight) {
            night = wantNight;
            PAINTING.clear();
            PAINTED.clear();
        }
        PAINTING.entrySet().removeIf(work -> {
            if (!work.getValue().isDone()) {
                return false;
            }
            try {
                upload(work.getKey(), work.getValue().join());
            } catch (RuntimeException e) {
                TheRift.LOGGER.error("Carreau de la carte des eveils non dessine", e);
            }
            return true;
        });
        SHOWN.clear();
    }

    /** Image of this tile, {@code null} while it is not ready. {@code sheets}: 8-block cells of a sheet. */
    @Nullable
    static ResourceLocation image(int x, int z, Function<Long, byte[]> sheets) {
        final long plate = ChunkPos.asLong(x, z);
        SHOWN.add(plate);
        if (ASKED.add(plate)) {
            final byte[] have = PLATES.get(plate);
            WANTED.add(new WakingDetailPayload.Wanted(plate, have == null ? 0 : WakingDetail.print(have)));
        }
        if (PAINTING.size() < PAINTERS && !PAINTING.containsKey(plate) && PAINTED.add(plate)) {
            final byte[][] around = new byte[9][], cells = new byte[9][];
            final int side = 4, sx = Math.floorDiv(x, side), sz = Math.floorDiv(z, side);
            for (int i = 0; i < 9; i++) {
                around[i] = PLATES.get(ChunkPos.asLong(x + i % 3 - 1, z + i / 3 - 1));
                cells[i] = sheets.apply(ChunkPos.asLong(sx + i % 3 - 1, sz + i / 3 - 1));
            }
            final boolean dark = night;
            PAINTING.put(plate, CompletableFuture.supplyAsync(() -> WakingDetailArt.paint(around, cells, x, z, dark), Util.backgroundExecutor()));
        }
        return IMAGES.get(plate);
    }

    static void end() {
        for (int i = 0; i < WANTED.size(); i += WakingDetailPayload.Ask.MOST) {
            PacketDistributor.sendToServer(new WakingDetailPayload.Ask(List.copyOf(WANTED.subList(i, Math.min(WANTED.size(), i + WakingDetailPayload.Ask.MOST)))));
        }
        WANTED.clear();
        if (IMAGES.size() > MOST_IMAGES) {
            IMAGES.entrySet().removeIf(one -> {
                if (SHOWN.contains(one.getKey())) {
                    return false;
                }
                PAINTED.remove(one.getKey());
                Minecraft.getInstance().getTextureManager().release(one.getValue());
                return true;
            });
        }
    }

    private static void upload(long plate, @Nullable int[] argb) {
        if (argb == null) {
            return;
        }
        final NativeImage image = new NativeImage(WakingDetail.PLATE, WakingDetail.PLATE, false);
        for (int i = 0; i < argb.length; i++) {
            final int c = argb[i];
            image.setPixelRGBA(i % WakingDetail.PLATE, i / WakingDetail.PLATE, c & 0xFF00FF00 | c >> 16 & 0xFF | (c & 0xFF) << 16);
        }
        final ResourceLocation id = TheRift.id("waking_detail/" + ChunkPos.getX(plate) + "_" + ChunkPos.getZ(plate));
        final DynamicTexture texture = new DynamicTexture(image);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        texture.bind(); // otherwise the edge of a reduced tile takes the colour of the opposite edge
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        IMAGES.put(plate, id);
    }
}

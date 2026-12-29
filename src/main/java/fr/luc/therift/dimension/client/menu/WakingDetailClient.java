package fr.luc.therift.dimension.client.menu;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.respawn.WakingDetail;
import fr.luc.therift.dimension.respawn.WakingDetailPayload;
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

/** Carreaux de la carte des eveils vue de pres : demandes au serveur quand ils se montrent, gardes tant qu'on reste dans le meme monde, et leurs images. */
public final class WakingDetailClient {
    private static final int MOST_IMAGES = 700, PAINTERS = 8;
    private static final Map<Long, byte[]> PLATES = new HashMap<>();
    private static final Map<Long, ResourceLocation> IMAGES = new HashMap<>();
    private static final Map<Long, CompletableFuture<int[]>> PAINTING = new HashMap<>();
    /** Demandes depuis l'ouverture de la carte ; dessines, meme s'il n'y a rien a y montrer ; vus a cette image. */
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
        // ombres et roche debordent sur les voisins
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

    /** Les carreaux montres a la derniere image seront redemandes : le terrain s'y est peut-etre complete. */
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

    /** Les cases de 8 blocs ont change dans ces feuilles. */
    static void stale() {
        PAINTED.clear();
    }

    /** Au debut de chaque image vue de pres. */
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

    /** Image de ce carreau, {@code null} tant qu'elle n'est pas prete. {@code sheets} : cases de 8 blocs d'une feuille. */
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
        texture.bind(); // sinon le bord d'un carreau reduit prend la couleur du bord oppose
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        IMAGES.put(plate, id);
    }
}

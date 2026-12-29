package fr.luc.therift.dimension.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.luc.therift.TheRift;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.joml.Vector3f;

/** Clips d'un {@code .bbmodel} joues par un rendu a nous : {@code animations/block/<nom>.json}, relus par F3+T, meme courbe que Blockbench. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
final class BlockClips {
    private static final List<BlockClips> ALL = new ArrayList<>();

    private final String name;
    /** Clip, os et canal -> cles (temps, x, y, z, courbe). */
    private final Map<String, float[][]> keys = new HashMap<>();
    private boolean loaded;

    BlockClips(String name) {
        this.name = name;
        ALL.add(this);
    }

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> ALL.forEach(clips -> {
            clips.keys.clear();
            clips.loaded = false;
        }));
    }

    /** Valeur du canal a ce moment (secondes) ; {@code rest} partout si le clip ne le touche pas. */
    void sample(String clip, String bone, String channel, float time, Vector3f out, float rest) {
        if (!loaded) {
            load();
        }
        final float[][] row = keys.get(clip + "/" + bone + "/" + channel);
        if (row == null) {
            out.set(rest);
            return;
        }
        int next = 0;
        while (next < row.length && row[next][0] <= time) {
            next++;
        }
        if (next == 0 || next == row.length) {
            final float[] key = row[Math.min(next, row.length - 1)];
            out.set(key[1], key[2], key[3]);
            return;
        }
        final float[] a = row[next - 1], b = row[next], before = row[Math.max(0, next - 2)], after = row[Math.min(row.length - 1, next + 1)];
        final float f = (time - a[0]) / (b[0] - a[0]);
        for (int i = 0; i < 3; i++) {
            out.setComponent(i, a[4] == 0 ? Mth.lerp(f, a[i + 1], b[i + 1]) : Mth.catmullrom(f, before[i + 1], a[i + 1], b[i + 1], after[i + 1]));
        }
    }

    private void load() {
        loaded = true;
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(TheRift.id("animations/block/" + name + ".json"))) {
            for (Map.Entry<String, JsonElement> clip : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("clips").entrySet()) {
                for (Map.Entry<String, JsonElement> bone : clip.getValue().getAsJsonObject().getAsJsonObject("bones").entrySet()) {
                    for (Map.Entry<String, JsonElement> channel : ((JsonObject) bone.getValue()).entrySet()) {
                        final JsonArray rows = channel.getValue().getAsJsonArray();
                        final float[][] row = new float[rows.size()][5];
                        for (int i = 0; i < row.length; i++) {
                            for (int k = 0; k < 5; k++) {
                                row[i][k] = rows.get(i).getAsJsonArray().get(k).getAsFloat();
                            }
                        }
                        keys.put(clip.getKey() + "/" + bone.getKey() + "/" + channel.getKey(), row);
                    }
                }
            }
        } catch (Exception e) {
            TheRift.LOGGER.error("Clips illisibles : {}", name, e);
        }
    }
}

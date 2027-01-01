package team.useless.therift.dimension.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import team.useless.therift.TheRift;
import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Creature clips made in Blockbench (source: the .bbmodel files of {@code blockbench/creatures}), exported by {@code
 * tools/make_creature_clips.py} into {@code assets/therift/animations/creature/<id>.json}. Read at the first render and
 * again after F3+T: a change in Blockbench shows without restarting the game.
 */
public final class CreatureClips {
    private static final Map<String, Map<String, AnimationDefinition>> CACHE = new ConcurrentHashMap<>();

    /** To plug into {@code RegisterClientReloadListenersEvent}: forgets the clips read. */
    public static final ResourceManagerReloadListener RELOAD = manager -> CACHE.clear();

    private CreatureClips() {
    }

    /** Clip {@code animation.<creature>.<clip>} of the .bbmodel, or null if it does not exist. */
    @Nullable
    static AnimationDefinition get(String creature, String clip) {
        return CACHE.computeIfAbsent(creature, CreatureClips::load).get(clip);
    }

    /**
     * Like {@link KeyframeAnimations#animate}, but the bones are found through {@code parts}: in Minecraft, a bone named
     * "root" always means the root of the model, not the "root" bone of the .bbmodel.
     */
    static void apply(AnimationDefinition clip, float ticks, float weight, Function<String, ModelPart> parts, Vector3f cache) {
        final float seconds = clip.looping() ? (Math.max(0, ticks) / 20f) % clip.lengthInSeconds() : Math.max(0, ticks) / 20f;
        for (Map.Entry<String, List<AnimationChannel>> bone : clip.boneAnimations().entrySet()) {
            final ModelPart part = parts.apply(bone.getKey());
            if (part == null) {
                continue;
            }
            for (AnimationChannel channel : bone.getValue()) {
                final Keyframe[] keys = channel.keyframes();
                final int i = Math.max(0, Mth.binarySearch(0, keys.length, k -> seconds <= keys[k].timestamp()) - 1);
                final int j = Math.min(keys.length - 1, i + 1);
                final float alpha = j != i
                        ? Mth.clamp((seconds - keys[i].timestamp()) / (keys[j].timestamp() - keys[i].timestamp()), 0, 1) : 0;
                keys[j].interpolation().apply(cache, alpha, keys, i, j, weight);
                channel.target().apply(part, cache);
            }
        }
    }

    private static Map<String, AnimationDefinition> load(String creature) {
        final Map<String, AnimationDefinition> clips = new HashMap<>();
        final var id = TheRift.id("animations/creature/" + creature + ".json");
        final var resource = Minecraft.getInstance().getResourceManager().getResource(id);
        if (resource.isEmpty()) {
            TheRift.LOGGER.warn("Clips introuvables : {}", id);
            return clips;
        }
        try (Reader reader = resource.get().openAsReader()) {
            final JsonObject root = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("clips");
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                clips.put(entry.getKey(), clip(entry.getValue().getAsJsonObject()));
            }
        } catch (Exception e) {
            TheRift.LOGGER.error("Clips illisibles : {}", id, e);
        }
        return clips;
    }

    private static AnimationDefinition clip(JsonObject json) {
        final var builder = AnimationDefinition.Builder.withLength(json.get("length").getAsFloat());
        if (json.get("loop").getAsBoolean()) {
            builder.looping();
        }
        for (Map.Entry<String, JsonElement> bone : json.getAsJsonObject("bones").entrySet()) {
            final JsonObject channels = bone.getValue().getAsJsonObject();
            channel(builder, bone.getKey(), channels, "rotation", AnimationChannel.Targets.ROTATION);
            channel(builder, bone.getKey(), channels, "position", AnimationChannel.Targets.POSITION);
            channel(builder, bone.getKey(), channels, "scale", AnimationChannel.Targets.SCALE);
        }
        return builder.build();
    }

    private static void channel(AnimationDefinition.Builder builder, String bone, JsonObject channels, String name,
                                AnimationChannel.Target target) {
        final JsonArray rows = channels.getAsJsonArray(name);
        if (rows == null || rows.isEmpty()) {
            return;
        }
        final Keyframe[] keys = new Keyframe[rows.size()];
        for (int i = 0; i < keys.length; i++) {
            final JsonArray k = rows.get(i).getAsJsonArray();
            final float x = k.get(1).getAsFloat(), y = k.get(2).getAsFloat(), z = k.get(3).getAsFloat();
            final var value = switch (name) {
                case "rotation" -> KeyframeAnimations.degreeVec(x, y, z);
                case "position" -> KeyframeAnimations.posVec(x, y, z);
                default -> KeyframeAnimations.scaleVec(x, y, z);
            };
            keys[i] = new Keyframe(k.get(0).getAsFloat(), value,
                    k.get(4).getAsInt() == 1 ? AnimationChannel.Interpolations.CATMULLROM : AnimationChannel.Interpolations.LINEAR);
        }
        builder.addAnimation(bone, new AnimationChannel(target, keys));
    }
}

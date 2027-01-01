package team.useless.therift.dimension.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import team.useless.therift.TheRift;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * An animated {@code .bbmodel}, outside Minecraft's models: {@code meshes/<name>.json} and {@code animations/block/<name>.json},
 * textures {@code entity/<name>} and {@code entity/<name>_glow}. Several clips add up. Everything reloads with F3+T.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
final class ClipMesh {
    private static final List<ClipMesh> ALL = new ArrayList<>();

    /** A clip and its time, in seconds. */
    record Play(String clip, float time) {
    }

    private record Quad(float[] corners, float[] uv, Vector3f normal, boolean lit) {
    }

    private record Bone(String name, int parent, Vector3f pivot, Vector3f rotation, List<Quad> quads) {
    }

    private final String name;
    private final BlockClips clips;
    private final RenderType body, glow;
    private List<Bone> bones;

    ClipMesh(String name) {
        this.name = name;
        clips = new BlockClips(name);
        final ResourceLocation texture = TheRift.id("textures/entity/" + name + ".png");
        body = RenderType.entityCutoutNoCull(texture);
        glow = RenderType.entityTranslucentEmissive(texture.withPath(path -> path.replace(".png", "_glow.png")));
        ALL.add(this);
    }

    @SubscribeEvent
    public static void onReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> ALL.forEach(mesh -> mesh.bones = null));
    }

    private void load() {
        bones = List.of();
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(TheRift.id("meshes/" + name + ".json"))) {
            final List<Bone> read = new ArrayList<>();
            for (JsonElement each : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("bones")) {
                final JsonObject bone = each.getAsJsonObject();
                final List<Quad> quads = new ArrayList<>();
                bone.getAsJsonArray("cubes").forEach(cube -> cube(cube.getAsJsonObject(), quads));
                read.add(new Bone(bone.get("name").getAsString(), bone.get("parent").getAsInt(), vector(bone, "pivot"), vector(bone, "rotation"), quads));
            }
            bones = read;
        } catch (Exception e) {
            TheRift.LOGGER.error("Forme illisible : {}", name, e);
        }
    }

    private static Vector3f vector(JsonObject of, String name) {
        final JsonArray row = of.getAsJsonArray(name);
        return new Vector3f(row.get(0).getAsFloat(), row.get(1).getAsFloat(), row.get(2).getAsFloat());
    }

    /** Blockbench's order: z, then y, then x. */
    private static Quaternionf turn(float x, float y, float z) {
        return new Quaternionf().rotationZYX(z * Mth.DEG_TO_RAD, y * Mth.DEG_TO_RAD, x * Mth.DEG_TO_RAD);
    }

    private static void cube(JsonObject cube, List<Quad> out) {
        final Vector3f a = vector(cube, "from").div(16), b = vector(cube, "to").div(16), origin = vector(cube, "origin").div(16), angles = vector(cube, "rotation");
        final Quaternionf turn = turn(angles.x, angles.y, angles.z);
        for (var face : cube.getAsJsonObject("faces").entrySet()) {
            // corners: top left, bottom left, bottom right, top right, seen from outside
            final float[] c = switch (face.getKey()) {
                case "north" -> new float[]{b.x, b.y, a.z, b.x, a.y, a.z, a.x, a.y, a.z, a.x, b.y, a.z};
                case "south" -> new float[]{a.x, b.y, b.z, a.x, a.y, b.z, b.x, a.y, b.z, b.x, b.y, b.z};
                case "east" -> new float[]{b.x, b.y, b.z, b.x, a.y, b.z, b.x, a.y, a.z, b.x, b.y, a.z};
                case "west" -> new float[]{a.x, b.y, a.z, a.x, a.y, a.z, a.x, a.y, b.z, a.x, b.y, b.z};
                case "up" -> new float[]{a.x, b.y, a.z, a.x, b.y, b.z, b.x, b.y, b.z, b.x, b.y, a.z};
                default -> new float[]{a.x, a.y, b.z, a.x, a.y, a.z, b.x, a.y, a.z, b.x, a.y, b.z};
            };
            final Vector3f normal = turn.transform(switch (face.getKey()) {
                case "north" -> new Vector3f(0, 0, -1);
                case "south" -> new Vector3f(0, 0, 1);
                case "east" -> new Vector3f(1, 0, 0);
                case "west" -> new Vector3f(-1, 0, 0);
                case "up" -> new Vector3f(0, 1, 0);
                default -> new Vector3f(0, -1, 0);
            });
            for (int i = 0; i < 12; i += 3) {
                final Vector3f p = turn.transform(new Vector3f(c[i], c[i + 1], c[i + 2]).sub(origin)).add(origin);
                c[i] = p.x;
                c[i + 1] = p.y;
                c[i + 2] = p.z;
            }
            final JsonArray uv = face.getValue().getAsJsonArray();
            final float u0 = uv.get(0).getAsFloat(), v0 = uv.get(1).getAsFloat(), u1 = uv.get(2).getAsFloat(), v1 = uv.get(3).getAsFloat();
            out.add(new Quad(c, new float[]{u0, v0, u0, v1, u1, v1, u1, v0}, normal, uv.get(4).getAsInt() != 0));
        }
    }

    /**
     * Coordinates of a bone at the last draw, pivot at the origin, one block per unit; {@code null} if it does not
     * exist.
     */
    @Nullable
    PoseStack.Pose bone(PoseStack.Pose[] poses, String bone) {
        for (int i = 0; i < poses.length; i++) {
            final Bone each = bones.get(i);
            if (each.name.equals(bone)) {
                final PoseStack.Pose at = poses[i].copy();
                at.pose().translate(each.pivot.x / 16, each.pivot.y / 16, each.pivot.z / 16);
                return at;
            }
        }
        return null;
    }

    /**
     * @param shine strength of the glow, from 0 to 1
     * @return coordinates of each bone, for {@link #bone}
     */
    PoseStack.Pose[] draw(PoseStack pose, MultiBufferSource buffers, int light, float shine, Play... plays) {
        if (bones == null) {
            load();
        }
        final PoseStack.Pose[] poses = new PoseStack.Pose[bones.size()];
        final Vector3f move = new Vector3f(), turn = new Vector3f(), size = new Vector3f(), v = new Vector3f();
        for (int i = 0; i < poses.length; i++) {
            final Bone bone = bones.get(i);
            move.set(bone.pivot);
            turn.set(bone.rotation);
            size.set(1);
            for (Play play : plays) {
                clips.sample(play.clip, bone.name, "position", play.time, v, 0);
                move.add(v);
                clips.sample(play.clip, bone.name, "rotation", play.time, v, 0);
                turn.add(v);
                clips.sample(play.clip, bone.name, "scale", play.time, v, 1);
                size.mul(v);
            }
            pose.pushPose();
            if (bone.parent >= 0) {
                pose.last().pose().set(poses[bone.parent].pose());
                pose.last().normal().set(poses[bone.parent].normal());
            }
            pose.translate(move.x / 16, move.y / 16, move.z / 16);
            pose.mulPose(turn(turn.x, turn.y, turn.z));
            if (size.x != 1 || size.y != 1 || size.z != 1) {
                pose.scale(size.x, size.y, size.z);
            }
            pose.translate(-bone.pivot.x / 16, -bone.pivot.y / 16, -bone.pivot.z / 16);
            poses[i] = pose.last().copy();
            pose.popPose();
        }
        quads(poses, buffers.getBuffer(body), 1, light, 0, false);
        if (shine > 0.01f) {
            quads(poses, buffers.getBuffer(glow), shine, LightTexture.FULL_BRIGHT, 0.002f, true);
        }
        return poses;
    }

    private void quads(PoseStack.Pose[] poses, VertexConsumer buffer, float alpha, int light, float lift, boolean litOnly) {
        for (int i = 0; i < poses.length; i++) {
            for (Quad q : bones.get(i).quads) {
                if (litOnly && !q.lit) {
                    continue;
                }
                for (int k = 0; k < 4; k++) {
                    buffer.addVertex(poses[i], q.corners[3 * k] + q.normal.x * lift, q.corners[3 * k + 1] + q.normal.y * lift, q.corners[3 * k + 2] + q.normal.z * lift)
                            .setColor(1, 1, 1, alpha).setUv(q.uv[2 * k], q.uv[2 * k + 1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                            .setNormal(poses[i], q.normal.x, q.normal.y, q.normal.z);
                }
            }
        }
    }
}

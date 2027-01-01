package team.useless.therift.dimension.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.respawn.WakingCocoonPayload;
import team.useless.therift.dimension.respawn.WakingMapActionPayload;
import team.useless.therift.dimension.respawn.WakingMapItem;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

/**
 * Travel by the waking map (asked by the team, 29 December 2026): eight stone petals rise from the ground around the player and close on them; they
 * see the inside, veined with amber, while the arrival is drawn; then the cocoon blooms in front of the chosen stone. Shapes, drawing and
 * movements: {@code blockbench/waking_stone/waking_cocoon.bbmodel}, exported by {@code tools/make_waking_stone.py}.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class WakingCocoonClient {
    private static final KeyMapping KEY = new KeyMapping("key.therift.waking_map", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K,
            "key.categories.therift");
    private static final ResourceLocation BODY = TheRift.id("textures/entity/waking_cocoon.png"), GLOW = TheRift.id("textures/entity/waking_cocoon_glow.png");
    private static final BlockClips CLIPS = new BlockClips("waking_cocoon");
    /** One tick at the end of the clip is enough to pull everything back into the ground. */
    private static final int OPEN_TICKS = 40, SINK_TICKS = 24;
    /** The traveller stays inside at least this long; at the latest, it opens whatever happens. */
    private static final int COVER_TICKS = 26, LATEST = 600, READY_TICKS = 4;
    /** Flash of light when it closes for good and when it opens (ticks). */
    private static final float FLASH_IN = 5, FLASH_OUT = 9;

    private enum Mode { CLOSE, CUT, COVER, OPEN, SINK }

    /** A cocoon, on a player (while it is closing) or at a place. */
    private static final class Cocoon {
        private final int entity;
        private Vec3 pos;
        private final float yaw;
        private Mode mode;
        private int age;
        /** Speed of the clip; an arrival cocoon, seen by others, rises twice as fast then opens. */
        private float speed = 1;
        private boolean blooms;

        private Cocoon(int entity, Vec3 pos, float yaw, Mode mode) {
            this.entity = entity;
            this.pos = pos;
            this.yaw = yaw;
            this.mode = mode;
        }
    }

    private record Quad(float[] corners, float[] uv, Vector3f normal) {
    }

    private record Bone(String name, int parent, Vector3f pivot, Vector3f rotation, List<Quad> quads) {
    }

    private static final List<Cocoon> COCOONS = new ArrayList<>();
    /** The player's own, while it holds or hides them. */
    private static Cocoon own;
    private static int ready;
    private static Vec3 leftFrom = Vec3.ZERO;
    private static List<Bone> bones = List.of();

    private WakingCocoonClient() {
    }

    // --- key and shapes --------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY);
        WakingMapItem.key = KEY::getTranslatedKeyMessage;
    }

    @SubscribeEvent
    public static void onReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            try (Reader reader = manager.openAsReader(TheRift.id("meshes/waking_cocoon.json"))) {
                final List<Bone> read = new ArrayList<>();
                for (JsonElement each : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("bones")) {
                    final JsonObject bone = each.getAsJsonObject();
                    final List<Quad> quads = new ArrayList<>();
                    bone.getAsJsonArray("cubes").forEach(cube -> cube(cube.getAsJsonObject(), quads));
                    read.add(new Bone(bone.get("name").getAsString(), bone.get("parent").getAsInt(), vector(bone, "pivot"), vector(bone, "rotation"), quads));
                }
                bones = read;
            } catch (Exception e) {
                TheRift.LOGGER.error("Cocon du voyage illisible", e);
            }
        });
    }

    private static Vector3f vector(JsonObject of, String name) {
        final JsonArray row = of.getAsJsonArray(name);
        return new Vector3f(row.get(0).getAsFloat(), row.get(1).getAsFloat(), row.get(2).getAsFloat());
    }

    private static void cube(JsonObject cube, List<Quad> out) {
        final Vector3f a = vector(cube, "from").div(16), b = vector(cube, "to").div(16), origin = vector(cube, "origin").div(16), turn = vector(cube, "rotation");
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
            final Vector3f normal = switch (face.getKey()) {
                case "north" -> new Vector3f(0, 0, -1);
                case "south" -> new Vector3f(0, 0, 1);
                case "east" -> new Vector3f(1, 0, 0);
                case "west" -> new Vector3f(-1, 0, 0);
                case "up" -> new Vector3f(0, 1, 0);
                default -> new Vector3f(0, -1, 0);
            };
            if (turn.y != 0) {
                final float angle = turn.y * Mth.DEG_TO_RAD;
                normal.rotateY(angle);
                for (int i = 0; i < 12; i += 3) {
                    final Vector3f p = new Vector3f(c[i], c[i + 1], c[i + 2]).sub(origin).rotateY(angle).add(origin);
                    c[i] = p.x;
                    c[i + 1] = p.y;
                    c[i + 2] = p.z;
                }
            }
            final JsonArray uv = face.getValue().getAsJsonArray();
            final float u0 = uv.get(0).getAsFloat(), v0 = uv.get(1).getAsFloat(), u1 = uv.get(2).getAsFloat(), v1 = uv.get(3).getAsFloat();
            out.add(new Quad(c, new float[]{u0, v0, u0, v1, u1, v1, u1, v0}, normal));
        }
    }

    // --- sequence -------------------------------------------------------------------------------------------------

    public static void receive(WakingCocoonPayload payload) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        final boolean mine = payload.entity() == mc.player.getId();
        final Cocoon held = COCOONS.stream().filter(c -> c.entity >= 0 && c.entity == payload.entity() && c.mode == Mode.CLOSE).findFirst().orElse(null);
        switch (payload.step()) {
            case WakingCocoonPayload.CLOSE -> {
                final Cocoon cocoon = new Cocoon(payload.entity(), payload.pos(), payload.yaw(), Mode.CLOSE);
                COCOONS.remove(held);
                COCOONS.add(cocoon);
                if (mine) {
                    own = cocoon;
                }
            }
            case WakingCocoonPayload.CUT -> {
                if (held != null) {
                    held.mode = Mode.CUT;
                    held.age = Math.min(held.age, WakingCocoonPayload.CLOSE_TICKS);
                }
                if (mine) {
                    own = null;
                }
            }
            case WakingCocoonPayload.COVER -> {
                COCOONS.remove(held);
                own = new Cocoon(-1, payload.pos(), payload.yaw(), Mode.COVER);
                COCOONS.add(own);
                ready = 0;
                leftFrom = mc.player.position();
            }
            case WakingCocoonPayload.LEAVE -> {
                COCOONS.remove(held);
                COCOONS.add(new Cocoon(-1, payload.pos(), held == null ? payload.yaw() : held.yaw, Mode.SINK));
            }
            default -> {
                final Cocoon cocoon = new Cocoon(-1, payload.pos(), payload.yaw(), Mode.CLOSE);
                cocoon.speed = 2;
                cocoon.blooms = true;
                COCOONS.add(cocoon);
            }
        }
    }

    /** The player's cocoon is closed: it is all there is to see. */
    static boolean covers() {
        return own != null && own.mode == Mode.COVER;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        COCOONS.clear();
        own = null;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        final LocalPlayer player = mc.player;
        final ClientLevel level = mc.level;
        if (level == null || player == null) {
            COCOONS.clear();
            own = null;
            return;
        }
        while (KEY.consumeClick()) {
            if (own == null && !SceneHold.active() && !RiftPassage.active()) {
                PacketDistributor.sendToServer(new WakingMapActionPayload("", Optional.empty()));
            }
        }
        if (mc.isPaused()) {
            return;
        }
        for (Cocoon c : List.copyOf(COCOONS)) {
            tick(level, player, c);
        }
    }

    private static void tick(ClientLevel level, LocalPlayer player, Cocoon c) {
        final Entity on = c.entity < 0 ? null : level.getEntity(c.entity);
        if (on != null && c.mode == Mode.CLOSE) {
            c.pos = on.position();
        }
        c.age += c.mode == Mode.CUT ? -3 : 1;
        final RandomSource random = level.random;
        switch (c.mode) {
            case CLOSE -> {
                if (on == null && c.entity >= 0) {
                    // gone out of sight
                    c.mode = Mode.CUT;
                    if (own == c) {
                        own = null;
                    }
                }
                final float part = c.age * c.speed / WakingCocoonPayload.CLOSE_TICKS;
                if (part < 0.5f) {
                    dust(level, c.pos, random, 1);
                }
                if (part < 1) {
                    final double angle = c.age * 0.45, r = 1.35 - 0.5 * part;
                    for (int i = 0; i < 2; i++) {
                        level.addParticle(ParticleContent.TEMPLE_SPARK.get(), c.pos.x + Math.cos(angle + i * Math.PI) * r, c.pos.y + 0.1 + 2 * part, c.pos.z + Math.sin(angle + i * Math.PI) * r,
                                0, 0.05, 0);
                    }
                }
                if (c.blooms && part >= 1.15f) {
                    open(level, c);
                }
            }
            case CUT -> {
                if (c.age <= 0) {
                    COCOONS.remove(c);
                }
            }
            case COVER -> {
                final BlockPos at = player.blockPosition();
                final boolean there = player.position().distanceToSqr(c.pos) < 16 || player.position().distanceToSqr(leftFrom) > 64;
                ready = there && (level.isOutsideBuildHeight(at.getY()) || Minecraft.getInstance().levelRenderer.isSectionCompiled(at)) ? ready + 1 : 0;
                if (c.age >= COVER_TICKS && ready >= READY_TICKS || c.age >= LATEST) {
                    c.pos = player.position();
                    open(level, c);
                }
            }
            case OPEN -> {
                if (c.age == 23) {
                    dust(level, c.pos, random, 10);
                }
                if (own == c && c.age > 12) {
                    own = null;
                }
                if (c.age >= OPEN_TICKS) {
                    COCOONS.remove(c);
                }
            }
            case SINK -> {
                if (c.age > 4 && c.age < 18) {
                    dust(level, c.pos, random, 1);
                }
                if (c.age >= SINK_TICKS) {
                    COCOONS.remove(c);
                }
            }
        }
    }

    private static void open(ClientLevel level, Cocoon c) {
        c.mode = Mode.OPEN;
        c.age = 0;
        c.speed = 1;
        level.playLocalSound(c.pos.x, c.pos.y + 1, c.pos.z, SoundContent.WAKING_COCOON_OPEN.get(), SoundSource.PLAYERS, 0.9f, 1, false);
        for (int i = 0; i < 36; i++) {
            final double a = level.random.nextDouble() * Math.PI * 2, out = 0.06 + level.random.nextDouble() * 0.14;
            level.addParticle(ParticleContent.TEMPLE_SPARK.get(), c.pos.x + Math.cos(a) * 0.9, c.pos.y + 0.4 + level.random.nextDouble() * 1.8, c.pos.z + Math.sin(a) * 0.9,
                    Math.cos(a) * out, 0.05 + level.random.nextDouble() * 0.12, Math.sin(a) * out);
        }
    }

    private static void dust(ClientLevel level, Vec3 at, RandomSource random, int count) {
        for (int i = 0; i < count; i++) {
            final double a = random.nextDouble() * Math.PI * 2;
            level.addParticle(ParticleContent.RIFT_DUST_PUFF.get(), at.x + Math.cos(a) * 1.15, at.y + 0.1, at.z + Math.sin(a) * 1.15, Math.cos(a) * 0.04, 0.03, Math.sin(a) * 0.04);
        }
    }

    /** Caught in the cocoon: you look around, you do not walk. Crouching cancels it (server). */
    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        if (own != null && event.getEntity() == Minecraft.getInstance().player && (own.mode == Mode.CLOSE || own.mode == Mode.COVER)) {
            final var input = event.getInput();
            input.forwardImpulse = input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = input.jumping = false;
        }
    }

    // --- drawing
    // ------------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        final boolean last = event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL;
        if (COCOONS.isEmpty() || !last && event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || last && !covers()) {
            return;
        }
        final Minecraft mc = Minecraft.getInstance();
        final float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        final Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        final MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        final PoseStack pose = new PoseStack();
        if (last) {
            // closed: the world changes outside, only the inside is seen, around the eye even in third person
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            night(pose, buffers);
            pose.translate(0, -1.62f, 0);
            draw(own, partial, pose, buffers, LightTexture.pack(7, 3));
        } else {
            final Vec3 eye = event.getCamera().getPosition();
            for (Cocoon c : COCOONS) {
                if (c.mode == Mode.COVER) {
                    continue;
                }
                final Entity on = c.entity < 0 || c.mode != Mode.CLOSE ? null : mc.level.getEntity(c.entity);
                final Vec3 at = (on == null ? c.pos : on.getPosition(partial)).subtract(eye);
                if (at.lengthSqr() > 128 * 128) {
                    continue;
                }
                pose.pushPose();
                pose.translate(at.x, at.y, at.z);
                draw(c, partial, pose, buffers, LevelRenderer.getLightColor(mc.level, BlockPos.containing(c.pos.x, c.pos.y + 1, c.pos.z)));
                pose.popPose();
            }
        }
        buffers.endBatch();
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    /** Dark background behind the petals: nothing from outside shows between them. */
    private static void night(PoseStack pose, MultiBufferSource.BufferSource buffers) {
        final VertexConsumer b = buffers.getBuffer(RenderType.debugQuads());
        final float r = 4;
        final float[][] faces = {{-r, -r, -r, r, -r, -r, r, r, -r, -r, r, -r}, {-r, -r, r, -r, r, r, r, r, r, r, -r, r}, {-r, -r, -r, -r, r, -r, -r, r, r, -r, -r, r},
                {r, -r, -r, r, -r, r, r, r, r, r, r, -r}, {-r, -r, -r, -r, -r, r, r, -r, r, r, -r, -r}, {-r, r, -r, r, r, -r, r, r, r, -r, r, r}};
        for (float[] f : faces) {
            for (int i = 0; i < 12; i += 3) {
                b.addVertex(pose.last(), f[i], f[i + 1], f[i + 2]).setColor(14, 10, 20, 255);
            }
        }
        buffers.endBatch();
    }

    private static void draw(Cocoon c, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        final float age = Math.max(0, c.age + (c.mode == Mode.CUT ? -3 : 1) * partial), time = age * c.speed / 20;
        final String clip = switch (c.mode) {
            case CLOSE, CUT -> "close";
            case COVER -> "hold";
            case OPEN -> "open";
            case SINK -> "sink";
        };
        // the light rises with the petals, beats once closed, and goes out when they return into the ground
        final float glow = switch (c.mode) {
            case CLOSE, CUT -> 0.35f + 0.65f * Mth.clamp((time - 0.6f) / 1.1f, 0, 1);
            case COVER -> 0.78f + 0.22f * Mth.sin(time * Mth.PI * 1.6f);
            case OPEN -> 1 - Mth.clamp((time - 1.3f) / 0.6f, 0, 1);
            case SINK -> 1 - Mth.clamp((time - 0.5f) / 0.6f, 0, 1);
        };
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - Math.round(c.yaw / 45) * 45));
        final PoseStack.Pose[] poses = new PoseStack.Pose[bones.size()];
        final Vector3f v = new Vector3f();
        for (int i = 0; i < poses.length; i++) {
            final Bone bone = bones.get(i);
            pose.pushPose();
            if (bone.parent >= 0) {
                pose.last().pose().set(poses[bone.parent].pose());
                pose.last().normal().set(poses[bone.parent].normal());
            }
            CLIPS.sample(clip, bone.name, "position", c.mode == Mode.COVER ? time % 4 : time, v, 0);
            pose.translate((v.x + bone.pivot.x) / 16, (v.y + bone.pivot.y) / 16, (v.z + bone.pivot.z) / 16);
            CLIPS.sample(clip, bone.name, "rotation", c.mode == Mode.COVER ? time % 4 : time, v, 0);
            pose.mulPose(Axis.YP.rotationDegrees(v.y + bone.rotation.y));
            pose.mulPose(Axis.XP.rotationDegrees(v.x + bone.rotation.x));
            CLIPS.sample(clip, bone.name, "scale", time, v, 1);
            pose.scale(v.x, v.y, v.z);
            pose.translate(-bone.pivot.x / 16, -bone.pivot.y / 16, -bone.pivot.z / 16);
            poses[i] = pose.last().copy();
            pose.popPose();
        }
        quads(poses, buffers.getBuffer(RenderType.entityCutoutNoCull(BODY)), 1, light, 0);
        if (glow > 0.01f) {
            quads(poses, buffers.getBuffer(RenderType.entityTranslucentEmissive(GLOW)), glow, LightTexture.FULL_BRIGHT, 0.0015f);
        }
        pose.popPose();
    }

    private static void quads(PoseStack.Pose[] poses, VertexConsumer buffer, float alpha, int light, float lift) {
        for (int i = 0; i < poses.length; i++) {
            for (Quad q : bones.get(i).quads) {
                for (int k = 0; k < 4; k++) {
                    buffer.addVertex(poses[i], q.corners[3 * k] + q.normal.x * lift, q.corners[3 * k + 1] + q.normal.y * lift, q.corners[3 * k + 2] + q.normal.z * lift)
                            .setColor(1, 1, 1, alpha).setUv(q.uv[2 * k], q.uv[2 * k + 1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                            .setNormal(poses[i], q.normal.x, q.normal.y, q.normal.z);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (covers()) {
            event.setCanceled(true);
        }
    }

    /** The view narrows as it closes, then relaxes at once. */
    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (own == null || !event.usedConfiguredFov()) {
            return;
        }
        final float age = own.age + (float) event.getPartialTick();
        final float tight = switch (own.mode) {
            case CLOSE -> Mth.clamp((age - 14) / 26, 0, 1);
            case COVER -> 1;
            case OPEN -> 1 - Mth.clamp(age / 8, 0, 1);
            default -> 0;
        };
        event.setFOV(event.getFOV() * (1 - 0.1 * tight * tight * (3 - 2 * tight)));
    }

    /** Amber flash: the moment you are carried away, and the moment the cocoon opens. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGui(RenderGuiEvent.Post event) {
        if (own == null) {
            return;
        }
        final float age = own.age + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        final float light = switch (own.mode) {
            case CLOSE -> Mth.clamp((age - (WakingCocoonPayload.CLOSE_TICKS - FLASH_IN)) / FLASH_IN, 0, 1) * 0.7f
                    * (1 - Mth.clamp((age - WakingCocoonPayload.CLOSE_TICKS - 4) / FLASH_OUT, 0, 1)); // the arrival is still loading
            case COVER -> 0.7f * (1 - Mth.clamp(age / FLASH_OUT, 0, 1));
            case OPEN -> 0.6f * (1 - Mth.clamp(age / FLASH_OUT, 0, 1));
            default -> 0;
        };
        if (light > 0) {
            final GuiGraphics graphics = event.getGuiGraphics();
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 2000);
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (int) (light * 255) << 24 | 0xFFCF82);
            graphics.pose().popPose();
        }
    }
}

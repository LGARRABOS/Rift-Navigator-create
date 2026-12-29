package fr.luc.therift.dimension.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.WakingStoneContent;
import fr.luc.therift.dimension.respawn.WakingStoneBlockEntity;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector3f;

/**
 * Petales, cristal et lueur de la pierre de reapparition. Les mouvements viennent des clips « wake » et « idle » de
 * {@code blockbench/waking_stone/waking_stone.bbmodel} (exportes par {@code tools/make_waking_stone.py}, relus par F3+T).
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class WakingStoneRenderer implements BlockEntityRenderer<WakingStoneBlockEntity> {
    /** Petales dans l'ordre du modele : un huitieme de tour entre deux, un grand puis un petit. */
    private static final String[] SHELLS = {"n", "nw", "w", "sw", "s", "se", "e", "ne"};
    private static final float HINGE_Y = 3 / 16f, HINGE_Z = 3 / 16f;
    private static final float CORE_Y = 10 / 16f;

    /** Morceaux d'une des deux pierres. */
    private record Parts(String name, ModelResourceLocation baseGlow, ModelResourceLocation side, ModelResourceLocation sideGlow, ModelResourceLocation corner,
                         ModelResourceLocation cornerGlow, ModelResourceLocation core, ModelResourceLocation coreGlow) {
        static Parts of(String name) {
            return new Parts(name, part(name + "_glow"), part(name + "_side"), part(name + "_side_glow"), part(name + "_corner"), part(name + "_corner_glow"),
                    part(name + "_core"), part(name + "_core_glow"));
        }
    }

    private static final Parts WAKING = Parts.of("waking_stone"), WAYFARER = Parts.of("wayfarer_stone");
    /** Pierre, clip et os -> cles (temps, x, y, z, courbe). */
    private static final Map<String, float[][]> KEYS = new HashMap<>();

    private final RandomSource random = RandomSource.create();
    private final Vector3f move = new Vector3f();
    /** Pierre en cours de dessin. */
    private Parts parts = WAKING;

    private static ModelResourceLocation part(String name) {
        return ModelResourceLocation.standalone(TheRift.id("block/" + name));
    }

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional event) {
        for (Parts p : new Parts[]{WAKING, WAYFARER}) {
            for (ModelResourceLocation part : new ModelResourceLocation[]{p.baseGlow, p.side, p.sideGlow, p.corner, p.cornerGlow, p.core, p.coreGlow}) {
                event.register(part);
            }
        }
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(WakingStoneContent.STONE_BE.get(), context -> new WakingStoneRenderer());
    }

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> KEYS.clear());
    }

    @Override
    public void render(WakingStoneBlockEntity stone, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        parts = stone.getBlockState().is(WakingStoneContent.WAYFARER) ? WAYFARER : WAKING;
        final float open = stone.open(partialTick), wake = open / 20, idle = stone.idle(partialTick) / 20;
        float glow = Mth.clamp((wake - 0.15f) / 1.1f, 0, 1);
        glow *= glow * (3 - 2 * glow) * (0.94f + 0.06f * Mth.sin(idle * Mth.PI));
        draw(parts.baseGlow, pose, buffers, glow, overlay);
        for (int i = 0; i < SHELLS.length; i++) {
            pose.pushPose();
            pose.rotateAround(Axis.YP.rotationDegrees(45 * i), 0.5f, 0, 0.5f);
            sample("wake", "shell_" + SHELLS[i], "rotation", wake);
            pose.rotateAround(Axis.XP.rotationDegrees(move.x), 0.5f, HINGE_Y, HINGE_Z);
            draw(i % 2 == 0 ? parts.side : parts.corner, i % 2 == 0 ? parts.sideGlow : parts.cornerGlow, pose, buffers, glow, light, overlay);
            pose.popPose();
        }
        pose.pushPose();
        sample("wake", "core", "position", wake);
        float y = move.y;
        sample("wake", "core", "rotation", wake);
        float turn = move.y;
        if (idle > 0) {
            // le repos s'ajoute a l'eveil : la fermeture part de la ou en est le cristal
            sample("idle", "core", "position", 0);
            final float rest = move.y;
            sample("idle", "core", "position", idle % 4);
            y += (move.y - rest) * open / WakingStoneBlockEntity.WAKE_TICKS;
            sample("idle", "core", "rotation", idle % 4);
            turn += move.y;
        }
        pose.translate(0, y / 16, 0);
        pose.rotateAround(Axis.YP.rotationDegrees(turn), 0.5f, CORE_Y, 0.5f);
        draw(parts.core, parts.coreGlow, pose, buffers, glow, light, overlay);
        pose.popPose();
    }

    private void draw(ModelResourceLocation body, ModelResourceLocation bright, PoseStack pose, MultiBufferSource buffers, float glow, int light, int overlay) {
        quads(body, pose, buffers.getBuffer(RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS)), 1, light, overlay);
        draw(bright, pose, buffers, glow, overlay);
    }

    private void draw(ModelResourceLocation bright, PoseStack pose, MultiBufferSource buffers, float glow, int overlay) {
        if (glow > 0.01f) {
            quads(bright, pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS)), glow, LightTexture.FULL_BRIGHT, overlay);
        }
    }

    private void quads(ModelResourceLocation id, PoseStack pose, VertexConsumer buffer, float alpha, int light, int overlay) {
        final BakedModel model = Minecraft.getInstance().getModelManager().getModel(id);
        for (int side = 0; side <= 6; side++) {
            random.setSeed(42);
            for (BakedQuad quad : model.getQuads(null, side == 6 ? null : Direction.from3DDataValue(side), random, ModelData.EMPTY, null)) {
                buffer.putBulkData(pose.last(), quad, 1, 1, 1, alpha, light, overlay);
            }
        }
    }

    // --- clips -------------------------------------------------------------------------------------------------------

    /** Valeur du canal dans {@link #move}, meme courbe que Blockbench. */
    private void sample(String clip, String bone, String channel, float time) {
        if (KEYS.isEmpty()) {
            load(WAKING);
            load(WAYFARER);
        }
        final float[][] keys = KEYS.get(parts.name + "/" + clip + "/" + bone + "/" + channel);
        if (keys == null) {
            move.zero();
            return;
        }
        int next = 0;
        while (next < keys.length && keys[next][0] <= time) {
            next++;
        }
        if (next == 0 || next == keys.length) {
            final float[] key = keys[Math.min(next, keys.length - 1)];
            move.set(key[1], key[2], key[3]);
            return;
        }
        final float[] a = keys[next - 1], b = keys[next], before = keys[Math.max(0, next - 2)], after = keys[Math.min(keys.length - 1, next + 1)];
        final float f = (time - a[0]) / (b[0] - a[0]);
        for (int i = 0; i < 3; i++) {
            move.setComponent(i, a[4] == 0 ? Mth.lerp(f, a[i + 1], b[i + 1]) : Mth.catmullrom(f, before[i + 1], a[i + 1], b[i + 1], after[i + 1]));
        }
    }

    private static void load(Parts of) {
        KEYS.put("", new float[0][]);
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(TheRift.id("animations/block/" + of.name + ".json"))) {
            for (Map.Entry<String, JsonElement> clip : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("clips").entrySet()) {
                for (Map.Entry<String, JsonElement> bone : clip.getValue().getAsJsonObject().getAsJsonObject("bones").entrySet()) {
                    for (Map.Entry<String, JsonElement> channel : ((JsonObject) bone.getValue()).entrySet()) {
                        final JsonArray rows = channel.getValue().getAsJsonArray();
                        final float[][] keys = new float[rows.size()][5];
                        for (int i = 0; i < keys.length; i++) {
                            for (int k = 0; k < 5; k++) {
                                keys[i][k] = rows.get(i).getAsJsonArray().get(k).getAsFloat();
                            }
                        }
                        KEYS.put(of.name + "/" + clip.getKey() + "/" + bone.getKey() + "/" + channel.getKey(), keys);
                    }
                }
            }
        } catch (Exception e) {
            TheRift.LOGGER.error("Clips illisibles : {}", of.name, e);
        }
    }

    // --- portee ------------------------------------------------------------------------------------------------------

    @Override
    public int getViewDistance() {
        return 160;
    }

    @Override
    public AABB getRenderBoundingBox(WakingStoneBlockEntity stone) {
        return new AABB(stone.getBlockPos()).inflate(0.6, 0, 0.6).expandTowards(0, 1.2, 0);
    }
}

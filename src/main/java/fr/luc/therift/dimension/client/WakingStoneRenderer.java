package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.WakingStoneContent;
import fr.luc.therift.dimension.respawn.WakingStoneBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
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
                         ModelResourceLocation cornerGlow, ModelResourceLocation core, ModelResourceLocation coreGlow, BlockClips clips) {
        static Parts of(String name) {
            return new Parts(name, part(name + "_glow"), part(name + "_side"), part(name + "_side_glow"), part(name + "_corner"), part(name + "_corner_glow"),
                    part(name + "_core"), part(name + "_core_glow"), new BlockClips(name));
        }
    }

    private static final Parts WAKING = Parts.of("waking_stone"), WAYFARER = Parts.of("wayfarer_stone");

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

    @Override
    public void render(WakingStoneBlockEntity stone, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        parts = stone.getBlockState().is(WakingStoneContent.WAYFARER) ? WAYFARER : WAKING;
        final float open = stone.open(partialTick), wake = open / 20, idle = stone.idle(partialTick) / 20;
        float glow = Mth.clamp((wake - 0.15f) / 1.1f, 0, 1);
        glow *= glow * (3 - 2 * glow) * (0.94f + 0.06f * Mth.sin(idle * Mth.PI));
        // la pierre entiere, puis ses lueurs. Pas entityCutout : Minecraft garde ce tampon pour la fin, et la pierre recouvrait
        // ses lueurs des qu'un autre bloc anime etait dessine apres elle
        quads(false, open, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS)), 1, light, overlay, idle);
        if (glow > 0.01f) {
            final VertexConsumer bright = buffers.getBuffer(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS));
            quads(parts.baseGlow, pose, bright, glow, LightTexture.FULL_BRIGHT, overlay);
            quads(true, open, pose, bright, glow, LightTexture.FULL_BRIGHT, overlay, idle);
        }
    }

    /** Petales et cristal, ou leurs lueurs. */
    private void quads(boolean bright, float open, PoseStack pose, VertexConsumer buffer, float alpha, int light, int overlay, float idle) {
        final float wake = open / 20;
        for (int i = 0; i < SHELLS.length; i++) {
            pose.pushPose();
            pose.rotateAround(Axis.YP.rotationDegrees(45 * i), 0.5f, 0, 0.5f);
            sample("wake", "shell_" + SHELLS[i], "rotation", wake);
            pose.rotateAround(Axis.XP.rotationDegrees(move.x), 0.5f, HINGE_Y, HINGE_Z);
            quads(i % 2 == 0 ? bright ? parts.sideGlow : parts.side : bright ? parts.cornerGlow : parts.corner, pose, buffer, alpha, light, overlay);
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
        quads(bright ? parts.coreGlow : parts.core, pose, buffer, alpha, light, overlay);
        pose.popPose();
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

    /** Valeur du canal dans {@link #move}. */
    private void sample(String clip, String bone, String channel, float time) {
        parts.clips.sample(clip, bone, channel, time, move, 0);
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

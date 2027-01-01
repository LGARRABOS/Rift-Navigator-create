package team.useless.therift.navigation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.navigation.content.RiftEmitterBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Beam of the emitter: a straight, glowing line shooting from its front face, longer and thicker as charging goes on,
 * then stretched to the plane of the rift when it opens.
 */
public class EmitterBeamRenderer implements BlockEntityRenderer<RiftEmitterBlockEntity> {

    /**
     * Crystal alone (additional model), front face to the north; the blockstate points to the frame without the
     * crystal.
     */
    public static final ModelResourceLocation CRYSTAL = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, "block/rift_emitter_crystal"));
    public static final ModelResourceLocation CRYSTAL_T2 = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, "block/rift_emitter_t2_crystal"));
    public static final ModelResourceLocation CRYSTAL_T3 = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, "block/rift_emitter_t3_crystal"));

    public EmitterBeamRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(RiftEmitterBlockEntity emitter, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (emitter.getLevel() == null) {
            return;
        }
        final int mode = emitter.beamMode();
        final boolean active = mode != RiftEmitterBlockEntity.BEAM_OFF;
        final boolean rift = mode == RiftEmitterBlockEntity.BEAM_RIFT;
        final float progress = rift ? 1f : active ? emitter.shownProgress(partialTick) : 0f;
        final Direction facing = emitter.facing();
        final float time = emitter.getLevel().getGameTime() + partialTick;
        // Crystal: still at rest, turns faster and faster while charging, at full light.
        final float speed = active ? 3f + 33f * progress : 0f;
        renderCrystal(emitter, facing, emitter.advanceCrystal(time, speed), pose, buffers,
                active ? LightTexture.FULL_BRIGHT : light, overlay);
        if (!active) {
            return;
        }
        // Whistling of the beam, rising with the charge (called every frame: LoopSounds keeps only one instance).
        team.useless.therift.dimension.client.LoopSounds.keep(emitter, team.useless.therift.navigation.content.RiftSounds.EMITTER_BEAM.get(),
                net.minecraft.sounds.SoundSource.BLOCKS,
                dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(emitter.getLevel(),
                        Vec3.atCenterOf(emitter.getBlockPos())),
                rift ? 1.5f : 0.6f + 0.6f * progress, 0.8f + 0.5f * progress);
        final Vec3 dir = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        final Vec3 side1 = facing.getAxis() == Direction.Axis.Y ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        final Vec3 side2 = dir.cross(side1);
        final double length = rift ? emitter.beamLength() : 3.0 + 9.0 * progress;
        // Slight flicker of the beam.
        final float flicker = 0.85f + 0.15f * (float) Math.sin(time * 1.7 + emitter.getBlockPos().asLong());
        final float core = (0.03f + 0.03f * progress) * flicker;
        final float halo = (0.08f + 0.10f * progress) * flicker;
        final int color = emitter.beamColor();
        final float r = ((color >> 16) & 0xFF) / 255f;
        final float g = ((color >> 8) & 0xFF) / 255f;
        final float b = (color & 0xFF) / 255f;

        final Matrix4f matrix = pose.last().pose();
        final Vec3 start = new Vec3(0.5, 0.5, 0.5).add(dir.scale(0.5));
        final Vec3 end = start.add(dir.scale(length));
        final float alpha = 0.55f + 0.45f * progress;
        // Almost white core, halo in the colour of the rift, both drawn again in the glow. One buffer at a time:
        // requesting the second ends the first (otherwise "Not building!").
        final VertexConsumer glow = buffers.getBuffer(RiftRenderTypes.GLOW);
        segment(glow, matrix, start, end, side1, side2, core, r + (1 - r) * 0.8f, g + (1 - g) * 0.8f,
                b + (1 - b) * 0.8f, alpha);
        segment(glow, matrix, start, end, side1, side2, halo, r, g, b, alpha * 0.35f);
        final VertexConsumer bloom = buffers.getBuffer(RiftRenderTypes.BLOOM);
        segment(bloom, matrix, start, end, side1, side2, halo * 1.4f, r + (1 - r) * 0.4f, g + (1 - g) * 0.4f,
                b + (1 - b) * 0.4f, alpha * 0.8f);
    }

    private static void renderCrystal(RiftEmitterBlockEntity emitter, Direction facing, float angle, PoseStack pose,
                                      MultiBufferSource buffers, int light, int overlay) {
        final BakedModel model = Minecraft.getInstance().getModelManager().getModel(switch (emitter.tier()) {
            case 2 -> CRYSTAL_T2;
            case 3 -> CRYSTAL_T3;
            default -> CRYSTAL;
        });
        pose.pushPose();
        // Same orientation as the blockstate (y then x, opposite direction like BlockModelRotation).
        final int y = switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        final int x = facing == Direction.UP ? 270 : facing == Direction.DOWN ? 90 : 0;
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-y));
        pose.mulPose(Axis.XP.rotationDegrees(-x));
        pose.translate(-0.5, -0.5, -0.5);
        // Rotation around the front axis (z of the model), pivot at the centre of the crystal.
        pose.translate(0.5, 0.5, 0.25);
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        pose.translate(-0.5, -0.5, -0.25);
        final RenderType type = Sheets.cutoutBlockSheet();
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(type), emitter.getBlockState(), model, 1f, 1f, 1f, light, overlay,
                ModelData.EMPTY, type);
        pose.popPose();
    }

    private static void segment(VertexConsumer consumer, Matrix4f matrix, Vec3 a, Vec3 b, Vec3 side1, Vec3 side2,
                                float thickness, float r, float g, float bl, float alpha) {
        for (Vec3 side : new Vec3[]{side1, side2}) {
            final Vec3 o = side.scale(thickness);
            vertex(consumer, matrix, a.subtract(o), r, g, bl, alpha);
            vertex(consumer, matrix, a.add(o), r, g, bl, alpha);
            vertex(consumer, matrix, b.add(o), r, g, bl, alpha);
            vertex(consumer, matrix, b.subtract(o), r, g, bl, alpha);
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vec3 p, float r, float g, float b, float a) {
        consumer.addVertex(matrix, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
    }

    @Override
    public boolean shouldRenderOffScreen(RiftEmitterBlockEntity emitter) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(RiftEmitterBlockEntity emitter) {
        return new AABB(emitter.getBlockPos()).inflate(Math.max(13.0, emitter.beamLength() + 1.0));
    }
}

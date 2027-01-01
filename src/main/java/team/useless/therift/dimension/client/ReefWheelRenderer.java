package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ReefDungeonContent.WheelBlock;
import team.useless.therift.dimension.content.ReefDungeonContent.WheelEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Large water wheel around its hub: spokes, rims and paddles. It turns as long as the water pushes it. */
final class ReefWheelRenderer implements BlockEntityRenderer<WheelEntity> {
    static final ModelResourceLocation BRONZE = ModelResourceLocation.standalone(TheRift.id("block/reef_machine_bronze"));
    static final ModelResourceLocation TRIM = ModelResourceLocation.standalone(TheRift.id("block/reef_machine_trim"));
    private final BlockState wood = BuiltInRegistries.BLOCK.get(TheRift.id("rift_planks")).defaultBlockState();

    ReefWheelRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(WheelEntity wheel, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        final BlockState state = wheel.getBlockState();
        if (wheel.getLevel() == null || !(state.getBlock() instanceof WheelBlock)) {
            return;
        }
        final int size = state.getValue(WheelBlock.SIZE), sides = size > 6 ? 16 : 8;
        // it gathers and loses speed little by little
        final double now = wheel.getLevel().getGameTime() + (double) partial;
        final float past = (float) Mth.clamp(now - wheel.drawn, 0, 5), goal = state.getValue(WheelBlock.TURNING) ? 4f * state.getValue(WheelBlock.POWER) / size : 0;
        wheel.speed = wheel.drawn == 0 ? goal : Mth.approach(wheel.speed, goal, past * 0.02f);
        wheel.angle = (wheel.angle + past * wheel.speed) % 360;
        wheel.drawn = now;
        final float turn = wheel.angle;
        // the light at the hub is that of a solid block: the brightest side is taken
        int hub = light;
        for (var side : net.minecraft.core.Direction.values()) {
            hub = Math.max(hub, net.minecraft.client.renderer.LevelRenderer.getLightColor(wheel.getLevel(), wheel.getBlockPos().relative(side)));
        }
        stack.pushPose();
        stack.translate(0.5, 0.5, 0.5);
        stack.mulPose(Axis.YP.rotationDegrees(-state.getValue(HorizontalDirectionalBlock.FACING).toYRot()));
        stack.mulPose(Axis.ZP.rotationDegrees(turn));
        final float rim = size - 0.9f, piece = 2 * rim * Mth.sin(Mth.PI / sides) + 0.25f;
        for (int i = 0; i < sides; i++) {
            stack.pushPose();
            stack.mulPose(Axis.ZP.rotationDegrees(i * 360f / sides));
            // each spoke takes the light of the place it passes through: the large wheel was black like its hub
            final double angle = Math.toRadians(turn + i * 360.0 / sides), across = -Math.sin(angle) * rim * 0.75, up = Math.cos(angle) * rim * 0.75;
            final var side = state.getValue(HorizontalDirectionalBlock.FACING).getClockWise();
            int lit = hub;
            for (int s = -1; s <= 1; s += 2) {
                final var at = net.minecraft.core.BlockPos.containing(Vec3.atCenterOf(wheel.getBlockPos()).add(side.getStepX() * s * across, up, side.getStepZ() * s * across));
                lit = Math.max(lit, net.minecraft.client.renderer.LevelRenderer.getLightColor(wheel.getLevel(), at));
            }
            for (int s = -1; s <= 1; s += 2) {
                stack.pushPose();
                stack.translate(0, rim / 2, s * 0.62f);
                bar(stack, buffers, BRONZE, 0.22f, rim, 0.18f, lit);
                stack.popPose();
                stack.pushPose();
                stack.mulPose(Axis.ZP.rotationDegrees(180f / sides));
                stack.translate(0, rim * Mth.cos(Mth.PI / sides), s * 0.62f);
                bar(stack, buffers, TRIM, piece, 0.3f, 0.2f, lit);
                stack.popPose();
            }
            stack.translate(0, rim, 0);
            ReefDungeonClient.block(stack, buffers, wood, 0.16f, 1.5f, 1.4f, lit);
            stack.popPose();
        }
        stack.popPose();
    }

    static void bar(PoseStack stack, MultiBufferSource buffers, ModelResourceLocation model, float x, float y, float z, int light) {
        final Minecraft minecraft = Minecraft.getInstance();
        stack.pushPose();
        stack.scale(x, y, z);
        stack.translate(-0.5, -0.5, -0.5);
        minecraft.getBlockRenderer().getModelRenderer().renderModel(stack.last(), buffers.getBuffer(RenderType.solid()), null,
                minecraft.getModelManager().getModel(model), 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
        stack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(WheelEntity wheel) {
        return AABB.ofSize(Vec3.atCenterOf(wheel.getBlockPos()), 24, 24, 24);
    }

    @Override
    public boolean shouldRenderOffScreen(WheelEntity wheel) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}

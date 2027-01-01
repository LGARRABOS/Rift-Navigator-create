package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import team.useless.therift.dimension.content.ReefDungeonContent.GearBlock;
import team.useless.therift.dimension.content.ReefDungeonContent.GearEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Cogwheel around its axis: rim, spokes and teeth. Six teeth per block of radius: two wheels that touch turn at the same pace. */
final class ReefGearRenderer implements BlockEntityRenderer<GearEntity> {
    /** Degrees per tick of a wheel with a one-block radius. */
    private static final float SPEED = 5;

    ReefGearRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(GearEntity gear, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        final BlockState state = gear.getBlockState();
        if (gear.getLevel() == null || !(state.getBlock() instanceof GearBlock) || state.getValue(GearBlock.SIZE) == 0) {
            return;
        }
        final int size = state.getValue(GearBlock.SIZE), spin = state.getValue(GearBlock.SPIN), teeth = 6 * size, arms = size == 2 ? 4 : 6;
        final float time = gear.getLevel().getGameTime() % 72000 + partial;
        // jammed: it strains by one degree and comes back
        final float turn = spin == 0 ? 0 : spin == 3 ? 1.6f * Mth.sin(time * 1.7f) : (spin == 1 ? 1 : -1) * time * SPEED / size;
        int lit = light;
        final Direction face = state.getValue(HorizontalDirectionalBlock.FACING);
        for (int up = -size; up <= size; up += size) {
            lit = Math.max(lit, LevelRenderer.getLightColor(gear.getLevel(), gear.getBlockPos().relative(face).above(up)));
        }
        stack.pushPose();
        stack.translate(0.5, 0.5, 0.5);
        stack.mulPose(Axis.YP.rotationDegrees(-face.toYRot()));
        stack.mulPose(Axis.ZP.rotationDegrees(turn));
        ReefWheelRenderer.bar(stack, buffers, ReefWheelRenderer.BRONZE, 1.2f, 1.2f, 0.7f, lit);
        for (int i = 0; i < arms; i++) {
            stack.pushPose();
            stack.mulPose(Axis.ZP.rotationDegrees(i * 360f / arms));
            stack.translate(0, (size - 0.3f) / 2, 0);
            ReefWheelRenderer.bar(stack, buffers, ReefWheelRenderer.TRIM, 0.34f, size - 0.3f, 0.34f, lit);
            stack.popPose();
        }
        final float rim = size - 0.45f, piece = 2 * rim * Mth.sin(Mth.PI / teeth) + 0.1f;
        for (int i = 0; i < teeth; i++) {
            stack.pushPose();
            stack.mulPose(Axis.ZP.rotationDegrees((i + 0.5f) * 360f / teeth));
            stack.translate(0, rim, (i & 1) * 0.004f);
            ReefWheelRenderer.bar(stack, buffers, ReefWheelRenderer.BRONZE, piece, 0.5f, 0.5f, lit);
            stack.translate(0, 0.42f, 0);
            ReefWheelRenderer.bar(stack, buffers, ReefWheelRenderer.TRIM, 0.4f, 0.5f, 0.44f, lit);
            stack.popPose();
        }
        stack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(GearEntity gear) {
        return AABB.ofSize(Vec3.atCenterOf(gear.getBlockPos()), 10, 10, 10);
    }

    @Override
    public boolean shouldRenderOffScreen(GearEntity gear) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}

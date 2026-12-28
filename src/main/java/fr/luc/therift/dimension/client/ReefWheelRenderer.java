package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.luc.therift.dimension.content.ReefDungeonContent;
import fr.luc.therift.dimension.content.ReefDungeonContent.WheelBlock;
import fr.luc.therift.dimension.content.ReefDungeonContent.WheelEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Grande roue a eau autour de son moyeu : rayons, jantes et pales. Elle tourne tant que l'eau la pousse. */
final class ReefWheelRenderer implements BlockEntityRenderer<WheelEntity> {
    private final BlockState bronze = ReefDungeonContent.BRONZE.get().defaultBlockState();
    private final BlockState wood = BuiltInRegistries.BLOCK.get(fr.luc.therift.TheRift.id("rift_planks")).defaultBlockState();

    ReefWheelRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(WheelEntity wheel, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        final BlockState state = wheel.getBlockState();
        if (wheel.getLevel() == null || !(state.getBlock() instanceof WheelBlock)) {
            return;
        }
        final int size = state.getValue(WheelBlock.SIZE), sides = size > 6 ? 16 : 8;
        final float time = (wheel.getLevel().getGameTime() % 72000 + partial), turn = state.getValue(WheelBlock.TURNING) ? time * 4f / size : 0;
        // la lumiere du moyeu est celle d'un bloc plein : on prend le cote le plus clair
        int lit = light;
        for (var side : net.minecraft.core.Direction.values()) {
            lit = Math.max(lit, net.minecraft.client.renderer.LevelRenderer.getLightColor(wheel.getLevel(), wheel.getBlockPos().relative(side)));
        }
        stack.pushPose();
        stack.translate(0.5, 0.5, 0.5);
        stack.mulPose(Axis.YP.rotationDegrees(-state.getValue(HorizontalDirectionalBlock.FACING).toYRot()));
        stack.mulPose(Axis.ZP.rotationDegrees(turn));
        final float rim = size - 0.9f, piece = 2 * rim * Mth.sin(Mth.PI / sides) + 0.25f;
        for (int i = 0; i < sides; i++) {
            stack.pushPose();
            stack.mulPose(Axis.ZP.rotationDegrees(i * 360f / sides));
            for (int s = -1; s <= 1; s += 2) {
                stack.pushPose();
                stack.translate(0, rim / 2, s * 0.62f);
                ReefDungeonClient.block(stack, buffers, bronze, 0.22f, rim, 0.18f, lit);
                stack.popPose();
                stack.pushPose();
                stack.mulPose(Axis.ZP.rotationDegrees(180f / sides));
                stack.translate(0, rim * Mth.cos(Mth.PI / sides), s * 0.62f);
                ReefDungeonClient.block(stack, buffers, bronze, piece, 0.3f, 0.2f, lit);
                stack.popPose();
            }
            stack.translate(0, rim, 0);
            ReefDungeonClient.block(stack, buffers, wood, 0.16f, 1.5f, 1.4f, lit);
            stack.popPose();
        }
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

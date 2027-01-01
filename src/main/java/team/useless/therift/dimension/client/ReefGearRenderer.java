package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ReefDungeonContent.GearBlock;
import team.useless.therift.dimension.content.ReefDungeonContent.GearEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Cogwheels of the temple walls, and their shafts ({@code tools/make_reef_cogs.py}). Eight teeth per block of radius: wheels that mesh turn at the same pace. */
final class ReefGearRenderer implements BlockEntityRenderer<GearEntity> {
    /** Degrees per tick of a wheel with a one-block radius. */
    private static final float SPEED = 3;
    /** By {@link GearBlock#SIZE}. */
    static final ModelResourceLocation[] MODELS = {null, model("small"), model("medium"), model("large"), model("shaft")};

    private static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(TheRift.id("block/reef_cog_" + name));
    }

    ReefGearRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(GearEntity gear, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        final BlockState state = gear.getBlockState();
        if (gear.getLevel() == null || !(state.getBlock() instanceof GearBlock) || state.getValue(GearBlock.SIZE) == 0) {
            return;
        }
        final int size = state.getValue(GearBlock.SIZE), spin = state.getValue(GearBlock.SPIN), radius = size == 4 ? 2 : size;
        final double time = gear.getLevel().getGameTime() + (double) partial;
        // jammed: it strains by one degree and comes back
        final float turn = gear.phase() + (spin == 0 ? 0 : spin == 3 ? 1.4f * Mth.sin((float) (time % 1000 * 1.7)) / radius : (float) ((spin == 1 ? 1 : -1) * time * SPEED / radius % 360));
        int lit = light;
        final Direction face = state.getValue(HorizontalDirectionalBlock.FACING);
        for (int up = -radius; up <= radius; up += radius) {
            lit = Math.max(lit, LevelRenderer.getLightColor(gear.getLevel(), gear.getBlockPos().relative(face).above(up)));
        }
        stack.pushPose();
        stack.translate(0.5, 0.5, 0.5);
        // the models face north, and turn counterclockwise for whoever faces them
        stack.mulPose(Axis.YP.rotationDegrees(180 - face.toYRot()));
        stack.mulPose(size == 4 ? Axis.YP.rotationDegrees(turn) : Axis.ZN.rotationDegrees(turn));
        ReefWheelRenderer.bar(stack, buffers, MODELS[size], 1, 1, 1, lit);
        stack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(GearEntity gear) {
        return AABB.ofSize(Vec3.atCenterOf(gear.getBlockPos()), 7, 7, 7);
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

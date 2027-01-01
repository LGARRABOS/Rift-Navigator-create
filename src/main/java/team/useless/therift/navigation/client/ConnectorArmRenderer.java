package team.useless.therift.navigation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.navigation.content.RiftConnectorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Arm of the rift connector and the connector anchor: it extends by half a block when the connector docks (the two arms
 * meet in the middle of the one-block gap) and retracts on undocking. Model drawn facing north, retracted (plate flush
 * with the front face, rod in the housing of the body): it is always drawn.
 */
public class ConnectorArmRenderer<T extends RiftConnectorBlockEntity> implements BlockEntityRenderer<T> {

    public static final ModelResourceLocation ARM = ModelResourceLocation.standalone(
            TheRift.id("block/rift_connector_arm"));

    public ConnectorArmRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) {
            return;
        }
        final float ext = be.armExtension(be.getLevel().getGameTime() + partialTick);
        // Smoothed extension (slow start and end).
        final float eased = ext * ext * (3 - 2 * ext);
        final Direction facing = be.facing();
        final double d = eased * RiftConnectorBlockEntity.GAP / 2;
        pose.pushPose();
        pose.translate(facing.getStepX() * d, facing.getStepY() * d, facing.getStepZ() * d);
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
        final BakedModel model = Minecraft.getInstance().getModelManager().getModel(ARM);
        final RenderType type = Sheets.cutoutBlockSheet();
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(type), be.getBlockState(), model, 1f, 1f, 1f, light, overlay, ModelData.EMPTY, type);
        pose.popPose();
    }
}

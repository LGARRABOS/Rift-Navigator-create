package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.machine.MachineBlockEntity;
import team.useless.therift.dimension.machine.MachineKind;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Animated parts of the machines ({@code blockbench/machines/PARTS.md}): crusher wheels, press head, mixer whisk, drill
 * bit, workshop hologram (visible only during assembly). The blockstate draws the rest.
 */
public class MachineRenderer implements BlockEntityRenderer<MachineBlockEntity> {
    static final Map<MachineKind, ModelResourceLocation> PARTS = Map.of(
            MachineKind.CRUSHER, part("rift_crusher_wheel"), MachineKind.PRESS, part("rift_press_head"),
            MachineKind.MIXER, part("rift_mixer_whisk"), MachineKind.DRILL, part("rift_drill_bit"),
            MachineKind.WORKSHOP, part("rift_workshop_hologram"));

    private final BlockRenderDispatcher blocks;

    public MachineRenderer(BlockEntityRendererProvider.Context context) {
        blocks = context.getBlockRenderDispatcher();
    }

    private static ModelResourceLocation part(String name) {
        return ModelResourceLocation.standalone(TheRift.id("block/" + name));
    }

    @Override
    public void render(MachineBlockEntity machine, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        final MachineKind kind = machine.kind();
        if (kind == MachineKind.WORKSHOP && !machine.isWorking()) {
            return;
        }
        final float spin = machine.spin(partialTick);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // same rotation as the blockstate: model facing north
        final Direction facing = machine.getBlockState().getValue(
                kind == MachineKind.DRILL ? BlockStateProperties.FACING : BlockStateProperties.HORIZONTAL_FACING);
        if (facing.getAxis().isHorizontal()) {
            pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        } else {
            pose.mulPose(Axis.XP.rotationDegrees(facing == Direction.UP ? 90 : -90));
        }
        pose.translate(-0.5, -0.5, -0.5);
        switch (kind) {
            case CRUSHER -> {
                // one wheel, modelled at the centre of the block, placed twice and turned the other way round
                pose.pushPose();
                pose.translate(0, 2 / 16f, -2.5f / 16);
                turn(pose, Axis.XP, spin * 12, 8, 8, 8);
                draw(machine, pose, buffers, light, overlay);
                pose.popPose();
                pose.translate(0, 2 / 16f, 2.5f / 16);
                turn(pose, Axis.XP, -spin * 12, 8, 8, 8);
            }
            case PRESS -> {
                final float phase = spin % 20 / 20;
                pose.translate(0, -3.5f / 16 * (float) Math.pow(Math.sin(Math.PI * phase), 2), 0);
            }
            case MIXER -> turn(pose, Axis.YP, spin * 20, 8, 8, 8);
            case DRILL -> turn(pose, Axis.ZP, spin * 24, 8, 8, 8);
            default -> {
                pose.translate(0, Math.sin(spin * 0.1) / 24, 0);
                turn(pose, Axis.YP, spin * 3, 8, 17, 8);
            }
        }
        draw(machine, pose, buffers, kind == MachineKind.WORKSHOP ? net.minecraft.client.renderer.LightTexture.FULL_BRIGHT : light, overlay);
        pose.popPose();
    }

    private static void turn(PoseStack pose, Axis axis, float degrees, float x, float y, float z) {
        pose.translate(x / 16, y / 16, z / 16);
        pose.mulPose(axis.rotationDegrees(degrees % 360));
        pose.translate(-x / 16, -y / 16, -z / 16);
    }

    private void draw(MachineBlockEntity machine, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        final BakedModel model = Minecraft.getInstance().getModelManager().getModel(PARTS.get(machine.kind()));
        final RenderType type = machine.kind() == MachineKind.WORKSHOP ? net.minecraft.client.renderer.Sheets.translucentCullBlockSheet()
                : net.minecraft.client.renderer.Sheets.cutoutBlockSheet();
        blocks.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(type), machine.getBlockState(), model, 1, 1, 1,
                light, overlay, ModelData.EMPTY, null);
    }
}

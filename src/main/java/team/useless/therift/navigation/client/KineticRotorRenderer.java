package team.useless.therift.navigation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import team.useless.therift.TheRift;
import team.useless.therift.navigation.content.RiftGeneratorBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/**
 * Rotating part of the rift generator and the flywheel bearing: the blockstate draws the fixed frame (*_static models),
 * this renderer adds the rotor (*_rotor models, drawn on the Y axis, pivot at the centre), oriented on the block's axis
 * and turned at Create's speed, with the same angle offset as the neighbouring shafts.
 */
public class KineticRotorRenderer<T extends KineticBlockEntity> implements BlockEntityRenderer<T> {

    public static final ModelResourceLocation GENERATOR_ROTOR = model("block/rift_generator_rotor");
    public static final ModelResourceLocation GENERATOR_ROTOR_CHARGING = model("block/rift_generator_rotor_charging");
    public static final ModelResourceLocation FLYWHEEL_ROTOR = model("block/flywheel_bearing_rotor");

    private final ModelResourceLocation rotor;
    @Nullable
    private final ModelResourceLocation rotorCharging;

    private KineticRotorRenderer(ModelResourceLocation rotor, @Nullable ModelResourceLocation rotorCharging) {
        this.rotor = rotor;
        this.rotorCharging = rotorCharging;
    }

    public static <T extends KineticBlockEntity> BlockEntityRendererProvider<T> generator() {
        return context -> new KineticRotorRenderer<>(GENERATOR_ROTOR, GENERATOR_ROTOR_CHARGING);
    }

    public static <T extends KineticBlockEntity> BlockEntityRendererProvider<T> flywheel() {
        return context -> new KineticRotorRenderer<>(FLYWHEEL_ROTOR, null);
    }

    private static ModelResourceLocation model(String path) {
        return ModelResourceLocation.standalone(TheRift.id(path));
    }

    @Override
    public void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        final BlockState state = be.getBlockState();
        if (!state.hasProperty(RotatedPillarKineticBlock.AXIS)) {
            return;
        }
        final Direction.Axis axis = state.getValue(RotatedPillarKineticBlock.AXIS);
        final boolean charging = rotorCharging != null && state.hasProperty(RiftGeneratorBlock.CHARGING)
                && state.getValue(RiftGeneratorBlock.CHARGING);
        final BakedModel model = Minecraft.getInstance().getModelManager()
                .getModel(charging ? rotorCharging : rotor);
        final float angle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), axis);

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // Rotation around the block's axis, then the rotor (Y axis) laid on this axis.
        pose.mulPose(switch (axis) {
            case X -> Axis.XP.rotation(angle);
            case Y -> Axis.YP.rotation(angle);
            case Z -> Axis.ZP.rotation(angle);
        });
        if (axis == Direction.Axis.X) {
            pose.mulPose(Axis.ZP.rotationDegrees(-90));
        } else if (axis == Direction.Axis.Z) {
            pose.mulPose(Axis.XP.rotationDegrees(90));
        }
        pose.translate(-0.5, -0.5, -0.5);
        final RenderType type = Sheets.cutoutBlockSheet();
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(type), state, model, 1f, 1f, 1f, light, overlay, ModelData.EMPTY, type);
        pose.popPose();
    }
}

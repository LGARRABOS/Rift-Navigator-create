package fr.luc.therift.dimension.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

/** Bras du joueur : leves vers la barre du planeur, ou tendu vers le crochet du grappin. Declarees dans {@code META-INF/enumextensions.json}. */
public final class GliderPose {
    public static final EnumProxy<HumanoidModel.ArmPose> GLIDING = new EnumProxy<>(HumanoidModel.ArmPose.class, true,
            (IArmPoseTransformer) (model, entity, arm) -> {
                model.rightArm.xRot = model.leftArm.xRot = (float) -Math.PI;
                model.rightArm.yRot = model.leftArm.yRot = 0;
                model.rightArm.zRot = model.leftArm.zRot = 0;
            });

    /** Le bras qui tient le grappin suit le regard. */
    public static final EnumProxy<HumanoidModel.ArmPose> GRAPPLING = new EnumProxy<>(HumanoidModel.ArmPose.class, false,
            (IArmPoseTransformer) (model, entity, arm) -> {
                final ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
                part.xRot = (float) -Math.PI / 2 + model.head.xRot;
                part.yRot = model.head.yRot;
                part.zRot = 0;
                // un pixel vers l'exterieur : le lanceur passe a cote de la tete
                part.x += arm == HumanoidArm.RIGHT ? -1 : 1;
            });

    private GliderPose() {
    }
}

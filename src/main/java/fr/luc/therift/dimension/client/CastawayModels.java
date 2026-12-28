package fr.luc.therift.dimension.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Tenue de naufrage portee. Genere par {@code tools/make_castaway.py} depuis {@code blockbench/castaway} : ne pas modifier. */
final class CastawayModels {
    private static final float RAD = (float) (Math.PI / 180);

    private CastawayModels() {
    }

    static LayerDefinition outer() {
        final MeshDefinition mesh = new MeshDefinition();
        final PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(1))
                .texOffs(0, 32).addBox(-4, -7.4F, -4, 8, 2, 8, new CubeDeformation(1.2F))
                .texOffs(32, 0).addBox(-4.3F, -7.9F, -6.1F, 4, 3, 1, new CubeDeformation(0))
                .texOffs(32, 0).mirror().addBox(0.3F, -7.9F, -6.1F, 4, 3, 1, new CubeDeformation(0)).mirror(false),
                PartPose.offset(0, 0, 0));
        final PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4, new CubeDeformation(1))
                .texOffs(32, 42).addBox(-4.5F, -0.7F, -3, 9, 3, 6, new CubeDeformation(0.55F)),
                PartPose.offset(0, 0, 0));
        body.addOrReplaceChild("scarf_tail", CubeListBuilder.create()
                .texOffs(42, 0).addBox(-1.5F, -0.2F, -0.6F, 3, 6, 1, new CubeDeformation(0)),
                PartPose.offsetAndRotation(2.5F, 2, -3.5F, 6 * RAD, 0 * RAD, 7 * RAD));
        final PartDefinition right_arm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-3, -2, -2, 4, 12, 4, new CubeDeformation(1)),
                PartPose.offset(-5, 2, 0));
        right_arm.addOrReplaceChild("shoulder_plate", CubeListBuilder.create()
                .texOffs(0, 42).addBox(-2.7F, -2.2F, -3, 5, 3, 6, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(-2, -2, 0, 0 * RAD, 0 * RAD, -8 * RAD));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(40, 16).mirror().addBox(-1, -2, -2, 4, 12, 4, new CubeDeformation(1)).mirror(false),
                PartPose.offset(5, 2, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.1F, 0, -2, 4, 12, 4, new CubeDeformation(1))
                .texOffs(24, 54).addBox(-2.1F, 6.4F, -2, 4, 2, 4, new CubeDeformation(1.3F)),
                PartPose.offset(-1.9F, 12, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(0, 16).mirror().addBox(-1.9F, 0, -2, 4, 12, 4, new CubeDeformation(1)).mirror(false)
                .texOffs(24, 54).mirror().addBox(-1.9F, 6.4F, -2, 4, 2, 4, new CubeDeformation(1.3F)).mirror(false),
                PartPose.offset(1.9F, 12, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition inner() {
        final MeshDefinition mesh = new MeshDefinition();
        final PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(0, 0, 0));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4, new CubeDeformation(0.5F))
                .texOffs(0, 0).addBox(-4.2F, 10.7F, -4.4F, 3, 3, 2, new CubeDeformation(0)),
                PartPose.offset(0, 0, 0));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(),
                PartPose.offset(-5, 2, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(),
                PartPose.offset(5, 2, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.1F, 0, -2, 4, 12, 4, new CubeDeformation(0.5F)),
                PartPose.offset(-1.9F, 12, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(0, 16).mirror().addBox(-1.9F, 0, -2, 4, 12, 4, new CubeDeformation(0.5F)).mirror(false),
                PartPose.offset(1.9F, 12, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }
}

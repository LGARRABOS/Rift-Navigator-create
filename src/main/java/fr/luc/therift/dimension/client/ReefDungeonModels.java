package fr.luc.therift.dimension.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Creatures du donjon des recifs. FICHIER GENERE par tools/make_reef_dungeon_mobs.py : ne pas modifier a la main. */
final class ReefDungeonModels {
    private ReefDungeonModels() {
    }

    static LayerDefinition reefHermit() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(125, 130).addBox(-14.0F, -6.0F, -26.0F, 28.0F, 14.0F, 26.0F)
                .texOffs(276, 173).addBox(-11.9F, -10.0F, -24.0F, 23.8F, 4.0F, 21.0F)
                .texOffs(149, 203).addBox(-8.0F, -12.0F, -21.0F, 16.0F, 2.0F, 15.0F)
                .texOffs(198, 249).addBox(-13.0F, -7.1F, -28.0F, 26.0F, 4.1F, 2.0F)
                .texOffs(0, 249).addBox(-7.0F, 1.0F, -28.0F, 14.0F, 6.0F, 2.0F)
                .texOffs(77, 203).addBox(-9.0F, -5.0F, 0.0F, 18.0F, 11.0F, 8.0F)
                .texOffs(103, 249).addBox(-16.0F, -3.0F, -20.0F, 2.0F, 3.0F, 4.0F)
                .texOffs(116, 249).addBox(14.0F, -3.0F, -20.0F, 2.0F, 3.0F, 4.0F)
                .texOffs(129, 249).addBox(-16.0F, -3.0F, -10.0F, 2.0F, 3.0F, 4.0F)
                .texOffs(142, 249).addBox(14.0F, -3.0F, -10.0F, 2.0F, 3.0F, 4.0F)
                .texOffs(440, 173).addBox(-8.0F, -12.0F, -6.0F, 16.0F, 10.0F, 10.0F), PartPose.offsetAndRotation(0.0F, -22.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("eye1", CubeListBuilder.create()
                .texOffs(251, 203).addBox(-2.0F, -13.0F, -1.0F, 3.0F, 13.0F, 3.0F)
                .texOffs(446, 203).addBox(-3.0F, -19.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-6.0F, -8.0F, -24.0F, 0.2443F, 0.0F, -0.1745F));
        PartDefinition p4 = p2.addOrReplaceChild("ant1", CubeListBuilder.create()
                .texOffs(492, 0).addBox(-0.5F, -30.0F, 0.0F, 1.0F, 30.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, -5.0F, -26.0F, 1.0472F, 0.0F, -0.4189F));
        PartDefinition p5 = p2.addOrReplaceChild("eye-1", CubeListBuilder.create()
                .texOffs(264, 203).addBox(-1.0F, -13.0F, -1.0F, 3.0F, 13.0F, 3.0F)
                .texOffs(471, 203).addBox(-3.0F, -19.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(6.0F, -8.0F, -24.0F, 0.2443F, 0.0F, 0.1745F));
        PartDefinition p6 = p2.addOrReplaceChild("ant-1", CubeListBuilder.create()
                .texOffs(497, 0).addBox(-0.5F, -30.0F, 0.0F, 1.0F, 30.0F, 1.0F), PartPose.offsetAndRotation(3.0F, -5.0F, -26.0F, 1.0472F, 0.0F, 0.4189F));
        PartDefinition p7 = p1.addOrReplaceChild("leg_1_0", CubeListBuilder.create()
                .texOffs(0, 224).addBox(-20.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F)
                .texOffs(39, 258).addBox(-12.0F, -5.0F, -2.0F, 4.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-14.0F, -20.0F, -14.0F, 0.0F, -0.2443F, -0.4189F));
        PartDefinition p8 = p7.addOrReplaceChild("foot_1_0", CubeListBuilder.create()
                .texOffs(186, 237).addBox(-13.0F, -2.5F, -2.0F, 14.0F, 5.0F, 5.0F)
                .texOffs(255, 249).addBox(-23.0F, -1.5F, -1.0F, 10.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(-19.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8029F));
        PartDefinition p9 = p8.addOrReplaceChild("foot_1_0_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(-23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p10 = p1.addOrReplaceChild("leg_1_1", CubeListBuilder.create()
                .texOffs(53, 224).addBox(-20.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F)
                .texOffs(52, 258).addBox(-12.0F, -5.0F, -2.0F, 4.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-14.0F, -20.0F, -1.0F, 0.0F, 0.0F, -0.4189F));
        PartDefinition p11 = p10.addOrReplaceChild("foot_1_1", CubeListBuilder.create()
                .texOffs(225, 237).addBox(-13.0F, -2.5F, -2.0F, 14.0F, 5.0F, 5.0F)
                .texOffs(282, 249).addBox(-23.0F, -1.5F, -1.0F, 10.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(-19.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8029F));
        PartDefinition p12 = p11.addOrReplaceChild("foot_1_1_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(-23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p13 = p1.addOrReplaceChild("leg_1_2", CubeListBuilder.create()
                .texOffs(106, 224).addBox(-20.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F)
                .texOffs(65, 258).addBox(-12.0F, -5.0F, -2.0F, 4.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-14.0F, -20.0F, 12.0F, 0.0F, 0.2443F, -0.4189F));
        PartDefinition p14 = p13.addOrReplaceChild("foot_1_2", CubeListBuilder.create()
                .texOffs(264, 237).addBox(-13.0F, -2.5F, -2.0F, 14.0F, 5.0F, 5.0F)
                .texOffs(309, 249).addBox(-23.0F, -1.5F, -1.0F, 10.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(-19.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8029F));
        PartDefinition p15 = p14.addOrReplaceChild("foot_1_2_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(-23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p16 = p1.addOrReplaceChild("leg_-1_0", CubeListBuilder.create()
                .texOffs(159, 224).addBox(0.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F)
                .texOffs(78, 258).addBox(8.0F, -5.0F, -2.0F, 4.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(14.0F, -20.0F, -14.0F, 0.0F, 0.2443F, 0.4189F));
        PartDefinition p17 = p16.addOrReplaceChild("foot_-1_0", CubeListBuilder.create()
                .texOffs(303, 237).addBox(-1.0F, -2.5F, -2.0F, 14.0F, 5.0F, 5.0F)
                .texOffs(336, 249).addBox(13.0F, -1.5F, -1.0F, 10.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(19.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8029F));
        PartDefinition p18 = p17.addOrReplaceChild("foot_-1_0_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p19 = p1.addOrReplaceChild("leg_-1_1", CubeListBuilder.create()
                .texOffs(212, 224).addBox(0.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F)
                .texOffs(91, 258).addBox(8.0F, -5.0F, -2.0F, 4.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(14.0F, -20.0F, -1.0F, 0.0F, 0.0F, 0.4189F));
        PartDefinition p20 = p19.addOrReplaceChild("foot_-1_1", CubeListBuilder.create()
                .texOffs(342, 237).addBox(-1.0F, -2.5F, -2.0F, 14.0F, 5.0F, 5.0F)
                .texOffs(363, 249).addBox(13.0F, -1.5F, -1.0F, 10.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(19.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8029F));
        PartDefinition p21 = p20.addOrReplaceChild("foot_-1_1_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p22 = p1.addOrReplaceChild("leg_-1_2", CubeListBuilder.create()
                .texOffs(265, 224).addBox(0.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F)
                .texOffs(104, 258).addBox(8.0F, -5.0F, -2.0F, 4.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(14.0F, -20.0F, 12.0F, 0.0F, -0.2443F, 0.4189F));
        PartDefinition p23 = p22.addOrReplaceChild("foot_-1_2", CubeListBuilder.create()
                .texOffs(381, 237).addBox(-1.0F, -2.5F, -2.0F, 14.0F, 5.0F, 5.0F)
                .texOffs(390, 249).addBox(13.0F, -1.5F, -1.0F, 10.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(19.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8029F));
        PartDefinition p24 = p23.addOrReplaceChild("foot_-1_2_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p25 = p1.addOrReplaceChild("arm1", CubeListBuilder.create()
                .texOffs(81, 173).addBox(-3.0F, -5.0F, -16.0F, 10.0F, 10.0F, 18.0F)
                .texOffs(277, 203).addBox(-4.0F, -6.0F, -20.0F, 12.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(-12.0F, -24.0F, -22.0F, 0.0F, 0.4538F, 0.0F));
        PartDefinition p26 = p25.addOrReplaceChild("claw1", CubeListBuilder.create(), PartPose.offsetAndRotation(2.0F, 0.0F, -18.0F, 0.0F, -0.5236F, 0.0F));
        PartDefinition p27 = p26.addOrReplaceChild("wrist_roll1", CubeListBuilder.create()
                .texOffs(206, 184).addBox(-9.0F, -10.0F, -33.0F, 18.0F, 9.0F, 7.0F)
                .texOffs(206, 184).addBox(-6.0F, -8.0F, -40.0F, 12.0F, 8.0F, 7.0F)
                .texOffs(209, 187).addBox(-3.0F, -5.0F, -44.0F, 6.0F, 9.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.5708F));
        PartDefinition p28 = p27.addOrReplaceChild("jaw1", CubeListBuilder.create()
                .texOffs(376, 182).addBox(-7.0F, -1.0F, -7.0F, 14.0F, 8.0F, 7.0F)
                .texOffs(377, 183).addBox(-4.0F, 0.0F, -13.0F, 8.0F, 6.0F, 6.0F)
                .texOffs(379, 185).addBox(-2.0F, -3.0F, -17.0F, 4.0F, 7.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 4.0F, -26.0F, 0.2793F, 0.0F, 0.0F));
        PartDefinition p29 = p27.addOrReplaceChild("cube_1_wrist_roll1", CubeListBuilder.create()
                .texOffs(173, 73).addBox(-12.0F, -11.0F, -26.0F, 24.0F, 22.0F, 26.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p30 = p27.addOrReplaceChild("cube_2_wrist_roll1", CubeListBuilder.create()
                .texOffs(0, 203).addBox(-10.0F, -13.0F, -22.0F, 20.0F, 2.0F, 18.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p31 = p27.addOrReplaceChild("cube_3_wrist_roll1", CubeListBuilder.create()
                .texOffs(0, 237).addBox(-5.0F, -14.0F, -20.0F, 10.0F, 1.0F, 10.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p32 = p27.addOrReplaceChild("cube_4_wrist_roll1", CubeListBuilder.create()
                .texOffs(496, 203).addBox(-1.0F, -22.0F, -19.0F, 4.0F, 8.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p33 = p27.addOrReplaceChild("cube_5_wrist_roll1", CubeListBuilder.create()
                .texOffs(33, 249).addBox(-4.0F, -19.0F, -16.0F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p34 = p27.addOrReplaceChild("cube_6_wrist_roll1", CubeListBuilder.create()
                .texOffs(155, 249).addBox(2.0F, -18.0F, -15.0F, 3.0F, 4.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p35 = p26.addOrReplaceChild("claw1_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -5.5F, -44.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p36 = p1.addOrReplaceChild("arm-1", CubeListBuilder.create()
                .texOffs(138, 173).addBox(-7.0F, -5.0F, -16.0F, 10.0F, 10.0F, 18.0F)
                .texOffs(310, 203).addBox(-8.0F, -6.1F, -20.0F, 12.0F, 12.2F, 4.0F), PartPose.offsetAndRotation(12.0F, -24.0F, -22.0F, 0.0F, -0.4538F, 0.0F));
        PartDefinition p37 = p36.addOrReplaceChild("claw-1", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.0F, 0.0F, -18.0F, 0.0F, 0.5236F, 0.0F));
        PartDefinition p38 = p37.addOrReplaceChild("wrist_roll-1", CubeListBuilder.create()
                .texOffs(350, 210).addBox(-5.0F, -5.0F, -22.0F, 9.0F, 4.0F, 4.0F)
                .texOffs(350, 210).addBox(-4.0F, -4.0F, -26.0F, 7.0F, 4.0F, 4.0F)
                .texOffs(351, 211).addBox(-2.0F, -2.0F, -29.0F, 3.0F, 4.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p39 = p38.addOrReplaceChild("jaw-1", CubeListBuilder.create()
                .texOffs(394, 209).addBox(-4.0F, -2.0F, -4.0F, 7.0F, 4.0F, 4.0F)
                .texOffs(394, 209).addBox(-3.0F, -1.0F, -8.0F, 5.0F, 3.0F, 4.0F)
                .texOffs(396, 211).addBox(-2.0F, -3.0F, -10.0F, 3.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 4.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p40 = p38.addOrReplaceChild("cube_1_wrist_roll-1", CubeListBuilder.create()
                .texOffs(396, 130).addBox(-7.0F, -6.0F, -18.0F, 13.0F, 12.0F, 18.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.5708F));
        PartDefinition p41 = p37.addOrReplaceChild("claw-1_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(-0.5F, -3.0F, -29.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p42 = p1.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-27.0F, -8.0F, -30.0F, 54.0F, 20.0F, 52.0F)
                .texOffs(215, 1).addBox(-28.0F, -11.0F, -31.6F, 56.1F, 3.0F, 54.6F)
                .texOffs(0, 73).addBox(-22.0F, -25.0F, -24.0F, 44.0F, 14.0F, 42.0F)
                .texOffs(274, 73).addBox(-24.0F, -27.0F, -26.0F, 48.0F, 2.0F, 46.0F)
                .texOffs(0, 130).addBox(-16.0F, -39.0F, -18.0F, 32.0F, 12.0F, 30.0F)
                .texOffs(234, 130).addBox(-18.0F, -41.0F, -20.0F, 36.0F, 2.0F, 34.0F)
                .texOffs(0, 173).addBox(-10.0F, -50.0F, -13.0F, 20.0F, 9.0F, 20.0F)
                .texOffs(493, 173).addBox(9.0F, -64.0F, -10.0F, 4.0F, 14.0F, 5.0F)
                .texOffs(130, 203).addBox(-13.0F, -64.0F, -10.0F, 4.0F, 14.0F, 5.0F)
                .texOffs(318, 224).addBox(-15.0F, -69.0F, -11.0F, 30.0F, 5.0F, 7.0F)
                .texOffs(393, 224).addBox(-6.0F, -52.0F, -8.0F, 12.0F, 2.0F, 10.0F)
                .texOffs(480, 130).addBox(9.0F, -12.0F, -33.0F, 3.0F, 18.0F, 4.0F)
                .texOffs(495, 130).addBox(-12.0F, -12.0F, -33.0F, 3.0F, 18.0F, 4.0F)
                .texOffs(46, 249).addBox(-11.7F, -14.0F, -32.8F, 23.4F, 4.0F, 3.7F)
                .texOffs(212, 203).addBox(-9.0F, -10.0F, -31.0F, 18.0F, 16.0F, 1.0F)
                .texOffs(487, 224).addBox(-3.0F, -21.0F, -28.0F, 6.0F, 7.0F, 4.0F)
                .texOffs(375, 130).addBox(-28.0F, -8.0F, -8.0F, 3.0F, 24.0F, 7.0F)
                .texOffs(459, 130).addBox(25.0F, -8.0F, 0.0F, 3.0F, 22.0F, 7.0F)
                .texOffs(438, 224).addBox(-30.0F, -2.0F, -18.0F, 3.0F, 8.0F, 4.0F)
                .texOffs(502, 0).addBox(-29.0F, -6.0F, -14.0F, 2.0F, 8.0F, 3.0F)
                .texOffs(453, 224).addBox(27.0F, 0.0F, 8.0F, 3.0F, 8.0F, 4.0F)
                .texOffs(420, 237).addBox(27.0F, -4.0F, 12.0F, 2.0F, 7.0F, 3.0F)
                .texOffs(467, 237).addBox(-14.0F, -16.0F, 12.0F, 4.0F, 5.0F, 4.0F)
                .texOffs(41, 237).addBox(-17.0F, -19.0F, 13.0F, 3.0F, 8.0F, 3.0F)
                .texOffs(431, 237).addBox(15.0F, -17.0F, -27.0F, 5.0F, 6.0F, 4.0F)
                .texOffs(168, 249).addBox(20.0F, -15.0F, -25.0F, 4.0F, 4.0F, 3.0F)
                .texOffs(450, 237).addBox(-22.0F, -33.0F, -14.0F, 4.0F, 6.0F, 4.0F)
                .texOffs(0, 258).addBox(-23.0F, -30.0F, -10.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(427, 203).addBox(27.0F, 3.0F, -14.0F, 4.0F, 9.0F, 5.0F)
                .texOffs(468, 224).addBox(-31.0F, 5.0F, 10.0F, 4.0F, 7.0F, 5.0F)
                .texOffs(484, 237).addBox(14.0F, -32.0F, 2.0F, 4.0F, 5.0F, 4.0F)
                .texOffs(183, 249).addBox(-8.0F, -45.0F, 7.0F, 4.0F, 4.0F, 3.0F)
                .texOffs(442, 0).addBox(23.0F, -12.0F, -32.0F, 6.0F, 28.0F, 6.0F)
                .texOffs(54, 237).addBox(22.0F, -15.0F, -33.0F, 8.0F, 3.0F, 8.0F)
                .texOffs(467, 0).addBox(-29.0F, -12.0F, -32.0F, 6.0F, 28.0F, 6.0F)
                .texOffs(87, 237).addBox(-30.0F, -15.0F, -33.0F, 8.0F, 3.0F, 8.0F)
                .texOffs(463, 73).addBox(23.0F, -12.0F, 18.0F, 6.0F, 28.0F, 6.0F)
                .texOffs(120, 237).addBox(22.0F, -15.0F, 17.0F, 8.0F, 3.0F, 8.0F)
                .texOffs(488, 73).addBox(-29.0F, -12.0F, 18.0F, 6.0F, 28.0F, 6.0F)
                .texOffs(153, 237).addBox(-30.0F, -15.0F, 17.0F, 8.0F, 3.0F, 8.0F), PartPose.offsetAndRotation(0.0F, -30.0F, 14.0F, 0.1222F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 512, 512);
    }

    static LayerDefinition reefHermitBare() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-14.0F, -7.0F, -26.0F, 28.0F, 15.0F, 26.0F)
                .texOffs(72, 108).addBox(-11.0F, -11.0F, -22.0F, 22.0F, 4.0F, 20.0F), PartPose.offsetAndRotation(0.0F, -22.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("eye1", CubeListBuilder.create()
                .texOffs(244, 108).addBox(-1.5F, -14.0F, -1.0F, 3.0F, 14.0F, 3.0F)
                .texOffs(188, 150).addBox(-3.0F, -19.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-6.0F, -8.0F, -24.0F, 0.2443F, 0.0F, -0.1745F));
        PartDefinition p4 = p2.addOrReplaceChild("ant1", CubeListBuilder.create()
                .texOffs(208, 0).addBox(-0.5F, -30.0F, 0.0F, 1.0F, 30.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, -5.0F, -26.0F, 1.0472F, 0.0F, -0.4189F));
        PartDefinition p5 = p2.addOrReplaceChild("eye-1", CubeListBuilder.create()
                .texOffs(0, 133).addBox(-1.5F, -14.0F, -1.0F, 3.0F, 14.0F, 3.0F)
                .texOffs(212, 150).addBox(-3.0F, -19.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(6.0F, -8.0F, -24.0F, 0.2443F, 0.0F, 0.1745F));
        PartDefinition p6 = p2.addOrReplaceChild("ant-1", CubeListBuilder.create()
                .texOffs(212, 0).addBox(-0.5F, -30.0F, 0.0F, 1.0F, 30.0F, 1.0F), PartPose.offsetAndRotation(3.0F, -5.0F, -26.0F, 1.0472F, 0.0F, 0.4189F));
        PartDefinition p7 = p1.addOrReplaceChild("leg_1_0", CubeListBuilder.create()
                .texOffs(94, 133).addBox(-20.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-14.0F, -20.0F, -14.0F, 0.0F, -0.2443F, -0.4189F));
        PartDefinition p8 = p7.addOrReplaceChild("foot_1_0", CubeListBuilder.create()
                .texOffs(36, 162).addBox(-23.0F, -2.5F, -2.0F, 24.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(-19.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8029F));
        PartDefinition p9 = p8.addOrReplaceChild("foot_1_0_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(-23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p10 = p1.addOrReplaceChild("leg_1_1", CubeListBuilder.create()
                .texOffs(146, 133).addBox(-20.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-14.0F, -20.0F, -1.0F, 0.0F, 0.0F, -0.4189F));
        PartDefinition p11 = p10.addOrReplaceChild("foot_1_1", CubeListBuilder.create()
                .texOffs(94, 162).addBox(-23.0F, -2.5F, -2.0F, 24.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(-19.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8029F));
        PartDefinition p12 = p11.addOrReplaceChild("foot_1_1_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(-23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p13 = p1.addOrReplaceChild("leg_1_2", CubeListBuilder.create()
                .texOffs(198, 133).addBox(-20.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-14.0F, -20.0F, 12.0F, 0.0F, 0.2443F, -0.4189F));
        PartDefinition p14 = p13.addOrReplaceChild("foot_1_2", CubeListBuilder.create()
                .texOffs(152, 162).addBox(-23.0F, -2.5F, -2.0F, 24.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(-19.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8029F));
        PartDefinition p15 = p14.addOrReplaceChild("foot_1_2_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(-23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p16 = p1.addOrReplaceChild("leg_-1_0", CubeListBuilder.create()
                .texOffs(0, 150).addBox(0.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(14.0F, -20.0F, -14.0F, 0.0F, 0.2443F, 0.4189F));
        PartDefinition p17 = p16.addOrReplaceChild("foot_-1_0", CubeListBuilder.create()
                .texOffs(0, 173).addBox(-1.0F, -2.5F, -2.0F, 24.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(19.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8029F));
        PartDefinition p18 = p17.addOrReplaceChild("foot_-1_0_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p19 = p1.addOrReplaceChild("leg_-1_1", CubeListBuilder.create()
                .texOffs(52, 150).addBox(0.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(14.0F, -20.0F, -1.0F, 0.0F, 0.0F, 0.4189F));
        PartDefinition p20 = p19.addOrReplaceChild("foot_-1_1", CubeListBuilder.create()
                .texOffs(58, 173).addBox(-1.0F, -2.5F, -2.0F, 24.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(19.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8029F));
        PartDefinition p21 = p20.addOrReplaceChild("foot_-1_1_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p22 = p1.addOrReplaceChild("leg_-1_2", CubeListBuilder.create()
                .texOffs(104, 150).addBox(0.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(14.0F, -20.0F, 12.0F, 0.0F, -0.2443F, 0.4189F));
        PartDefinition p23 = p22.addOrReplaceChild("foot_-1_2", CubeListBuilder.create()
                .texOffs(116, 173).addBox(-1.0F, -2.5F, -2.0F, 24.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(19.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8029F));
        PartDefinition p24 = p23.addOrReplaceChild("foot_-1_2_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p25 = p1.addOrReplaceChild("arm1", CubeListBuilder.create()
                .texOffs(138, 48).addBox(-3.0F, -5.0F, -18.0F, 10.0F, 10.0F, 20.0F), PartPose.offsetAndRotation(-12.0F, -24.0F, -22.0F, 0.0F, 0.4538F, 0.0F));
        PartDefinition p26 = p25.addOrReplaceChild("claw1", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-12.0F, -11.0F, -26.0F, 24.0F, 22.0F, 26.0F)
                .texOffs(60, 78).addBox(-11.0F, -10.0F, -44.0F, 22.0F, 9.0F, 18.0F)
                .texOffs(156, 150).addBox(-4.0F, -14.0F, -20.0F, 8.0F, 4.0F, 8.0F), PartPose.offsetAndRotation(2.0F, 0.0F, -18.0F, 0.0F, -0.5236F, 0.0F));
        PartDefinition p27 = p26.addOrReplaceChild("jaw1", CubeListBuilder.create()
                .texOffs(0, 108).addBox(-10.0F, -2.0F, -16.0F, 20.0F, 9.0F, 16.0F), PartPose.offsetAndRotation(0.0F, 4.0F, -26.0F, 0.2793F, 0.0F, 0.0F));
        PartDefinition p28 = p26.addOrReplaceChild("claw1_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -5.5F, -44.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p29 = p1.addOrReplaceChild("arm-1", CubeListBuilder.create()
                .texOffs(0, 78).addBox(-7.0F, -5.0F, -18.0F, 10.0F, 10.0F, 20.0F), PartPose.offsetAndRotation(12.0F, -24.0F, -22.0F, 0.0F, -0.4538F, 0.0F));
        PartDefinition p30 = p29.addOrReplaceChild("claw-1", CubeListBuilder.create()
                .texOffs(76, 48).addBox(-7.0F, -6.0F, -18.0F, 13.0F, 12.0F, 18.0F)
                .texOffs(12, 133).addBox(-6.0F, -5.0F, -29.0F, 11.0F, 4.0F, 11.0F), PartPose.offsetAndRotation(-2.0F, 0.0F, -18.0F, 0.0F, 0.5236F, 0.0F));
        PartDefinition p31 = p30.addOrReplaceChild("jaw-1", CubeListBuilder.create()
                .texOffs(56, 133).addBox(-5.0F, -2.0F, -10.0F, 9.0F, 4.0F, 10.0F), PartPose.offsetAndRotation(0.0F, 4.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p32 = p30.addOrReplaceChild("claw-1_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(-0.5F, -3.0F, -29.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p33 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-12.0F, -10.0F, -2.0F, 24.0F, 16.0F, 14.0F)
                .texOffs(140, 78).addBox(-10.0F, -12.0F, 11.0F, 20.0F, 15.0F, 12.0F)
                .texOffs(156, 108).addBox(-7.5F, -12.0F, 22.0F, 15.0F, 12.0F, 11.0F)
                .texOffs(208, 108).addBox(-4.5F, -11.0F, 32.0F, 9.0F, 8.0F, 9.0F)
                .texOffs(0, 162).addBox(-5.0F, -12.0F, 4.0F, 10.0F, 3.0F, 8.0F), PartPose.offsetAndRotation(0.0F, -22.0F, 0.0F, -0.1745F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    static LayerDefinition reefHermitDeep() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 176).addBox(-14.0F, -7.0F, -26.0F, 28.0F, 15.0F, 26.0F)
                .texOffs(72, 279).addBox(-11.0F, -11.0F, -22.0F, 22.0F, 4.0F, 20.0F)
                .texOffs(174, 331).addBox(-16.0F, -9.0F, -22.0F, 3.0F, 5.0F, 3.0F)
                .texOffs(248, 319).addBox(-16.0F, -12.0F, -16.0F, 3.0F, 8.0F, 3.0F)
                .texOffs(186, 331).addBox(-16.0F, -9.0F, -10.0F, 3.0F, 5.0F, 3.0F)
                .texOffs(260, 319).addBox(-16.0F, -12.0F, -4.0F, 3.0F, 8.0F, 3.0F)
                .texOffs(198, 331).addBox(13.0F, -9.0F, -22.0F, 3.0F, 5.0F, 3.0F)
                .texOffs(272, 319).addBox(13.0F, -12.0F, -16.0F, 3.0F, 8.0F, 3.0F)
                .texOffs(210, 331).addBox(13.0F, -9.0F, -10.0F, 3.0F, 5.0F, 3.0F)
                .texOffs(284, 319).addBox(13.0F, -12.0F, -4.0F, 3.0F, 8.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -22.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("eye10", CubeListBuilder.create()
                .texOffs(372, 279).addBox(-1.5F, -16.0F, -1.0F, 3.0F, 16.0F, 3.0F)
                .texOffs(32, 319).addBox(-3.0F, -21.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-4.0F, -8.0F, -24.0F, 0.2443F, 0.0F, -0.2094F));
        PartDefinition p4 = p2.addOrReplaceChild("eye11", CubeListBuilder.create()
                .texOffs(224, 319).addBox(-1.5F, -9.0F, -1.0F, 3.0F, 9.0F, 3.0F)
                .texOffs(56, 319).addBox(-3.0F, -14.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-10.0F, -8.0F, -24.0F, 0.2443F, 0.0F, -0.2094F));
        PartDefinition p5 = p2.addOrReplaceChild("ant1", CubeListBuilder.create()
                .texOffs(196, 176).addBox(-0.5F, -38.0F, 0.0F, 1.0F, 38.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, -5.0F, -26.0F, 1.0472F, 0.0F, -0.4189F));
        PartDefinition p6 = p2.addOrReplaceChild("eye-10", CubeListBuilder.create()
                .texOffs(384, 279).addBox(-1.5F, -16.0F, -1.0F, 3.0F, 16.0F, 3.0F)
                .texOffs(80, 319).addBox(-3.0F, -21.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(4.0F, -8.0F, -24.0F, 0.2443F, 0.0F, 0.2094F));
        PartDefinition p7 = p2.addOrReplaceChild("eye-11", CubeListBuilder.create()
                .texOffs(236, 319).addBox(-1.5F, -9.0F, -1.0F, 3.0F, 9.0F, 3.0F)
                .texOffs(104, 319).addBox(-3.0F, -14.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(10.0F, -8.0F, -24.0F, 0.2443F, 0.0F, 0.2094F));
        PartDefinition p8 = p2.addOrReplaceChild("ant-1", CubeListBuilder.create()
                .texOffs(200, 176).addBox(-0.5F, -38.0F, 0.0F, 1.0F, 38.0F, 1.0F), PartPose.offsetAndRotation(3.0F, -5.0F, -26.0F, 1.0472F, 0.0F, 0.4189F));
        PartDefinition p9 = p1.addOrReplaceChild("leg_1_0", CubeListBuilder.create()
                .texOffs(140, 304).addBox(-20.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-14.0F, -20.0F, -14.0F, 0.0F, -0.2443F, -0.4189F));
        PartDefinition p10 = p9.addOrReplaceChild("foot_1_0", CubeListBuilder.create()
                .texOffs(296, 319).addBox(-23.0F, -2.5F, -2.0F, 24.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(-19.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8029F));
        PartDefinition p11 = p10.addOrReplaceChild("foot_1_0_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(-23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p12 = p1.addOrReplaceChild("leg_1_1", CubeListBuilder.create()
                .texOffs(192, 304).addBox(-20.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-14.0F, -20.0F, -1.0F, 0.0F, 0.0F, -0.4189F));
        PartDefinition p13 = p12.addOrReplaceChild("foot_1_1", CubeListBuilder.create()
                .texOffs(354, 319).addBox(-23.0F, -2.5F, -2.0F, 24.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(-19.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8029F));
        PartDefinition p14 = p13.addOrReplaceChild("foot_1_1_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(-23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p15 = p1.addOrReplaceChild("leg_1_2", CubeListBuilder.create()
                .texOffs(244, 304).addBox(-20.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(-14.0F, -20.0F, 12.0F, 0.0F, 0.2443F, -0.4189F));
        PartDefinition p16 = p15.addOrReplaceChild("foot_1_2", CubeListBuilder.create()
                .texOffs(412, 319).addBox(-23.0F, -2.5F, -2.0F, 24.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(-19.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8029F));
        PartDefinition p17 = p16.addOrReplaceChild("foot_1_2_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(-23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p18 = p1.addOrReplaceChild("leg_-1_0", CubeListBuilder.create()
                .texOffs(296, 304).addBox(0.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(14.0F, -20.0F, -14.0F, 0.0F, 0.2443F, 0.4189F));
        PartDefinition p19 = p18.addOrReplaceChild("foot_-1_0", CubeListBuilder.create()
                .texOffs(0, 331).addBox(-1.0F, -2.5F, -2.0F, 24.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(19.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8029F));
        PartDefinition p20 = p19.addOrReplaceChild("foot_-1_0_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p21 = p1.addOrReplaceChild("leg_-1_1", CubeListBuilder.create()
                .texOffs(348, 304).addBox(0.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(14.0F, -20.0F, -1.0F, 0.0F, 0.0F, 0.4189F));
        PartDefinition p22 = p21.addOrReplaceChild("foot_-1_1", CubeListBuilder.create()
                .texOffs(58, 331).addBox(-1.0F, -2.5F, -2.0F, 24.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(19.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8029F));
        PartDefinition p23 = p22.addOrReplaceChild("foot_-1_1_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p24 = p1.addOrReplaceChild("leg_-1_2", CubeListBuilder.create()
                .texOffs(400, 304).addBox(0.0F, -3.0F, -3.0F, 20.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(14.0F, -20.0F, 12.0F, 0.0F, -0.2443F, 0.4189F));
        PartDefinition p25 = p24.addOrReplaceChild("foot_-1_2", CubeListBuilder.create()
                .texOffs(116, 331).addBox(-1.0F, -2.5F, -2.0F, 24.0F, 5.0F, 5.0F), PartPose.offsetAndRotation(19.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8029F));
        PartDefinition p26 = p25.addOrReplaceChild("foot_-1_2_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(23.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p27 = p1.addOrReplaceChild("arm1", CubeListBuilder.create()
                .texOffs(116, 249).addBox(-3.0F, -5.0F, -18.0F, 10.0F, 10.0F, 20.0F), PartPose.offsetAndRotation(-12.0F, -24.0F, -22.0F, 0.0F, 0.4538F, 0.0F));
        PartDefinition p28 = p27.addOrReplaceChild("claw1", CubeListBuilder.create()
                .texOffs(168, 126).addBox(-12.0F, -11.0F, -26.0F, 24.0F, 22.0F, 26.0F)
                .texOffs(236, 249).addBox(-11.0F, -10.0F, -44.0F, 22.0F, 9.0F, 18.0F)
                .texOffs(452, 304).addBox(-4.0F, -14.0F, -20.0F, 8.0F, 4.0F, 8.0F), PartPose.offsetAndRotation(2.0F, 0.0F, -18.0F, 0.0F, -0.5236F, 0.0F));
        PartDefinition p29 = p28.addOrReplaceChild("jaw1", CubeListBuilder.create()
                .texOffs(412, 249).addBox(-10.0F, -2.0F, -16.0F, 20.0F, 9.0F, 16.0F), PartPose.offsetAndRotation(0.0F, 4.0F, -26.0F, 0.2793F, 0.0F, 0.0F));
        PartDefinition p30 = p28.addOrReplaceChild("claw1_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -5.5F, -44.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p31 = p1.addOrReplaceChild("arm-1", CubeListBuilder.create()
                .texOffs(176, 249).addBox(-7.0F, -5.0F, -18.0F, 10.0F, 10.0F, 20.0F), PartPose.offsetAndRotation(12.0F, -24.0F, -22.0F, 0.0F, -0.4538F, 0.0F));
        PartDefinition p32 = p31.addOrReplaceChild("claw-1", CubeListBuilder.create()
                .texOffs(268, 126).addBox(-12.0F, -11.0F, -26.0F, 24.0F, 22.0F, 26.0F)
                .texOffs(316, 249).addBox(-11.0F, -10.0F, -44.0F, 22.0F, 9.0F, 18.0F)
                .texOffs(0, 319).addBox(-4.0F, -14.0F, -20.0F, 8.0F, 4.0F, 8.0F), PartPose.offsetAndRotation(-2.0F, 0.0F, -18.0F, 0.0F, 0.5236F, 0.0F));
        PartDefinition p33 = p32.addOrReplaceChild("jaw-1", CubeListBuilder.create()
                .texOffs(0, 279).addBox(-10.0F, -2.0F, -16.0F, 20.0F, 9.0F, 16.0F), PartPose.offsetAndRotation(0.0F, 4.0F, -26.0F, 0.2793F, 0.0F, 0.0F));
        PartDefinition p34 = p32.addOrReplaceChild("claw-1_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -5.5F, -44.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p35 = p1.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 217).addBox(-32.0F, 2.0F, -13.0F, 64.0F, 6.0F, 26.0F)
                .texOffs(0, 0).addBox(-13.0F, 2.0F, -32.0F, 26.0F, 6.0F, 64.0F)
                .texOffs(116, 70).addBox(-24.0F, 2.0F, -24.0F, 48.0F, 6.0F, 48.0F)
                .texOffs(276, 217).addBox(-28.0F, -6.0F, -11.0F, 56.0F, 8.0F, 22.0F)
                .texOffs(316, 0).addBox(-11.0F, -6.0F, -28.0F, 22.0F, 8.0F, 56.0F)
                .texOffs(0, 126).addBox(-21.0F, -6.0F, -21.0F, 42.0F, 8.0F, 42.0F)
                .texOffs(204, 176).addBox(-24.0F, -24.0F, -10.0F, 48.0F, 18.0F, 20.0F)
                .texOffs(180, 0).addBox(-10.0F, -24.0F, -24.0F, 20.0F, 18.0F, 48.0F)
                .texOffs(308, 70).addBox(-18.0F, -24.0F, -18.0F, 36.0F, 18.0F, 36.0F)
                .texOffs(0, 249).addBox(-21.0F, -38.0F, -8.0F, 42.0F, 14.0F, 16.0F)
                .texOffs(0, 70).addBox(-8.0F, -38.0F, -21.0F, 16.0F, 14.0F, 42.0F)
                .texOffs(368, 126).addBox(-15.0F, -38.0F, -15.0F, 30.0F, 14.0F, 30.0F)
                .texOffs(268, 279).addBox(-16.0F, -46.0F, -6.0F, 32.0F, 8.0F, 12.0F)
                .texOffs(108, 176).addBox(-6.0F, -46.0F, -16.0F, 12.0F, 8.0F, 32.0F)
                .texOffs(180, 217).addBox(-12.0F, -46.0F, -12.0F, 24.0F, 8.0F, 24.0F)
                .texOffs(84, 304).addBox(-10.0F, -50.0F, -4.0F, 20.0F, 4.0F, 8.0F)
                .texOffs(156, 279).addBox(-4.0F, -50.0F, -10.0F, 8.0F, 4.0F, 20.0F)
                .texOffs(396, 279).addBox(-7.0F, -50.0F, -7.0F, 14.0F, 4.0F, 14.0F)
                .texOffs(484, 279).addBox(-3.0F, -60.0F, -3.0F, 6.0F, 10.0F, 6.0F)
                .texOffs(12, 304).addBox(-10.0F, -64.0F, -4.0F, 20.0F, 6.0F, 8.0F)
                .texOffs(228, 279).addBox(6.0F, -24.0F, -28.0F, 3.0F, 20.0F, 3.0F)
                .texOffs(256, 279).addBox(2.0F, -34.0F, -25.5F, 3.0F, 18.0F, 3.0F)
                .texOffs(0, 304).addBox(-5.0F, -22.0F, -25.5F, 3.0F, 12.0F, 3.0F)
                .texOffs(212, 279).addBox(-28.0F, -20.0F, -12.0F, 4.0F, 20.0F, 4.0F)
                .texOffs(278, 331).addBox(-31.0F, -14.0F, -12.0F, 10.0F, 3.0F, 3.0F)
                .texOffs(222, 331).addBox(-27.0F, -25.0F, -11.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(452, 279).addBox(-30.0F, -14.0F, 2.0F, 4.0F, 14.0F, 4.0F)
                .texOffs(304, 331).addBox(-33.0F, -10.7F, 2.0F, 10.0F, 3.0F, 3.0F)
                .texOffs(230, 331).addBox(-29.0F, -19.0F, 3.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(396, 249).addBox(24.0F, -22.0F, -6.0F, 4.0F, 22.0F, 4.0F)
                .texOffs(330, 331).addBox(21.0F, -15.1F, -6.0F, 10.0F, 3.0F, 3.0F)
                .texOffs(238, 331).addBox(25.0F, -27.0F, -5.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(468, 279).addBox(23.0F, -14.0F, 10.0F, 4.0F, 14.0F, 4.0F)
                .texOffs(356, 331).addBox(20.0F, -10.7F, 10.0F, 10.0F, 3.0F, 3.0F)
                .texOffs(246, 331).addBox(24.0F, -19.0F, 11.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(240, 279).addBox(-24.0F, -18.0F, 16.0F, 4.0F, 18.0F, 4.0F)
                .texOffs(382, 331).addBox(-27.0F, -12.9F, 16.0F, 10.0F, 3.0F, 3.0F)
                .texOffs(254, 331).addBox(-23.0F, -23.0F, 17.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(356, 279).addBox(12.0F, -16.0F, 20.0F, 4.0F, 16.0F, 4.0F)
                .texOffs(408, 331).addBox(9.0F, -11.8F, 20.0F, 10.0F, 3.0F, 3.0F)
                .texOffs(262, 331).addBox(13.0F, -21.0F, 21.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(68, 304).addBox(-16.0F, -10.0F, -20.0F, 4.0F, 10.0F, 4.0F)
                .texOffs(434, 331).addBox(-19.0F, -8.5F, -20.0F, 10.0F, 3.0F, 3.0F)
                .texOffs(270, 331).addBox(-15.0F, -15.0F, -19.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(128, 319).addBox(16.0F, -3.0F, -22.0F, 6.0F, 6.0F, 6.0F)
                .texOffs(152, 319).addBox(-24.0F, -3.0F, -24.0F, 6.0F, 6.0F, 6.0F)
                .texOffs(176, 319).addBox(-36.0F, -3.0F, 10.0F, 6.0F, 6.0F, 6.0F)
                .texOffs(200, 319).addBox(26.0F, -3.0F, 2.0F, 6.0F, 6.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -30.0F, 14.0F, 0.2793F, 0.0F, 0.0873F));
        return LayerDefinition.create(mesh, 512, 512);
    }

    static LayerDefinition mossCrab() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -6.0F, -6.0F, 16.0F, 8.0F, 13.0F), PartPose.offsetAndRotation(0.0F, 18.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("l10", CubeListBuilder.create()
                .texOffs(14, 40).addBox(-9.0F, -1.0F, -1.0F, 9.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-8.0F, 0.0F, -3.0F, 0.0F, -0.3142F, -0.5585F));
        PartDefinition p3 = p1.addOrReplaceChild("l11", CubeListBuilder.create()
                .texOffs(36, 40).addBox(-9.0F, -1.0F, -1.0F, 9.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-8.0F, 0.0F, 1.0F, 0.0F, 0.0F, -0.5585F));
        PartDefinition p4 = p1.addOrReplaceChild("l12", CubeListBuilder.create()
                .texOffs(0, 45).addBox(-9.0F, -1.0F, -1.0F, 9.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(-8.0F, 0.0F, 5.0F, 0.0F, 0.3142F, -0.5585F));
        PartDefinition p5 = p1.addOrReplaceChild("c1", CubeListBuilder.create()
                .texOffs(0, 21).addBox(-3.0F, -2.0F, -8.0F, 6.0F, 5.0F, 8.0F)
                .texOffs(0, 34).addBox(-3.0F, -2.0F, -12.0F, 6.0F, 2.0F, 4.0F)
                .texOffs(40, 34).addBox(-2.0F, 1.0F, -11.0F, 4.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(-7.0F, 0.0F, -6.0F, 0.0F, 0.3491F, 0.0F));
        PartDefinition p6 = p1.addOrReplaceChild("l-10", CubeListBuilder.create()
                .texOffs(22, 45).addBox(0.0F, -1.0F, -1.0F, 9.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(8.0F, 0.0F, -3.0F, 0.0F, 0.3142F, 0.5585F));
        PartDefinition p7 = p1.addOrReplaceChild("l-11", CubeListBuilder.create()
                .texOffs(0, 49).addBox(0.0F, -1.0F, -1.0F, 9.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(8.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.5585F));
        PartDefinition p8 = p1.addOrReplaceChild("l-12", CubeListBuilder.create()
                .texOffs(22, 49).addBox(0.0F, -1.0F, -1.0F, 9.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(8.0F, 0.0F, 5.0F, 0.0F, -0.3142F, 0.5585F));
        PartDefinition p9 = p1.addOrReplaceChild("c-1", CubeListBuilder.create()
                .texOffs(28, 21).addBox(-3.0F, -2.0F, -8.0F, 6.0F, 5.0F, 8.0F)
                .texOffs(20, 34).addBox(-3.0F, -2.0F, -12.0F, 6.0F, 2.0F, 4.0F)
                .texOffs(0, 40).addBox(-2.0F, 1.0F, -11.0F, 4.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(7.0F, 0.0F, -6.0F, 0.0F, -0.3491F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition spittingJar() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-5.0F, -3.0F, -5.0F, 10.0F, 3.0F, 10.0F)
                .texOffs(0, 0).addBox(-8.0F, -17.0F, -8.0F, 16.0F, 14.0F, 16.0F), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(40, 30).addBox(-5.0F, -3.0F, -5.0F, 10.0F, 3.0F, 10.0F), PartPose.offsetAndRotation(0.0F, -17.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("goo", CubeListBuilder.create()
                .texOffs(0, 44).addBox(-4.0F, -2.0F, -4.0F, 8.0F, 3.0F, 8.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p4 = p2.addOrReplaceChild("lid", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-7.0F, -3.0F, -14.0F, 14.0F, 3.0F, 14.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 7.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("drip", CubeListBuilder.create()
                .texOffs(34, 44).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, -17.0F, -8.5F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition spearFish() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("rig_root", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("pin", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -5.0F, -17.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.0F, -3.0F, 0.0F, 4.0F, 3.0F, 10.0F)
                .texOffs(32, 0).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 2.0F, 10.0F)
                .texOffs(18, 13).addBox(-1.5F, 2.0F, 1.0F, 3.0F, 1.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 13.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("dorsal", CubeListBuilder.create()
                .texOffs(40, 13).addBox(0.0F, -2.0F, -3.0F, 0.0F, 2.0F, 7.0F)
                .texOffs(54, 13).addBox(0.0F, -3.0F, -2.0F, 0.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p5 = p3.addOrReplaceChild("fin_left", CubeListBuilder.create()
                .texOffs(12, 31).addBox(-3.0F, 0.0F, -1.0F, 3.0F, 0.0F, 4.0F), PartPose.offsetAndRotation(-2.0F, 1.5F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p6 = p3.addOrReplaceChild("fin_right", CubeListBuilder.create()
                .texOffs(26, 31).addBox(0.0F, 0.0F, -1.0F, 3.0F, 0.0F, 4.0F), PartPose.offsetAndRotation(2.0F, 1.5F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p7 = p3.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 13).addBox(-2.0F, -3.0F, -5.0F, 4.0F, 5.0F, 5.0F)
                .texOffs(14, 23).addBox(-2.0F, -3.0F, -4.0F, 4.0F, 1.0F, 4.0F)
                .texOffs(30, 23).addBox(-1.5F, 1.0F, -5.0F, 3.0F, 1.0F, 4.0F)
                .texOffs(54, 23).addBox(-3.0F, -2.5F, -4.5F, 1.0F, 2.0F, 2.0F)
                .texOffs(40, 31).addBox(2.0F, -2.5F, -4.5F, 1.0F, 2.0F, 2.0F)
                .texOffs(54, 31).addBox(-1.0F, -1.0F, -6.0F, 2.0F, 2.0F, 1.0F)
                .texOffs(44, 23).addBox(-0.5F, -0.5F, -10.0F, 1.0F, 1.0F, 4.0F)
                .texOffs(46, 31).addBox(-0.5F, -0.5F, -13.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p8 = p3.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 23).addBox(-1.0F, -2.0F, 0.0F, 2.0F, 3.0F, 5.0F)
                .texOffs(0, 31).addBox(-1.0F, -3.0F, 0.0F, 2.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p9 = p8.addOrReplaceChild("tail_fin", CubeListBuilder.create()
                .texOffs(60, 0).addBox(0.0F, -4.0F, 0.0F, 0.0F, 7.0F, 1.0F)
                .texOffs(28, 0).addBox(0.0F, -6.0F, 1.0F, 0.0F, 11.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 5.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition rollingUrchin() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("rig_root", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -5.0F, -5.0F, 10.0F, 10.0F, 10.0F)
                .texOffs(0, 20).addBox(-6.0F, -3.0F, -6.0F, 12.0F, 6.0F, 12.0F)
                .texOffs(40, 0).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 12.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("spikes", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("spine_0", CubeListBuilder.create()
                .texOffs(48, 20).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(8, 48).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p5 = p3.addOrReplaceChild("spine_1", CubeListBuilder.create()
                .texOffs(40, 38).addBox(-3.0F, -8.0F, 2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(12, 48).addBox(-3.0F, -10.0F, 2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p6 = p3.addOrReplaceChild("spine_2", CubeListBuilder.create()
                .texOffs(44, 38).addBox(2.0F, -8.0F, 2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(16, 48).addBox(2.0F, -10.0F, 2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p7 = p3.addOrReplaceChild("spine_3", CubeListBuilder.create()
                .texOffs(48, 38).addBox(-3.0F, -8.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(20, 48).addBox(-3.0F, -10.0F, -3.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p8 = p3.addOrReplaceChild("spine_4", CubeListBuilder.create()
                .texOffs(52, 38).addBox(2.0F, -8.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(24, 48).addBox(2.0F, -10.0F, -3.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p9 = p3.addOrReplaceChild("spine_5", CubeListBuilder.create()
                .texOffs(52, 20).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(28, 48).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -3.1416F, 0.0F, 0.0F));
        PartDefinition p10 = p3.addOrReplaceChild("spine_6", CubeListBuilder.create()
                .texOffs(56, 38).addBox(-3.0F, -8.0F, 2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(32, 48).addBox(-3.0F, -10.0F, 2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -3.1416F, 0.0F, 0.0F));
        PartDefinition p11 = p3.addOrReplaceChild("spine_7", CubeListBuilder.create()
                .texOffs(60, 38).addBox(2.0F, -8.0F, 2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(36, 48).addBox(2.0F, -10.0F, 2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -3.1416F, 0.0F, 0.0F));
        PartDefinition p12 = p3.addOrReplaceChild("spine_8", CubeListBuilder.create()
                .texOffs(0, 44).addBox(-3.0F, -8.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(40, 48).addBox(-3.0F, -10.0F, -3.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -3.1416F, 0.0F, 0.0F));
        PartDefinition p13 = p3.addOrReplaceChild("spine_9", CubeListBuilder.create()
                .texOffs(4, 44).addBox(2.0F, -8.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(44, 48).addBox(2.0F, -10.0F, -3.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -3.1416F, 0.0F, 0.0F));
        PartDefinition p14 = p3.addOrReplaceChild("spine_10", CubeListBuilder.create()
                .texOffs(56, 20).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(48, 48).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));
        PartDefinition p15 = p3.addOrReplaceChild("spine_11", CubeListBuilder.create()
                .texOffs(8, 44).addBox(-3.0F, -8.0F, 2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(52, 48).addBox(-3.0F, -10.0F, 2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));
        PartDefinition p16 = p3.addOrReplaceChild("spine_12", CubeListBuilder.create()
                .texOffs(12, 44).addBox(2.0F, -8.0F, 2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(56, 48).addBox(2.0F, -10.0F, 2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));
        PartDefinition p17 = p3.addOrReplaceChild("spine_13", CubeListBuilder.create()
                .texOffs(16, 44).addBox(-3.0F, -8.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(60, 48).addBox(-3.0F, -10.0F, -3.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));
        PartDefinition p18 = p3.addOrReplaceChild("spine_14", CubeListBuilder.create()
                .texOffs(20, 44).addBox(2.0F, -8.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(0, 52).addBox(2.0F, -10.0F, -3.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));
        PartDefinition p19 = p3.addOrReplaceChild("spine_15", CubeListBuilder.create()
                .texOffs(60, 20).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(4, 52).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.5708F, 0.0F, 0.0F));
        PartDefinition p20 = p3.addOrReplaceChild("spine_16", CubeListBuilder.create()
                .texOffs(24, 44).addBox(-3.0F, -8.0F, 2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(8, 52).addBox(-3.0F, -10.0F, 2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.5708F, 0.0F, 0.0F));
        PartDefinition p21 = p3.addOrReplaceChild("spine_17", CubeListBuilder.create()
                .texOffs(28, 44).addBox(2.0F, -8.0F, 2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(12, 52).addBox(2.0F, -10.0F, 2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.5708F, 0.0F, 0.0F));
        PartDefinition p22 = p3.addOrReplaceChild("spine_18", CubeListBuilder.create()
                .texOffs(32, 44).addBox(-3.0F, -8.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(16, 52).addBox(-3.0F, -10.0F, -3.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.5708F, 0.0F, 0.0F));
        PartDefinition p23 = p3.addOrReplaceChild("spine_19", CubeListBuilder.create()
                .texOffs(36, 44).addBox(2.0F, -8.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(20, 52).addBox(2.0F, -10.0F, -3.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.5708F, 0.0F, 0.0F));
        PartDefinition p24 = p3.addOrReplaceChild("spine_20", CubeListBuilder.create()
                .texOffs(0, 38).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(24, 52).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.5708F));
        PartDefinition p25 = p3.addOrReplaceChild("spine_21", CubeListBuilder.create()
                .texOffs(40, 44).addBox(-3.0F, -8.0F, 2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(28, 52).addBox(-3.0F, -10.0F, 2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.5708F));
        PartDefinition p26 = p3.addOrReplaceChild("spine_22", CubeListBuilder.create()
                .texOffs(44, 44).addBox(2.0F, -8.0F, 2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(32, 52).addBox(2.0F, -10.0F, 2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.5708F));
        PartDefinition p27 = p3.addOrReplaceChild("spine_23", CubeListBuilder.create()
                .texOffs(48, 44).addBox(-3.0F, -8.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(36, 52).addBox(-3.0F, -10.0F, -3.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.5708F));
        PartDefinition p28 = p3.addOrReplaceChild("spine_24", CubeListBuilder.create()
                .texOffs(52, 44).addBox(2.0F, -8.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(40, 52).addBox(2.0F, -10.0F, -3.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.5708F));
        PartDefinition p29 = p3.addOrReplaceChild("spine_25", CubeListBuilder.create()
                .texOffs(4, 38).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(44, 52).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p30 = p3.addOrReplaceChild("spine_26", CubeListBuilder.create()
                .texOffs(56, 44).addBox(-3.0F, -8.0F, 2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(48, 52).addBox(-3.0F, -10.0F, 2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p31 = p3.addOrReplaceChild("spine_27", CubeListBuilder.create()
                .texOffs(60, 44).addBox(2.0F, -8.0F, 2.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(52, 52).addBox(2.0F, -10.0F, 2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p32 = p3.addOrReplaceChild("spine_28", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-3.0F, -8.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(56, 52).addBox(-3.0F, -10.0F, -3.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p33 = p3.addOrReplaceChild("spine_29", CubeListBuilder.create()
                .texOffs(4, 48).addBox(2.0F, -8.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(60, 52).addBox(2.0F, -10.0F, -3.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));
        PartDefinition p34 = p3.addOrReplaceChild("spine_30", CubeListBuilder.create()
                .texOffs(8, 38).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(0, 55).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7854F, 0.0F, 0.7854F));
        PartDefinition p35 = p3.addOrReplaceChild("spine_31", CubeListBuilder.create()
                .texOffs(12, 38).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(4, 55).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7854F, 0.0F, -0.7854F));
        PartDefinition p36 = p3.addOrReplaceChild("spine_32", CubeListBuilder.create()
                .texOffs(16, 38).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(8, 55).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.7854F, 0.0F, 0.7854F));
        PartDefinition p37 = p3.addOrReplaceChild("spine_33", CubeListBuilder.create()
                .texOffs(20, 38).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(12, 55).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.7854F, 0.0F, -0.7854F));
        PartDefinition p38 = p3.addOrReplaceChild("spine_34", CubeListBuilder.create()
                .texOffs(24, 38).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(16, 55).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -2.3562F, 0.0F, 0.7854F));
        PartDefinition p39 = p3.addOrReplaceChild("spine_35", CubeListBuilder.create()
                .texOffs(28, 38).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(20, 55).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -2.3562F, 0.0F, -0.7854F));
        PartDefinition p40 = p3.addOrReplaceChild("spine_36", CubeListBuilder.create()
                .texOffs(32, 38).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(24, 55).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.3562F, 0.0F, 0.7854F));
        PartDefinition p41 = p3.addOrReplaceChild("spine_37", CubeListBuilder.create()
                .texOffs(36, 38).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(28, 55).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 2.3562F, 0.0F, -0.7854F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition reefShell() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-27.0F, -20.0F, -26.0F, 54.0F, 20.0F, 52.0F)
                .texOffs(0, 72).addBox(-22.0F, -36.0F, -20.0F, 44.0F, 16.0F, 42.0F)
                .texOffs(0, 130).addBox(-16.0F, -50.0F, -14.0F, 32.0F, 14.0F, 30.0F)
                .texOffs(0, 174).addBox(-10.0F, -60.0F, -9.0F, 20.0F, 10.0F, 20.0F)
                .texOffs(124, 130).addBox(23.0F, -26.0F, -28.0F, 6.0F, 28.0F, 6.0F)
                .texOffs(148, 130).addBox(-29.0F, -26.0F, -28.0F, 6.0F, 28.0F, 6.0F)
                .texOffs(172, 130).addBox(23.0F, -26.0F, 22.0F, 6.0F, 28.0F, 6.0F)
                .texOffs(196, 130).addBox(-29.0F, -26.0F, 22.0F, 6.0F, 28.0F, 6.0F)
                .texOffs(108, 174).addBox(-10.0F, -20.0F, -28.0F, 20.0F, 18.0F, 3.0F)
                .texOffs(80, 174).addBox(9.0F, -22.0F, -29.0F, 3.0F, 20.0F, 4.0F)
                .texOffs(94, 174).addBox(-12.0F, -22.0F, -29.0F, 3.0F, 20.0F, 4.0F)
                .texOffs(154, 174).addBox(-12.0F, -24.0F, -29.0F, 24.0F, 4.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0698F, 0.0F, 0.0524F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}

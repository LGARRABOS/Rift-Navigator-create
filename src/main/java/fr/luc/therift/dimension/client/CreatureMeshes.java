package fr.luc.therift.dimension.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Modeles des creatures. FICHIER GENERE par tools/make_creatures.py : ne pas modifier a la main. */
final class CreatureMeshes {

    private CreatureMeshes() {
    }

    static LayerDefinition get(String id) {
        return switch (id) {
            case "rift_gleaner" -> riftGleaner();
            case "cloud_bird" -> cloudBird();
            case "crystal_turtle" -> crystalTurtle();
            case "rift_fish" -> riftFish();
            case "rift_firefly" -> riftFirefly();
            case "rift_ray" -> riftRay();
            case "bark_larva" -> barkLarva();
            case "petrified_sentinel" -> petrifiedSentinel();
            case "crystal_bramble" -> crystalBramble();
            case "shard_swarm" -> shardSwarm();
            case "prismatic_strider" -> prismaticStrider();
            case "crystal_shooter" -> crystalShooter();
            case "abyss_prowler" -> abyssProwler();
            case "void_jelly" -> voidJelly();
            case "torn_shade" -> tornShade();
            case "rift_ray_saddle" -> riftRaySaddle();
            case "sky_whale" -> skyWhale();
            case "prism_moth" -> prismMoth();
            case "isle_glider" -> isleGlider();
            default -> throw new IllegalArgumentException(id);
        };
    }

    private static LayerDefinition riftGleaner() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -4.0F, -9.0F, 12.0F, 9.0F, 18.0F)
                .texOffs(0, 27).addBox(-5.0F, -6.0F, -7.0F, 10.0F, 2.0F, 13.0F)
                .texOffs(60, 0).addBox(6.0F, -2.0F, -6.0F, 1.0F, 5.0F, 11.0F)
                .texOffs(84, 0).addBox(-7.0F, -2.0F, -6.0F, 1.0F, 5.0F, 11.0F)
                .texOffs(0, 42).addBox(-3.0F, -2.0F, 9.0F, 6.0F, 5.0F, 2.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        p1.addOrReplaceChild("crystals", CubeListBuilder.create()
                .texOffs(40, 42).addBox(1.0F, -4.0F, -5.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(16, 42).addBox(-3.0F, -5.0F, -3.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(56, 42).addBox(-1.0F, -3.0F, 1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(48, 42).addBox(-4.0F, -4.0F, 3.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(64, 42).addBox(1.0F, -3.0F, 4.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(0.0F, -5.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(46, 27).addBox(-4.0F, -4.0F, -7.0F, 8.0F, 8.0F, 7.0F)
                .texOffs(24, 42).addBox(-3.0F, 0.0F, -9.0F, 6.0F, 4.0F, 2.0F)
                .texOffs(72, 42).addBox(3.0F, -7.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(76, 42).addBox(-4.0F, -7.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(80, 42).addBox(2.0F, -6.0F, -5.0F, 1.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 12.0F, -9.0F));
        root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(76, 27).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F), PartPose.offset(-3.5F, 17.0F, -5.5F));
        root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(88, 27).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F), PartPose.offset(3.5F, 17.0F, -5.5F));
        root.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(100, 27).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F), PartPose.offset(-3.5F, 17.0F, 5.5F));
        root.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(112, 27).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F), PartPose.offset(3.5F, 17.0F, 5.5F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static LayerDefinition cloudBird() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 7.0F, 9.0F)
                .texOffs(42, 16).addBox(-3.0F, -2.0F, 5.0F, 6.0F, 5.0F, 1.0F), PartPose.offset(0.0F, 17.0F, 0.0F));
        p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(8, 29).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -1.0F, 6.0F, 0.4363F, 0.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(18, 16).addBox(-3.0F, -5.0F, -5.0F, 6.0F, 6.0F, 6.0F)
                .texOffs(24, 29).addBox(-1.0F, -2.0F, -8.0F, 2.0F, 2.0F, 3.0F)
                .texOffs(34, 29).addBox(-1.0F, -7.0F, -3.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(10, 35).addBox(-1.0F, -6.0F, -1.0F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 15.0F, -4.0F));
        root.addOrReplaceChild("wing_left", CubeListBuilder.create()
                .texOffs(34, 0).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 5.0F, 8.0F)
                .texOffs(56, 16).addBox(-0.5F, 2.0F, 7.0F, 1.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(-4.5F, 15.0F, -2.0F, 0.0F, 0.0F, -0.1745F));
        root.addOrReplaceChild("wing_right", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 5.0F, 8.0F)
                .texOffs(0, 29).addBox(-0.5F, 2.0F, 7.0F, 1.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(4.5F, 15.0F, -2.0F, 0.0F, 0.0F, 0.1745F));
        root.addOrReplaceChild("leg_left", CubeListBuilder.create()
                .texOffs(42, 29).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(50, 29).addBox(-1.5F, 3.0F, -1.5F, 3.0F, 0.0F, 2.0F), PartPose.offset(-1.5F, 21.0F, 0.5F));
        root.addOrReplaceChild("leg_right", CubeListBuilder.create()
                .texOffs(46, 29).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(0, 35).addBox(-1.5F, 3.0F, -1.5F, 3.0F, 0.0F, 2.0F), PartPose.offset(1.5F, 21.0F, 0.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static LayerDefinition crystalTurtle() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -2.0F, -8.0F, 14.0F, 6.0F, 16.0F)
                .texOffs(0, 22).addBox(-5.0F, -5.0F, -6.0F, 10.0F, 3.0F, 12.0F)
                .texOffs(60, 0).addBox(7.0F, 2.0F, -7.0F, 1.0F, 2.0F, 14.0F)
                .texOffs(90, 0).addBox(-8.0F, 2.0F, -7.0F, 1.0F, 2.0F, 14.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        p1.addOrReplaceChild("crystals", CubeListBuilder.create()
                .texOffs(24, 37).addBox(2.0F, -5.0F, -4.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(70, 37).addBox(-3.0F, -3.0F, -5.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(16, 37).addBox(-4.0F, -7.0F, 0.0F, 2.0F, 7.0F, 2.0F)
                .texOffs(40, 37).addBox(1.0F, -4.0F, 1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(78, 37).addBox(-1.0F, -3.0F, 4.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(32, 37).addBox(-5.0F, -5.0F, 4.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(86, 37).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, -5.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(44, 22).addBox(-3.0F, -2.0F, -6.0F, 6.0F, 5.0F, 6.0F)
                .texOffs(48, 37).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 3.0F, 2.0F), PartPose.offset(0.0F, 18.0F, -8.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(60, 37).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 19.0F, 8.0F));
        root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(68, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(-6.0F, 19.0F, -5.0F));
        root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(84, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(6.0F, 19.0F, -5.0F));
        root.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(100, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(-6.0F, 19.0F, 5.0F));
        root.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(0, 37).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(6.0F, 19.0F, 5.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static LayerDefinition riftFish() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.0F, -3.0F, -6.0F, 4.0F, 6.0F, 9.0F)
                .texOffs(48, 0).addBox(0.0F, -6.0F, -3.0F, 0.0F, 3.0F, 5.0F)
                .texOffs(10, 15).addBox(2.0F, 1.0F, -3.0F, 1.0F, 1.0F, 3.0F)
                .texOffs(18, 15).addBox(-3.0F, 1.0F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 19.0F, 0.0F));
        p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(34, 0).addBox(-2.0F, -3.0F, -3.0F, 4.0F, 5.0F, 3.0F)
                .texOffs(26, 15).addBox(-1.0F, 0.0F, -4.0F, 2.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -6.0F));
        p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 15).addBox(-1.0F, -2.0F, 0.0F, 2.0F, 4.0F, 3.0F)
                .texOffs(26, 0).addBox(0.0F, -4.0F, 3.0F, 0.0F, 8.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 3.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static LayerDefinition riftFirefly() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(26, 0).addBox(-2.0F, -2.0F, -3.0F, 4.0F, 4.0F, 4.0F)
                .texOffs(0, 0).addBox(-3.0F, -2.0F, 1.0F, 6.0F, 6.0F, 7.0F)
                .texOffs(8, 19).addBox(-3.0F, 2.0F, -3.0F, 6.0F, 2.0F, 1.0F)
                .texOffs(22, 19).addBox(-3.0F, 2.0F, -1.0F, 6.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(52, 13).addBox(-1.5F, -1.0F, -3.0F, 3.0F, 3.0F, 3.0F), PartPose.offset(0.0F, 0.0F, -3.0F));
        p2.addOrReplaceChild("antenna_left", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(36, 19).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-1.5F, -1.0F, -2.5F, 0.6109F, 0.0F, -0.3491F));
        p2.addOrReplaceChild("antenna_right", CubeListBuilder.create()
                .texOffs(4, 19).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(40, 19).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(1.5F, -1.0F, -2.5F, 0.6109F, 0.0F, 0.3491F));
        p1.addOrReplaceChild("wing_left", CubeListBuilder.create()
                .texOffs(0, 13).addBox(-6.5F, 0.0F, -2.0F, 7.0F, 0.0F, 6.0F), PartPose.offsetAndRotation(-1.5F, -2.0F, -1.0F, 0.0F, 0.0F, -0.3142F));
        p1.addOrReplaceChild("wing_right", CubeListBuilder.create()
                .texOffs(26, 13).addBox(-0.5F, 0.0F, -2.0F, 7.0F, 0.0F, 6.0F), PartPose.offsetAndRotation(1.5F, -2.0F, -1.0F, 0.0F, 0.0F, 0.3142F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static LayerDefinition riftRay() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -3.0F, -12.0F, 12.0F, 5.0F, 24.0F)
                .texOffs(38, 52).addBox(-5.0F, -4.0F, -9.0F, 10.0F, 1.0F, 16.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 86).addBox(-5.0F, -2.0F, -4.0F, 10.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -12.0F));
        p2.addOrReplaceChild("lobe_left", CubeListBuilder.create()
                .texOffs(68, 86).addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(-3.0F, 1.0F, -4.0F));
        p2.addOrReplaceChild("lobe_right", CubeListBuilder.create()
                .texOffs(78, 86).addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(3.0F, 1.0F, -4.0F));
        PartDefinition p5 = p1.addOrReplaceChild("wing_left", CubeListBuilder.create()
                .texOffs(0, 29).addBox(-12.0F, -2.0F, -10.0F, 12.0F, 3.0F, 20.0F), PartPose.offset(-6.0F, 0.0F, 0.0F));
        p5.addOrReplaceChild("wing_left_tip", CubeListBuilder.create()
                .texOffs(0, 71).addBox(-10.0F, -1.5F, -6.0F, 10.0F, 2.0F, 13.0F)
                .texOffs(28, 86).addBox(-14.0F, -1.0F, -2.0F, 4.0F, 1.0F, 6.0F), PartPose.offset(-12.0F, 0.0F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("wing_right", CubeListBuilder.create()
                .texOffs(64, 29).addBox(0.0F, -2.0F, -10.0F, 12.0F, 3.0F, 20.0F), PartPose.offset(6.0F, 0.0F, 0.0F));
        p7.addOrReplaceChild("wing_right_tip", CubeListBuilder.create()
                .texOffs(46, 71).addBox(0.0F, -1.5F, -6.0F, 10.0F, 2.0F, 13.0F)
                .texOffs(48, 86).addBox(10.0F, -1.0F, -2.0F, 4.0F, 1.0F, 6.0F), PartPose.offset(12.0F, 0.0F, 0.0F));
        PartDefinition p9 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(92, 71).addBox(-2.0F, -1.0F, 0.0F, 4.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 12.0F));
        p9.addOrReplaceChild("tail_end", CubeListBuilder.create()
                .texOffs(0, 52).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 18.0F)
                .texOffs(88, 86).addBox(-1.0F, -1.0F, 17.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 8.0F, -0.1396F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition barkLarva() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("segment_1", CubeListBuilder.create()
                .texOffs(72, 0).addBox(-3.5F, -2.5F, 0.0F, 7.0F, 5.0F, 4.0F)
                .texOffs(0, 20).addBox(-4.5F, -3.5F, -0.5F, 9.0F, 2.0F, 4.0F)
                .texOffs(88, 32).addBox(-0.5F, -5.5F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(92, 32).addBox(3.5F, -4.5F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(96, 32).addBox(-4.5F, -4.5F, 1.0F, 1.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 19.5F, -12.0F));
        PartDefinition p2 = p1.addOrReplaceChild("leg_1_left", CubeListBuilder.create()
                .texOffs(0, 36).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 1.5F, 2.0F, 0.0F, 0.0F, -0.4363F));
        p2.addOrReplaceChild("leg_1_left_lower", CubeListBuilder.create()
                .texOffs(26, 32).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p4 = p1.addOrReplaceChild("leg_1_right", CubeListBuilder.create()
                .texOffs(8, 36).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.5F, 2.0F, 0.0F, 0.0F, 0.4363F));
        p4.addOrReplaceChild("leg_1_right_lower", CubeListBuilder.create()
                .texOffs(30, 32).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6981F));
        PartDefinition p6 = p1.addOrReplaceChild("segment_2", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-4.0F, -3.0F, 0.0F, 8.0F, 6.0F, 4.0F)
                .texOffs(54, 11).addBox(-5.0F, -4.0F, -0.5F, 10.0F, 2.0F, 4.0F)
                .texOffs(20, 26).addBox(-3.5F, -2.5F, -0.5F, 7.0F, 5.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, -0.5F, 4.0F));
        PartDefinition p7 = p6.addOrReplaceChild("leg_2_left", CubeListBuilder.create()
                .texOffs(16, 36).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, 2.0F, 2.0F, 0.0F, 0.0F, -0.4363F));
        p7.addOrReplaceChild("leg_2_left_lower", CubeListBuilder.create()
                .texOffs(34, 32).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p9 = p6.addOrReplaceChild("leg_2_right", CubeListBuilder.create()
                .texOffs(24, 36).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(4.0F, 2.0F, 2.0F, 0.0F, 0.0F, 0.4363F));
        p9.addOrReplaceChild("leg_2_right_lower", CubeListBuilder.create()
                .texOffs(38, 32).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6981F));
        PartDefinition p11 = p6.addOrReplaceChild("segment_3", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-4.0F, -3.0F, 0.0F, 8.0F, 6.0F, 4.0F)
                .texOffs(82, 11).addBox(-5.0F, -4.0F, -0.5F, 10.0F, 2.0F, 4.0F)
                .texOffs(100, 32).addBox(-0.5F, -6.0F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(104, 32).addBox(4.0F, -5.0F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(108, 32).addBox(-5.0F, -5.0F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(36, 26).addBox(-3.5F, -2.5F, -0.5F, 7.0F, 5.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p12 = p11.addOrReplaceChild("leg_3_left", CubeListBuilder.create()
                .texOffs(32, 36).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, 2.0F, 2.0F, 0.0F, 0.0F, -0.4363F));
        p12.addOrReplaceChild("leg_3_left_lower", CubeListBuilder.create()
                .texOffs(42, 32).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p14 = p11.addOrReplaceChild("leg_3_right", CubeListBuilder.create()
                .texOffs(40, 36).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(4.0F, 2.0F, 2.0F, 0.0F, 0.0F, 0.4363F));
        p14.addOrReplaceChild("leg_3_right_lower", CubeListBuilder.create()
                .texOffs(46, 32).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6981F));
        PartDefinition p16 = p11.addOrReplaceChild("segment_4", CubeListBuilder.create()
                .texOffs(94, 0).addBox(-3.5F, -2.5F, 0.0F, 7.0F, 5.0F, 4.0F)
                .texOffs(26, 20).addBox(-4.5F, -3.5F, -0.5F, 9.0F, 2.0F, 4.0F)
                .texOffs(84, 26).addBox(-3.0F, -2.0F, -0.5F, 6.0F, 4.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, 0.5F, 4.0F));
        PartDefinition p17 = p16.addOrReplaceChild("leg_4_left", CubeListBuilder.create()
                .texOffs(48, 36).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 1.5F, 2.0F, 0.0F, 0.0F, -0.4363F));
        p17.addOrReplaceChild("leg_4_left_lower", CubeListBuilder.create()
                .texOffs(50, 32).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p19 = p16.addOrReplaceChild("leg_4_right", CubeListBuilder.create()
                .texOffs(56, 36).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.5F, 2.0F, 0.0F, 0.0F, 0.4363F));
        p19.addOrReplaceChild("leg_4_right_lower", CubeListBuilder.create()
                .texOffs(54, 32).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6981F));
        PartDefinition p21 = p16.addOrReplaceChild("segment_5", CubeListBuilder.create()
                .texOffs(0, 11).addBox(-3.0F, -2.5F, 0.0F, 6.0F, 5.0F, 4.0F)
                .texOffs(52, 20).addBox(-4.0F, -3.5F, -0.5F, 8.0F, 2.0F, 4.0F)
                .texOffs(112, 32).addBox(-0.5F, -5.5F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(116, 32).addBox(3.0F, -4.5F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(120, 32).addBox(-4.0F, -4.5F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(98, 26).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, 0.0F, 4.0F));
        PartDefinition p22 = p21.addOrReplaceChild("leg_5_left", CubeListBuilder.create()
                .texOffs(64, 36).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 1.5F, 2.0F, 0.0F, 0.0F, -0.4363F));
        p22.addOrReplaceChild("leg_5_left_lower", CubeListBuilder.create()
                .texOffs(58, 32).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p24 = p21.addOrReplaceChild("leg_5_right", CubeListBuilder.create()
                .texOffs(72, 36).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 1.5F, 2.0F, 0.0F, 0.0F, 0.4363F));
        p24.addOrReplaceChild("leg_5_right_lower", CubeListBuilder.create()
                .texOffs(62, 32).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6981F));
        PartDefinition p26 = p21.addOrReplaceChild("segment_6", CubeListBuilder.create()
                .texOffs(20, 11).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 4.0F)
                .texOffs(100, 20).addBox(-3.5F, -3.0F, -0.5F, 7.0F, 2.0F, 4.0F)
                .texOffs(0, 32).addBox(-2.0F, -1.5F, -0.5F, 4.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, 0.5F, 4.0F));
        PartDefinition p27 = p26.addOrReplaceChild("leg_6_left", CubeListBuilder.create()
                .texOffs(80, 36).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, 1.0F, 2.0F, 0.0F, 0.0F, -0.4363F));
        p27.addOrReplaceChild("leg_6_left_lower", CubeListBuilder.create()
                .texOffs(66, 32).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p29 = p26.addOrReplaceChild("leg_6_right", CubeListBuilder.create()
                .texOffs(88, 36).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(2.5F, 1.0F, 2.0F, 0.0F, 0.0F, 0.4363F));
        p29.addOrReplaceChild("leg_6_right_lower", CubeListBuilder.create()
                .texOffs(70, 32).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6981F));
        p26.addOrReplaceChild("segment_7", CubeListBuilder.create()
                .texOffs(38, 11).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(0, 26).addBox(-3.0F, -2.5F, -0.5F, 6.0F, 2.0F, 4.0F)
                .texOffs(74, 32).addBox(-1.5F, -1.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F))
                .texOffs(110, 26).addBox(-1.0F, -1.0F, 4.0F, 2.0F, 2.0F, 3.0F)
                .texOffs(82, 32).addBox(-0.5F, -0.5F, 7.0F, 1.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 0.5F, 4.0F));
        PartDefinition p32 = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -3.0F, -5.0F, 7.0F, 6.0F, 5.0F)
                .texOffs(76, 20).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 19.0F, -12.0F));
        p32.addOrReplaceChild("antenna_left", CubeListBuilder.create()
                .texOffs(76, 26).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(96, 36).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-1.5F, -3.0F, -3.0F, 0.6981F, 0.0F, -0.4363F));
        PartDefinition p34 = p32.addOrReplaceChild("mandible_left", CubeListBuilder.create()
                .texOffs(52, 26).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(-2.5F, 2.0F, -5.0F, 0.0F, -0.5236F, 0.0F));
        p34.addOrReplaceChild("mandible_left_tip", CubeListBuilder.create()
                .texOffs(10, 32).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 1.2217F, 0.0F));
        p32.addOrReplaceChild("antenna_right", CubeListBuilder.create()
                .texOffs(80, 26).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(100, 36).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(1.5F, -3.0F, -3.0F, 0.6981F, 0.0F, 0.4363F));
        PartDefinition p37 = p32.addOrReplaceChild("mandible_right", CubeListBuilder.create()
                .texOffs(64, 26).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(2.5F, 2.0F, -5.0F, 0.0F, 0.5236F, 0.0F));
        p37.addOrReplaceChild("mandible_right_tip", CubeListBuilder.create()
                .texOffs(18, 32).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, -1.2217F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static LayerDefinition petrifiedSentinel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -6.0F, -11.0F, 12.0F, 12.0F, 10.0F)
                .texOffs(44, 0).addBox(-5.5F, -5.0F, -1.0F, 11.0F, 10.0F, 11.0F)
                .texOffs(0, 22).addBox(-5.5F, -5.0F, 10.0F, 11.0F, 11.0F, 6.0F)
                .texOffs(0, 59).addBox(-6.5F, -6.5F, -10.0F, 13.0F, 1.0F, 5.0F)
                .texOffs(36, 59).addBox(-6.0F, -6.5F, -4.0F, 12.0F, 1.0F, 5.0F)
                .texOffs(70, 59).addBox(-6.0F, -5.5F, 2.0F, 12.0F, 1.0F, 5.0F)
                .texOffs(0, 65).addBox(-6.0F, -5.5F, 8.0F, 12.0F, 1.0F, 5.0F)
                .texOffs(34, 65).addBox(-2.0F, -7.5F, -9.0F, 6.0F, 1.0F, 5.0F)
                .texOffs(32, 51).addBox(-5.0F, -6.5F, 4.0F, 6.0F, 1.0F, 6.0F)
                .texOffs(98, 71).addBox(6.0F, -5.0F, -6.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(58, 71).addBox(-7.0F, -5.0F, -3.0F, 1.0F, 4.0F, 1.0F)
                .texOffs(8, 77).addBox(6.0F, -5.0F, 4.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(102, 71).addBox(-7.0F, -5.0F, 8.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(106, 71).addBox(6.0F, -5.0F, 12.0F, 1.0F, 3.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p1.addOrReplaceChild("crystal_cluster_1_1", CubeListBuilder.create()
                .texOffs(0, 51).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offset(1.5F, -6.0F, -6.5F));
        p1.addOrReplaceChild("crystal_cluster_1_2", CubeListBuilder.create()
                .texOffs(62, 71).addBox(0.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(1.5F, -6.0F, -6.5F, -0.4363F, 0.0F, -0.3491F));
        p1.addOrReplaceChild("crystal_cluster_1_3", CubeListBuilder.create()
                .texOffs(66, 71).addBox(0.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(1.5F, -6.0F, -6.5F, 0.3491F, 0.0F, 0.4363F));
        p1.addOrReplaceChild("crystal_cluster_2_1", CubeListBuilder.create()
                .texOffs(8, 51).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offset(-2.5F, -6.0F, 1.5F));
        p1.addOrReplaceChild("crystal_cluster_2_2", CubeListBuilder.create()
                .texOffs(70, 71).addBox(0.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, -6.0F, 1.5F, -0.4363F, 0.0F, -0.3491F));
        p1.addOrReplaceChild("crystal_cluster_2_3", CubeListBuilder.create()
                .texOffs(74, 71).addBox(0.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, -6.0F, 1.5F, 0.3491F, 0.0F, 0.4363F));
        p1.addOrReplaceChild("crystal_cluster_3_1", CubeListBuilder.create()
                .texOffs(16, 51).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offset(0.5F, -6.0F, 9.5F));
        p1.addOrReplaceChild("crystal_cluster_3_2", CubeListBuilder.create()
                .texOffs(78, 71).addBox(0.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.5F, -6.0F, 9.5F, -0.4363F, 0.0F, -0.3491F));
        p1.addOrReplaceChild("crystal_cluster_3_3", CubeListBuilder.create()
                .texOffs(82, 71).addBox(0.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.5F, -6.0F, 9.5F, 0.3491F, 0.0F, 0.4363F));
        p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 71).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 4.0F, 2.0F)
                .texOffs(110, 71).addBox(-0.5F, -3.0F, 1.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 16.0F, 0.3491F, 0.0F, 0.0F));
        PartDefinition p12 = root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(88, 0).addBox(-3.0F, -11.0F, -4.0F, 6.0F, 13.0F, 6.0F)
                .texOffs(26, 71).addBox(-1.0F, -3.0F, 1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(34, 71).addBox(-1.0F, -6.0F, 1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(42, 71).addBox(-1.0F, -9.0F, 1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(50, 71).addBox(-1.0F, -12.0F, 1.0F, 2.0F, 3.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -3.0F, -9.0F, 0.5236F, 0.0F, 0.0F));
        PartDefinition p13 = p12.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(42, 22).addBox(-3.5F, -3.0F, -7.0F, 7.0F, 6.0F, 9.0F)
                .texOffs(110, 39).addBox(-2.5F, -1.0F, -11.0F, 5.0F, 4.0F, 4.0F)
                .texOffs(12, 77).addBox(-0.5F, -5.0F, -5.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -11.0F, -1.0F, -0.5236F, 0.0F, 0.0F));
        p13.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(64, 39).addBox(-2.0F, -0.5F, -8.0F, 4.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 3.0F, -2.0F, -0.1745F, 0.0F, 0.0F));
        p13.addOrReplaceChild("ear_left", CubeListBuilder.create()
                .texOffs(86, 71).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, -2.0F, 0.0F, 0.0F, 0.0F, -0.8727F));
        PartDefinition p16 = p13.addOrReplaceChild("antler_left", CubeListBuilder.create()
                .texOffs(86, 39).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F)
                .texOffs(34, 22).addBox(-0.5F, -22.0F, -0.5F, 1.0F, 15.0F, 1.0F)
                .texOffs(114, 71).addBox(-1.0F, -23.0F, -1.0F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-2.0F, -3.0F, -2.0F, 0.3142F, 0.0F, -0.4887F));
        p16.addOrReplaceChild("antler_left_tine", CubeListBuilder.create()
                .texOffs(24, 51).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.3491F, 0.0F, -1.0472F));
        p16.addOrReplaceChild("antler_left_tine_2", CubeListBuilder.create()
                .texOffs(102, 39).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.2618F, 0.0F, -0.7854F));
        p16.addOrReplaceChild("antler_left_tine_3", CubeListBuilder.create()
                .texOffs(120, 51).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.2618F, 0.0F, -0.9599F));
        p16.addOrReplaceChild("antler_left_tine_4", CubeListBuilder.create()
                .texOffs(10, 71).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -16.0F, 0.0F, -0.1745F, 0.0F, -0.6981F));
        p16.addOrReplaceChild("antler_left_tine_5", CubeListBuilder.create()
                .texOffs(14, 71).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, 0.0F, 0.0F, 0.8727F));
        p13.addOrReplaceChild("ear_right", CubeListBuilder.create()
                .texOffs(92, 71).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.8727F));
        PartDefinition p23 = p13.addOrReplaceChild("antler_right", CubeListBuilder.create()
                .texOffs(94, 39).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F)
                .texOffs(38, 22).addBox(-0.5F, -22.0F, -0.5F, 1.0F, 15.0F, 1.0F)
                .texOffs(0, 77).addBox(-1.0F, -23.0F, -1.0F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(2.0F, -3.0F, -2.0F, 0.3142F, 0.0F, 0.4887F));
        p23.addOrReplaceChild("antler_right_tine", CubeListBuilder.create()
                .texOffs(28, 51).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.3491F, 0.0F, 1.0472F));
        p23.addOrReplaceChild("antler_right_tine_2", CubeListBuilder.create()
                .texOffs(106, 39).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.2618F, 0.0F, 0.7854F));
        p23.addOrReplaceChild("antler_right_tine_3", CubeListBuilder.create()
                .texOffs(124, 51).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.2618F, 0.0F, 0.9599F));
        p23.addOrReplaceChild("antler_right_tine_4", CubeListBuilder.create()
                .texOffs(18, 71).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -16.0F, 0.0F, -0.1745F, 0.0F, 0.6981F));
        p23.addOrReplaceChild("antler_right_tine_5", CubeListBuilder.create()
                .texOffs(22, 71).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, 0.0F, 0.0F, -0.8727F));
        PartDefinition p29 = root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(74, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F), PartPose.offset(-4.0F, 4.0F, -7.0F));
        p29.addOrReplaceChild("leg_front_left_lower", CubeListBuilder.create()
                .texOffs(16, 39).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(56, 51).addBox(-2.0F, 9.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(56, 65).addBox(-1.75F, -1.0F, -2.25F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition p31 = root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(90, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F), PartPose.offset(4.0F, 4.0F, -7.0F));
        p31.addOrReplaceChild("leg_front_right_lower", CubeListBuilder.create()
                .texOffs(28, 39).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(72, 51).addBox(-2.0F, 9.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(72, 65).addBox(-1.75F, -1.0F, -2.25F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition p33 = root.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(106, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F), PartPose.offset(-4.0F, 4.0F, 12.0F));
        p33.addOrReplaceChild("leg_back_left_lower", CubeListBuilder.create()
                .texOffs(40, 39).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(88, 51).addBox(-2.0F, 9.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(88, 65).addBox(-1.75F, -1.0F, -2.25F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition p35 = root.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(0, 39).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F), PartPose.offset(4.0F, 4.0F, 12.0F));
        p35.addOrReplaceChild("leg_back_right_lower", CubeListBuilder.create()
                .texOffs(52, 39).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(104, 51).addBox(-2.0F, 9.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(104, 65).addBox(-1.75F, -1.0F, -2.25F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition crystalBramble() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("base", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, -3.0F, -8.0F, 16.0F, 3.0F, 16.0F)
                .texOffs(0, 19).addBox(-6.0F, -5.0F, -6.0F, 12.0F, 2.0F, 12.0F)
                .texOffs(32, 68).addBox(5.0F, -8.0F, 3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(102, 59).addBox(-5.0F, -9.0F, 4.0F, 1.0F, 4.0F, 1.0F)
                .texOffs(48, 68).addBox(-6.0F, -7.0F, -6.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(36, 68).addBox(4.0F, -8.0F, -5.0F, 1.0F, 3.0F, 1.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p2 = root.addOrReplaceChild("stalk", CubeListBuilder.create()
                .texOffs(104, 0).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 12.0F, 4.0F)
                .texOffs(40, 68).addBox(2.0F, -7.0F, -1.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(44, 68).addBox(-3.0F, -10.0F, -1.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 19.0F, 0.0F, 0.1396F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-5.0F, -8.0F, -6.0F, 10.0F, 6.0F, 10.0F)
                .texOffs(86, 59).addBox(2.0F, -12.0F, -4.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(94, 59).addBox(-4.0F, -11.0F, -2.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(26, 46).addBox(-4.0F, -2.0F, -5.0F, 8.0F, 1.0F, 8.0F)
                .texOffs(56, 68).addBox(3.5F, -2.0F, -6.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(64, 68).addBox(1.5F, -2.0F, -6.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(72, 68).addBox(-0.5F, -2.0F, -6.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(80, 68).addBox(-2.5F, -2.0F, -6.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(88, 68).addBox(-4.5F, -2.0F, -6.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.1745F, 0.0F, 0.0F));
        p3.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(48, 19).addBox(-5.0F, 0.0F, -9.0F, 10.0F, 3.0F, 10.0F)
                .texOffs(54, 59).addBox(-4.0F, 0.0F, -8.0F, 8.0F, 0.0F, 8.0F)
                .texOffs(52, 68).addBox(3.0F, -2.0F, -9.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(60, 68).addBox(1.0F, -2.0F, -9.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(68, 68).addBox(-1.0F, -2.0F, -9.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(76, 68).addBox(-3.0F, -2.0F, -9.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(84, 68).addBox(-5.0F, -2.0F, -9.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -1.0F, 3.0F, -0.4363F, 0.0F, 0.0F));
        PartDefinition p5 = root.addOrReplaceChild("tendril_1", CubeListBuilder.create()
                .texOffs(88, 19).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 11.0F)
                .texOffs(92, 68).addBox(0.0F, -3.0F, -12.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 22.0F, 0.0F, 0.0F, -0.2618F, 0.0F));
        p5.addOrReplaceChild("tendril_1_tip", CubeListBuilder.create()
                .texOffs(58, 46).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F)
                .texOffs(106, 59).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p7 = root.addOrReplaceChild("tendril_2", CubeListBuilder.create()
                .texOffs(0, 33).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 11.0F)
                .texOffs(96, 68).addBox(0.0F, -3.0F, -12.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 22.0F, 0.0F, 0.0F, -1.309F, 0.0F));
        p7.addOrReplaceChild("tendril_2_tip", CubeListBuilder.create()
                .texOffs(76, 46).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F)
                .texOffs(114, 59).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p9 = root.addOrReplaceChild("tendril_3", CubeListBuilder.create()
                .texOffs(26, 33).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 11.0F)
                .texOffs(100, 68).addBox(0.0F, -3.0F, -12.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 22.0F, 0.0F, 0.0F, -2.3562F, 0.0F));
        p9.addOrReplaceChild("tendril_3_tip", CubeListBuilder.create()
                .texOffs(94, 46).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F)
                .texOffs(0, 68).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p11 = root.addOrReplaceChild("tendril_4", CubeListBuilder.create()
                .texOffs(52, 33).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 11.0F)
                .texOffs(104, 68).addBox(0.0F, -3.0F, -12.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 22.0F, 0.0F, 0.0F, -3.4034F, 0.0F));
        p11.addOrReplaceChild("tendril_4_tip", CubeListBuilder.create()
                .texOffs(0, 59).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F)
                .texOffs(8, 68).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p13 = root.addOrReplaceChild("tendril_5", CubeListBuilder.create()
                .texOffs(78, 33).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 11.0F)
                .texOffs(108, 68).addBox(0.0F, -3.0F, -12.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 22.0F, 0.0F, 0.0F, -4.4506F, 0.0F));
        p13.addOrReplaceChild("tendril_5_tip", CubeListBuilder.create()
                .texOffs(18, 59).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F)
                .texOffs(16, 68).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p15 = root.addOrReplaceChild("tendril_6", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 11.0F)
                .texOffs(112, 68).addBox(0.0F, -3.0F, -12.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 22.0F, 0.0F, 0.0F, -5.4978F, 0.0F));
        p15.addOrReplaceChild("tendril_6_tip", CubeListBuilder.create()
                .texOffs(36, 59).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F)
                .texOffs(24, 68).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition shardSwarm() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
        p1.addOrReplaceChild("core_spike_1", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-2.0F, -10.0F, -2.0F, 4.0F, 10.0F, 4.0F)
                .texOffs(36, 29).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p1.addOrReplaceChild("core_spike_2", CubeListBuilder.create()
                .texOffs(28, 16).addBox(-1.5F, -9.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(40, 29).addBox(-0.5F, -11.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));
        p1.addOrReplaceChild("core_spike_3", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.0F, -9.0F, -2.0F, 4.0F, 9.0F, 4.0F)
                .texOffs(44, 29).addBox(-0.5F, -11.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.5708F, 0.0F, 0.0F));
        p1.addOrReplaceChild("core_spike_4", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-1.5F, -10.0F, -1.5F, 3.0F, 10.0F, 3.0F)
                .texOffs(48, 29).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7854F, -0.7854F, 0.0F));
        p1.addOrReplaceChild("core_spike_5", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-1.5F, -9.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(52, 29).addBox(-0.5F, -11.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7854F, -3.4907F, 0.0F));
        p1.addOrReplaceChild("core_spike_6", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-2.0F, -10.0F, -2.0F, 4.0F, 10.0F, 4.0F)
                .texOffs(56, 29).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.7854F, -2.0944F, 0.0F));
        p1.addOrReplaceChild("core_spike_7", CubeListBuilder.create()
                .texOffs(52, 16).addBox(-1.5F, -9.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(60, 29).addBox(-0.5F, -11.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.6981F, -5.236F, 0.0F));
        p1.addOrReplaceChild("core_spike_8", CubeListBuilder.create()
                .texOffs(12, 29).addBox(-1.5F, -8.0F, -1.5F, 3.0F, 8.0F, 3.0F)
                .texOffs(0, 41).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -3.1416F, 0.0F, 0.0F));
        p1.addOrReplaceChild("core_spike_9", CubeListBuilder.create()
                .texOffs(24, 29).addBox(-1.5F, -8.0F, -1.5F, 3.0F, 8.0F, 3.0F)
                .texOffs(4, 41).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.5236F, -4.5379F, 0.0F));
        p1.addOrReplaceChild("core_spike_10", CubeListBuilder.create()
                .texOffs(0, 29).addBox(-1.5F, -9.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(8, 41).addBox(-0.5F, -11.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3491F, -0.6981F, 0.0F));
        PartDefinition p12 = root.addOrReplaceChild("ring_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, -0.3491F, 0.0F, 0.0F));
        p12.addOrReplaceChild("ring_1_shard_1", CubeListBuilder.create()
                .texOffs(24, 44).addBox(-2.0F, -1.0F, -13.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(0, 48).addBox(-4.0F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.1908F));
        p12.addOrReplaceChild("ring_1_shard_2", CubeListBuilder.create()
                .texOffs(12, 41).addBox(-2.5F, -1.0F, -13.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(6, 48).addBox(-4.5F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.6981F, -0.2609F));
        p12.addOrReplaceChild("ring_1_shard_3", CubeListBuilder.create()
                .texOffs(30, 46).addBox(-1.5F, -1.0F, -13.0F, 3.0F, 1.0F, 1.0F)
                .texOffs(12, 48).addBox(-3.5F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.3963F, -0.3185F));
        p12.addOrReplaceChild("ring_1_shard_4", CubeListBuilder.create()
                .texOffs(24, 41).addBox(-2.5F, -1.0F, -13.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(18, 48).addBox(-4.5F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.0944F, -0.1763F));
        p12.addOrReplaceChild("ring_1_shard_5", CubeListBuilder.create()
                .texOffs(36, 41).addBox(-2.5F, -1.0F, -13.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(24, 48).addBox(-4.5F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.7925F, -0.2029F));
        p12.addOrReplaceChild("ring_1_shard_6", CubeListBuilder.create()
                .texOffs(34, 44).addBox(-2.0F, -1.0F, -13.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(30, 48).addBox(-4.0F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.4907F, -0.3279F));
        p12.addOrReplaceChild("ring_1_shard_7", CubeListBuilder.create()
                .texOffs(44, 44).addBox(-2.0F, -1.0F, -13.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(36, 48).addBox(-4.0F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.1888F, -0.0327F));
        p12.addOrReplaceChild("ring_1_shard_8", CubeListBuilder.create()
                .texOffs(54, 44).addBox(-2.0F, -1.0F, -13.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(42, 48).addBox(-4.0F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.8869F, 0.0511F));
        p12.addOrReplaceChild("ring_1_shard_9", CubeListBuilder.create()
                .texOffs(38, 46).addBox(-1.5F, -1.0F, -13.0F, 3.0F, 1.0F, 1.0F)
                .texOffs(48, 48).addBox(-3.5F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.5851F, -0.2865F));
        PartDefinition p22 = root.addOrReplaceChild("ring_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.6109F, 0.0F, 0.5236F));
        p22.addOrReplaceChild("ring_2_shard_1", CubeListBuilder.create()
                .texOffs(48, 41).addBox(-2.5F, -1.0F, -17.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(54, 48).addBox(-4.5F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.3491F, 0.1808F));
        p22.addOrReplaceChild("ring_2_shard_2", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-2.0F, -1.0F, -17.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(0, 50).addBox(-4.0F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.1345F, -0.1628F));
        p22.addOrReplaceChild("ring_2_shard_3", CubeListBuilder.create()
                .texOffs(10, 46).addBox(-2.0F, -1.0F, -17.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(6, 50).addBox(-4.0F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.9199F, -0.0179F));
        p22.addOrReplaceChild("ring_2_shard_4", CubeListBuilder.create()
                .texOffs(0, 44).addBox(-2.5F, -1.0F, -17.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(12, 50).addBox(-4.5F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.7053F, 0.1578F));
        p22.addOrReplaceChild("ring_2_shard_5", CubeListBuilder.create()
                .texOffs(46, 46).addBox(-1.5F, -1.0F, -17.0F, 3.0F, 1.0F, 1.0F)
                .texOffs(18, 50).addBox(-3.5F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.4907F, -0.1687F));
        p22.addOrReplaceChild("ring_2_shard_6", CubeListBuilder.create()
                .texOffs(20, 46).addBox(-2.0F, -1.0F, -17.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(24, 50).addBox(-4.0F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.2761F, -0.0793F));
        p22.addOrReplaceChild("ring_2_shard_7", CubeListBuilder.create()
                .texOffs(54, 46).addBox(-1.5F, -1.0F, -17.0F, 3.0F, 1.0F, 1.0F)
                .texOffs(30, 50).addBox(-3.5F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.0615F, -0.2739F));
        p22.addOrReplaceChild("ring_2_shard_8", CubeListBuilder.create()
                .texOffs(12, 44).addBox(-2.5F, -1.0F, -17.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(36, 50).addBox(-4.5F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.8469F, -0.1128F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static LayerDefinition prismaticStrider() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(86, 88).addBox(-1.0F, 8.0F, -1.0F, 2.0F, 1.0F, 2.0F)
                .texOffs(72, 73).addBox(-3.0F, 6.0F, -3.0F, 6.0F, 2.0F, 6.0F)
                .texOffs(8, 73).addBox(-4.0F, 4.0F, -4.0F, 8.0F, 2.0F, 8.0F)
                .texOffs(80, 53).addBox(-6.0F, -2.0F, -6.0F, 12.0F, 6.0F, 12.0F)
                .texOffs(40, 73).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 2.0F, 8.0F)
                .texOffs(96, 73).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 2.0F, 6.0F)
                .texOffs(78, 88).addBox(-1.0F, -8.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(60, 88).addBox(-1.0F, -11.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(68, 88).addBox(-2.0F, -1.0F, -6.5F, 4.0F, 3.0F, 1.0F)
                .texOffs(0, 73).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 13.0F, 2.0F)
                .texOffs(48, 88).addBox(-1.5F, 22.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offset(0.0F, -20.0F, 0.0F));
        PartDefinition p2 = root.addOrReplaceChild("leg_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, -0.7854F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("leg_1_upper", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 18.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, -0.6981F, 0.0F, 0.0F));
        p3.addOrReplaceChild("leg_1_lower", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 51.0F, 2.0F)
                .texOffs(0, 88).addBox(-1.5F, 50.6F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.6981F, 0.0F, 0.0F));
        PartDefinition p5 = root.addOrReplaceChild("leg_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, -2.3562F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("leg_2_upper", CubeListBuilder.create()
                .texOffs(72, 0).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 18.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, -0.6981F, 0.0F, 0.0F));
        p6.addOrReplaceChild("leg_2_lower", CubeListBuilder.create()
                .texOffs(8, 0).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 51.0F, 2.0F)
                .texOffs(12, 88).addBox(-1.5F, 50.6F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.6981F, 0.0F, 0.0F));
        PartDefinition p8 = root.addOrReplaceChild("leg_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, -3.927F, 0.0F));
        PartDefinition p9 = p8.addOrReplaceChild("leg_3_upper", CubeListBuilder.create()
                .texOffs(0, 53).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 18.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, -0.6981F, 0.0F, 0.0F));
        p9.addOrReplaceChild("leg_3_lower", CubeListBuilder.create()
                .texOffs(16, 0).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 51.0F, 2.0F)
                .texOffs(24, 88).addBox(-1.5F, 50.6F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.6981F, 0.0F, 0.0F));
        PartDefinition p11 = root.addOrReplaceChild("leg_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, -5.4978F, 0.0F));
        PartDefinition p12 = p11.addOrReplaceChild("leg_4_upper", CubeListBuilder.create()
                .texOffs(40, 53).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 18.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, -0.6981F, 0.0F, 0.0F));
        p12.addOrReplaceChild("leg_4_lower", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 51.0F, 2.0F)
                .texOffs(36, 88).addBox(-1.5F, 50.6F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.6981F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition crystalShooter() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 6.0F, 0.0F));
        p1.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(28, 41).addBox(-2.0F, 4.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(56, 31).addBox(-3.0F, 2.0F, -3.0F, 6.0F, 2.0F, 6.0F)
                .texOffs(88, 17).addBox(-4.0F, -2.0F, -4.0F, 8.0F, 4.0F, 8.0F)
                .texOffs(80, 31).addBox(-3.0F, -4.0F, -3.0F, 6.0F, 2.0F, 6.0F)
                .texOffs(44, 41).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(40, 48).addBox(-1.0F, -2.0F, -4.5F, 2.0F, 4.0F, 1.0F)
                .texOffs(60, 41).addBox(-1.0F, -10.0F, -1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(68, 41).addBox(-1.0F, 6.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p1.addOrReplaceChild("petal_north_axis", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        p3.addOrReplaceChild("petal_north", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -14.0F, -3.0F, 10.0F, 14.0F, 3.0F)
                .texOffs(80, 41).addBox(-4.0F, -17.0F, -2.5F, 8.0F, 3.0F, 2.0F)
                .texOffs(78, 48).addBox(1.0F, -20.0F, -2.0F, 2.0F, 3.0F, 1.0F)
                .texOffs(46, 48).addBox(-3.0F, -20.0F, -2.0F, 2.0F, 4.0F, 1.0F)
                .texOffs(120, 17).addBox(4.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F)
                .texOffs(0, 31).addBox(-6.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 9.0F, -5.0F, 0.4887F, 0.0F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("petal_east_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.5708F, 0.0F));
        p5.addOrReplaceChild("petal_east", CubeListBuilder.create()
                .texOffs(26, 0).addBox(-5.0F, -14.0F, -3.0F, 10.0F, 14.0F, 3.0F)
                .texOffs(100, 41).addBox(-4.0F, -17.0F, -2.5F, 8.0F, 3.0F, 2.0F)
                .texOffs(84, 48).addBox(1.0F, -20.0F, -2.0F, 2.0F, 3.0F, 1.0F)
                .texOffs(52, 48).addBox(-3.0F, -20.0F, -2.0F, 2.0F, 4.0F, 1.0F)
                .texOffs(8, 31).addBox(4.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F)
                .texOffs(16, 31).addBox(-6.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 9.0F, -5.0F, 0.4887F, 0.0F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("petal_south_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F, 0.0F));
        p7.addOrReplaceChild("petal_south", CubeListBuilder.create()
                .texOffs(52, 0).addBox(-5.0F, -14.0F, -3.0F, 10.0F, 14.0F, 3.0F)
                .texOffs(0, 48).addBox(-4.0F, -17.0F, -2.5F, 8.0F, 3.0F, 2.0F)
                .texOffs(90, 48).addBox(1.0F, -20.0F, -2.0F, 2.0F, 3.0F, 1.0F)
                .texOffs(58, 48).addBox(-3.0F, -20.0F, -2.0F, 2.0F, 4.0F, 1.0F)
                .texOffs(24, 31).addBox(4.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F)
                .texOffs(32, 31).addBox(-6.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 9.0F, -5.0F, 0.4887F, 0.0F, 0.0F));
        PartDefinition p9 = p1.addOrReplaceChild("petal_west_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.7124F, 0.0F));
        p9.addOrReplaceChild("petal_west", CubeListBuilder.create()
                .texOffs(78, 0).addBox(-5.0F, -14.0F, -3.0F, 10.0F, 14.0F, 3.0F)
                .texOffs(20, 48).addBox(-4.0F, -17.0F, -2.5F, 8.0F, 3.0F, 2.0F)
                .texOffs(96, 48).addBox(1.0F, -20.0F, -2.0F, 2.0F, 3.0F, 1.0F)
                .texOffs(64, 48).addBox(-3.0F, -20.0F, -2.0F, 2.0F, 4.0F, 1.0F)
                .texOffs(40, 31).addBox(4.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F)
                .texOffs(48, 31).addBox(-6.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 9.0F, -5.0F, 0.4887F, 0.0F, 0.0F));
        p1.addOrReplaceChild("base", CubeListBuilder.create()
                .texOffs(0, 41).addBox(-3.0F, 3.0F, -3.0F, 6.0F, 1.0F, 6.0F)
                .texOffs(48, 17).addBox(-5.0F, 1.0F, -5.0F, 10.0F, 2.0F, 10.0F)
                .texOffs(0, 17).addBox(-6.0F, -1.0F, -6.0F, 12.0F, 2.0F, 12.0F)
                .texOffs(76, 41).addBox(3.5F, 4.0F, -4.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(70, 48).addBox(-3.5F, 4.0F, -3.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(24, 41).addBox(2.5F, 4.0F, 2.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(74, 48).addBox(-3.5F, 4.0F, 2.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(104, 31).addBox(-0.5F, 4.0F, -0.5F, 1.0F, 7.0F, 1.0F), PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition p12 = p1.addOrReplaceChild("orbit", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.2094F, 0.0F, 0.1396F));
        p12.addOrReplaceChild("orbit_shard_1", CubeListBuilder.create()
                .texOffs(102, 48).addBox(-0.5F, -2.0F, -15.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(8, 53).addBox(-1.0F, 1.0F, -15.5F, 2.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p12.addOrReplaceChild("orbit_shard_2", CubeListBuilder.create()
                .texOffs(106, 48).addBox(-0.5F, -3.0F, -15.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.7854F, 0.0F));
        p12.addOrReplaceChild("orbit_shard_3", CubeListBuilder.create()
                .texOffs(110, 48).addBox(-0.5F, -2.0F, -15.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.5708F, 0.0F));
        p12.addOrReplaceChild("orbit_shard_4", CubeListBuilder.create()
                .texOffs(114, 48).addBox(-0.5F, -3.0F, -15.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(16, 53).addBox(-1.0F, 1.0F, -15.5F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.3562F, 0.0F));
        p12.addOrReplaceChild("orbit_shard_5", CubeListBuilder.create()
                .texOffs(118, 48).addBox(-0.5F, -2.0F, -15.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F, 0.0F));
        p12.addOrReplaceChild("orbit_shard_6", CubeListBuilder.create()
                .texOffs(122, 48).addBox(-0.5F, -3.0F, -15.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.927F, 0.0F));
        p12.addOrReplaceChild("orbit_shard_7", CubeListBuilder.create()
                .texOffs(0, 53).addBox(-0.5F, -2.0F, -15.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(24, 53).addBox(-1.0F, 1.0F, -15.5F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.7124F, 0.0F));
        p12.addOrReplaceChild("orbit_shard_8", CubeListBuilder.create()
                .texOffs(4, 53).addBox(-0.5F, -3.0F, -15.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.4978F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static LayerDefinition abyssProwler() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -6.0F, -13.0F, 10.0F, 10.0F, 11.0F)
                .texOffs(32, 21).addBox(-3.5F, -4.0F, -2.0F, 7.0F, 7.0F, 8.0F)
                .texOffs(0, 21).addBox(-4.5F, -5.0F, 6.0F, 9.0F, 9.0F, 7.0F)
                .texOffs(0, 51).addBox(2.5F, -7.0F, -11.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(22, 51).addBox(-5.5F, -7.0F, -11.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(40, 108).addBox(4.0F, -3.0F, 4.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(48, 108).addBox(-7.0F, -1.0F, 8.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(24, 114).addBox(4.0F, 2.0F, 11.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(28, 114).addBox(-5.0F, -4.0F, -4.0F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 9.0F, 0.0F));
        p1.addOrReplaceChild("spine_1", CubeListBuilder.create()
                .texOffs(0, 114).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -5.0F, -9.5F, -0.6109F, 0.0F, 0.0F));
        p1.addOrReplaceChild("spine_2", CubeListBuilder.create()
                .texOffs(16, 108).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -5.0F, -6.5F, -0.6109F, 0.0F, 0.0F));
        p1.addOrReplaceChild("spine_3", CubeListBuilder.create()
                .texOffs(32, 108).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -5.0F, -3.5F, -0.6109F, 0.0F, 0.0F));
        p1.addOrReplaceChild("spine_4", CubeListBuilder.create()
                .texOffs(4, 114).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -4.0F, -0.5F, -0.6109F, 0.0F, 0.0F));
        p1.addOrReplaceChild("spine_5", CubeListBuilder.create()
                .texOffs(36, 108).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -4.0F, 2.5F, -0.6109F, 0.0F, 0.0F));
        p1.addOrReplaceChild("spine_6", CubeListBuilder.create()
                .texOffs(8, 114).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -4.0F, 5.5F, -0.6109F, 0.0F, 0.0F));
        p1.addOrReplaceChild("spine_7", CubeListBuilder.create()
                .texOffs(12, 114).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -4.0F, 8.5F, -0.6109F, 0.0F, 0.0F));
        PartDefinition p9 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(44, 62).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -1.0F, 13.0F, 0.2618F, 0.0F, 0.0F));
        PartDefinition p10 = p9.addOrReplaceChild("tail_2", CubeListBuilder.create()
                .texOffs(0, 73).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, 0.1396F, 0.0F, 0.0F));
        PartDefinition p11 = p10.addOrReplaceChild("tail_3", CubeListBuilder.create()
                .texOffs(0, 83).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, -0.3142F, 0.0F, 0.0F));
        p11.addOrReplaceChild("tail_4", CubeListBuilder.create()
                .texOffs(12, 92).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F)
                .texOffs(28, 92).addBox(-2.0F, -2.0F, 5.0F, 4.0F, 4.0F, 4.0F)
                .texOffs(56, 108).addBox(-1.0F, -1.0F, 9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, -0.384F, 0.0F, 0.0F));
        PartDefinition p13 = root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(30, 37).addBox(-3.0F, -3.0F, -5.0F, 6.0F, 7.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 7.0F, -12.0F, -0.2618F, 0.0F, 0.0F));
        PartDefinition p14 = p13.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 37).addBox(-3.5F, -3.0F, -7.0F, 7.0F, 6.0F, 8.0F)
                .texOffs(0, 108).addBox(-2.5F, 0.0F, -10.0F, 5.0F, 3.0F, 3.0F)
                .texOffs(16, 114).addBox(1.0F, 2.0F, -10.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(20, 114).addBox(-2.0F, 2.0F, -10.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 1.0F, -5.0F, 0.2618F, 0.0F, 0.0F));
        p14.addOrReplaceChild("ear_left", CubeListBuilder.create()
                .texOffs(20, 108).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, -3.0F, -1.0F, -0.6981F, 0.0F, -0.1745F));
        p14.addOrReplaceChild("ear_right", CubeListBuilder.create()
                .texOffs(26, 108).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(3.0F, -3.0F, -1.0F, -0.6981F, 0.0F, 0.1745F));
        p14.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(18, 62).addBox(-2.5F, 0.0F, -8.0F, 5.0F, 2.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 3.0F, -1.0F, -0.3142F, 0.0F, 0.0F));
        PartDefinition p18 = root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(20, 73).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F), PartPose.offset(-3.5F, 10.0F, -9.0F));
        p18.addOrReplaceChild("leg_front_left_lower", CubeListBuilder.create()
                .texOffs(18, 83).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F)
                .texOffs(44, 92).addBox(-2.0F, 6.0F, -3.0F, 4.0F, 2.0F, 5.0F)
                .texOffs(32, 114).addBox(1.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(36, 114).addBox(-0.5F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(40, 114).addBox(-2.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 6.0F, 0.0F));
        PartDefinition p20 = root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(36, 73).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F), PartPose.offset(3.5F, 10.0F, -9.0F));
        p20.addOrReplaceChild("leg_front_right_lower", CubeListBuilder.create()
                .texOffs(30, 83).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F)
                .texOffs(0, 101).addBox(-2.0F, 6.0F, -3.0F, 4.0F, 2.0F, 5.0F)
                .texOffs(44, 114).addBox(1.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(48, 114).addBox(-0.5F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(52, 114).addBox(-2.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 6.0F, 0.0F));
        PartDefinition p22 = root.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(44, 51).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 6.0F, 5.0F), PartPose.offsetAndRotation(-3.5F, 10.0F, 9.5F, -0.2618F, 0.0F, 0.0F));
        p22.addOrReplaceChild("leg_back_left_lower", CubeListBuilder.create()
                .texOffs(42, 83).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F)
                .texOffs(18, 101).addBox(-2.0F, 6.0F, -3.0F, 4.0F, 2.0F, 5.0F)
                .texOffs(56, 114).addBox(1.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(60, 114).addBox(-0.5F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(0, 118).addBox(-2.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.4189F, 0.0F, 0.0F));
        PartDefinition p24 = root.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(0, 62).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 6.0F, 5.0F), PartPose.offsetAndRotation(3.5F, 10.0F, 9.5F, -0.2618F, 0.0F, 0.0F));
        p24.addOrReplaceChild("leg_back_right_lower", CubeListBuilder.create()
                .texOffs(0, 92).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F)
                .texOffs(36, 101).addBox(-2.0F, 6.0F, -3.0F, 4.0F, 2.0F, 5.0F)
                .texOffs(4, 118).addBox(1.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(8, 118).addBox(-0.5F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(12, 118).addBox(-2.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.4189F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 128);
    }

    private static LayerDefinition voidJelly() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("bell", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-10.0F, -3.0F, -10.0F, 20.0F, 7.0F, 20.0F)
                .texOffs(0, 51).addBox(-8.0F, -6.0F, -8.0F, 16.0F, 3.0F, 16.0F)
                .texOffs(0, 70).addBox(-5.0F, -8.0F, -5.0F, 10.0F, 2.0F, 10.0F)
                .texOffs(0, 27).addBox(-11.0F, 3.0F, -11.0F, 22.0F, 2.0F, 22.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        PartDefinition p2 = root.addOrReplaceChild("tentacle_1", CubeListBuilder.create()
                .texOffs(40, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(8.5F, -1.0F, -8.5F, 0.0737F, 0.0F, -0.1108F));
        p2.addOrReplaceChild("tentacle_1_end", CubeListBuilder.create()
                .texOffs(88, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.0435F, 0.0F, -0.1445F));
        PartDefinition p4 = root.addOrReplaceChild("tentacle_2", CubeListBuilder.create()
                .texOffs(44, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-0.5F, -1.0F, -9.5F, 0.1341F, 0.0F, 0.0138F));
        p4.addOrReplaceChild("tentacle_2_end", CubeListBuilder.create()
                .texOffs(92, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.0882F, 0.0F, 0.2053F));
        PartDefinition p6 = root.addOrReplaceChild("tentacle_3", CubeListBuilder.create()
                .texOffs(48, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-8.5F, -1.0F, -8.5F, 0.0777F, 0.0F, 0.0102F));
        p6.addOrReplaceChild("tentacle_3_end", CubeListBuilder.create()
                .texOffs(96, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.0935F, 0.0F, -0.1371F));
        PartDefinition p8 = root.addOrReplaceChild("tentacle_4", CubeListBuilder.create()
                .texOffs(52, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-9.5F, -1.0F, 0.5F, 0.0665F, 0.0F, 0.1237F));
        p8.addOrReplaceChild("tentacle_4_end", CubeListBuilder.create()
                .texOffs(72, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.1987F, 0.0F, 0.0589F));
        PartDefinition p10 = root.addOrReplaceChild("tentacle_5", CubeListBuilder.create()
                .texOffs(56, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-8.5F, -1.0F, 8.5F, -0.0839F, 0.0F, -0.0856F));
        p10.addOrReplaceChild("tentacle_5_end", CubeListBuilder.create()
                .texOffs(76, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.0796F, 0.0F, 0.0532F));
        PartDefinition p12 = root.addOrReplaceChild("tentacle_6", CubeListBuilder.create()
                .texOffs(60, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-0.5F, -1.0F, 9.5F, 0.1154F, 0.0F, 0.0296F));
        p12.addOrReplaceChild("tentacle_6_end", CubeListBuilder.create()
                .texOffs(84, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 9.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.0719F, 0.0F, 0.0025F));
        PartDefinition p14 = root.addOrReplaceChild("tentacle_7", CubeListBuilder.create()
                .texOffs(64, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(8.5F, -1.0F, 8.5F, 0.0706F, 0.0F, -0.0614F));
        p14.addOrReplaceChild("tentacle_7_end", CubeListBuilder.create()
                .texOffs(96, 51).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.1862F, 0.0F, 0.1332F));
        PartDefinition p16 = root.addOrReplaceChild("tentacle_8", CubeListBuilder.create()
                .texOffs(68, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(9.5F, -1.0F, 0.5F, -0.0951F, 0.0F, -0.1376F));
        p16.addOrReplaceChild("tentacle_8_end", CubeListBuilder.create()
                .texOffs(80, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.0872F, 0.0F, 0.0858F));
        root.addOrReplaceChild("arm_1", CubeListBuilder.create()
                .texOffs(64, 51).addBox(-1.5F, 0.0F, -0.5F, 2.0F, 15.0F, 2.0F), PartPose.offset(2.5F, -1.0F, -2.5F));
        root.addOrReplaceChild("arm_2", CubeListBuilder.create()
                .texOffs(72, 51).addBox(-1.5F, 0.0F, -0.5F, 2.0F, 15.0F, 2.0F), PartPose.offsetAndRotation(-2.5F, -1.0F, -2.5F, 0.0F, -1.5708F, 0.0F));
        root.addOrReplaceChild("arm_3", CubeListBuilder.create()
                .texOffs(80, 51).addBox(-1.5F, 0.0F, -0.5F, 2.0F, 15.0F, 2.0F), PartPose.offsetAndRotation(2.5F, -1.0F, 2.5F, 0.0F, -3.1416F, 0.0F));
        root.addOrReplaceChild("arm_4", CubeListBuilder.create()
                .texOffs(88, 51).addBox(-1.5F, 0.0F, -0.5F, 2.0F, 15.0F, 2.0F), PartPose.offsetAndRotation(-2.5F, -1.0F, 2.5F, 0.0F, -4.7124F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static LayerDefinition tornShade() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -2.5F, 8.0F, 14.0F, 5.0F)
                .texOffs(0, 35).addBox(-5.0F, -8.0F, -3.0F, 10.0F, 4.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        p1.addOrReplaceChild("tatter_1", CubeListBuilder.create()
                .texOffs(32, 35).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 6.0F, 4.0F), PartPose.offsetAndRotation(3.0F, 6.0F, 0.0F, 0.1426F, 0.0F, -0.0388F));
        p1.addOrReplaceChild("tatter_2", CubeListBuilder.create()
                .texOffs(40, 19).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 7.0F, 4.0F), PartPose.offsetAndRotation(0.5F, 6.0F, 0.0F, -0.0824F, 0.0F, 0.0474F));
        p1.addOrReplaceChild("tatter_3", CubeListBuilder.create()
                .texOffs(28, 19).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 8.0F, 4.0F), PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, 0.0867F, 0.0F, -0.0804F));
        p1.addOrReplaceChild("tatter_4", CubeListBuilder.create()
                .texOffs(44, 35).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 6.0F, 4.0F), PartPose.offsetAndRotation(-4.0F, 6.0F, 0.0F, -0.0283F, 0.0F, -0.0954F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-3.5F, -9.0F, -3.5F, 7.0F, 9.0F, 7.0F)
                .texOffs(32, 45).addBox(1.5F, -12.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(40, 45).addBox(-3.5F, -12.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(0, 53).addBox(1.0F, -6.0F, -4.5F, 2.0F, 1.0F, 1.0F)
                .texOffs(6, 53).addBox(-3.0F, -6.0F, -4.5F, 2.0F, 1.0F, 1.0F), PartPose.offset(0.0F, -8.0F, 0.0F));
        root.addOrReplaceChild("arm_left", CubeListBuilder.create()
                .texOffs(26, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 16.0F, 3.0F)
                .texOffs(0, 45).addBox(-2.0F, 16.0F, -2.0F, 4.0F, 4.0F, 4.0F)
                .texOffs(48, 45).addBox(0.5F, 20.0F, -2.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(52, 45).addBox(-1.5F, 20.0F, -2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(-6.5F, -7.0F, 0.0F, 0.1745F, 0.0F, 0.1396F));
        root.addOrReplaceChild("arm_right", CubeListBuilder.create()
                .texOffs(38, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 16.0F, 3.0F)
                .texOffs(16, 45).addBox(-2.0F, 16.0F, -2.0F, 4.0F, 4.0F, 4.0F)
                .texOffs(56, 45).addBox(0.5F, 20.0F, -2.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(60, 45).addBox(-1.5F, 20.0F, -2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(6.5F, -7.0F, 0.0F, 0.1745F, 0.0F, -0.1396F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static LayerDefinition riftRaySaddle() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 16.0F, 0.0F));
        p1.addOrReplaceChild("saddle", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -3.0F, -5.0F, 8.0F, 2.0F, 9.0F)
                .texOffs(0, 11).addBox(-4.0F, -5.0F, 2.0F, 8.0F, 2.0F, 2.0F)
                .texOffs(32, 11).addBox(-4.0F, -4.0F, -5.0F, 8.0F, 1.0F, 1.0F)
                .texOffs(34, 0).addBox(-6.5F, -1.0F, -1.0F, 13.0F, 6.0F, 1.0F, new CubeDeformation(0.1F))
                .texOffs(20, 11).addBox(6.0F, 4.0F, -1.5F, 1.0F, 2.0F, 2.0F)
                .texOffs(26, 11).addBox(-7.0F, 4.0F, -1.5F, 1.0F, 2.0F, 2.0F), PartPose.offset(0.0F, -3.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 16);
    }

    private static LayerDefinition skyWhale() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(240, 0).addBox(-19.0F, -12.0F, -17.0F, 38.0F, 25.0F, 37.0F)
                .texOffs(0, 0).addBox(-16.0F, -17.0F, -16.0F, 32.0F, 33.0F, 34.0F)
                .texOffs(132, 0).addBox(-13.0F, -18.0F, -14.0F, 26.0F, 35.0F, 28.0F), PartPose.offset(0.0F, -4.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(284, 67).addBox(-20.0F, -12.0F, -18.0F, 40.0F, 24.0F, 19.0F)
                .texOffs(390, 0).addBox(-17.0F, -17.0F, -20.0F, 34.0F, 31.0F, 21.0F)
                .texOffs(402, 67).addBox(-17.0F, -10.0F, -25.0F, 34.0F, 21.0F, 20.0F)
                .texOffs(90, 67).addBox(-13.0F, -14.0F, -27.0F, 26.0F, 26.0F, 20.0F)
                .texOffs(104, 152).addBox(-10.0F, -10.0F, -30.0F, 20.0F, 14.0F, 10.0F)
                .texOffs(382, 198).addBox(-3.0F, -18.0F, -12.0F, 6.0F, 2.0F, 6.0F)
                .texOffs(0, 198).addBox(-9.0F, 4.0F, -34.0F, 18.0F, 3.0F, 12.0F)
                .texOffs(240, 198).addBox(-20.05F, -5.0F, -16.0F, 1.0F, 6.0F, 5.0F)
                .texOffs(252, 198).addBox(19.05F, -5.0F, -16.0F, 1.0F, 6.0F, 5.0F), PartPose.offset(0.0F, 0.0F, -16.0F));
        p2.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 180).addBox(-10.0F, -3.0F, -25.0F, 20.0F, 4.0F, 14.0F), PartPose.offset(0.0F, 10.0F, -8.0F));
        PartDefinition p4 = p1.addOrReplaceChild("fin_left", CubeListBuilder.create()
                .texOffs(300, 152).addBox(-12.0F, -2.0F, -7.0F, 13.0F, 4.0F, 16.0F)
                .texOffs(252, 180).addBox(-23.0F, -1.5F, -5.0F, 11.0F, 3.0F, 14.0F), PartPose.offsetAndRotation(-18.0F, 9.0F, -7.0F, 0.0F, 0.2793F, -0.2094F));
        p4.addOrReplaceChild("fin_left_tip", CubeListBuilder.create()
                .texOffs(60, 198).addBox(-10.0F, -1.0F, -5.0F, 10.0F, 2.0F, 11.0F)
                .texOffs(298, 198).addBox(-17.0F, -1.0F, -2.0F, 7.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(-23.0F, 0.0F, 2.0F, 0.0F, 0.2094F, 0.1571F));
        PartDefinition p6 = p1.addOrReplaceChild("fin_right", CubeListBuilder.create()
                .texOffs(358, 152).addBox(-1.0F, -2.0F, -7.0F, 13.0F, 4.0F, 16.0F)
                .texOffs(302, 180).addBox(12.0F, -1.5F, -5.0F, 11.0F, 3.0F, 14.0F), PartPose.offsetAndRotation(18.0F, 9.0F, -7.0F, 0.0F, -0.2793F, 0.2094F));
        p6.addOrReplaceChild("fin_right_tip", CubeListBuilder.create()
                .texOffs(102, 198).addBox(0.0F, -1.0F, -5.0F, 10.0F, 2.0F, 11.0F)
                .texOffs(326, 198).addBox(10.0F, -1.0F, -2.0F, 7.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(23.0F, 0.0F, 2.0F, 0.0F, -0.2094F, -0.1571F));
        PartDefinition p8 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(182, 67).addBox(-15.0F, -10.0F, -1.0F, 30.0F, 23.0F, 21.0F)
                .texOffs(0, 67).addBox(-12.0F, -13.0F, -2.0F, 24.0F, 28.0F, 21.0F), PartPose.offsetAndRotation(0.0F, -2.0F, 18.0F, 0.0873F, 0.0F, 0.0F));
        PartDefinition p9 = p8.addOrReplaceChild("tail_mid", CubeListBuilder.create()
                .texOffs(148, 116).addBox(-10.0F, -7.0F, -1.0F, 20.0F, 16.0F, 17.0F)
                .texOffs(0, 116).addBox(-7.0F, -9.0F, -1.0F, 14.0F, 20.0F, 16.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 19.0F, 0.1571F, 0.0F, 0.0F));
        PartDefinition p10 = p9.addOrReplaceChild("fluke", CubeListBuilder.create()
                .texOffs(252, 152).addBox(-6.0F, -4.0F, -1.0F, 12.0F, 9.0F, 12.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 15.0F, 0.1745F, 0.0F, 0.0F));
        p10.addOrReplaceChild("fluke_left", CubeListBuilder.create()
                .texOffs(128, 180).addBox(-12.0F, -2.0F, -4.0F, 13.0F, 4.0F, 14.0F)
                .texOffs(368, 180).addBox(-22.0F, -1.5F, -2.0F, 10.0F, 3.0F, 13.0F)
                .texOffs(156, 198).addBox(-29.0F, -1.0F, 2.0F, 7.0F, 2.0F, 10.0F), PartPose.offsetAndRotation(-2.0F, 0.0F, 8.0F, 0.0F, 0.3491F, 0.1745F));
        p10.addOrReplaceChild("fluke_right", CubeListBuilder.create()
                .texOffs(182, 180).addBox(-1.0F, -2.0F, -4.0F, 13.0F, 4.0F, 14.0F)
                .texOffs(414, 180).addBox(12.0F, -1.5F, -2.0F, 10.0F, 3.0F, 13.0F)
                .texOffs(190, 198).addBox(22.0F, -1.0F, 2.0F, 7.0F, 2.0F, 10.0F), PartPose.offsetAndRotation(2.0F, 0.0F, 8.0F, 0.0F, -0.3491F, -0.1745F));
        p9.addOrReplaceChild("ridge", CubeListBuilder.create()
                .texOffs(414, 198).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 4.0F, -0.6283F, 0.0F, 0.0F));
        p8.addOrReplaceChild("ridge_2", CubeListBuilder.create()
                .texOffs(224, 198).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 8.0F, 4.0F)
                .texOffs(492, 198).addBox(-1.0F, -8.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -13.0F, 5.0F, -0.4887F, 0.0F, 0.0F));
        p8.addOrReplaceChild("ridge_3", CubeListBuilder.create()
                .texOffs(370, 198).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 6.0F, 3.0F)
                .texOffs(8, 213).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -13.0F, 13.0F, -0.5585F, 0.0F, 0.0F));
        PartDefinition p16 = p1.addOrReplaceChild("isle", CubeListBuilder.create()
                .texOffs(0, 152).addBox(-14.0F, -3.0F, -11.0F, 28.0F, 4.0F, 24.0F)
                .texOffs(222, 116).addBox(-11.0F, -3.0F, -13.0F, 22.0F, 4.0F, 28.0F)
                .texOffs(68, 180).addBox(-7.0F, -6.0F, -6.0F, 15.0F, 3.0F, 15.0F)
                .texOffs(500, 198).addBox(-10.0F, -6.0F, -8.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(12, 213).addBox(-11.0F, -5.0F, 6.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(16, 213).addBox(-5.0F, -5.0F, -11.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(504, 198).addBox(8.0F, -6.0F, 9.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(20, 213).addBox(-4.0F, -5.0F, 11.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(24, 213).addBox(-8.0F, -5.0F, -10.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(448, 198).addBox(-9.0F, -6.0F, -11.0F, 3.0F, 1.0F, 3.0F)
                .texOffs(28, 213).addBox(5.0F, -5.0F, 12.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(460, 198).addBox(4.0F, -6.0F, 11.0F, 3.0F, 1.0F, 3.0F)
                .texOffs(32, 213).addBox(-10.0F, -5.0F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(472, 198).addBox(-11.0F, -6.0F, 0.0F, 3.0F, 1.0F, 3.0F)
                .texOffs(276, 198).addBox(-15.0F, -3.0F, -4.0F, 1.0F, 7.0F, 4.0F)
                .texOffs(422, 198).addBox(-15.0F, -3.0F, 4.0F, 1.0F, 4.0F, 3.0F)
                .texOffs(406, 198).addBox(14.0F, -3.0F, -7.0F, 1.0F, 5.0F, 3.0F)
                .texOffs(144, 198).addBox(14.0F, -3.0F, 3.0F, 1.0F, 8.0F, 5.0F), PartPose.offset(0.0F, -17.0F, 0.0F));
        PartDefinition p17 = p16.addOrReplaceChild("tree", CubeListBuilder.create()
                .texOffs(236, 180).addBox(-2.0F, -13.0F, -2.0F, 4.0F, 14.0F, 4.0F)
                .texOffs(430, 198).addBox(-9.0F, -9.0F, -1.0F, 7.0F, 2.0F, 2.0F)
                .texOffs(322, 116).addBox(-11.0F, -19.0F, -11.0F, 22.0F, 7.0F, 22.0F)
                .texOffs(60, 116).addBox(-8.0F, -18.0F, -14.0F, 16.0F, 7.0F, 28.0F)
                .texOffs(164, 152).addBox(-14.0F, -18.0F, -8.0F, 28.0F, 5.0F, 16.0F)
                .texOffs(416, 152).addBox(-8.0F, -23.0F, -8.0F, 15.0F, 4.0F, 15.0F), PartPose.offsetAndRotation(0.0F, -6.0F, 3.0F, 0.0F, 0.0F, 0.0873F));
        p17.addOrReplaceChild("lantern", CubeListBuilder.create()
                .texOffs(508, 198).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(354, 198).addBox(-2.0F, 2.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(-7.0F, -7.0F, 0.0F));
        p16.addOrReplaceChild("crystal", CubeListBuilder.create()
                .texOffs(352, 180).addBox(-2.0F, -11.0F, -2.0F, 4.0F, 13.0F, 4.0F)
                .texOffs(484, 198).addBox(-1.0F, -13.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(7.0F, -3.0F, -7.0F, 0.1745F, 0.0F, 0.2443F));
        p16.addOrReplaceChild("crystal_2", CubeListBuilder.create()
                .texOffs(264, 198).addBox(-1.5F, -6.0F, -1.5F, 3.0F, 8.0F, 3.0F)
                .texOffs(0, 213).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(10.0F, -3.0F, -3.0F, -0.0698F, 0.0F, 0.5236F));
        p16.addOrReplaceChild("crystal_3", CubeListBuilder.create()
                .texOffs(286, 198).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 7.0F, 3.0F)
                .texOffs(4, 213).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(3.0F, -3.0F, -10.0F, 0.4538F, 0.0F, 0.0349F));
        return LayerDefinition.create(mesh, 512, 256);
    }

    private static LayerDefinition prismMoth() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 7).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 3.0F, 4.0F)
                .texOffs(14, 7).addBox(-1.0F, -0.5F, 2.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(40, 14).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 18.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(22, 14).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 2.0F), PartPose.offset(0.0F, -0.5F, -2.0F));
        p2.addOrReplaceChild("antenna_left", CubeListBuilder.create()
                .texOffs(32, 14).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(52, 14).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-0.5F, -1.5F, -1.5F, 0.6981F, 0.0F, -0.4363F));
        p2.addOrReplaceChild("antenna_right", CubeListBuilder.create()
                .texOffs(36, 14).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(8, 19).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.5F, -1.5F, -1.5F, 0.6981F, 0.0F, 0.4363F));
        p1.addOrReplaceChild("wing_front_left", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, 0.0F, -4.0F, 8.0F, 0.0F, 7.0F), PartPose.offsetAndRotation(-1.5F, -1.5F, -1.0F, 0.0F, 0.0F, -0.2094F));
        p1.addOrReplaceChild("wing_back_left", CubeListBuilder.create()
                .texOffs(28, 7).addBox(-6.0F, 0.0F, 0.0F, 6.0F, 0.0F, 5.0F)
                .texOffs(0, 19).addBox(-5.0F, 0.0F, 5.0F, 1.0F, 0.0F, 3.0F), PartPose.offsetAndRotation(-1.5F, -1.3F, 1.0F, 0.0F, 0.0F, -0.1047F));
        p1.addOrReplaceChild("wing_front_right", CubeListBuilder.create()
                .texOffs(30, 0).addBox(0.0F, 0.0F, -4.0F, 8.0F, 0.0F, 7.0F), PartPose.offsetAndRotation(1.5F, -1.5F, -1.0F, 0.0F, 0.0F, 0.2094F));
        p1.addOrReplaceChild("wing_back_right", CubeListBuilder.create()
                .texOffs(0, 14).addBox(0.0F, 0.0F, 0.0F, 6.0F, 0.0F, 5.0F)
                .texOffs(16, 19).addBox(4.0F, 0.0F, 5.0F, 1.0F, 0.0F, 3.0F), PartPose.offsetAndRotation(1.5F, -1.3F, 1.0F, 0.0F, 0.0F, 0.1047F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static LayerDefinition isleGlider() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -4.0F, -12.0F, 12.0F, 8.0F, 26.0F)
                .texOffs(32, 106).addBox(-1.0F, -8.0F, -10.0F, 2.0F, 4.0F, 4.0F)
                .texOffs(56, 106).addBox(-1.0F, -6.0F, -4.0F, 2.0F, 2.0F, 4.0F)
                .texOffs(44, 106).addBox(-1.0F, -8.0F, 2.0F, 2.0F, 4.0F, 4.0F)
                .texOffs(68, 106).addBox(-1.0F, -6.0F, 8.0F, 2.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(84, 78).addBox(-4.0F, -3.0F, -6.0F, 8.0F, 6.0F, 6.0F), PartPose.offset(0.0F, 0.0F, -12.0F));
        PartDefinition p3 = p2.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(44, 78).addBox(-5.0F, -3.0F, -10.0F, 10.0F, 6.0F, 10.0F)
                .texOffs(32, 98).addBox(-3.0F, -1.0F, -14.0F, 6.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -6.0F));
        p3.addOrReplaceChild("frill_left", CubeListBuilder.create()
                .texOffs(52, 98).addBox(-8.0F, -4.0F, -1.0F, 8.0F, 8.0F, 0.0F), PartPose.offsetAndRotation(-5.0F, -1.0F, -2.0F, 0.0F, 0.6109F, -0.3491F));
        p3.addOrReplaceChild("frill_right", CubeListBuilder.create()
                .texOffs(100, 98).addBox(0.0F, -4.0F, -1.0F, 8.0F, 8.0F, 0.0F), PartPose.offsetAndRotation(5.0F, -1.0F, -2.0F, 0.0F, -0.6109F, 0.3491F));
        p1.addOrReplaceChild("membrane_left", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-20.0F, 0.0F, -10.0F, 20.0F, 0.0F, 22.0F), PartPose.offsetAndRotation(-6.0F, -2.0F, 0.0F, 0.0F, 0.0F, -0.1396F));
        p1.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(80, 106).addBox(-6.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F)
                .texOffs(68, 98).addBox(-6.0F, -1.0F, -3.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-6.0F, 2.0F, -10.0F, 0.0F, 0.0F, -1.0472F));
        p1.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(96, 106).addBox(-6.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F)
                .texOffs(84, 98).addBox(-6.0F, -1.0F, -3.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-6.0F, 2.0F, 10.0F, 0.0F, 0.0F, -1.0472F));
        p1.addOrReplaceChild("membrane_right", CubeListBuilder.create()
                .texOffs(0, 56).addBox(0.0F, 0.0F, -10.0F, 20.0F, 0.0F, 22.0F), PartPose.offsetAndRotation(6.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.1396F));
        p1.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(112, 106).addBox(0.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F)
                .texOffs(0, 106).addBox(4.0F, -1.0F, -3.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(6.0F, 2.0F, -10.0F, 0.0F, 0.0F, 1.0472F));
        p1.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(0, 114).addBox(0.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F)
                .texOffs(16, 106).addBox(4.0F, -1.0F, -3.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(6.0F, 2.0F, 10.0F, 0.0F, 0.0F, 1.0472F));
        PartDefinition p12 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 78).addBox(-3.0F, -2.0F, 0.0F, 6.0F, 4.0F, 16.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 14.0F, 0.0698F, 0.0F, 0.0F));
        p12.addOrReplaceChild("tail_end", CubeListBuilder.create()
                .texOffs(84, 56).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 20.0F)
                .texOffs(0, 98).addBox(-4.0F, 0.0F, 14.0F, 8.0F, 0.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 16.0F, 0.0698F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}

package fr.luc.riftnavigator.dev.showcase;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Modèles des créatures de The Rift pour la vitrine de dev. FICHIER GÉNÉRÉ par
 * creatures/outil/gen_java.py (dossier du projet) depuis les mêmes données que les .bbmodel : ne pas modifier à la main.
 */
@SuppressWarnings("unused")
final class ShowcaseModels {

    private ShowcaseModels() {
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
            case "sylvan_guardian" -> sylvanGuardian();
            case "shard_queen" -> shardQueen();
            case "rift_creature" -> riftCreature();
            default -> throw new IllegalArgumentException(id);
        };
    }

    static LayerDefinition riftGleaner() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -4.0F, -9.0F, 12.0F, 9.0F, 18.0F)
                .texOffs(0, 27).addBox(-5.0F, -6.0F, -7.0F, 10.0F, 2.0F, 13.0F)
                .texOffs(60, 0).addBox(6.0F, -2.0F, -6.0F, 1.0F, 5.0F, 11.0F)
                .texOffs(84, 0).addBox(-7.0F, -2.0F, -6.0F, 1.0F, 5.0F, 11.0F)
                .texOffs(0, 42).addBox(-3.0F, -2.0F, 9.0F, 6.0F, 5.0F, 2.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("crystals", CubeListBuilder.create()
                .texOffs(40, 42).addBox(1.0F, -4.0F, -5.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(16, 42).addBox(-3.0F, -5.0F, -3.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(56, 42).addBox(-1.0F, -3.0F, 1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(48, 42).addBox(-4.0F, -4.0F, 3.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(64, 42).addBox(1.0F, -3.0F, 4.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(0.0F, -5.0F, 0.0F));
        PartDefinition p3 = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(46, 27).addBox(-4.0F, -4.0F, -7.0F, 8.0F, 8.0F, 7.0F)
                .texOffs(24, 42).addBox(-3.0F, 0.0F, -9.0F, 6.0F, 4.0F, 2.0F)
                .texOffs(72, 42).addBox(3.0F, -7.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(76, 42).addBox(-4.0F, -7.0F, -3.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(80, 42).addBox(2.0F, -6.0F, -5.0F, 1.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 12.0F, -9.0F));
        PartDefinition p4 = root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(76, 27).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F), PartPose.offset(-3.5F, 17.0F, -5.5F));
        PartDefinition p5 = root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(88, 27).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F), PartPose.offset(3.5F, 17.0F, -5.5F));
        PartDefinition p6 = root.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(100, 27).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F), PartPose.offset(-3.5F, 17.0F, 5.5F));
        PartDefinition p7 = root.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(112, 27).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F), PartPose.offset(3.5F, 17.0F, 5.5F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition cloudBird() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 7.0F, 9.0F)
                .texOffs(42, 16).addBox(-3.0F, -2.0F, 5.0F, 6.0F, 5.0F, 1.0F), PartPose.offset(0.0F, 17.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(8, 29).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -1.0F, 6.0F, 0.4363F, 0.0F, 0.0F));
        PartDefinition p3 = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(18, 16).addBox(-3.0F, -5.0F, -5.0F, 6.0F, 6.0F, 6.0F)
                .texOffs(24, 29).addBox(-1.0F, -2.0F, -8.0F, 2.0F, 2.0F, 3.0F)
                .texOffs(34, 29).addBox(-1.0F, -7.0F, -3.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(10, 35).addBox(-1.0F, -6.0F, -1.0F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 15.0F, -4.0F));
        PartDefinition p4 = root.addOrReplaceChild("wing_left", CubeListBuilder.create()
                .texOffs(34, 0).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 5.0F, 8.0F)
                .texOffs(56, 16).addBox(-0.5F, 2.0F, 7.0F, 1.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(-4.5F, 15.0F, -2.0F, 0.0F, 0.0F, -0.1745F));
        PartDefinition p5 = root.addOrReplaceChild("wing_right", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 5.0F, 8.0F)
                .texOffs(0, 29).addBox(-0.5F, 2.0F, 7.0F, 1.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(4.5F, 15.0F, -2.0F, 0.0F, 0.0F, 0.1745F));
        PartDefinition p6 = root.addOrReplaceChild("leg_left", CubeListBuilder.create()
                .texOffs(42, 29).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(50, 29).addBox(-1.5F, 3.0F, -1.5F, 3.0F, 0.0F, 2.0F), PartPose.offset(-1.5F, 21.0F, 0.5F));
        PartDefinition p7 = root.addOrReplaceChild("leg_right", CubeListBuilder.create()
                .texOffs(46, 29).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(0, 35).addBox(-1.5F, 3.0F, -1.5F, 3.0F, 0.0F, 2.0F), PartPose.offset(1.5F, 21.0F, 0.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition crystalTurtle() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -2.0F, -8.0F, 14.0F, 6.0F, 16.0F)
                .texOffs(0, 22).addBox(-5.0F, -5.0F, -6.0F, 10.0F, 3.0F, 12.0F)
                .texOffs(60, 0).addBox(7.0F, 2.0F, -7.0F, 1.0F, 2.0F, 14.0F)
                .texOffs(90, 0).addBox(-8.0F, 2.0F, -7.0F, 1.0F, 2.0F, 14.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("crystals", CubeListBuilder.create()
                .texOffs(24, 37).addBox(2.0F, -5.0F, -4.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(70, 37).addBox(-3.0F, -3.0F, -5.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(16, 37).addBox(-4.0F, -7.0F, 0.0F, 2.0F, 7.0F, 2.0F)
                .texOffs(40, 37).addBox(1.0F, -4.0F, 1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(78, 37).addBox(-1.0F, -3.0F, 4.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(32, 37).addBox(-5.0F, -5.0F, 4.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(86, 37).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, -5.0F, 0.0F));
        PartDefinition p3 = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(44, 22).addBox(-3.0F, -2.0F, -6.0F, 6.0F, 5.0F, 6.0F)
                .texOffs(48, 37).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 3.0F, 2.0F), PartPose.offset(0.0F, 18.0F, -8.0F));
        PartDefinition p4 = root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(60, 37).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(0.0F, 19.0F, 8.0F));
        PartDefinition p5 = root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(68, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(-6.0F, 19.0F, -5.0F));
        PartDefinition p6 = root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(84, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(6.0F, 19.0F, -5.0F));
        PartDefinition p7 = root.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(100, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(-6.0F, 19.0F, 5.0F));
        PartDefinition p8 = root.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(0, 37).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(6.0F, 19.0F, 5.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition riftFish() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.0F, -3.0F, -6.0F, 4.0F, 6.0F, 9.0F)
                .texOffs(48, 0).addBox(0.0F, -6.0F, -3.0F, 0.0F, 3.0F, 5.0F)
                .texOffs(10, 15).addBox(2.0F, 1.0F, -3.0F, 1.0F, 1.0F, 3.0F)
                .texOffs(18, 15).addBox(-3.0F, 1.0F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 19.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(34, 0).addBox(-2.0F, -3.0F, -3.0F, 4.0F, 5.0F, 3.0F)
                .texOffs(26, 15).addBox(-1.0F, 0.0F, -4.0F, 2.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -6.0F));
        PartDefinition p3 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 15).addBox(-1.0F, -2.0F, 0.0F, 2.0F, 4.0F, 3.0F)
                .texOffs(26, 0).addBox(0.0F, -4.0F, 3.0F, 0.0F, 8.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 3.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition riftFirefly() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(26, 0).addBox(-2.0F, -2.0F, -3.0F, 4.0F, 4.0F, 4.0F)
                .texOffs(0, 0).addBox(-3.0F, -2.0F, 1.0F, 6.0F, 6.0F, 7.0F)
                .texOffs(8, 19).addBox(-3.0F, 2.0F, -3.0F, 6.0F, 2.0F, 1.0F)
                .texOffs(22, 19).addBox(-3.0F, 2.0F, -1.0F, 6.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(52, 13).addBox(-1.5F, -1.0F, -3.0F, 3.0F, 3.0F, 3.0F), PartPose.offset(0.0F, 0.0F, -3.0F));
        PartDefinition p3 = p2.addOrReplaceChild("antenna_left", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(36, 19).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-1.5F, -1.0F, -2.5F, 0.6109F, 0.0F, -0.3491F));
        PartDefinition p4 = p2.addOrReplaceChild("antenna_right", CubeListBuilder.create()
                .texOffs(4, 19).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(40, 19).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(1.5F, -1.0F, -2.5F, 0.6109F, 0.0F, 0.3491F));
        PartDefinition p5 = p1.addOrReplaceChild("wing_left", CubeListBuilder.create()
                .texOffs(0, 13).addBox(-6.5F, 0.0F, -2.0F, 7.0F, 0.0F, 6.0F), PartPose.offsetAndRotation(-1.5F, -2.0F, -1.0F, 0.0F, 0.0F, -0.3142F));
        PartDefinition p6 = p1.addOrReplaceChild("wing_right", CubeListBuilder.create()
                .texOffs(26, 13).addBox(-0.5F, 0.0F, -2.0F, 7.0F, 0.0F, 6.0F), PartPose.offsetAndRotation(1.5F, -2.0F, -1.0F, 0.0F, 0.0F, 0.3142F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition riftRay() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -3.0F, -12.0F, 12.0F, 5.0F, 24.0F)
                .texOffs(38, 52).addBox(-5.0F, -4.0F, -9.0F, 10.0F, 1.0F, 16.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(56, 86).addBox(-5.0F, -2.0F, -4.0F, 10.0F, 4.0F, 4.0F)
                .texOffs(0, 96).addBox(-5.0F, 0.0F, -8.0F, 2.0F, 2.0F, 4.0F)
                .texOffs(12, 96).addBox(3.0F, 0.0F, -8.0F, 2.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -12.0F));
        PartDefinition p3 = p1.addOrReplaceChild("wing_left", CubeListBuilder.create()
                .texOffs(0, 29).addBox(-12.0F, -2.0F, -10.0F, 12.0F, 3.0F, 20.0F), PartPose.offset(-6.0F, 0.0F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("wing_left_tip", CubeListBuilder.create()
                .texOffs(0, 71).addBox(-10.0F, -1.5F, -6.0F, 10.0F, 2.0F, 13.0F)
                .texOffs(84, 86).addBox(-14.0F, -1.0F, -2.0F, 4.0F, 1.0F, 6.0F), PartPose.offset(-12.0F, 0.0F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("wing_right", CubeListBuilder.create()
                .texOffs(64, 29).addBox(0.0F, -2.0F, -10.0F, 12.0F, 3.0F, 20.0F), PartPose.offset(6.0F, 0.0F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("wing_right_tip", CubeListBuilder.create()
                .texOffs(46, 71).addBox(0.0F, -1.5F, -6.0F, 10.0F, 2.0F, 13.0F)
                .texOffs(104, 86).addBox(10.0F, -1.0F, -2.0F, 4.0F, 1.0F, 6.0F), PartPose.offset(12.0F, 0.0F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 86).addBox(-2.0F, -1.0F, 0.0F, 4.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 12.0F));
        PartDefinition p8 = p7.addOrReplaceChild("tail_end", CubeListBuilder.create()
                .texOffs(0, 52).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 18.0F)
                .texOffs(44, 96).addBox(-1.0F, -1.0F, 17.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 8.0F, -0.1396F, 0.0F, 0.0F));
        PartDefinition p9 = p1.addOrReplaceChild("saddle", CubeListBuilder.create()
                .texOffs(92, 71).addBox(-4.0F, -2.0F, -5.0F, 8.0F, 2.0F, 9.0F)
                .texOffs(24, 96).addBox(-4.0F, -4.0F, 2.0F, 8.0F, 2.0F, 2.0F)
                .texOffs(24, 86).addBox(-7.0F, 0.0F, -2.0F, 14.0F, 6.0F, 2.0F, new CubeDeformation(0.05F)), PartPose.offset(0.0F, -3.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition barkLarva() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("segment_1", CubeListBuilder.create()
                .texOffs(0, 10).addBox(-3.0F, -4.0F, -2.5F, 6.0F, 5.0F, 5.0F)
                .texOffs(16, 29).addBox(3.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(20, 29).addBox(-4.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offset(0.0F, 21.0F, -9.5F));
        PartDefinition p2 = p1.addOrReplaceChild("segment_2", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -4.0F, -2.5F, 7.0F, 5.0F, 5.0F)
                .texOffs(24, 29).addBox(3.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(28, 29).addBox(-4.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(0, 29).addBox(-1.0F, -6.0F, -1.5F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 5.0F));
        PartDefinition p3 = p2.addOrReplaceChild("segment_3", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-3.5F, -4.0F, -2.5F, 7.0F, 5.0F, 5.0F)
                .texOffs(32, 29).addBox(3.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(36, 29).addBox(-4.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 5.0F));
        PartDefinition p4 = p3.addOrReplaceChild("segment_4", CubeListBuilder.create()
                .texOffs(22, 10).addBox(-3.0F, -4.0F, -2.5F, 6.0F, 5.0F, 5.0F)
                .texOffs(40, 29).addBox(3.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(44, 29).addBox(-4.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(8, 29).addBox(-1.0F, -6.0F, -1.5F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 5.0F));
        PartDefinition p5 = p4.addOrReplaceChild("segment_5", CubeListBuilder.create()
                .texOffs(44, 10).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 4.0F, 5.0F)
                .texOffs(48, 29).addBox(2.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(52, 29).addBox(-3.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 5.0F));
        PartDefinition p6 = p5.addOrReplaceChild("segment_6", CubeListBuilder.create()
                .texOffs(20, 20).addBox(-2.0F, -3.0F, -2.5F, 4.0F, 4.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 5.0F));
        PartDefinition p7 = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 20).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 5.0F, 4.0F)
                .texOffs(56, 29).addBox(1.0F, -4.0F, -3.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(60, 29).addBox(-2.0F, -4.0F, -3.0F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 20.0F, -12.0F));
        PartDefinition p8 = p7.addOrReplaceChild("mandible_left", CubeListBuilder.create()
                .texOffs(38, 20).addBox(-1.0F, 0.0F, -3.0F, 2.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-2.0F, 1.0F, -4.0F, 0.0F, -0.6109F, 0.0F));
        PartDefinition p9 = p7.addOrReplaceChild("mandible_right", CubeListBuilder.create()
                .texOffs(48, 20).addBox(-1.0F, 0.0F, -3.0F, 2.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(2.0F, 1.0F, -4.0F, 0.0F, 0.6109F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition petrifiedSentinel() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -5.0F, -9.0F, 10.0F, 10.0F, 18.0F)
                .texOffs(64, 0).addBox(-4.0F, 5.0F, -8.0F, 8.0F, 1.0F, 16.0F)
                .texOffs(106, 45).addBox(2.0F, -8.0F, -6.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(78, 45).addBox(-2.0F, -9.0F, -2.0F, 1.0F, 4.0F, 1.0F)
                .texOffs(114, 45).addBox(1.0F, -7.0F, 3.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(110, 45).addBox(-3.0F, -8.0F, 5.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(70, 45).addBox(-1.0F, -3.0F, 9.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(0.0F, 3.0F, 0.0F));
        PartDefinition p2 = root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(0, 28).addBox(-2.5F, -10.0F, -4.0F, 5.0F, 12.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -8.0F, 0.5236F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(68, 28).addBox(-3.0F, -4.0F, -6.0F, 6.0F, 6.0F, 8.0F)
                .texOffs(40, 45).addBox(-2.0F, -2.0F, -9.0F, 4.0F, 4.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -10.0F, -2.0F, -0.5236F, 0.0F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("antler_left", CubeListBuilder.create()
                .texOffs(56, 0).addBox(0.0F, -17.0F, -1.0F, 1.0F, 17.0F, 1.0F)
                .texOffs(90, 45).addBox(0.0F, -18.0F, -2.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-2.0F, -4.0F, -2.0F, 0.2618F, 0.0F, -0.4363F));
        PartDefinition p5 = p4.addOrReplaceChild("antler_left_tine", CubeListBuilder.create()
                .texOffs(32, 45).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(0.5F, -3.0F, -0.5F, 0.0F, 0.0F, -0.9599F));
        PartDefinition p6 = p4.addOrReplaceChild("antler_left_tine_2", CubeListBuilder.create()
                .texOffs(54, 45).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.5F, -7.0F, -0.5F, 0.0F, 0.0F, -0.9599F));
        PartDefinition p7 = p4.addOrReplaceChild("antler_left_tine_3", CubeListBuilder.create()
                .texOffs(62, 45).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.5F, -11.0F, -0.5F, 0.0F, 0.0F, -0.9599F));
        PartDefinition p8 = p4.addOrReplaceChild("antler_left_tine_4", CubeListBuilder.create()
                .texOffs(82, 45).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.5F, -14.0F, -0.5F, 0.0F, 0.0F, -0.9599F));
        PartDefinition p9 = p3.addOrReplaceChild("antler_right", CubeListBuilder.create()
                .texOffs(60, 0).addBox(-1.0F, -17.0F, -1.0F, 1.0F, 17.0F, 1.0F)
                .texOffs(98, 45).addBox(-1.0F, -18.0F, -2.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(2.0F, -4.0F, -2.0F, 0.2618F, 0.0F, 0.4363F));
        PartDefinition p10 = p9.addOrReplaceChild("antler_right_tine", CubeListBuilder.create()
                .texOffs(36, 45).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(-0.5F, -3.0F, -0.5F, 0.0F, 0.0F, 0.9599F));
        PartDefinition p11 = p9.addOrReplaceChild("antler_right_tine_2", CubeListBuilder.create()
                .texOffs(58, 45).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(-0.5F, -7.0F, -0.5F, 0.0F, 0.0F, 0.9599F));
        PartDefinition p12 = p9.addOrReplaceChild("antler_right_tine_3", CubeListBuilder.create()
                .texOffs(66, 45).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(-0.5F, -11.0F, -0.5F, 0.0F, 0.0F, 0.9599F));
        PartDefinition p13 = p9.addOrReplaceChild("antler_right_tine_4", CubeListBuilder.create()
                .texOffs(86, 45).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-0.5F, -14.0F, -0.5F, 0.0F, 0.0F, 0.9599F));
        PartDefinition p14 = root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(20, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F)
                .texOffs(96, 28).addBox(-2.0F, 12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.5F)), PartPose.offset(-3.5F, 8.0F, -6.5F));
        PartDefinition p15 = root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(32, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F)
                .texOffs(112, 28).addBox(-2.0F, 12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.5F)), PartPose.offset(3.5F, 8.0F, -6.5F));
        PartDefinition p16 = root.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(44, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F)
                .texOffs(0, 45).addBox(-2.0F, 12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.5F)), PartPose.offset(-3.5F, 8.0F, 6.5F));
        PartDefinition p17 = root.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(56, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F)
                .texOffs(16, 45).addBox(-2.0F, 12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.5F)), PartPose.offset(3.5F, 8.0F, 6.5F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition crystalBramble() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("base", CubeListBuilder.create()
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
        PartDefinition p4 = p3.addOrReplaceChild("jaw", CubeListBuilder.create()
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
        PartDefinition p6 = p5.addOrReplaceChild("tendril_1_tip", CubeListBuilder.create()
                .texOffs(58, 46).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F)
                .texOffs(106, 59).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p7 = root.addOrReplaceChild("tendril_2", CubeListBuilder.create()
                .texOffs(0, 33).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 11.0F)
                .texOffs(96, 68).addBox(0.0F, -3.0F, -12.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 22.0F, 0.0F, 0.0F, -1.309F, 0.0F));
        PartDefinition p8 = p7.addOrReplaceChild("tendril_2_tip", CubeListBuilder.create()
                .texOffs(76, 46).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F)
                .texOffs(114, 59).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p9 = root.addOrReplaceChild("tendril_3", CubeListBuilder.create()
                .texOffs(26, 33).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 11.0F)
                .texOffs(100, 68).addBox(0.0F, -3.0F, -12.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 22.0F, 0.0F, 0.0F, -2.3562F, 0.0F));
        PartDefinition p10 = p9.addOrReplaceChild("tendril_3_tip", CubeListBuilder.create()
                .texOffs(94, 46).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F)
                .texOffs(0, 68).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p11 = root.addOrReplaceChild("tendril_4", CubeListBuilder.create()
                .texOffs(52, 33).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 11.0F)
                .texOffs(104, 68).addBox(0.0F, -3.0F, -12.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 22.0F, 0.0F, 0.0F, -3.4034F, 0.0F));
        PartDefinition p12 = p11.addOrReplaceChild("tendril_4_tip", CubeListBuilder.create()
                .texOffs(0, 59).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F)
                .texOffs(8, 68).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p13 = root.addOrReplaceChild("tendril_5", CubeListBuilder.create()
                .texOffs(78, 33).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 11.0F)
                .texOffs(108, 68).addBox(0.0F, -3.0F, -12.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 22.0F, 0.0F, 0.0F, -4.4506F, 0.0F));
        PartDefinition p14 = p13.addOrReplaceChild("tendril_5_tip", CubeListBuilder.create()
                .texOffs(18, 59).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F)
                .texOffs(16, 68).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p15 = root.addOrReplaceChild("tendril_6", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 11.0F)
                .texOffs(112, 68).addBox(0.0F, -3.0F, -12.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 22.0F, 0.0F, 0.0F, -5.4978F, 0.0F));
        PartDefinition p16 = p15.addOrReplaceChild("tendril_6_tip", CubeListBuilder.create()
                .texOffs(36, 59).addBox(-0.5F, -0.5F, -8.0F, 1.0F, 1.0F, 8.0F)
                .texOffs(24, 68).addBox(-1.0F, -1.0F, -9.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.2094F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition shardSwarm() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(0, 16).addBox(-3.0F, -5.0F, -3.0F, 6.0F, 1.0F, 6.0F)
                .texOffs(24, 16).addBox(-3.0F, 4.0F, -3.0F, 6.0F, 1.0F, 6.0F)
                .texOffs(32, 0).addBox(4.0F, -3.0F, -3.0F, 1.0F, 6.0F, 6.0F)
                .texOffs(46, 0).addBox(-5.0F, -3.0F, -3.0F, 1.0F, 6.0F, 6.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
        PartDefinition p2 = root.addOrReplaceChild("shards", CubeListBuilder.create(), PartPose.offset(0.0F, 10.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("shard_1", CubeListBuilder.create()
                .texOffs(48, 16).addBox(-1.0F, -6.0F, -17.0F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.1073F, 0.0F, 0.0F));
        PartDefinition p4 = p2.addOrReplaceChild("shard_2", CubeListBuilder.create()
                .texOffs(52, 16).addBox(-1.0F, -4.0F, -15.0F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.2408F, -0.6981F, 0.0F));
        PartDefinition p5 = p2.addOrReplaceChild("shard_3", CubeListBuilder.create()
                .texOffs(0, 23).addBox(-1.0F, -7.0F, -17.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3375F, -1.3963F, 0.0F));
        PartDefinition p6 = p2.addOrReplaceChild("shard_4", CubeListBuilder.create()
                .texOffs(56, 16).addBox(-1.0F, -4.0F, -15.0F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.0382F, -2.0944F, 0.0F));
        PartDefinition p7 = p2.addOrReplaceChild("shard_5", CubeListBuilder.create()
                .texOffs(16, 23).addBox(-1.0F, -1.0F, -15.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0802F, -2.7925F, 0.0F));
        PartDefinition p8 = p2.addOrReplaceChild("shard_6", CubeListBuilder.create()
                .texOffs(4, 23).addBox(-1.0F, -1.0F, -17.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.2286F, -3.4907F, 0.0F));
        PartDefinition p9 = p2.addOrReplaceChild("shard_7", CubeListBuilder.create()
                .texOffs(60, 16).addBox(-1.0F, -1.0F, -15.0F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3258F, -4.1888F, 0.0F));
        PartDefinition p10 = p2.addOrReplaceChild("shard_8", CubeListBuilder.create()
                .texOffs(8, 23).addBox(-1.0F, -2.0F, -16.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.2388F, -4.8869F, 0.0F));
        PartDefinition p11 = p2.addOrReplaceChild("shard_9", CubeListBuilder.create()
                .texOffs(12, 23).addBox(-1.0F, -3.0F, -15.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1626F, -5.5851F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition prismaticStrider() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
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
        PartDefinition p4 = p3.addOrReplaceChild("leg_1_lower", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 51.0F, 2.0F)
                .texOffs(0, 88).addBox(-1.5F, 50.6F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.6981F, 0.0F, 0.0F));
        PartDefinition p5 = root.addOrReplaceChild("leg_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, -2.3562F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("leg_2_upper", CubeListBuilder.create()
                .texOffs(72, 0).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 18.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, -0.6981F, 0.0F, 0.0F));
        PartDefinition p7 = p6.addOrReplaceChild("leg_2_lower", CubeListBuilder.create()
                .texOffs(8, 0).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 51.0F, 2.0F)
                .texOffs(12, 88).addBox(-1.5F, 50.6F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.6981F, 0.0F, 0.0F));
        PartDefinition p8 = root.addOrReplaceChild("leg_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, -3.927F, 0.0F));
        PartDefinition p9 = p8.addOrReplaceChild("leg_3_upper", CubeListBuilder.create()
                .texOffs(0, 53).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 18.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, -0.6981F, 0.0F, 0.0F));
        PartDefinition p10 = p9.addOrReplaceChild("leg_3_lower", CubeListBuilder.create()
                .texOffs(16, 0).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 51.0F, 2.0F)
                .texOffs(24, 88).addBox(-1.5F, 50.6F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.6981F, 0.0F, 0.0F));
        PartDefinition p11 = root.addOrReplaceChild("leg_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 0.0F, 0.0F, -5.4978F, 0.0F));
        PartDefinition p12 = p11.addOrReplaceChild("leg_4_upper", CubeListBuilder.create()
                .texOffs(40, 53).addBox(-1.0F, -1.0F, -18.0F, 2.0F, 2.0F, 18.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, -0.6981F, 0.0F, 0.0F));
        PartDefinition p13 = p12.addOrReplaceChild("leg_4_lower", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 51.0F, 2.0F)
                .texOffs(36, 88).addBox(-1.5F, 50.6F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -18.0F, 0.6981F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition crystalShooter() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(80, 18).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("core_spike", CubeListBuilder.create()
                .texOffs(84, 30).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.5F, 0.0F, -4.5F, 0.5236F, 0.0F, 0.0F));
        PartDefinition p4 = p2.addOrReplaceChild("core_spike_2", CubeListBuilder.create()
                .texOffs(40, 30).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, 0.0F, 1.5F, 0.0F, 0.0F, -0.5236F));
        PartDefinition p5 = p2.addOrReplaceChild("core_spike_3", CubeListBuilder.create()
                .texOffs(88, 30).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 0.0F, 0.5F, 0.0F, 0.0F, 0.5236F));
        PartDefinition p6 = p2.addOrReplaceChild("core_spike_4", CubeListBuilder.create()
                .texOffs(20, 37).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-0.5F, 0.0F, 3.5F, -0.5236F, 0.0F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("shell_top", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -4.0F, -14.0F, 14.0F, 4.0F, 14.0F)
                .texOffs(0, 18).addBox(-5.0F, -6.0F, -12.0F, 10.0F, 2.0F, 10.0F)
                .texOffs(104, 18).addBox(-3.0F, -7.0F, -10.0F, 6.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -2.0F, 7.0F, 0.6981F, 0.0F, 0.0F));
        PartDefinition p8 = p1.addOrReplaceChild("shell_bottom", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-7.0F, 0.0F, -14.0F, 14.0F, 4.0F, 14.0F)
                .texOffs(40, 18).addBox(-5.0F, 4.0F, -12.0F, 10.0F, 2.0F, 10.0F)
                .texOffs(0, 30).addBox(-3.0F, 6.0F, -10.0F, 6.0F, 1.0F, 6.0F)
                .texOffs(44, 30).addBox(4.0F, -3.0F, -13.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(52, 30).addBox(-6.0F, -3.0F, -13.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(60, 30).addBox(4.0F, -3.0F, -3.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(68, 30).addBox(-6.0F, -3.0F, -3.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(76, 30).addBox(-1.0F, -3.0F, -14.0F, 2.0F, 3.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 2.0F, 7.0F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p9 = p1.addOrReplaceChild("fin_left", CubeListBuilder.create()
                .texOffs(92, 30).addBox(-8.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F)
                .texOffs(24, 30).addBox(-8.0F, -2.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(-7.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.1745F));
        PartDefinition p10 = p1.addOrReplaceChild("fin_right", CubeListBuilder.create()
                .texOffs(0, 37).addBox(0.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F)
                .texOffs(32, 30).addBox(6.0F, -2.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(7.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.1745F));
        PartDefinition p11 = p1.addOrReplaceChild("debris", CubeListBuilder.create()
                .texOffs(24, 37).addBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(28, 37).addBox(-2.0F, 2.0F, -2.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(32, 37).addBox(1.0F, 3.0F, 2.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(36, 37).addBox(-3.0F, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition abyssProwler() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -3.0F, -10.0F, 8.0F, 7.0F, 20.0F)
                .texOffs(36, 27).addBox(-3.0F, -4.0F, -8.0F, 6.0F, 1.0F, 10.0F), PartPose.offset(0.0F, 11.0F, 0.0F));
        PartDefinition p2 = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-3.5F, -3.0F, -7.0F, 7.0F, 6.0F, 7.0F)
                .texOffs(0, 39).addBox(-2.5F, 0.0F, -10.0F, 5.0F, 3.0F, 3.0F)
                .texOffs(80, 39).addBox(1.5F, -5.0F, -3.0F, 2.0F, 2.0F, 1.0F)
                .texOffs(86, 39).addBox(-3.5F, -5.0F, -3.0F, 2.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 10.0F, -10.0F));
        PartDefinition p3 = p2.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(90, 27).addBox(-2.5F, 0.0F, -6.0F, 5.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 3.0F, -3.0F, -0.2094F, 0.0F, 0.0F));
        PartDefinition p4 = root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(108, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(16, 39).addBox(-2.0F, 9.0F, -2.5F, 4.0F, 1.0F, 4.0F), PartPose.offset(-2.5F, 14.0F, -7.5F));
        PartDefinition p5 = root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(0, 27).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(32, 39).addBox(-2.0F, 9.0F, -2.5F, 4.0F, 1.0F, 4.0F), PartPose.offset(2.5F, 14.0F, -7.5F));
        PartDefinition p6 = root.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(12, 27).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(48, 39).addBox(-2.0F, 9.0F, -2.5F, 4.0F, 1.0F, 4.0F), PartPose.offset(-2.5F, 14.0F, 7.5F));
        PartDefinition p7 = root.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(24, 27).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(64, 39).addBox(-2.0F, 9.0F, -2.5F, 4.0F, 1.0F, 4.0F), PartPose.offset(2.5F, 14.0F, 7.5F));
        PartDefinition p8 = root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(84, 0).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 10.0F), PartPose.offsetAndRotation(0.0F, 9.0F, 10.0F, 0.6109F, 0.0F, 0.0F));
        PartDefinition p9 = p8.addOrReplaceChild("tail_end", CubeListBuilder.create()
                .texOffs(68, 27).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F)
                .texOffs(112, 27).addBox(-2.0F, -2.0F, 8.0F, 4.0F, 4.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, -0.6981F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition voidJelly() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("bell", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-10.0F, -3.0F, -10.0F, 20.0F, 7.0F, 20.0F)
                .texOffs(0, 51).addBox(-8.0F, -6.0F, -8.0F, 16.0F, 3.0F, 16.0F)
                .texOffs(0, 70).addBox(-5.0F, -8.0F, -5.0F, 10.0F, 2.0F, 10.0F)
                .texOffs(0, 27).addBox(-11.0F, 3.0F, -11.0F, 22.0F, 2.0F, 22.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        PartDefinition p2 = root.addOrReplaceChild("tentacle_1", CubeListBuilder.create()
                .texOffs(40, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(8.5F, -1.0F, -8.5F, 0.0737F, 0.0F, -0.1108F));
        PartDefinition p3 = p2.addOrReplaceChild("tentacle_1_end", CubeListBuilder.create()
                .texOffs(88, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(-0.0F, 11.0F, 0.0F, 0.0435F, 0.0F, -0.1445F));
        PartDefinition p4 = root.addOrReplaceChild("tentacle_2", CubeListBuilder.create()
                .texOffs(44, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-0.5F, -1.0F, -9.5F, 0.1341F, 0.0F, 0.0138F));
        PartDefinition p5 = p4.addOrReplaceChild("tentacle_2_end", CubeListBuilder.create()
                .texOffs(92, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(-0.0F, 11.0F, 0.0F, 0.0882F, 0.0F, 0.2053F));
        PartDefinition p6 = root.addOrReplaceChild("tentacle_3", CubeListBuilder.create()
                .texOffs(48, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-8.5F, -1.0F, -8.5F, 0.0777F, 0.0F, 0.0102F));
        PartDefinition p7 = p6.addOrReplaceChild("tentacle_3_end", CubeListBuilder.create()
                .texOffs(96, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(-0.0F, 11.0F, 0.0F, 0.0935F, 0.0F, -0.1371F));
        PartDefinition p8 = root.addOrReplaceChild("tentacle_4", CubeListBuilder.create()
                .texOffs(52, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-9.5F, -1.0F, 0.5F, 0.0665F, 0.0F, 0.1237F));
        PartDefinition p9 = p8.addOrReplaceChild("tentacle_4_end", CubeListBuilder.create()
                .texOffs(72, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(-0.0F, 11.0F, 0.0F, 0.1987F, 0.0F, 0.0589F));
        PartDefinition p10 = root.addOrReplaceChild("tentacle_5", CubeListBuilder.create()
                .texOffs(56, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-8.5F, -1.0F, 8.5F, -0.0839F, 0.0F, -0.0856F));
        PartDefinition p11 = p10.addOrReplaceChild("tentacle_5_end", CubeListBuilder.create()
                .texOffs(76, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(-0.0F, 11.0F, 0.0F, 0.0796F, 0.0F, 0.0532F));
        PartDefinition p12 = root.addOrReplaceChild("tentacle_6", CubeListBuilder.create()
                .texOffs(60, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-0.5F, -1.0F, 9.5F, 0.1154F, 0.0F, 0.0296F));
        PartDefinition p13 = p12.addOrReplaceChild("tentacle_6_end", CubeListBuilder.create()
                .texOffs(84, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 9.0F, 1.0F), PartPose.offsetAndRotation(-0.0F, 11.0F, 0.0F, -0.0719F, 0.0F, 0.0025F));
        PartDefinition p14 = root.addOrReplaceChild("tentacle_7", CubeListBuilder.create()
                .texOffs(64, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(8.5F, -1.0F, 8.5F, 0.0706F, 0.0F, -0.0614F));
        PartDefinition p15 = p14.addOrReplaceChild("tentacle_7_end", CubeListBuilder.create()
                .texOffs(96, 51).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(-0.0F, 11.0F, 0.0F, -0.1862F, 0.0F, 0.1332F));
        PartDefinition p16 = root.addOrReplaceChild("tentacle_8", CubeListBuilder.create()
                .texOffs(68, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(9.5F, -1.0F, 0.5F, -0.0951F, 0.0F, -0.1376F));
        PartDefinition p17 = p16.addOrReplaceChild("tentacle_8_end", CubeListBuilder.create()
                .texOffs(80, 70).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F), PartPose.offsetAndRotation(-0.0F, 11.0F, 0.0F, 0.0872F, 0.0F, 0.0858F));
        PartDefinition p18 = root.addOrReplaceChild("arm_1", CubeListBuilder.create()
                .texOffs(64, 51).addBox(-1.5F, 0.0F, -0.5F, 2.0F, 15.0F, 2.0F), PartPose.offset(2.5F, -1.0F, -2.5F));
        PartDefinition p19 = root.addOrReplaceChild("arm_2", CubeListBuilder.create()
                .texOffs(72, 51).addBox(-1.5F, 0.0F, -0.5F, 2.0F, 15.0F, 2.0F), PartPose.offsetAndRotation(-2.5F, -1.0F, -2.5F, 0.0F, -1.5708F, 0.0F));
        PartDefinition p20 = root.addOrReplaceChild("arm_3", CubeListBuilder.create()
                .texOffs(80, 51).addBox(-1.5F, 0.0F, -0.5F, 2.0F, 15.0F, 2.0F), PartPose.offsetAndRotation(2.5F, -1.0F, 2.5F, 0.0F, -3.1416F, 0.0F));
        PartDefinition p21 = root.addOrReplaceChild("arm_4", CubeListBuilder.create()
                .texOffs(88, 51).addBox(-1.5F, 0.0F, -0.5F, 2.0F, 15.0F, 2.0F), PartPose.offsetAndRotation(-2.5F, -1.0F, 2.5F, 0.0F, -4.7124F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition tornShade() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -2.5F, 8.0F, 14.0F, 5.0F)
                .texOffs(0, 35).addBox(-5.0F, -8.0F, -3.0F, 10.0F, 4.0F, 6.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("tatter_1", CubeListBuilder.create()
                .texOffs(32, 35).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 6.0F, 4.0F), PartPose.offsetAndRotation(3.0F, 6.0F, 0.0F, 0.1426F, 0.0F, -0.0388F));
        PartDefinition p3 = p1.addOrReplaceChild("tatter_2", CubeListBuilder.create()
                .texOffs(40, 19).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 7.0F, 4.0F), PartPose.offsetAndRotation(0.5F, 6.0F, 0.0F, -0.0824F, 0.0F, 0.0474F));
        PartDefinition p4 = p1.addOrReplaceChild("tatter_3", CubeListBuilder.create()
                .texOffs(28, 19).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 8.0F, 4.0F), PartPose.offsetAndRotation(-2.0F, 6.0F, 0.0F, 0.0867F, 0.0F, -0.0804F));
        PartDefinition p5 = p1.addOrReplaceChild("tatter_4", CubeListBuilder.create()
                .texOffs(44, 35).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 6.0F, 4.0F), PartPose.offsetAndRotation(-4.0F, 6.0F, 0.0F, -0.0283F, 0.0F, -0.0954F));
        PartDefinition p6 = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-3.5F, -9.0F, -3.5F, 7.0F, 9.0F, 7.0F)
                .texOffs(32, 45).addBox(1.5F, -12.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(40, 45).addBox(-3.5F, -12.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(0, 53).addBox(1.0F, -6.0F, -4.5F, 2.0F, 1.0F, 1.0F)
                .texOffs(6, 53).addBox(-3.0F, -6.0F, -4.5F, 2.0F, 1.0F, 1.0F), PartPose.offset(0.0F, -8.0F, 0.0F));
        PartDefinition p7 = root.addOrReplaceChild("arm_left", CubeListBuilder.create()
                .texOffs(26, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 16.0F, 3.0F)
                .texOffs(0, 45).addBox(-2.0F, 16.0F, -2.0F, 4.0F, 4.0F, 4.0F)
                .texOffs(48, 45).addBox(0.5F, 20.0F, -2.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(52, 45).addBox(-1.5F, 20.0F, -2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(-6.5F, -7.0F, 0.0F, 0.1745F, 0.0F, 0.1396F));
        PartDefinition p8 = root.addOrReplaceChild("arm_right", CubeListBuilder.create()
                .texOffs(38, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 16.0F, 3.0F)
                .texOffs(16, 45).addBox(-2.0F, 16.0F, -2.0F, 4.0F, 4.0F, 4.0F)
                .texOffs(56, 45).addBox(0.5F, 20.0F, -2.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(60, 45).addBox(-1.5F, 20.0F, -2.0F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(6.5F, -7.0F, 0.0F, 0.1745F, 0.0F, -0.1396F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    static LayerDefinition sylvanGuardian() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-13.0F, -16.0F, -8.0F, 26.0F, 22.0F, 16.0F)
                .texOffs(146, 65).addBox(-10.0F, 6.0F, -6.0F, 20.0F, 4.0F, 12.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("heart", CubeListBuilder.create()
                .texOffs(88, 84).addBox(-3.0F, -3.0F, -2.0F, 6.0F, 7.0F, 3.0F)
                .texOffs(80, 104).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 2.0F, 1.0F), PartPose.offset(0.0F, -6.0F, -8.0F));
        PartDefinition p3 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(128, 38).addBox(-6.0F, -11.0F, -7.0F, 12.0F, 11.0F, 11.0F)
                .texOffs(48, 104).addBox(-7.0F, -10.0F, -8.0F, 14.0F, 2.0F, 2.0F), PartPose.offset(0.0F, -16.0F, -2.0F));
        PartDefinition p4 = p3.addOrReplaceChild("crown", CubeListBuilder.create(), PartPose.offset(0.0F, -11.0F, -1.0F));
        PartDefinition p5 = p4.addOrReplaceChild("branch_1", CubeListBuilder.create()
                .texOffs(112, 38).addBox(-1.0F, -22.0F, -1.0F, 2.0F, 22.0F, 2.0F)
                .texOffs(106, 84).addBox(-3.5F, -24.0F, -3.0F, 7.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8727F));
        PartDefinition p6 = p5.addOrReplaceChild("branch_1_twig", CubeListBuilder.create()
                .texOffs(40, 95).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F)
                .texOffs(60, 95).addBox(-2.5F, -9.0F, -2.0F, 5.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -13.2F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p7 = p4.addOrReplaceChild("branch_2", CubeListBuilder.create()
                .texOffs(180, 0).addBox(-1.0F, -26.0F, -1.0F, 2.0F, 26.0F, 2.0F)
                .texOffs(132, 84).addBox(-3.5F, -28.0F, -3.0F, 7.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.3491F));
        PartDefinition p8 = p7.addOrReplaceChild("branch_2_twig", CubeListBuilder.create()
                .texOffs(44, 95).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F)
                .texOffs(78, 95).addBox(-2.5F, -9.0F, -2.0F, 5.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -15.6F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p9 = p4.addOrReplaceChild("branch_3", CubeListBuilder.create()
                .texOffs(84, 0).addBox(-1.0F, -28.0F, -1.0F, 2.0F, 28.0F, 2.0F)
                .texOffs(158, 84).addBox(-3.5F, -30.0F, -3.0F, 7.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.2618F));
        PartDefinition p10 = p9.addOrReplaceChild("branch_3_twig", CubeListBuilder.create()
                .texOffs(48, 95).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F)
                .texOffs(96, 95).addBox(-2.5F, -9.0F, -2.0F, 5.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -16.8F, 0.0F, 0.0F, 0.0F, -0.7854F));
        PartDefinition p11 = p4.addOrReplaceChild("branch_4", CubeListBuilder.create()
                .texOffs(120, 38).addBox(-1.0F, -22.0F, -1.0F, 2.0F, 22.0F, 2.0F)
                .texOffs(184, 84).addBox(-3.5F, -24.0F, -3.0F, 7.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p12 = p11.addOrReplaceChild("branch_4_twig", CubeListBuilder.create()
                .texOffs(52, 95).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F)
                .texOffs(114, 95).addBox(-2.5F, -9.0F, -2.0F, 5.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -13.2F, 0.0F, 0.0F, 0.0F, -0.7854F));
        PartDefinition p13 = p4.addOrReplaceChild("branch_5", CubeListBuilder.create()
                .texOffs(174, 38).addBox(-1.0F, -18.0F, -1.0F, 2.0F, 18.0F, 2.0F)
                .texOffs(210, 84).addBox(-3.5F, -20.0F, -3.0F, 7.0F, 3.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.5236F, 0.0F, 0.0F));
        PartDefinition p14 = p13.addOrReplaceChild("branch_5_twig", CubeListBuilder.create()
                .texOffs(56, 95).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F)
                .texOffs(132, 95).addBox(-2.5F, -9.0F, -2.0F, 5.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -10.8F, 0.0F, 0.0F, 0.0F, 0.7854F));
        PartDefinition p15 = root.addOrReplaceChild("arm_left", CubeListBuilder.create()
                .texOffs(182, 38).addBox(-5.5F, -3.0F, -6.0F, 11.0F, 7.0F, 12.0F)
                .texOffs(40, 38).addBox(-4.5F, 4.0F, -4.5F, 9.0F, 16.0F, 9.0F), PartPose.offsetAndRotation(-19.5F, -20.0F, 0.0F, 0.0F, 0.0F, 0.1745F));
        PartDefinition p16 = p15.addOrReplaceChild("forearm_left", CubeListBuilder.create()
                .texOffs(92, 0).addBox(-5.5F, 0.0F, -5.5F, 11.0F, 17.0F, 11.0F)
                .texOffs(236, 84).addBox(3.0F, 17.0F, -6.0F, 2.0F, 6.0F, 3.0F)
                .texOffs(246, 84).addBox(-1.0F, 17.0F, -6.0F, 2.0F, 6.0F, 3.0F)
                .texOffs(0, 95).addBox(-5.0F, 17.0F, -6.0F, 2.0F, 6.0F, 3.0F), PartPose.offsetAndRotation(-0.0F, 19.0F, 0.0F, 0.2618F, 0.0F, 0.0F));
        PartDefinition p17 = root.addOrReplaceChild("arm_right", CubeListBuilder.create()
                .texOffs(0, 65).addBox(-5.5F, -3.0F, -6.0F, 11.0F, 7.0F, 12.0F)
                .texOffs(76, 38).addBox(-4.5F, 4.0F, -4.5F, 9.0F, 16.0F, 9.0F), PartPose.offsetAndRotation(19.5F, -20.0F, 0.0F, 0.0F, 0.0F, -0.1745F));
        PartDefinition p18 = p17.addOrReplaceChild("forearm_right", CubeListBuilder.create()
                .texOffs(136, 0).addBox(-5.5F, 0.0F, -5.5F, 11.0F, 17.0F, 11.0F)
                .texOffs(10, 95).addBox(3.0F, 17.0F, -6.0F, 2.0F, 6.0F, 3.0F)
                .texOffs(20, 95).addBox(-1.0F, 17.0F, -6.0F, 2.0F, 6.0F, 3.0F)
                .texOffs(30, 95).addBox(-5.0F, 17.0F, -6.0F, 2.0F, 6.0F, 3.0F), PartPose.offsetAndRotation(-0.0F, 19.0F, 0.0F, 0.2618F, 0.0F, 0.0F));
        PartDefinition p19 = root.addOrReplaceChild("leg_left", CubeListBuilder.create()
                .texOffs(188, 0).addBox(-5.0F, 0.0F, -5.0F, 10.0F, 17.0F, 10.0F)
                .texOffs(46, 65).addBox(-6.0F, 17.0F, -7.0F, 12.0F, 5.0F, 13.0F), PartPose.offset(-7.0F, 2.0F, 0.0F));
        PartDefinition p20 = p19.addOrReplaceChild("root_left_1", CubeListBuilder.create()
                .texOffs(210, 65).addBox(-2.0F, -2.0F, -13.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(230, 95).addBox(-1.5F, -1.0F, -17.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 21.0F, -1.0F, 0.0F, 0.6109F, 0.0F));
        PartDefinition p21 = p19.addOrReplaceChild("root_left_2", CubeListBuilder.create()
                .texOffs(232, 65).addBox(-2.0F, -2.0F, -13.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(242, 95).addBox(-1.5F, -1.0F, -17.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 21.0F, -1.0F, 0.0F, -0.1745F, 0.0F));
        PartDefinition p22 = p19.addOrReplaceChild("root_left_3", CubeListBuilder.create()
                .texOffs(0, 84).addBox(-2.0F, -2.0F, -13.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(0, 104).addBox(-1.5F, -1.0F, -17.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 21.0F, -1.0F, 0.0F, -0.9599F, 0.0F));
        PartDefinition p23 = root.addOrReplaceChild("leg_right", CubeListBuilder.create()
                .texOffs(0, 38).addBox(-5.0F, 0.0F, -5.0F, 10.0F, 17.0F, 10.0F)
                .texOffs(96, 65).addBox(-6.0F, 17.0F, -7.0F, 12.0F, 5.0F, 13.0F), PartPose.offset(7.0F, 2.0F, 0.0F));
        PartDefinition p24 = p23.addOrReplaceChild("root_right_1", CubeListBuilder.create()
                .texOffs(22, 84).addBox(-2.0F, -2.0F, -13.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(12, 104).addBox(-1.5F, -1.0F, -17.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 21.0F, -1.0F, 0.0F, -0.6109F, 0.0F));
        PartDefinition p25 = p23.addOrReplaceChild("root_right_2", CubeListBuilder.create()
                .texOffs(44, 84).addBox(-2.0F, -2.0F, -13.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(24, 104).addBox(-1.5F, -1.0F, -17.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 21.0F, -1.0F, 0.0F, 0.1745F, 0.0F));
        PartDefinition p26 = p23.addOrReplaceChild("root_right_3", CubeListBuilder.create()
                .texOffs(66, 84).addBox(-2.0F, -2.0F, -13.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(36, 104).addBox(-1.5F, -1.0F, -17.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 21.0F, -1.0F, 0.0F, 0.9599F, 0.0F));
        PartDefinition p27 = root.addOrReplaceChild("debris", CubeListBuilder.create()
                .texOffs(150, 95).addBox(26.0F, 8.0F, -6.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(166, 95).addBox(-31.0F, -14.0F, 4.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(182, 95).addBox(22.0F, -20.0F, 8.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(198, 95).addBox(-34.0F, 18.0F, -10.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(214, 95).addBox(16.0F, 30.0F, 14.0F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, -16.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    static LayerDefinition shardQueen() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("gown", CubeListBuilder.create()
                .texOffs(8, 0).addBox(-15.0F, 12.0F, -15.0F, 30.0F, 4.0F, 30.0F)
                .texOffs(136, 0).addBox(-13.5F, 8.0F, -13.5F, 27.0F, 4.0F, 27.0F)
                .texOffs(4, 42).addBox(-12.0F, 4.0F, -12.0F, 24.0F, 4.0F, 24.0F)
                .texOffs(116, 42).addBox(-10.5F, 0.0F, -10.5F, 21.0F, 4.0F, 21.0F)
                .texOffs(0, 72).addBox(-9.0F, -4.0F, -9.0F, 18.0F, 4.0F, 18.0F)
                .texOffs(72, 72).addBox(-7.5F, -8.0F, -7.5F, 15.0F, 4.0F, 15.0F)
                .texOffs(166, 72).addBox(-6.5F, -12.0F, -6.5F, 13.0F, 4.0F, 13.0F)
                .texOffs(0, 94).addBox(-5.5F, -16.0F, -5.5F, 11.0F, 4.0F, 11.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition p2 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(132, 72).addBox(-5.0F, -7.0F, -3.5F, 10.0F, 11.0F, 7.0F)
                .texOffs(120, 94).addBox(-7.0F, -7.0F, -3.0F, 14.0F, 2.0F, 6.0F), PartPose.offset(0.0F, -12.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("orb", CubeListBuilder.create()
                .texOffs(76, 94).addBox(-3.0F, -3.0F, -2.0F, 6.0F, 6.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -5.0F));
        PartDefinition p4 = p2.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(218, 72).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, -7.0F, 0.0F));
        PartDefinition p5 = p4.addOrReplaceChild("crown", CubeListBuilder.create(), PartPose.offset(0.0F, -8.0F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("crown_spike_1", CubeListBuilder.create()
                .texOffs(176, 94).addBox(-0.5F, -7.0F, -1.0F, 1.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.4363F));
        PartDefinition p7 = p5.addOrReplaceChild("crown_spike_2", CubeListBuilder.create()
                .texOffs(68, 94).addBox(-0.5F, -11.0F, -1.0F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.2094F));
        PartDefinition p8 = p5.addOrReplaceChild("crown_spike_3", CubeListBuilder.create()
                .texOffs(250, 72).addBox(-1.5F, -15.0F, -1.0F, 2.0F, 15.0F, 1.0F), PartPose.offset(0.5F, 0.0F, 0.0F));
        PartDefinition p9 = p5.addOrReplaceChild("crown_spike_4", CubeListBuilder.create()
                .texOffs(72, 94).addBox(-0.5F, -11.0F, -1.0F, 1.0F, 11.0F, 1.0F), PartPose.offsetAndRotation(-1.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.2094F));
        PartDefinition p10 = p5.addOrReplaceChild("crown_spike_5", CubeListBuilder.create()
                .texOffs(180, 94).addBox(-0.5F, -7.0F, -1.0F, 1.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.4363F));
        PartDefinition p11 = p5.addOrReplaceChild("crown_spike_6", CubeListBuilder.create()
                .texOffs(116, 94).addBox(-0.5F, -9.0F, 1.0F, 1.0F, 9.0F, 1.0F), PartPose.offsetAndRotation(0.5F, 0.0F, 0.0F, 0.4363F, 0.0F, 0.0F));
        PartDefinition p12 = p2.addOrReplaceChild("arm_right", CubeListBuilder.create()
                .texOffs(44, 94).addBox(-1.0F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F)
                .texOffs(208, 94).addBox(-1.0F, 11.0F, -1.5F, 3.0F, 2.0F, 3.0F), PartPose.offsetAndRotation(6.0F, -5.0F, 0.0F, 0.3491F, 0.0F, 0.3491F));
        PartDefinition p13 = p12.addOrReplaceChild("scepter", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -19.0F, -1.0F, 2.0F, 40.0F, 2.0F)
                .texOffs(96, 94).addBox(-2.5F, -24.0F, -2.5F, 5.0F, 5.0F, 5.0F)
                .texOffs(0, 109).addBox(1.5F, -26.0F, -1.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(4, 109).addBox(-0.5F, -26.0F, -1.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(8, 109).addBox(1.5F, -28.0F, -1.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(12, 109).addBox(-0.5F, -28.0F, -1.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.5F, 12.0F, 0.0F, -0.3491F, 0.0F, -0.3491F));
        PartDefinition p14 = p2.addOrReplaceChild("arm_left", CubeListBuilder.create()
                .texOffs(56, 94).addBox(-2.0F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F)
                .texOffs(220, 94).addBox(-2.0F, 11.0F, -1.5F, 3.0F, 2.0F, 3.0F)
                .texOffs(160, 94).addBox(-2.5F, 14.0F, -2.0F, 4.0F, 4.0F, 4.0F), PartPose.offsetAndRotation(-6.0F, -5.0F, 0.0F, 0.6981F, 0.0F, -0.4363F));
        PartDefinition p15 = p2.addOrReplaceChild("wing_left", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.0F, -4.0F, 3.0F, 0.0F, -0.3491F, 0.0F));
        PartDefinition p16 = p15.addOrReplaceChild("wing_left_shard_1", CubeListBuilder.create()
                .texOffs(200, 42).addBox(-0.5F, -23.0F, -0.5F, 1.0F, 23.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.7453F));
        PartDefinition p17 = p15.addOrReplaceChild("wing_left_shard_2", CubeListBuilder.create()
                .texOffs(100, 42).addBox(-0.5F, -26.0F, -0.5F, 1.0F, 26.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.4486F));
        PartDefinition p18 = p15.addOrReplaceChild("wing_left_shard_3", CubeListBuilder.create()
                .texOffs(244, 0).addBox(-0.5F, -29.0F, -0.5F, 1.0F, 29.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.1519F));
        PartDefinition p19 = p15.addOrReplaceChild("wing_left_shard_4", CubeListBuilder.create()
                .texOffs(128, 0).addBox(-0.5F, -32.0F, -0.5F, 1.0F, 32.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8552F));
        PartDefinition p20 = p15.addOrReplaceChild("wing_left_shard_5", CubeListBuilder.create()
                .texOffs(248, 0).addBox(-0.5F, -29.0F, -0.5F, 1.0F, 29.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.5585F));
        PartDefinition p21 = p15.addOrReplaceChild("wing_left_shard_6", CubeListBuilder.create()
                .texOffs(104, 42).addBox(-0.5F, -26.0F, -0.5F, 1.0F, 26.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.2618F));
        PartDefinition p22 = p15.addOrReplaceChild("wing_left_shard_7", CubeListBuilder.create()
                .texOffs(204, 42).addBox(-0.5F, -23.0F, -0.5F, 1.0F, 23.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0349F));
        PartDefinition p23 = p2.addOrReplaceChild("wing_right", CubeListBuilder.create(), PartPose.offsetAndRotation(2.0F, -4.0F, 3.0F, 0.0F, 0.3491F, 0.0F));
        PartDefinition p24 = p23.addOrReplaceChild("wing_right_shard_1", CubeListBuilder.create()
                .texOffs(208, 42).addBox(-0.5F, -23.0F, -0.5F, 1.0F, 23.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.7453F));
        PartDefinition p25 = p23.addOrReplaceChild("wing_right_shard_2", CubeListBuilder.create()
                .texOffs(108, 42).addBox(-0.5F, -26.0F, -0.5F, 1.0F, 26.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.4486F));
        PartDefinition p26 = p23.addOrReplaceChild("wing_right_shard_3", CubeListBuilder.create()
                .texOffs(252, 0).addBox(-0.5F, -29.0F, -0.5F, 1.0F, 29.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.1519F));
        PartDefinition p27 = p23.addOrReplaceChild("wing_right_shard_4", CubeListBuilder.create()
                .texOffs(132, 0).addBox(-0.5F, -32.0F, -0.5F, 1.0F, 32.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8552F));
        PartDefinition p28 = p23.addOrReplaceChild("wing_right_shard_5", CubeListBuilder.create()
                .texOffs(0, 42).addBox(-0.5F, -29.0F, -0.5F, 1.0F, 29.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.5585F));
        PartDefinition p29 = p23.addOrReplaceChild("wing_right_shard_6", CubeListBuilder.create()
                .texOffs(112, 42).addBox(-0.5F, -26.0F, -0.5F, 1.0F, 26.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.2618F));
        PartDefinition p30 = p23.addOrReplaceChild("wing_right_shard_7", CubeListBuilder.create()
                .texOffs(212, 42).addBox(-0.5F, -23.0F, -0.5F, 1.0F, 23.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.0349F));
        PartDefinition p31 = root.addOrReplaceChild("ring", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p32 = p31.addOrReplaceChild("ring_shard_1", CubeListBuilder.create()
                .texOffs(232, 94).addBox(-0.5F, -6.0F, -22.0F, 1.0F, 4.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p33 = p31.addOrReplaceChild("ring_shard_2", CubeListBuilder.create()
                .texOffs(184, 94).addBox(-0.5F, -10.0F, -22.0F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.5236F, 0.0F));
        PartDefinition p34 = p31.addOrReplaceChild("ring_shard_3", CubeListBuilder.create()
                .texOffs(236, 94).addBox(-0.5F, -10.0F, -22.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.0472F, 0.0F));
        PartDefinition p35 = p31.addOrReplaceChild("ring_shard_4", CubeListBuilder.create()
                .texOffs(188, 94).addBox(-0.5F, -8.0F, -22.0F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.5708F, 0.0F));
        PartDefinition p36 = p31.addOrReplaceChild("ring_shard_5", CubeListBuilder.create()
                .texOffs(240, 94).addBox(-0.5F, -8.0F, -22.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.0944F, 0.0F));
        PartDefinition p37 = p31.addOrReplaceChild("ring_shard_6", CubeListBuilder.create()
                .texOffs(192, 94).addBox(-0.5F, -12.0F, -22.0F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.618F, 0.0F));
        PartDefinition p38 = p31.addOrReplaceChild("ring_shard_7", CubeListBuilder.create()
                .texOffs(244, 94).addBox(-0.5F, -6.0F, -22.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F, 0.0F));
        PartDefinition p39 = p31.addOrReplaceChild("ring_shard_8", CubeListBuilder.create()
                .texOffs(196, 94).addBox(-0.5F, -10.0F, -22.0F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.6652F, 0.0F));
        PartDefinition p40 = p31.addOrReplaceChild("ring_shard_9", CubeListBuilder.create()
                .texOffs(248, 94).addBox(-0.5F, -10.0F, -22.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.1888F, 0.0F));
        PartDefinition p41 = p31.addOrReplaceChild("ring_shard_10", CubeListBuilder.create()
                .texOffs(200, 94).addBox(-0.5F, -8.0F, -22.0F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.7124F, 0.0F));
        PartDefinition p42 = p31.addOrReplaceChild("ring_shard_11", CubeListBuilder.create()
                .texOffs(252, 94).addBox(-0.5F, -8.0F, -22.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.236F, 0.0F));
        PartDefinition p43 = p31.addOrReplaceChild("ring_shard_12", CubeListBuilder.create()
                .texOffs(204, 94).addBox(-0.5F, -12.0F, -22.0F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.7596F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    static LayerDefinition riftCreature() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(108, 68).addBox(-6.0F, 16.0F, -3.0F, 12.0F, 4.0F, 7.0F)
                .texOffs(0, 68).addBox(-10.0F, 12.0F, -3.0F, 20.0F, 4.0F, 7.0F)
                .texOffs(84, 85).addBox(-7.0F, 12.0F, -4.0F, 14.0F, 4.0F, 1.0F)
                .texOffs(74, 57).addBox(-13.0F, 8.0F, -3.0F, 26.0F, 4.0F, 7.0F)
                .texOffs(0, 85).addBox(-10.0F, 8.0F, -4.0F, 20.0F, 4.0F, 1.0F)
                .texOffs(156, 46).addBox(-15.0F, 4.0F, -3.0F, 30.0F, 4.0F, 7.0F)
                .texOffs(156, 79).addBox(-12.0F, 4.0F, -4.0F, 24.0F, 4.0F, 1.0F)
                .texOffs(0, 46).addBox(-16.0F, 0.0F, -3.0F, 32.0F, 4.0F, 7.0F)
                .texOffs(48, 79).addBox(-13.0F, 0.0F, -4.0F, 26.0F, 4.0F, 1.0F)
                .texOffs(78, 46).addBox(-16.0F, -4.0F, -3.0F, 32.0F, 4.0F, 7.0F)
                .texOffs(102, 79).addBox(-13.0F, -4.0F, -4.0F, 26.0F, 4.0F, 1.0F)
                .texOffs(0, 57).addBox(-15.0F, -8.0F, -3.0F, 30.0F, 4.0F, 7.0F)
                .texOffs(206, 79).addBox(-12.0F, -8.0F, -4.0F, 24.0F, 4.0F, 1.0F)
                .texOffs(140, 57).addBox(-13.0F, -12.0F, -3.0F, 26.0F, 4.0F, 7.0F)
                .texOffs(42, 85).addBox(-10.0F, -12.0F, -4.0F, 20.0F, 4.0F, 1.0F)
                .texOffs(54, 68).addBox(-10.0F, -16.0F, -3.0F, 20.0F, 4.0F, 7.0F)
                .texOffs(114, 85).addBox(-7.0F, -16.0F, -4.0F, 14.0F, 4.0F, 1.0F)
                .texOffs(146, 68).addBox(-6.0F, -20.0F, -3.0F, 12.0F, 4.0F, 7.0F), PartPose.offset(0.0F, -30.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("eye", CubeListBuilder.create()
                .texOffs(88, 0).addBox(-8.0F, -7.0F, -1.0F, 16.0F, 14.0F, 2.0F)
                .texOffs(228, 68).addBox(-4.0F, -4.0F, -2.0F, 8.0F, 8.0F, 1.0F)
                .texOffs(176, 85).addBox(6.0F, 7.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(180, 85).addBox(5.0F, -9.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(184, 85).addBox(4.0F, 7.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(188, 85).addBox(3.0F, -9.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(192, 85).addBox(2.0F, 7.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(196, 85).addBox(1.0F, -9.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(200, 85).addBox(0.0F, 7.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(204, 85).addBox(-1.0F, -9.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(208, 85).addBox(-2.0F, 7.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(212, 85).addBox(-3.0F, -9.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(216, 85).addBox(-4.0F, 7.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(220, 85).addBox(-5.0F, -9.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(224, 85).addBox(-6.0F, 7.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(228, 85).addBox(-7.0F, -9.0F, -1.5F, 1.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -5.0F));
        PartDefinition p3 = p1.addOrReplaceChild("crown", CubeListBuilder.create(), PartPose.offset(0.0F, -20.0F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("crown_spike_1", CubeListBuilder.create()
                .texOffs(184, 68).addBox(-1.0F, -8.0F, -1.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(6.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.4363F));
        PartDefinition p5 = p3.addOrReplaceChild("crown_spike_2", CubeListBuilder.create()
                .texOffs(124, 30).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.1745F));
        PartDefinition p6 = p3.addOrReplaceChild("crown_spike_3", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-1.0F, -14.0F, -1.0F, 2.0F, 14.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p7 = p3.addOrReplaceChild("crown_spike_4", CubeListBuilder.create()
                .texOffs(132, 30).addBox(-1.0F, -11.0F, -1.0F, 2.0F, 11.0F, 2.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.1745F));
        PartDefinition p8 = p3.addOrReplaceChild("crown_spike_5", CubeListBuilder.create()
                .texOffs(246, 68).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F), PartPose.offsetAndRotation(-6.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.4363F));
        PartDefinition p9 = root.addOrReplaceChild("arm_left", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -22.0F, -3.0F, 6.0F, 24.0F, 6.0F), PartPose.offsetAndRotation(-18.0F, -38.0F, 0.0F, 0.0F, 0.0F, -0.9599F));
        PartDefinition p10 = p9.addOrReplaceChild("forearm_left", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-2.5F, -22.0F, -2.5F, 5.0F, 22.0F, 5.0F), PartPose.offsetAndRotation(0.0F, -22.0F, 0.0F, 0.0F, 0.0F, 1.9199F));
        PartDefinition p11 = p10.addOrReplaceChild("claw_left_1", CubeListBuilder.create()
                .texOffs(192, 68).addBox(-0.5F, -8.0F, -1.0F, 1.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -22.0F, -2.0F, 0.0F, 0.4363F, -0.4363F));
        PartDefinition p12 = p10.addOrReplaceChild("claw_left_2", CubeListBuilder.create()
                .texOffs(198, 68).addBox(-0.5F, -8.0F, -1.0F, 1.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -22.0F, 0.0F, 0.0F, 0.0F, -0.4363F));
        PartDefinition p13 = p10.addOrReplaceChild("claw_left_3", CubeListBuilder.create()
                .texOffs(204, 68).addBox(-0.5F, -8.0F, -1.0F, 1.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -22.0F, 2.0F, 0.0F, -0.4363F, -0.4363F));
        PartDefinition p14 = root.addOrReplaceChild("arm_right", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-3.0F, -22.0F, -3.0F, 6.0F, 24.0F, 6.0F), PartPose.offsetAndRotation(18.0F, -38.0F, 0.0F, 0.0F, 0.0F, 0.9599F));
        PartDefinition p15 = p14.addOrReplaceChild("forearm_right", CubeListBuilder.create()
                .texOffs(68, 0).addBox(-2.5F, -22.0F, -2.5F, 5.0F, 22.0F, 5.0F), PartPose.offsetAndRotation(0.0F, -22.0F, 0.0F, 0.0F, 0.0F, -1.9199F));
        PartDefinition p16 = p15.addOrReplaceChild("claw_right_1", CubeListBuilder.create()
                .texOffs(210, 68).addBox(-0.5F, -8.0F, -1.0F, 1.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -22.0F, -2.0F, 0.0F, 0.4363F, 0.4363F));
        PartDefinition p17 = p15.addOrReplaceChild("claw_right_2", CubeListBuilder.create()
                .texOffs(216, 68).addBox(-0.5F, -8.0F, -1.0F, 1.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -22.0F, 0.0F, 0.0F, 0.0F, 0.4363F));
        PartDefinition p18 = p15.addOrReplaceChild("claw_right_3", CubeListBuilder.create()
                .texOffs(222, 68).addBox(-0.5F, -8.0F, -1.0F, 1.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -22.0F, 2.0F, 0.0F, -0.4363F, 0.4363F));
        PartDefinition p19 = root.addOrReplaceChild("tentacle_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, -0.384F, 0.0F));
        PartDefinition p20 = p19.addOrReplaceChild("tentacle_1_base", CubeListBuilder.create()
                .texOffs(124, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.7854F, 0.0F, 0.0F));
        PartDefinition p21 = p20.addOrReplaceChild("tentacle_1_mid", CubeListBuilder.create()
                .texOffs(28, 30).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, -0.0074F, 0.0F, 0.1787F));
        PartDefinition p22 = p21.addOrReplaceChild("tentacle_1_tip", CubeListBuilder.create()
                .texOffs(152, 30).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.4921F, 0.0F, -0.0958F));
        PartDefinition p23 = root.addOrReplaceChild("tentacle_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, -1.1694F, 0.0F));
        PartDefinition p24 = p23.addOrReplaceChild("tentacle_2_base", CubeListBuilder.create()
                .texOffs(140, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.7854F, 0.0F, 0.0F));
        PartDefinition p25 = p24.addOrReplaceChild("tentacle_2_mid", CubeListBuilder.create()
                .texOffs(40, 30).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, -0.0153F, 0.0F, -0.2891F));
        PartDefinition p26 = p25.addOrReplaceChild("tentacle_2_tip", CubeListBuilder.create()
                .texOffs(160, 30).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.0857F, 0.0F, -0.1054F));
        PartDefinition p27 = root.addOrReplaceChild("tentacle_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, -1.9548F, 0.0F));
        PartDefinition p28 = p27.addOrReplaceChild("tentacle_3_base", CubeListBuilder.create()
                .texOffs(156, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.7854F, 0.0F, 0.0F));
        PartDefinition p29 = p28.addOrReplaceChild("tentacle_3_mid", CubeListBuilder.create()
                .texOffs(52, 30).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.0895F, 0.0F, -0.1431F));
        PartDefinition p30 = p29.addOrReplaceChild("tentacle_3_tip", CubeListBuilder.create()
                .texOffs(168, 30).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.1014F, 0.0F, -0.4052F));
        PartDefinition p31 = root.addOrReplaceChild("tentacle_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, -2.7402F, 0.0F));
        PartDefinition p32 = p31.addOrReplaceChild("tentacle_4_base", CubeListBuilder.create()
                .texOffs(172, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.7854F, 0.0F, 0.0F));
        PartDefinition p33 = p32.addOrReplaceChild("tentacle_4_mid", CubeListBuilder.create()
                .texOffs(64, 30).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.3812F, 0.0F, -0.2911F));
        PartDefinition p34 = p33.addOrReplaceChild("tentacle_4_tip", CubeListBuilder.create()
                .texOffs(176, 30).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.1289F, 0.0F, -0.0102F));
        PartDefinition p35 = root.addOrReplaceChild("tentacle_5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, -3.5256F, 0.0F));
        PartDefinition p36 = p35.addOrReplaceChild("tentacle_5_base", CubeListBuilder.create()
                .texOffs(188, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.7854F, 0.0F, 0.0F));
        PartDefinition p37 = p36.addOrReplaceChild("tentacle_5_mid", CubeListBuilder.create()
                .texOffs(76, 30).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, -0.0754F, 0.0F, -0.1232F));
        PartDefinition p38 = p37.addOrReplaceChild("tentacle_5_tip", CubeListBuilder.create()
                .texOffs(184, 30).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, 0.0617F, 0.0F, 0.0038F));
        PartDefinition p39 = root.addOrReplaceChild("tentacle_6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, -4.311F, 0.0F));
        PartDefinition p40 = p39.addOrReplaceChild("tentacle_6_base", CubeListBuilder.create()
                .texOffs(204, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.7854F, 0.0F, 0.0F));
        PartDefinition p41 = p40.addOrReplaceChild("tentacle_6_mid", CubeListBuilder.create()
                .texOffs(88, 30).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.3321F, 0.0F, -0.2771F));
        PartDefinition p42 = p41.addOrReplaceChild("tentacle_6_tip", CubeListBuilder.create()
                .texOffs(192, 30).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.0417F, 0.0F, 0.0917F));
        PartDefinition p43 = root.addOrReplaceChild("tentacle_7", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, -5.0964F, 0.0F));
        PartDefinition p44 = p43.addOrReplaceChild("tentacle_7_base", CubeListBuilder.create()
                .texOffs(220, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.7854F, 0.0F, 0.0F));
        PartDefinition p45 = p44.addOrReplaceChild("tentacle_7_mid", CubeListBuilder.create()
                .texOffs(100, 30).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.0406F, 0.0F, -0.2598F));
        PartDefinition p46 = p45.addOrReplaceChild("tentacle_7_tip", CubeListBuilder.create()
                .texOffs(200, 30).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.1561F, 0.0F, 0.0723F));
        PartDefinition p47 = root.addOrReplaceChild("tentacle_8", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.0F, -5.8818F, 0.0F));
        PartDefinition p48 = p47.addOrReplaceChild("tentacle_8_base", CubeListBuilder.create()
                .texOffs(236, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.7854F, 0.0F, 0.0F));
        PartDefinition p49 = p48.addOrReplaceChild("tentacle_8_mid", CubeListBuilder.create()
                .texOffs(112, 30).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.0718F, 0.0F, 0.1654F));
        PartDefinition p50 = p49.addOrReplaceChild("tentacle_8_tip", CubeListBuilder.create()
                .texOffs(208, 30).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.2146F, 0.0F, 0.0289F));
        PartDefinition p51 = root.addOrReplaceChild("floating_cubes", CubeListBuilder.create()
                .texOffs(0, 79).addBox(25.0F, -13.0F, -8.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(144, 85).addBox(22.0F, -4.0F, 6.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(12, 79).addBox(-28.0F, -19.0F, -6.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(152, 85).addBox(-32.0F, 0.0F, 4.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(160, 85).addBox(16.0F, -24.0F, -4.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(24, 79).addBox(-23.0F, 11.0F, -10.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(36, 79).addBox(27.0F, 7.0F, 2.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(168, 85).addBox(-16.0F, -28.0F, 6.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, -30.0F, 0.0F));
        PartDefinition p52 = root.addOrReplaceChild("small_rift_1", CubeListBuilder.create()
                .texOffs(8, 30).addBox(-2.0F, -7.0F, 0.0F, 4.0F, 14.0F, 1.0F)
                .texOffs(140, 30).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(-30.0F, -58.0F, -4.0F, 0.0F, 0.3491F, 0.0F));
        PartDefinition p53 = root.addOrReplaceChild("small_rift_2", CubeListBuilder.create()
                .texOffs(18, 30).addBox(-2.0F, -7.0F, 0.0F, 4.0F, 14.0F, 1.0F)
                .texOffs(146, 30).addBox(-1.0F, -6.0F, -0.5F, 2.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(36.0F, -6.0F, -2.0F, 0.0F, -0.3491F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }
}

package fr.luc.therift.dev.showcase;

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
            case "sky_whale" -> skyWhale();
            case "prism_moth" -> prismMoth();
            case "isle_glider" -> isleGlider();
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
                .texOffs(0, 86).addBox(-5.0F, -2.0F, -4.0F, 10.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -12.0F));
        PartDefinition p3 = p2.addOrReplaceChild("lobe_left", CubeListBuilder.create()
                .texOffs(68, 86).addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(-3.0F, 1.0F, -4.0F));
        PartDefinition p4 = p2.addOrReplaceChild("lobe_right", CubeListBuilder.create()
                .texOffs(78, 86).addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 3.0F), PartPose.offset(3.0F, 1.0F, -4.0F));
        PartDefinition p5 = p1.addOrReplaceChild("wing_left", CubeListBuilder.create()
                .texOffs(0, 29).addBox(-12.0F, -2.0F, -10.0F, 12.0F, 3.0F, 20.0F), PartPose.offset(-6.0F, 0.0F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("wing_left_tip", CubeListBuilder.create()
                .texOffs(0, 71).addBox(-10.0F, -1.5F, -6.0F, 10.0F, 2.0F, 13.0F)
                .texOffs(28, 86).addBox(-14.0F, -1.0F, -2.0F, 4.0F, 1.0F, 6.0F), PartPose.offset(-12.0F, 0.0F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("wing_right", CubeListBuilder.create()
                .texOffs(64, 29).addBox(0.0F, -2.0F, -10.0F, 12.0F, 3.0F, 20.0F), PartPose.offset(6.0F, 0.0F, 0.0F));
        PartDefinition p8 = p7.addOrReplaceChild("wing_right_tip", CubeListBuilder.create()
                .texOffs(46, 71).addBox(0.0F, -1.5F, -6.0F, 10.0F, 2.0F, 13.0F)
                .texOffs(48, 86).addBox(10.0F, -1.0F, -2.0F, 4.0F, 1.0F, 6.0F), PartPose.offset(12.0F, 0.0F, 0.0F));
        PartDefinition p9 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(92, 71).addBox(-2.0F, -1.0F, 0.0F, 4.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 12.0F));
        PartDefinition p10 = p9.addOrReplaceChild("tail_end", CubeListBuilder.create()
                .texOffs(0, 52).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 18.0F)
                .texOffs(88, 86).addBox(-1.0F, -1.0F, 17.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 8.0F, -0.1396F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    static LayerDefinition barkLarva() {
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
        PartDefinition p3 = p2.addOrReplaceChild("leg_1_left_lower", CubeListBuilder.create()
                .texOffs(26, 32).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p4 = p1.addOrReplaceChild("leg_1_right", CubeListBuilder.create()
                .texOffs(8, 36).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.5F, 2.0F, 0.0F, 0.0F, 0.4363F));
        PartDefinition p5 = p4.addOrReplaceChild("leg_1_right_lower", CubeListBuilder.create()
                .texOffs(30, 32).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6981F));
        PartDefinition p6 = p1.addOrReplaceChild("segment_2", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-4.0F, -3.0F, 0.0F, 8.0F, 6.0F, 4.0F)
                .texOffs(54, 11).addBox(-5.0F, -4.0F, -0.5F, 10.0F, 2.0F, 4.0F)
                .texOffs(20, 26).addBox(-3.5F, -2.5F, -0.5F, 7.0F, 5.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, -0.5F, 4.0F));
        PartDefinition p7 = p6.addOrReplaceChild("leg_2_left", CubeListBuilder.create()
                .texOffs(16, 36).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, 2.0F, 2.0F, 0.0F, 0.0F, -0.4363F));
        PartDefinition p8 = p7.addOrReplaceChild("leg_2_left_lower", CubeListBuilder.create()
                .texOffs(34, 32).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p9 = p6.addOrReplaceChild("leg_2_right", CubeListBuilder.create()
                .texOffs(24, 36).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(4.0F, 2.0F, 2.0F, 0.0F, 0.0F, 0.4363F));
        PartDefinition p10 = p9.addOrReplaceChild("leg_2_right_lower", CubeListBuilder.create()
                .texOffs(38, 32).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6981F));
        PartDefinition p11 = p6.addOrReplaceChild("segment_3", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-4.0F, -3.0F, 0.0F, 8.0F, 6.0F, 4.0F)
                .texOffs(82, 11).addBox(-5.0F, -4.0F, -0.5F, 10.0F, 2.0F, 4.0F)
                .texOffs(100, 32).addBox(-0.5F, -6.0F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(104, 32).addBox(4.0F, -5.0F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(108, 32).addBox(-5.0F, -5.0F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(36, 26).addBox(-3.5F, -2.5F, -0.5F, 7.0F, 5.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, -0.0F, 4.0F));
        PartDefinition p12 = p11.addOrReplaceChild("leg_3_left", CubeListBuilder.create()
                .texOffs(32, 36).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, 2.0F, 2.0F, 0.0F, 0.0F, -0.4363F));
        PartDefinition p13 = p12.addOrReplaceChild("leg_3_left_lower", CubeListBuilder.create()
                .texOffs(42, 32).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p14 = p11.addOrReplaceChild("leg_3_right", CubeListBuilder.create()
                .texOffs(40, 36).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(4.0F, 2.0F, 2.0F, 0.0F, 0.0F, 0.4363F));
        PartDefinition p15 = p14.addOrReplaceChild("leg_3_right_lower", CubeListBuilder.create()
                .texOffs(46, 32).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6981F));
        PartDefinition p16 = p11.addOrReplaceChild("segment_4", CubeListBuilder.create()
                .texOffs(94, 0).addBox(-3.5F, -2.5F, 0.0F, 7.0F, 5.0F, 4.0F)
                .texOffs(26, 20).addBox(-4.5F, -3.5F, -0.5F, 9.0F, 2.0F, 4.0F)
                .texOffs(84, 26).addBox(-3.0F, -2.0F, -0.5F, 6.0F, 4.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, 0.5F, 4.0F));
        PartDefinition p17 = p16.addOrReplaceChild("leg_4_left", CubeListBuilder.create()
                .texOffs(48, 36).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-3.5F, 1.5F, 2.0F, 0.0F, 0.0F, -0.4363F));
        PartDefinition p18 = p17.addOrReplaceChild("leg_4_left_lower", CubeListBuilder.create()
                .texOffs(50, 32).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p19 = p16.addOrReplaceChild("leg_4_right", CubeListBuilder.create()
                .texOffs(56, 36).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(3.5F, 1.5F, 2.0F, 0.0F, 0.0F, 0.4363F));
        PartDefinition p20 = p19.addOrReplaceChild("leg_4_right_lower", CubeListBuilder.create()
                .texOffs(54, 32).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6981F));
        PartDefinition p21 = p16.addOrReplaceChild("segment_5", CubeListBuilder.create()
                .texOffs(0, 11).addBox(-3.0F, -2.5F, 0.0F, 6.0F, 5.0F, 4.0F)
                .texOffs(52, 20).addBox(-4.0F, -3.5F, -0.5F, 8.0F, 2.0F, 4.0F)
                .texOffs(112, 32).addBox(-0.5F, -5.5F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(116, 32).addBox(3.0F, -4.5F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(120, 32).addBox(-4.0F, -4.5F, 1.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(98, 26).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, -0.0F, 4.0F));
        PartDefinition p22 = p21.addOrReplaceChild("leg_5_left", CubeListBuilder.create()
                .texOffs(64, 36).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 1.5F, 2.0F, 0.0F, 0.0F, -0.4363F));
        PartDefinition p23 = p22.addOrReplaceChild("leg_5_left_lower", CubeListBuilder.create()
                .texOffs(58, 32).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p24 = p21.addOrReplaceChild("leg_5_right", CubeListBuilder.create()
                .texOffs(72, 36).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 1.5F, 2.0F, 0.0F, 0.0F, 0.4363F));
        PartDefinition p25 = p24.addOrReplaceChild("leg_5_right_lower", CubeListBuilder.create()
                .texOffs(62, 32).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6981F));
        PartDefinition p26 = p21.addOrReplaceChild("segment_6", CubeListBuilder.create()
                .texOffs(20, 11).addBox(-2.5F, -2.0F, 0.0F, 5.0F, 4.0F, 4.0F)
                .texOffs(100, 20).addBox(-3.5F, -3.0F, -0.5F, 7.0F, 2.0F, 4.0F)
                .texOffs(0, 32).addBox(-2.0F, -1.5F, -0.5F, 4.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, 0.5F, 4.0F));
        PartDefinition p27 = p26.addOrReplaceChild("leg_6_left", CubeListBuilder.create()
                .texOffs(80, 36).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, 1.0F, 2.0F, 0.0F, 0.0F, -0.4363F));
        PartDefinition p28 = p27.addOrReplaceChild("leg_6_left_lower", CubeListBuilder.create()
                .texOffs(66, 32).addBox(0.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p29 = p26.addOrReplaceChild("leg_6_right", CubeListBuilder.create()
                .texOffs(88, 36).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(2.5F, 1.0F, 2.0F, 0.0F, 0.0F, 0.4363F));
        PartDefinition p30 = p29.addOrReplaceChild("leg_6_right_lower", CubeListBuilder.create()
                .texOffs(70, 32).addBox(-1.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6981F));
        PartDefinition p31 = p26.addOrReplaceChild("segment_7", CubeListBuilder.create()
                .texOffs(38, 11).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(0, 26).addBox(-3.0F, -2.5F, -0.5F, 6.0F, 2.0F, 4.0F)
                .texOffs(74, 32).addBox(-1.5F, -1.0F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F))
                .texOffs(110, 26).addBox(-1.0F, -1.0F, 4.0F, 2.0F, 2.0F, 3.0F)
                .texOffs(82, 32).addBox(-0.5F, -0.5F, 7.0F, 1.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 0.5F, 4.0F));
        PartDefinition p32 = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -3.0F, -5.0F, 7.0F, 6.0F, 5.0F)
                .texOffs(76, 20).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 19.0F, -12.0F));
        PartDefinition p33 = p32.addOrReplaceChild("antenna_left", CubeListBuilder.create()
                .texOffs(76, 26).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(96, 36).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-1.5F, -3.0F, -3.0F, 0.6981F, 0.0F, -0.4363F));
        PartDefinition p34 = p32.addOrReplaceChild("mandible_left", CubeListBuilder.create()
                .texOffs(52, 26).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(-2.5F, 2.0F, -5.0F, 0.0F, -0.5236F, 0.0F));
        PartDefinition p35 = p34.addOrReplaceChild("mandible_left_tip", CubeListBuilder.create()
                .texOffs(10, 32).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-0.0F, 0.0F, -4.0F, 0.0F, 1.2217F, 0.0F));
        PartDefinition p36 = p32.addOrReplaceChild("antenna_right", CubeListBuilder.create()
                .texOffs(80, 26).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(100, 36).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(1.5F, -3.0F, -3.0F, 0.6981F, 0.0F, 0.4363F));
        PartDefinition p37 = p32.addOrReplaceChild("mandible_right", CubeListBuilder.create()
                .texOffs(64, 26).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(2.5F, 2.0F, -5.0F, 0.0F, 0.5236F, 0.0F));
        PartDefinition p38 = p37.addOrReplaceChild("mandible_right_tip", CubeListBuilder.create()
                .texOffs(18, 32).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-0.0F, 0.0F, -4.0F, 0.0F, -1.2217F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition petrifiedSentinel() {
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
        PartDefinition p2 = p1.addOrReplaceChild("crystal_cluster_1_1", CubeListBuilder.create()
                .texOffs(0, 51).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offset(1.5F, -6.0F, -6.5F));
        PartDefinition p3 = p1.addOrReplaceChild("crystal_cluster_1_2", CubeListBuilder.create()
                .texOffs(62, 71).addBox(0.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(1.5F, -6.0F, -6.5F, -0.4363F, 0.0F, -0.3491F));
        PartDefinition p4 = p1.addOrReplaceChild("crystal_cluster_1_3", CubeListBuilder.create()
                .texOffs(66, 71).addBox(0.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(1.5F, -6.0F, -6.5F, 0.3491F, 0.0F, 0.4363F));
        PartDefinition p5 = p1.addOrReplaceChild("crystal_cluster_2_1", CubeListBuilder.create()
                .texOffs(8, 51).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offset(-2.5F, -6.0F, 1.5F));
        PartDefinition p6 = p1.addOrReplaceChild("crystal_cluster_2_2", CubeListBuilder.create()
                .texOffs(70, 71).addBox(0.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, -6.0F, 1.5F, -0.4363F, 0.0F, -0.3491F));
        PartDefinition p7 = p1.addOrReplaceChild("crystal_cluster_2_3", CubeListBuilder.create()
                .texOffs(74, 71).addBox(0.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, -6.0F, 1.5F, 0.3491F, 0.0F, 0.4363F));
        PartDefinition p8 = p1.addOrReplaceChild("crystal_cluster_3_1", CubeListBuilder.create()
                .texOffs(16, 51).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offset(0.5F, -6.0F, 9.5F));
        PartDefinition p9 = p1.addOrReplaceChild("crystal_cluster_3_2", CubeListBuilder.create()
                .texOffs(78, 71).addBox(0.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.5F, -6.0F, 9.5F, -0.4363F, 0.0F, -0.3491F));
        PartDefinition p10 = p1.addOrReplaceChild("crystal_cluster_3_3", CubeListBuilder.create()
                .texOffs(82, 71).addBox(0.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.5F, -6.0F, 9.5F, 0.3491F, 0.0F, 0.4363F));
        PartDefinition p11 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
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
        PartDefinition p14 = p13.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(64, 39).addBox(-2.0F, -0.5F, -8.0F, 4.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 3.0F, -2.0F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p15 = p13.addOrReplaceChild("ear_left", CubeListBuilder.create()
                .texOffs(86, 71).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, -2.0F, 0.0F, 0.0F, 0.0F, -0.8727F));
        PartDefinition p16 = p13.addOrReplaceChild("antler_left", CubeListBuilder.create()
                .texOffs(86, 39).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F)
                .texOffs(34, 22).addBox(-0.5F, -22.0F, -0.5F, 1.0F, 15.0F, 1.0F)
                .texOffs(114, 71).addBox(-1.0F, -23.0F, -1.0F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-2.0F, -3.0F, -2.0F, 0.3142F, 0.0F, -0.4887F));
        PartDefinition p17 = p16.addOrReplaceChild("antler_left_tine", CubeListBuilder.create()
                .texOffs(24, 51).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.3491F, 0.0F, -1.0472F));
        PartDefinition p18 = p16.addOrReplaceChild("antler_left_tine_2", CubeListBuilder.create()
                .texOffs(102, 39).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.2618F, 0.0F, -0.7854F));
        PartDefinition p19 = p16.addOrReplaceChild("antler_left_tine_3", CubeListBuilder.create()
                .texOffs(120, 51).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.2618F, 0.0F, -0.9599F));
        PartDefinition p20 = p16.addOrReplaceChild("antler_left_tine_4", CubeListBuilder.create()
                .texOffs(10, 71).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -16.0F, 0.0F, -0.1745F, 0.0F, -0.6981F));
        PartDefinition p21 = p16.addOrReplaceChild("antler_left_tine_5", CubeListBuilder.create()
                .texOffs(14, 71).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, 0.0F, 0.0F, 0.8727F));
        PartDefinition p22 = p13.addOrReplaceChild("ear_right", CubeListBuilder.create()
                .texOffs(92, 71).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.8727F));
        PartDefinition p23 = p13.addOrReplaceChild("antler_right", CubeListBuilder.create()
                .texOffs(94, 39).addBox(-1.0F, -7.0F, -1.0F, 2.0F, 7.0F, 2.0F)
                .texOffs(38, 22).addBox(-0.5F, -22.0F, -0.5F, 1.0F, 15.0F, 1.0F)
                .texOffs(0, 77).addBox(-1.0F, -23.0F, -1.0F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(2.0F, -3.0F, -2.0F, 0.3142F, 0.0F, 0.4887F));
        PartDefinition p24 = p23.addOrReplaceChild("antler_right_tine", CubeListBuilder.create()
                .texOffs(28, 51).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.3491F, 0.0F, 1.0472F));
        PartDefinition p25 = p23.addOrReplaceChild("antler_right_tine_2", CubeListBuilder.create()
                .texOffs(106, 39).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.2618F, 0.0F, 0.7854F));
        PartDefinition p26 = p23.addOrReplaceChild("antler_right_tine_3", CubeListBuilder.create()
                .texOffs(124, 51).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -12.0F, 0.0F, 0.2618F, 0.0F, 0.9599F));
        PartDefinition p27 = p23.addOrReplaceChild("antler_right_tine_4", CubeListBuilder.create()
                .texOffs(18, 71).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -16.0F, 0.0F, -0.1745F, 0.0F, 0.6981F));
        PartDefinition p28 = p23.addOrReplaceChild("antler_right_tine_5", CubeListBuilder.create()
                .texOffs(22, 71).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, 0.0F, 0.0F, -0.8727F));
        PartDefinition p29 = root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(74, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F), PartPose.offset(-4.0F, 4.0F, -7.0F));
        PartDefinition p30 = p29.addOrReplaceChild("leg_front_left_lower", CubeListBuilder.create()
                .texOffs(16, 39).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(56, 51).addBox(-2.0F, 9.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(56, 65).addBox(-1.75F, -1.0F, -2.25F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition p31 = root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(90, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F), PartPose.offset(4.0F, 4.0F, -7.0F));
        PartDefinition p32 = p31.addOrReplaceChild("leg_front_right_lower", CubeListBuilder.create()
                .texOffs(28, 39).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(72, 51).addBox(-2.0F, 9.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(72, 65).addBox(-1.75F, -1.0F, -2.25F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition p33 = root.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(106, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F), PartPose.offset(-4.0F, 4.0F, 12.0F));
        PartDefinition p34 = p33.addOrReplaceChild("leg_back_left_lower", CubeListBuilder.create()
                .texOffs(40, 39).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(88, 51).addBox(-2.0F, 9.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(88, 65).addBox(-1.75F, -1.0F, -2.25F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        PartDefinition p35 = root.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(0, 39).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F), PartPose.offset(4.0F, 4.0F, 12.0F));
        PartDefinition p36 = p35.addOrReplaceChild("leg_back_right_lower", CubeListBuilder.create()
                .texOffs(52, 39).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(104, 51).addBox(-2.0F, 9.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                .texOffs(104, 65).addBox(-1.75F, -1.0F, -2.25F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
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
                .texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("core_spike_1", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-2.0F, -10.0F, -2.0F, 4.0F, 10.0F, 4.0F)
                .texOffs(36, 29).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p1.addOrReplaceChild("core_spike_2", CubeListBuilder.create()
                .texOffs(28, 16).addBox(-1.5F, -9.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(40, 29).addBox(-0.5F, -11.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));
        PartDefinition p4 = p1.addOrReplaceChild("core_spike_3", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.0F, -9.0F, -2.0F, 4.0F, 9.0F, 4.0F)
                .texOffs(44, 29).addBox(-0.5F, -11.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 1.5708F, 0.0F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("core_spike_4", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-1.5F, -10.0F, -1.5F, 3.0F, 10.0F, 3.0F)
                .texOffs(48, 29).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7854F, -0.7854F, 0.0F));
        PartDefinition p6 = p1.addOrReplaceChild("core_spike_5", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-1.5F, -9.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(52, 29).addBox(-0.5F, -11.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.7854F, -3.4907F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("core_spike_6", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-2.0F, -10.0F, -2.0F, 4.0F, 10.0F, 4.0F)
                .texOffs(56, 29).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.7854F, -2.0944F, 0.0F));
        PartDefinition p8 = p1.addOrReplaceChild("core_spike_7", CubeListBuilder.create()
                .texOffs(52, 16).addBox(-1.5F, -9.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(60, 29).addBox(-0.5F, -11.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.6981F, -5.236F, 0.0F));
        PartDefinition p9 = p1.addOrReplaceChild("core_spike_8", CubeListBuilder.create()
                .texOffs(12, 29).addBox(-1.5F, -8.0F, -1.5F, 3.0F, 8.0F, 3.0F)
                .texOffs(0, 41).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -3.1416F, 0.0F, 0.0F));
        PartDefinition p10 = p1.addOrReplaceChild("core_spike_9", CubeListBuilder.create()
                .texOffs(24, 29).addBox(-1.5F, -8.0F, -1.5F, 3.0F, 8.0F, 3.0F)
                .texOffs(4, 41).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.5236F, -4.5379F, 0.0F));
        PartDefinition p11 = p1.addOrReplaceChild("core_spike_10", CubeListBuilder.create()
                .texOffs(0, 29).addBox(-1.5F, -9.0F, -1.5F, 3.0F, 9.0F, 3.0F)
                .texOffs(8, 41).addBox(-0.5F, -11.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3491F, -0.6981F, 0.0F));
        PartDefinition p12 = root.addOrReplaceChild("ring_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, -0.3491F, 0.0F, 0.0F));
        PartDefinition p13 = p12.addOrReplaceChild("ring_1_shard_1", CubeListBuilder.create()
                .texOffs(24, 44).addBox(-2.0F, -1.0F, -13.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(0, 48).addBox(-4.0F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.1908F));
        PartDefinition p14 = p12.addOrReplaceChild("ring_1_shard_2", CubeListBuilder.create()
                .texOffs(12, 41).addBox(-2.5F, -1.0F, -13.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(6, 48).addBox(-4.5F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.6981F, -0.2609F));
        PartDefinition p15 = p12.addOrReplaceChild("ring_1_shard_3", CubeListBuilder.create()
                .texOffs(30, 46).addBox(-1.5F, -1.0F, -13.0F, 3.0F, 1.0F, 1.0F)
                .texOffs(12, 48).addBox(-3.5F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.3963F, -0.3185F));
        PartDefinition p16 = p12.addOrReplaceChild("ring_1_shard_4", CubeListBuilder.create()
                .texOffs(24, 41).addBox(-2.5F, -1.0F, -13.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(18, 48).addBox(-4.5F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.0944F, -0.1763F));
        PartDefinition p17 = p12.addOrReplaceChild("ring_1_shard_5", CubeListBuilder.create()
                .texOffs(36, 41).addBox(-2.5F, -1.0F, -13.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(24, 48).addBox(-4.5F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.7925F, -0.2029F));
        PartDefinition p18 = p12.addOrReplaceChild("ring_1_shard_6", CubeListBuilder.create()
                .texOffs(34, 44).addBox(-2.0F, -1.0F, -13.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(30, 48).addBox(-4.0F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.4907F, -0.3279F));
        PartDefinition p19 = p12.addOrReplaceChild("ring_1_shard_7", CubeListBuilder.create()
                .texOffs(44, 44).addBox(-2.0F, -1.0F, -13.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(36, 48).addBox(-4.0F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.1888F, -0.0327F));
        PartDefinition p20 = p12.addOrReplaceChild("ring_1_shard_8", CubeListBuilder.create()
                .texOffs(54, 44).addBox(-2.0F, -1.0F, -13.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(42, 48).addBox(-4.0F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.8869F, 0.0511F));
        PartDefinition p21 = p12.addOrReplaceChild("ring_1_shard_9", CubeListBuilder.create()
                .texOffs(38, 46).addBox(-1.5F, -1.0F, -13.0F, 3.0F, 1.0F, 1.0F)
                .texOffs(48, 48).addBox(-3.5F, -1.0F, -13.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.5851F, -0.2865F));
        PartDefinition p22 = root.addOrReplaceChild("ring_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.6109F, 0.0F, 0.5236F));
        PartDefinition p23 = p22.addOrReplaceChild("ring_2_shard_1", CubeListBuilder.create()
                .texOffs(48, 41).addBox(-2.5F, -1.0F, -17.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(54, 48).addBox(-4.5F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.3491F, 0.1808F));
        PartDefinition p24 = p22.addOrReplaceChild("ring_2_shard_2", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-2.0F, -1.0F, -17.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(0, 50).addBox(-4.0F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.1345F, -0.1628F));
        PartDefinition p25 = p22.addOrReplaceChild("ring_2_shard_3", CubeListBuilder.create()
                .texOffs(10, 46).addBox(-2.0F, -1.0F, -17.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(6, 50).addBox(-4.0F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.9199F, -0.0179F));
        PartDefinition p26 = p22.addOrReplaceChild("ring_2_shard_4", CubeListBuilder.create()
                .texOffs(0, 44).addBox(-2.5F, -1.0F, -17.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(12, 50).addBox(-4.5F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.7053F, 0.1578F));
        PartDefinition p27 = p22.addOrReplaceChild("ring_2_shard_5", CubeListBuilder.create()
                .texOffs(46, 46).addBox(-1.5F, -1.0F, -17.0F, 3.0F, 1.0F, 1.0F)
                .texOffs(18, 50).addBox(-3.5F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.4907F, -0.1687F));
        PartDefinition p28 = p22.addOrReplaceChild("ring_2_shard_6", CubeListBuilder.create()
                .texOffs(20, 46).addBox(-2.0F, -1.0F, -17.0F, 4.0F, 1.0F, 1.0F)
                .texOffs(24, 50).addBox(-4.0F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.2761F, -0.0793F));
        PartDefinition p29 = p22.addOrReplaceChild("ring_2_shard_7", CubeListBuilder.create()
                .texOffs(54, 46).addBox(-1.5F, -1.0F, -17.0F, 3.0F, 1.0F, 1.0F)
                .texOffs(30, 50).addBox(-3.5F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.0615F, -0.2739F));
        PartDefinition p30 = p22.addOrReplaceChild("ring_2_shard_8", CubeListBuilder.create()
                .texOffs(12, 44).addBox(-2.5F, -1.0F, -17.0F, 5.0F, 1.0F, 1.0F)
                .texOffs(36, 50).addBox(-4.5F, -1.0F, -17.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.8469F, -0.1128F));
        return LayerDefinition.create(mesh, 64, 64);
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
        PartDefinition p1 = root.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 6.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(28, 41).addBox(-2.0F, 4.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(56, 31).addBox(-3.0F, 2.0F, -3.0F, 6.0F, 2.0F, 6.0F)
                .texOffs(88, 17).addBox(-4.0F, -2.0F, -4.0F, 8.0F, 4.0F, 8.0F)
                .texOffs(80, 31).addBox(-3.0F, -4.0F, -3.0F, 6.0F, 2.0F, 6.0F)
                .texOffs(44, 41).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 2.0F, 4.0F)
                .texOffs(40, 48).addBox(-1.0F, -2.0F, -4.5F, 2.0F, 4.0F, 1.0F)
                .texOffs(60, 41).addBox(-1.0F, -10.0F, -1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(68, 41).addBox(-1.0F, 6.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p1.addOrReplaceChild("petal_north_axis", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("petal_north", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -14.0F, -3.0F, 10.0F, 14.0F, 3.0F)
                .texOffs(80, 41).addBox(-4.0F, -17.0F, -2.5F, 8.0F, 3.0F, 2.0F)
                .texOffs(78, 48).addBox(1.0F, -20.0F, -2.0F, 2.0F, 3.0F, 1.0F)
                .texOffs(46, 48).addBox(-3.0F, -20.0F, -2.0F, 2.0F, 4.0F, 1.0F)
                .texOffs(120, 17).addBox(4.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F)
                .texOffs(0, 31).addBox(-6.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 9.0F, -5.0F, 0.4887F, 0.0F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("petal_east_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.5708F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("petal_east", CubeListBuilder.create()
                .texOffs(26, 0).addBox(-5.0F, -14.0F, -3.0F, 10.0F, 14.0F, 3.0F)
                .texOffs(100, 41).addBox(-4.0F, -17.0F, -2.5F, 8.0F, 3.0F, 2.0F)
                .texOffs(84, 48).addBox(1.0F, -20.0F, -2.0F, 2.0F, 3.0F, 1.0F)
                .texOffs(52, 48).addBox(-3.0F, -20.0F, -2.0F, 2.0F, 4.0F, 1.0F)
                .texOffs(8, 31).addBox(4.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F)
                .texOffs(16, 31).addBox(-6.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 9.0F, -5.0F, 0.4887F, 0.0F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("petal_south_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F, 0.0F));
        PartDefinition p8 = p7.addOrReplaceChild("petal_south", CubeListBuilder.create()
                .texOffs(52, 0).addBox(-5.0F, -14.0F, -3.0F, 10.0F, 14.0F, 3.0F)
                .texOffs(0, 48).addBox(-4.0F, -17.0F, -2.5F, 8.0F, 3.0F, 2.0F)
                .texOffs(90, 48).addBox(1.0F, -20.0F, -2.0F, 2.0F, 3.0F, 1.0F)
                .texOffs(58, 48).addBox(-3.0F, -20.0F, -2.0F, 2.0F, 4.0F, 1.0F)
                .texOffs(24, 31).addBox(4.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F)
                .texOffs(32, 31).addBox(-6.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 9.0F, -5.0F, 0.4887F, 0.0F, 0.0F));
        PartDefinition p9 = p1.addOrReplaceChild("petal_west_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.7124F, 0.0F));
        PartDefinition p10 = p9.addOrReplaceChild("petal_west", CubeListBuilder.create()
                .texOffs(78, 0).addBox(-5.0F, -14.0F, -3.0F, 10.0F, 14.0F, 3.0F)
                .texOffs(20, 48).addBox(-4.0F, -17.0F, -2.5F, 8.0F, 3.0F, 2.0F)
                .texOffs(96, 48).addBox(1.0F, -20.0F, -2.0F, 2.0F, 3.0F, 1.0F)
                .texOffs(64, 48).addBox(-3.0F, -20.0F, -2.0F, 2.0F, 4.0F, 1.0F)
                .texOffs(40, 31).addBox(4.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F)
                .texOffs(48, 31).addBox(-6.0F, -10.0F, -4.0F, 2.0F, 8.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 9.0F, -5.0F, 0.4887F, 0.0F, 0.0F));
        PartDefinition p11 = p1.addOrReplaceChild("base", CubeListBuilder.create()
                .texOffs(0, 41).addBox(-3.0F, 3.0F, -3.0F, 6.0F, 1.0F, 6.0F)
                .texOffs(48, 17).addBox(-5.0F, 1.0F, -5.0F, 10.0F, 2.0F, 10.0F)
                .texOffs(0, 17).addBox(-6.0F, -1.0F, -6.0F, 12.0F, 2.0F, 12.0F)
                .texOffs(76, 41).addBox(3.5F, 4.0F, -4.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(70, 48).addBox(-3.5F, 4.0F, -3.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(24, 41).addBox(2.5F, 4.0F, 2.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(74, 48).addBox(-3.5F, 4.0F, 2.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(104, 31).addBox(-0.5F, 4.0F, -0.5F, 1.0F, 7.0F, 1.0F), PartPose.offset(0.0F, 9.0F, 0.0F));
        PartDefinition p12 = p1.addOrReplaceChild("orbit", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.2094F, 0.0F, 0.1396F));
        PartDefinition p13 = p12.addOrReplaceChild("orbit_shard_1", CubeListBuilder.create()
                .texOffs(102, 48).addBox(-0.5F, -2.0F, -15.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(8, 53).addBox(-1.0F, 1.0F, -15.5F, 2.0F, 1.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p14 = p12.addOrReplaceChild("orbit_shard_2", CubeListBuilder.create()
                .texOffs(106, 48).addBox(-0.5F, -3.0F, -15.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.7854F, 0.0F));
        PartDefinition p15 = p12.addOrReplaceChild("orbit_shard_3", CubeListBuilder.create()
                .texOffs(110, 48).addBox(-0.5F, -2.0F, -15.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.5708F, 0.0F));
        PartDefinition p16 = p12.addOrReplaceChild("orbit_shard_4", CubeListBuilder.create()
                .texOffs(114, 48).addBox(-0.5F, -3.0F, -15.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(16, 53).addBox(-1.0F, 1.0F, -15.5F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.3562F, 0.0F));
        PartDefinition p17 = p12.addOrReplaceChild("orbit_shard_5", CubeListBuilder.create()
                .texOffs(118, 48).addBox(-0.5F, -2.0F, -15.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F, 0.0F));
        PartDefinition p18 = p12.addOrReplaceChild("orbit_shard_6", CubeListBuilder.create()
                .texOffs(122, 48).addBox(-0.5F, -3.0F, -15.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.927F, 0.0F));
        PartDefinition p19 = p12.addOrReplaceChild("orbit_shard_7", CubeListBuilder.create()
                .texOffs(0, 53).addBox(-0.5F, -2.0F, -15.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(24, 53).addBox(-1.0F, 1.0F, -15.5F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.7124F, 0.0F));
        PartDefinition p20 = p12.addOrReplaceChild("orbit_shard_8", CubeListBuilder.create()
                .texOffs(4, 53).addBox(-0.5F, -3.0F, -15.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.4978F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition abyssProwler() {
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
        PartDefinition p2 = p1.addOrReplaceChild("spine_1", CubeListBuilder.create()
                .texOffs(0, 114).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -5.0F, -9.5F, -0.6109F, 0.0F, 0.0F));
        PartDefinition p3 = p1.addOrReplaceChild("spine_2", CubeListBuilder.create()
                .texOffs(16, 108).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -5.0F, -6.5F, -0.6109F, 0.0F, 0.0F));
        PartDefinition p4 = p1.addOrReplaceChild("spine_3", CubeListBuilder.create()
                .texOffs(32, 108).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -5.0F, -3.5F, -0.6109F, 0.0F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("spine_4", CubeListBuilder.create()
                .texOffs(4, 114).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -4.0F, -0.5F, -0.6109F, 0.0F, 0.0F));
        PartDefinition p6 = p1.addOrReplaceChild("spine_5", CubeListBuilder.create()
                .texOffs(36, 108).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -4.0F, 2.5F, -0.6109F, 0.0F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("spine_6", CubeListBuilder.create()
                .texOffs(8, 114).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -4.0F, 5.5F, -0.6109F, 0.0F, 0.0F));
        PartDefinition p8 = p1.addOrReplaceChild("spine_7", CubeListBuilder.create()
                .texOffs(12, 114).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -4.0F, 8.5F, -0.6109F, 0.0F, 0.0F));
        PartDefinition p9 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(44, 62).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -1.0F, 13.0F, 0.2618F, 0.0F, 0.0F));
        PartDefinition p10 = p9.addOrReplaceChild("tail_2", CubeListBuilder.create()
                .texOffs(0, 73).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, 0.1396F, 0.0F, 0.0F));
        PartDefinition p11 = p10.addOrReplaceChild("tail_3", CubeListBuilder.create()
                .texOffs(0, 83).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, -0.3142F, 0.0F, 0.0F));
        PartDefinition p12 = p11.addOrReplaceChild("tail_4", CubeListBuilder.create()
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
        PartDefinition p15 = p14.addOrReplaceChild("ear_left", CubeListBuilder.create()
                .texOffs(20, 108).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(-3.0F, -3.0F, -1.0F, -0.6981F, 0.0F, -0.1745F));
        PartDefinition p16 = p14.addOrReplaceChild("ear_right", CubeListBuilder.create()
                .texOffs(26, 108).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(3.0F, -3.0F, -1.0F, -0.6981F, 0.0F, 0.1745F));
        PartDefinition p17 = p14.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(18, 62).addBox(-2.5F, 0.0F, -8.0F, 5.0F, 2.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 3.0F, -1.0F, -0.3142F, 0.0F, 0.0F));
        PartDefinition p18 = root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(20, 73).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F), PartPose.offset(-3.5F, 10.0F, -9.0F));
        PartDefinition p19 = p18.addOrReplaceChild("leg_front_left_lower", CubeListBuilder.create()
                .texOffs(18, 83).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F)
                .texOffs(44, 92).addBox(-2.0F, 6.0F, -3.0F, 4.0F, 2.0F, 5.0F)
                .texOffs(32, 114).addBox(1.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(36, 114).addBox(-0.5F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(40, 114).addBox(-2.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F), PartPose.offset(-0.0F, 6.0F, 0.0F));
        PartDefinition p20 = root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(36, 73).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F), PartPose.offset(3.5F, 10.0F, -9.0F));
        PartDefinition p21 = p20.addOrReplaceChild("leg_front_right_lower", CubeListBuilder.create()
                .texOffs(30, 83).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F)
                .texOffs(0, 101).addBox(-2.0F, 6.0F, -3.0F, 4.0F, 2.0F, 5.0F)
                .texOffs(44, 114).addBox(1.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(48, 114).addBox(-0.5F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(52, 114).addBox(-2.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F), PartPose.offset(-0.0F, 6.0F, 0.0F));
        PartDefinition p22 = root.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(44, 51).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 6.0F, 5.0F), PartPose.offsetAndRotation(-3.5F, 10.0F, 9.5F, -0.2618F, 0.0F, 0.0F));
        PartDefinition p23 = p22.addOrReplaceChild("leg_back_left_lower", CubeListBuilder.create()
                .texOffs(42, 83).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F)
                .texOffs(18, 101).addBox(-2.0F, 6.0F, -3.0F, 4.0F, 2.0F, 5.0F)
                .texOffs(56, 114).addBox(1.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(60, 114).addBox(-0.5F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(0, 118).addBox(-2.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-0.0F, 6.0F, 0.0F, 0.4189F, 0.0F, 0.0F));
        PartDefinition p24 = root.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(0, 62).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 6.0F, 5.0F), PartPose.offsetAndRotation(3.5F, 10.0F, 9.5F, -0.2618F, 0.0F, 0.0F));
        PartDefinition p25 = p24.addOrReplaceChild("leg_back_right_lower", CubeListBuilder.create()
                .texOffs(0, 92).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F)
                .texOffs(36, 101).addBox(-2.0F, 6.0F, -3.0F, 4.0F, 2.0F, 5.0F)
                .texOffs(4, 118).addBox(1.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(8, 118).addBox(-0.5F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(12, 118).addBox(-2.0F, 7.0F, -4.0F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-0.0F, 6.0F, 0.0F, 0.4189F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 128);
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
                .texOffs(0, 53).addBox(-8.0F, 22.0F, -8.0F, 16.0F, 6.0F, 16.0F)
                .texOffs(64, 53).addBox(-7.0F, 14.0F, -7.0F, 14.0F, 8.0F, 14.0F)
                .texOffs(140, 53).addBox(-6.0F, 6.0F, -6.0F, 12.0F, 8.0F, 12.0F)
                .texOffs(208, 53).addBox(-5.0F, -2.0F, -5.0F, 10.0F, 8.0F, 10.0F), PartPose.offset(0.0F, -6.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("skirt_plate_1_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.3927F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("skirt_plate_1", CubeListBuilder.create()
                .texOffs(4, 0).addBox(-4.5F, 0.0F, -2.0F, 9.0F, 26.0F, 2.0F)
                .texOffs(64, 92).addBox(3.0F, 26.0F, -1.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(226, 92).addBox(0.7F, 26.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(16, 92).addBox(-1.6F, 26.0F, -1.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(158, 92).addBox(-3.9F, 26.0F, -1.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.2443F, 0.0F, 0.0F));
        PartDefinition p4 = p1.addOrReplaceChild("skirt_plate_2_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.1781F, 0.0F));
        PartDefinition p5 = p4.addOrReplaceChild("skirt_plate_2", CubeListBuilder.create()
                .texOffs(26, 0).addBox(-4.5F, 0.0F, -2.0F, 9.0F, 26.0F, 2.0F)
                .texOffs(68, 92).addBox(3.0F, 26.0F, -1.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(230, 92).addBox(0.7F, 26.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(20, 92).addBox(-1.6F, 26.0F, -1.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(162, 92).addBox(-3.9F, 26.0F, -1.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.2443F, 0.0F, 0.0F));
        PartDefinition p6 = p1.addOrReplaceChild("skirt_plate_3_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.9635F, 0.0F));
        PartDefinition p7 = p6.addOrReplaceChild("skirt_plate_3", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-4.5F, 0.0F, -2.0F, 9.0F, 26.0F, 2.0F)
                .texOffs(72, 92).addBox(3.0F, 26.0F, -1.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(234, 92).addBox(0.7F, 26.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(24, 92).addBox(-1.6F, 26.0F, -1.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(166, 92).addBox(-3.9F, 26.0F, -1.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.2443F, 0.0F, 0.0F));
        PartDefinition p8 = p1.addOrReplaceChild("skirt_plate_4_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.7489F, 0.0F));
        PartDefinition p9 = p8.addOrReplaceChild("skirt_plate_4", CubeListBuilder.create()
                .texOffs(70, 0).addBox(-4.5F, 0.0F, -2.0F, 9.0F, 26.0F, 2.0F)
                .texOffs(76, 92).addBox(3.0F, 26.0F, -1.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(238, 92).addBox(0.7F, 26.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(28, 92).addBox(-1.6F, 26.0F, -1.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(170, 92).addBox(-3.9F, 26.0F, -1.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.2443F, 0.0F, 0.0F));
        PartDefinition p10 = p1.addOrReplaceChild("skirt_plate_5_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.5343F, 0.0F));
        PartDefinition p11 = p10.addOrReplaceChild("skirt_plate_5", CubeListBuilder.create()
                .texOffs(92, 0).addBox(-4.5F, 0.0F, -2.0F, 9.0F, 26.0F, 2.0F)
                .texOffs(80, 92).addBox(3.0F, 26.0F, -1.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(242, 92).addBox(0.7F, 26.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(32, 92).addBox(-1.6F, 26.0F, -1.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(174, 92).addBox(-3.9F, 26.0F, -1.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.2443F, 0.0F, 0.0F));
        PartDefinition p12 = p1.addOrReplaceChild("skirt_plate_6_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.3197F, 0.0F));
        PartDefinition p13 = p12.addOrReplaceChild("skirt_plate_6", CubeListBuilder.create()
                .texOffs(114, 0).addBox(-4.5F, 0.0F, -2.0F, 9.0F, 26.0F, 2.0F)
                .texOffs(84, 92).addBox(3.0F, 26.0F, -1.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(246, 92).addBox(0.7F, 26.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(36, 92).addBox(-1.6F, 26.0F, -1.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(178, 92).addBox(-3.9F, 26.0F, -1.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.2443F, 0.0F, 0.0F));
        PartDefinition p14 = p1.addOrReplaceChild("skirt_plate_7_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.1051F, 0.0F));
        PartDefinition p15 = p14.addOrReplaceChild("skirt_plate_7", CubeListBuilder.create()
                .texOffs(136, 0).addBox(-4.5F, 0.0F, -2.0F, 9.0F, 26.0F, 2.0F)
                .texOffs(88, 92).addBox(3.0F, 26.0F, -1.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(250, 92).addBox(0.7F, 26.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(40, 92).addBox(-1.6F, 26.0F, -1.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(182, 92).addBox(-3.9F, 26.0F, -1.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.2443F, 0.0F, 0.0F));
        PartDefinition p16 = p1.addOrReplaceChild("skirt_plate_8_axis", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.8905F, 0.0F));
        PartDefinition p17 = p16.addOrReplaceChild("skirt_plate_8", CubeListBuilder.create()
                .texOffs(158, 0).addBox(-4.5F, 0.0F, -2.0F, 9.0F, 26.0F, 2.0F)
                .texOffs(92, 92).addBox(3.0F, 26.0F, -1.5F, 1.0F, 5.0F, 1.0F)
                .texOffs(0, 100).addBox(0.7F, 26.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(44, 92).addBox(-1.6F, 26.0F, -1.5F, 1.0F, 6.0F, 1.0F)
                .texOffs(186, 92).addBox(-3.9F, 26.0F, -1.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, -0.2443F, 0.0F, 0.0F));
        PartDefinition p18 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 75).addBox(-4.5F, -3.0F, -3.0F, 9.0F, 11.0F, 6.0F)
                .texOffs(148, 92).addBox(-2.0F, 0.0F, -4.0F, 4.0F, 4.0F, 1.0F)
                .texOffs(102, 75).addBox(-6.0F, -4.0F, -3.5F, 12.0F, 3.0F, 7.0F), PartPose.offset(0.0F, -16.0F, 0.0F));
        PartDefinition p19 = p18.addOrReplaceChild("pauldron_left_1", CubeListBuilder.create()
                .texOffs(172, 75).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(-5.0F, -3.0F, -1.0F, 0.0F, 0.0F, -0.6109F));
        PartDefinition p20 = p18.addOrReplaceChild("pauldron_left_2", CubeListBuilder.create()
                .texOffs(48, 92).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(-5.0F, -3.0F, 0.0F, 0.0F, 0.0F, -1.0472F));
        PartDefinition p21 = p18.addOrReplaceChild("pauldron_left_3", CubeListBuilder.create()
                .texOffs(52, 92).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(-5.0F, -3.0F, 1.0F, 0.0F, 0.0F, -0.2618F));
        PartDefinition p22 = p18.addOrReplaceChild("pauldron_right_1", CubeListBuilder.create()
                .texOffs(176, 75).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(5.0F, -3.0F, -1.0F, 0.0F, 0.0F, 0.6109F));
        PartDefinition p23 = p18.addOrReplaceChild("pauldron_right_2", CubeListBuilder.create()
                .texOffs(56, 92).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(5.0F, -3.0F, 0.0F, 0.0F, 0.0F, 1.0472F));
        PartDefinition p24 = p18.addOrReplaceChild("pauldron_right_3", CubeListBuilder.create()
                .texOffs(60, 92).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(5.0F, -3.0F, 1.0F, 0.0F, 0.0F, 0.2618F));
        PartDefinition p25 = p18.addOrReplaceChild("collar", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -3.0F, 2.0F, 0.3142F, 0.0F, 0.0F));
        PartDefinition p26 = p25.addOrReplaceChild("collar_spike_1", CubeListBuilder.create()
                .texOffs(160, 75).addBox(-1.5F, -9.0F, -0.5F, 2.0F, 9.0F, 1.0F), PartPose.offsetAndRotation(6.5F, 0.0F, 0.5F, 0.0F, 0.0F, 0.6981F));
        PartDefinition p27 = p25.addOrReplaceChild("collar_spike_2", CubeListBuilder.create()
                .texOffs(30, 75).addBox(-0.5F, -14.0F, -0.5F, 1.0F, 14.0F, 1.0F), PartPose.offsetAndRotation(4.5F, 0.0F, 0.5F, 0.0F, 0.0F, 0.4363F));
        PartDefinition p28 = p25.addOrReplaceChild("collar_spike_3", CubeListBuilder.create()
                .texOffs(196, 53).addBox(-1.5F, -18.0F, -0.5F, 2.0F, 18.0F, 1.0F), PartPose.offsetAndRotation(2.5F, 0.0F, 0.5F, 0.0F, 0.0F, 0.2094F));
        PartDefinition p29 = p25.addOrReplaceChild("collar_spike_4", CubeListBuilder.create()
                .texOffs(120, 53).addBox(-0.5F, -21.0F, -0.5F, 1.0F, 21.0F, 1.0F), PartPose.offset(-0.0F, 0.0F, 0.5F));
        PartDefinition p30 = p25.addOrReplaceChild("collar_spike_5", CubeListBuilder.create()
                .texOffs(202, 53).addBox(-1.5F, -18.0F, -0.5F, 2.0F, 18.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, 0.0F, 0.5F, 0.0F, 0.0F, -0.2094F));
        PartDefinition p31 = p25.addOrReplaceChild("collar_spike_6", CubeListBuilder.create()
                .texOffs(34, 75).addBox(-0.5F, -14.0F, -0.5F, 1.0F, 14.0F, 1.0F), PartPose.offsetAndRotation(-4.5F, 0.0F, 0.5F, 0.0F, 0.0F, -0.4363F));
        PartDefinition p32 = p25.addOrReplaceChild("collar_spike_7", CubeListBuilder.create()
                .texOffs(166, 75).addBox(-1.5F, -9.0F, -0.5F, 2.0F, 9.0F, 1.0F), PartPose.offsetAndRotation(-6.5F, 0.0F, 0.5F, 0.0F, 0.0F, -0.6981F));
        PartDefinition p33 = p18.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(38, 75).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 8.0F, 6.0F)
                .texOffs(204, 75).addBox(-3.5F, -6.0F, -3.5F, 7.0F, 1.0F, 7.0F)
                .texOffs(190, 92).addBox(3.0F, -5.0F, -2.0F, 1.0F, 4.0F, 1.0F)
                .texOffs(194, 92).addBox(-4.0F, -5.0F, -2.0F, 1.0F, 4.0F, 1.0F), PartPose.offset(0.0F, -4.0F, 0.0F));
        PartDefinition p34 = p33.addOrReplaceChild("crown", CubeListBuilder.create(), PartPose.offset(0.0F, -8.0F, 0.0F));
        PartDefinition p35 = p34.addOrReplaceChild("crown_spike_1", CubeListBuilder.create()
                .texOffs(252, 75).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(2.5F, 0.0F, 0.0F, 0.1396F, 0.0F, 0.384F));
        PartDefinition p36 = p34.addOrReplaceChild("crown_spike_2", CubeListBuilder.create()
                .texOffs(94, 75).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(1.0F, 0.0F, 0.0F, 0.1396F, 0.0F, 0.1745F));
        PartDefinition p37 = p34.addOrReplaceChild("crown_spike_3", CubeListBuilder.create()
                .texOffs(248, 53).addBox(-0.5F, -17.0F, -0.5F, 1.0F, 17.0F, 1.0F), PartPose.offsetAndRotation(-0.0F, 0.0F, 0.0F, 0.1396F, 0.0F, 0.0F));
        PartDefinition p38 = p34.addOrReplaceChild("crown_spike_4", CubeListBuilder.create()
                .texOffs(98, 75).addBox(-0.5F, -12.0F, -0.5F, 1.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(-1.0F, 0.0F, 0.0F, 0.1396F, 0.0F, -0.1745F));
        PartDefinition p39 = p34.addOrReplaceChild("crown_spike_5", CubeListBuilder.create()
                .texOffs(0, 92).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 7.0F, 1.0F), PartPose.offsetAndRotation(-2.5F, 0.0F, 0.0F, 0.1396F, 0.0F, -0.384F));
        PartDefinition p40 = p18.addOrReplaceChild("arm_left", CubeListBuilder.create()
                .texOffs(62, 75).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(-7.0F, -2.0F, 0.0F, 0.8727F, 0.0F, 0.2094F));
        PartDefinition p41 = p40.addOrReplaceChild("forearm_left", CubeListBuilder.create()
                .texOffs(78, 75).addBox(-1.25F, 0.0F, -0.75F, 2.0F, 11.0F, 2.0F, new CubeDeformation(-0.25F))
                .texOffs(198, 92).addBox(0.5F, 11.0F, -1.0F, 1.0F, 4.0F, 1.0F)
                .texOffs(202, 92).addBox(-0.5F, 11.0F, -1.0F, 1.0F, 4.0F, 1.0F)
                .texOffs(206, 92).addBox(-1.5F, 11.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.3491F, 0.0F, 0.0F));
        PartDefinition p42 = p41.addOrReplaceChild("orb", CubeListBuilder.create()
                .texOffs(140, 75).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 5.0F, 5.0F)
                .texOffs(4, 100).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 1.0F, 1.0F), PartPose.offset(0.0F, 20.0F, 0.0F));
        PartDefinition p43 = p18.addOrReplaceChild("arm_right", CubeListBuilder.create()
                .texOffs(70, 75).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(7.0F, -2.0F, 0.0F, 0.1396F, 0.0F, -0.2094F));
        PartDefinition p44 = p43.addOrReplaceChild("forearm_right", CubeListBuilder.create()
                .texOffs(86, 75).addBox(-1.25F, 0.0F, -0.75F, 2.0F, 11.0F, 2.0F, new CubeDeformation(-0.25F))
                .texOffs(210, 92).addBox(0.5F, 11.0F, -1.0F, 1.0F, 4.0F, 1.0F)
                .texOffs(214, 92).addBox(-0.5F, 11.0F, -1.0F, 1.0F, 4.0F, 1.0F)
                .texOffs(218, 92).addBox(-1.5F, 11.0F, -1.0F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.3491F, 0.0F, 0.0F));
        PartDefinition p45 = p18.addOrReplaceChild("scepter", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-0.5F, -34.0F, -0.5F, 1.0F, 52.0F, 1.0F, new CubeDeformation(0.2F))
                .texOffs(136, 92).addBox(-1.5F, -36.0F, -1.5F, 3.0F, 2.0F, 3.0F)
                .texOffs(232, 75).addBox(-2.5F, -39.0F, -2.5F, 5.0F, 3.0F, 5.0F)
                .texOffs(4, 92).addBox(-1.5F, -43.0F, -1.5F, 3.0F, 4.0F, 3.0F)
                .texOffs(222, 92).addBox(-0.5F, -47.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offset(14.0F, 20.0F, -4.0F));
        PartDefinition p46 = p45.addOrReplaceChild("scepter_spike_1", CubeListBuilder.create()
                .texOffs(96, 92).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -37.0F, 0.0F, -0.5236F, 0.0F, 0.0F));
        PartDefinition p47 = p45.addOrReplaceChild("scepter_spike_2", CubeListBuilder.create()
                .texOffs(100, 92).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -37.0F, 0.0F, -0.5236F, -1.5708F, 0.0F));
        PartDefinition p48 = p45.addOrReplaceChild("scepter_spike_3", CubeListBuilder.create()
                .texOffs(104, 92).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -37.0F, 0.0F, -0.5236F, -3.1416F, 0.0F));
        PartDefinition p49 = p45.addOrReplaceChild("scepter_spike_4", CubeListBuilder.create()
                .texOffs(108, 92).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -37.0F, 0.0F, -0.5236F, -4.7124F, 0.0F));
        PartDefinition p50 = p18.addOrReplaceChild("wing_left", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.0F, 0.0F, 3.0F, -0.2618F, -0.4363F, 0.0F));
        PartDefinition p51 = p50.addOrReplaceChild("wing_left_shard_1", CubeListBuilder.create()
                .texOffs(188, 53).addBox(-0.5F, -19.0F, -0.5F, 1.0F, 19.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.6581F));
        PartDefinition p52 = p50.addOrReplaceChild("wing_left_shard_2", CubeListBuilder.create()
                .texOffs(124, 53).addBox(-0.5F, -21.0F, -0.5F, 1.0F, 21.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.4137F));
        PartDefinition p53 = p50.addOrReplaceChild("wing_left_shard_3", CubeListBuilder.create()
                .texOffs(204, 0).addBox(-0.5F, -23.0F, -0.5F, 1.0F, 23.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.1694F));
        PartDefinition p54 = p50.addOrReplaceChild("wing_left_shard_4", CubeListBuilder.create()
                .texOffs(188, 0).addBox(-0.5F, -25.0F, -0.5F, 1.0F, 25.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.925F));
        PartDefinition p55 = p50.addOrReplaceChild("wing_left_shard_5", CubeListBuilder.create()
                .texOffs(180, 0).addBox(-0.5F, -27.0F, -0.5F, 1.0F, 27.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6807F));
        PartDefinition p56 = p50.addOrReplaceChild("wing_left_shard_6", CubeListBuilder.create()
                .texOffs(192, 0).addBox(-0.5F, -25.0F, -0.5F, 1.0F, 25.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.4363F));
        PartDefinition p57 = p50.addOrReplaceChild("wing_left_shard_7", CubeListBuilder.create()
                .texOffs(208, 0).addBox(-0.5F, -23.0F, -0.5F, 1.0F, 23.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.192F));
        PartDefinition p58 = p50.addOrReplaceChild("wing_left_shard_8", CubeListBuilder.create()
                .texOffs(128, 53).addBox(-0.5F, -21.0F, -0.5F, 1.0F, 21.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0524F));
        PartDefinition p59 = p18.addOrReplaceChild("wing_right", CubeListBuilder.create(), PartPose.offsetAndRotation(2.0F, 0.0F, 3.0F, -0.2618F, 0.4363F, 0.0F));
        PartDefinition p60 = p59.addOrReplaceChild("wing_right_shard_1", CubeListBuilder.create()
                .texOffs(192, 53).addBox(-0.5F, -19.0F, -0.5F, 1.0F, 19.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.6581F));
        PartDefinition p61 = p59.addOrReplaceChild("wing_right_shard_2", CubeListBuilder.create()
                .texOffs(132, 53).addBox(-0.5F, -21.0F, -0.5F, 1.0F, 21.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.4137F));
        PartDefinition p62 = p59.addOrReplaceChild("wing_right_shard_3", CubeListBuilder.create()
                .texOffs(212, 0).addBox(-0.5F, -23.0F, -0.5F, 1.0F, 23.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.1694F));
        PartDefinition p63 = p59.addOrReplaceChild("wing_right_shard_4", CubeListBuilder.create()
                .texOffs(196, 0).addBox(-0.5F, -25.0F, -0.5F, 1.0F, 25.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.925F));
        PartDefinition p64 = p59.addOrReplaceChild("wing_right_shard_5", CubeListBuilder.create()
                .texOffs(184, 0).addBox(-0.5F, -27.0F, -0.5F, 1.0F, 27.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6807F));
        PartDefinition p65 = p59.addOrReplaceChild("wing_right_shard_6", CubeListBuilder.create()
                .texOffs(200, 0).addBox(-0.5F, -25.0F, -0.5F, 1.0F, 25.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.4363F));
        PartDefinition p66 = p59.addOrReplaceChild("wing_right_shard_7", CubeListBuilder.create()
                .texOffs(216, 0).addBox(-0.5F, -23.0F, -0.5F, 1.0F, 23.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.192F));
        PartDefinition p67 = p59.addOrReplaceChild("wing_right_shard_8", CubeListBuilder.create()
                .texOffs(136, 53).addBox(-0.5F, -21.0F, -0.5F, 1.0F, 21.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.0524F));
        PartDefinition p68 = root.addOrReplaceChild("ring", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p69 = p68.addOrReplaceChild("ring_shard_1", CubeListBuilder.create()
                .texOffs(112, 92).addBox(-0.5F, -8.0F, -24.0F, 1.0F, 5.0F, 1.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p70 = p68.addOrReplaceChild("ring_shard_2", CubeListBuilder.create()
                .texOffs(180, 75).addBox(-0.5F, -14.0F, -24.0F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.5236F, 0.0F));
        PartDefinition p71 = p68.addOrReplaceChild("ring_shard_3", CubeListBuilder.create()
                .texOffs(116, 92).addBox(-0.5F, -14.0F, -24.0F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.0472F, 0.0F));
        PartDefinition p72 = p68.addOrReplaceChild("ring_shard_4", CubeListBuilder.create()
                .texOffs(184, 75).addBox(-0.5F, -11.0F, -24.0F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.5708F, 0.0F));
        PartDefinition p73 = p68.addOrReplaceChild("ring_shard_5", CubeListBuilder.create()
                .texOffs(120, 92).addBox(-0.5F, -11.0F, -24.0F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.0944F, 0.0F));
        PartDefinition p74 = p68.addOrReplaceChild("ring_shard_6", CubeListBuilder.create()
                .texOffs(188, 75).addBox(-0.5F, -17.0F, -24.0F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.618F, 0.0F));
        PartDefinition p75 = p68.addOrReplaceChild("ring_shard_7", CubeListBuilder.create()
                .texOffs(124, 92).addBox(-0.5F, -8.0F, -24.0F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F, 0.0F));
        PartDefinition p76 = p68.addOrReplaceChild("ring_shard_8", CubeListBuilder.create()
                .texOffs(192, 75).addBox(-0.5F, -14.0F, -24.0F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.6652F, 0.0F));
        PartDefinition p77 = p68.addOrReplaceChild("ring_shard_9", CubeListBuilder.create()
                .texOffs(128, 92).addBox(-0.5F, -14.0F, -24.0F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.1888F, 0.0F));
        PartDefinition p78 = p68.addOrReplaceChild("ring_shard_10", CubeListBuilder.create()
                .texOffs(196, 75).addBox(-0.5F, -11.0F, -24.0F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.7124F, 0.0F));
        PartDefinition p79 = p68.addOrReplaceChild("ring_shard_11", CubeListBuilder.create()
                .texOffs(132, 92).addBox(-0.5F, -11.0F, -24.0F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.236F, 0.0F));
        PartDefinition p80 = p68.addOrReplaceChild("ring_shard_12", CubeListBuilder.create()
                .texOffs(200, 75).addBox(-0.5F, -17.0F, -24.0F, 1.0F, 8.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.7596F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    static LayerDefinition riftCreature() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 120).addBox(-8.0F, 25.0F, -4.0F, 16.0F, 5.0F, 9.0F)
                .texOffs(460, 76).addBox(-4.0F, 25.0F, 5.0F, 8.0F, 5.0F, 10.0F)
                .texOffs(368, 106).addBox(-13.0F, 20.0F, -4.0F, 26.0F, 5.0F, 9.0F)
                .texOffs(54, 140).addBox(-9.0F, 20.0F, -5.0F, 18.0F, 5.0F, 1.0F)
                .texOffs(356, 76).addBox(-8.0F, 20.0F, 5.0F, 16.0F, 5.0F, 10.0F)
                .texOffs(196, 106).addBox(-17.0F, 15.0F, -4.0F, 34.0F, 5.0F, 9.0F)
                .texOffs(436, 134).addBox(-13.0F, 15.0F, -5.0F, 26.0F, 5.0F, 1.0F)
                .texOffs(228, 76).addBox(-11.0F, 15.0F, 5.0F, 22.0F, 5.0F, 10.0F)
                .texOffs(0, 106).addBox(-20.0F, 10.0F, -4.0F, 40.0F, 5.0F, 9.0F)
                .texOffs(304, 134).addBox(-16.0F, 10.0F, -5.0F, 32.0F, 5.0F, 1.0F)
                .texOffs(80, 76).addBox(-13.5F, 10.0F, 5.0F, 27.0F, 5.0F, 10.0F)
                .texOffs(270, 91).addBox(-22.0F, 5.0F, -4.0F, 44.0F, 5.0F, 9.0F)
                .texOffs(156, 134).addBox(-18.0F, 5.0F, -5.0F, 36.0F, 5.0F, 1.0F)
                .texOffs(402, 59).addBox(-15.0F, 5.0F, 5.0F, 30.0F, 5.0F, 10.0F)
                .texOffs(50, 91).addBox(-23.0F, 0.0F, -4.0F, 46.0F, 5.0F, 9.0F)
                .texOffs(0, 134).addBox(-19.0F, 0.0F, -5.0F, 38.0F, 5.0F, 1.0F)
                .texOffs(234, 59).addBox(-16.0F, 0.0F, 5.0F, 32.0F, 5.0F, 10.0F)
                .texOffs(160, 91).addBox(-23.0F, -5.0F, -4.0F, 46.0F, 5.0F, 9.0F)
                .texOffs(78, 134).addBox(-19.0F, -5.0F, -5.0F, 38.0F, 5.0F, 1.0F)
                .texOffs(318, 59).addBox(-16.0F, -5.0F, 5.0F, 32.0F, 5.0F, 10.0F)
                .texOffs(376, 91).addBox(-22.0F, -10.0F, -4.0F, 44.0F, 5.0F, 9.0F)
                .texOffs(230, 134).addBox(-18.0F, -10.0F, -5.0F, 36.0F, 5.0F, 1.0F)
                .texOffs(0, 76).addBox(-15.0F, -10.0F, 5.0F, 30.0F, 5.0F, 10.0F)
                .texOffs(98, 106).addBox(-20.0F, -15.0F, -4.0F, 40.0F, 5.0F, 9.0F)
                .texOffs(370, 134).addBox(-16.0F, -15.0F, -5.0F, 32.0F, 5.0F, 1.0F)
                .texOffs(154, 76).addBox(-13.5F, -15.0F, 5.0F, 27.0F, 5.0F, 10.0F)
                .texOffs(282, 106).addBox(-17.0F, -20.0F, -4.0F, 34.0F, 5.0F, 9.0F)
                .texOffs(0, 140).addBox(-13.0F, -20.0F, -5.0F, 26.0F, 5.0F, 1.0F)
                .texOffs(292, 76).addBox(-11.0F, -20.0F, 5.0F, 22.0F, 5.0F, 10.0F)
                .texOffs(438, 106).addBox(-13.0F, -25.0F, -4.0F, 26.0F, 5.0F, 9.0F)
                .texOffs(92, 140).addBox(-9.0F, -25.0F, -5.0F, 18.0F, 5.0F, 1.0F)
                .texOffs(408, 76).addBox(-8.0F, -25.0F, 5.0F, 16.0F, 5.0F, 10.0F)
                .texOffs(50, 120).addBox(-8.0F, -30.0F, -4.0F, 16.0F, 5.0F, 9.0F)
                .texOffs(0, 91).addBox(-4.0F, -30.0F, 5.0F, 8.0F, 5.0F, 10.0F)
                .texOffs(310, 39).addBox(-21.0F, 17.0F, -2.0F, 2.0F, 3.0F, 14.0F)
                .texOffs(342, 39).addBox(19.0F, 17.0F, -2.0F, 2.0F, 3.0F, 14.0F)
                .texOffs(374, 39).addBox(-21.0F, 8.0F, -2.0F, 2.0F, 3.0F, 14.0F)
                .texOffs(406, 39).addBox(19.0F, 8.0F, -2.0F, 2.0F, 3.0F, 14.0F)
                .texOffs(438, 39).addBox(-21.0F, -1.0F, -2.0F, 2.0F, 3.0F, 14.0F)
                .texOffs(470, 39).addBox(19.0F, -1.0F, -2.0F, 2.0F, 3.0F, 14.0F)
                .texOffs(0, 59).addBox(-21.0F, -10.0F, -2.0F, 2.0F, 3.0F, 14.0F)
                .texOffs(32, 59).addBox(19.0F, -10.0F, -2.0F, 2.0F, 3.0F, 14.0F), PartPose.offset(0.0F, -48.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("eye", CubeListBuilder.create()
                .texOffs(274, 0).addBox(-11.0F, -10.0F, -1.0F, 22.0F, 20.0F, 2.0F)
                .texOffs(164, 120).addBox(-6.0F, -6.0F, -2.0F, 12.0F, 12.0F, 1.0F)
                .texOffs(202, 140).addBox(9.0F, 10.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(206, 140).addBox(8.0F, -13.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(210, 140).addBox(6.9F, 10.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(214, 140).addBox(5.9F, -13.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(218, 140).addBox(4.8F, 10.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(222, 140).addBox(3.8F, -13.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(226, 140).addBox(2.7F, 10.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(230, 140).addBox(1.7F, -13.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(234, 140).addBox(0.6F, 10.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(238, 140).addBox(-0.4F, -13.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(242, 140).addBox(-1.5F, 10.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(246, 140).addBox(-2.5F, -13.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(250, 140).addBox(-3.6F, 10.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(254, 140).addBox(-4.6F, -13.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(258, 140).addBox(-5.7F, 10.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(262, 140).addBox(-6.7F, -13.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(266, 140).addBox(-7.8F, 10.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(270, 140).addBox(-8.8F, -13.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(274, 140).addBox(-9.9F, 10.0F, -1.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(278, 140).addBox(-10.9F, -13.0F, -1.5F, 1.0F, 3.0F, 1.0F), PartPose.offset(0.0F, 0.0F, -6.0F));
        PartDefinition p3 = p1.addOrReplaceChild("crown", CubeListBuilder.create(), PartPose.offset(0.0F, -30.0F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("crown_spike_1", CubeListBuilder.create()
                .texOffs(190, 120).addBox(-1.5F, -10.0F, -1.5F, 3.0F, 10.0F, 3.0F), PartPose.offsetAndRotation(10.0F, 2.0F, 0.0F, 0.1745F, 0.0F, 0.6109F));
        PartDefinition p5 = p3.addOrReplaceChild("crown_spike_2", CubeListBuilder.create()
                .texOffs(86, 39).addBox(-1.5F, -16.0F, -1.5F, 3.0F, 16.0F, 3.0F), PartPose.offsetAndRotation(6.0F, 2.0F, 0.0F, 0.1745F, 0.0F, 0.3491F));
        PartDefinition p6 = p3.addOrReplaceChild("crown_spike_3", CubeListBuilder.create()
                .texOffs(250, 0).addBox(-1.5F, -20.0F, -1.5F, 3.0F, 20.0F, 3.0F), PartPose.offsetAndRotation(3.0F, 2.0F, 0.0F, 0.1745F, 0.0F, 0.1396F));
        PartDefinition p7 = p3.addOrReplaceChild("crown_spike_4", CubeListBuilder.create()
                .texOffs(128, 0).addBox(-1.5F, -24.0F, -1.5F, 3.0F, 24.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, 0.1745F, 0.0F, 0.0F));
        PartDefinition p8 = p3.addOrReplaceChild("crown_spike_5", CubeListBuilder.create()
                .texOffs(262, 0).addBox(-1.5F, -20.0F, -1.5F, 3.0F, 20.0F, 3.0F), PartPose.offsetAndRotation(-3.0F, 2.0F, 0.0F, 0.1745F, 0.0F, -0.1396F));
        PartDefinition p9 = p3.addOrReplaceChild("crown_spike_6", CubeListBuilder.create()
                .texOffs(98, 39).addBox(-1.5F, -16.0F, -1.5F, 3.0F, 16.0F, 3.0F), PartPose.offsetAndRotation(-6.0F, 2.0F, 0.0F, 0.1745F, 0.0F, -0.3491F));
        PartDefinition p10 = p3.addOrReplaceChild("crown_spike_7", CubeListBuilder.create()
                .texOffs(202, 120).addBox(-1.5F, -10.0F, -1.5F, 3.0F, 10.0F, 3.0F), PartPose.offsetAndRotation(-10.0F, 2.0F, 0.0F, 0.1745F, 0.0F, -0.6109F));
        PartDefinition p11 = root.addOrReplaceChild("shoulder_left", CubeListBuilder.create()
                .texOffs(140, 0).addBox(-6.0F, -6.0F, -6.0F, 12.0F, 12.0F, 12.0F), PartPose.offset(-28.0F, -60.0F, 4.0F));
        PartDefinition p12 = p11.addOrReplaceChild("arm_left", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -30.0F, -4.5F, 9.0F, 30.0F, 9.0F), PartPose.offsetAndRotation(-0.0F, -2.0F, 0.0F, 0.0F, 0.0F, -0.8727F));
        PartDefinition p13 = p12.addOrReplaceChild("forearm_left", CubeListBuilder.create()
                .texOffs(72, 0).addBox(-3.5F, -28.0F, -3.5F, 7.0F, 28.0F, 7.0F), PartPose.offsetAndRotation(-0.0F, -30.0F, 0.0F, 0.0F, 0.0F, 1.8326F));
        PartDefinition p14 = p13.addOrReplaceChild("claw_left_1", CubeListBuilder.create()
                .texOffs(100, 120).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(-0.0F, -28.0F, -3.0F, 0.0F, 0.4712F, -0.4363F));
        PartDefinition p15 = p13.addOrReplaceChild("claw_left_2", CubeListBuilder.create()
                .texOffs(108, 120).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(-0.0F, -28.0F, -1.0F, 0.0F, 0.1571F, -0.4363F));
        PartDefinition p16 = p13.addOrReplaceChild("claw_left_3", CubeListBuilder.create()
                .texOffs(116, 120).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(-0.0F, -28.0F, 1.0F, 0.0F, -0.1571F, -0.4363F));
        PartDefinition p17 = p13.addOrReplaceChild("claw_left_4", CubeListBuilder.create()
                .texOffs(124, 120).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(-0.0F, -28.0F, 3.0F, 0.0F, -0.4712F, -0.4363F));
        PartDefinition p18 = root.addOrReplaceChild("shoulder_right", CubeListBuilder.create()
                .texOffs(188, 0).addBox(-6.0F, -6.0F, -6.0F, 12.0F, 12.0F, 12.0F), PartPose.offset(28.0F, -60.0F, 4.0F));
        PartDefinition p19 = p18.addOrReplaceChild("arm_right", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-4.5F, -30.0F, -4.5F, 9.0F, 30.0F, 9.0F), PartPose.offsetAndRotation(-0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.8727F));
        PartDefinition p20 = p19.addOrReplaceChild("forearm_right", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-3.5F, -28.0F, -3.5F, 7.0F, 28.0F, 7.0F), PartPose.offsetAndRotation(-0.0F, -30.0F, 0.0F, 0.0F, 0.0F, -1.8326F));
        PartDefinition p21 = p20.addOrReplaceChild("claw_right_1", CubeListBuilder.create()
                .texOffs(132, 120).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(-0.0F, -28.0F, -3.0F, 0.0F, 0.4712F, 0.4363F));
        PartDefinition p22 = p20.addOrReplaceChild("claw_right_2", CubeListBuilder.create()
                .texOffs(140, 120).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(-0.0F, -28.0F, -1.0F, 0.0F, 0.1571F, 0.4363F));
        PartDefinition p23 = p20.addOrReplaceChild("claw_right_3", CubeListBuilder.create()
                .texOffs(148, 120).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(-0.0F, -28.0F, 1.0F, 0.0F, -0.1571F, 0.4363F));
        PartDefinition p24 = p20.addOrReplaceChild("claw_right_4", CubeListBuilder.create()
                .texOffs(156, 120).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offsetAndRotation(-0.0F, -28.0F, 3.0F, 0.0F, -0.4712F, 0.4363F));
        PartDefinition p25 = root.addOrReplaceChild("tentacle_1", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 6.0F, 0.0F, -0.3142F, 0.0F));
        PartDefinition p26 = p25.addOrReplaceChild("tentacle_1_base", CubeListBuilder.create()
                .texOffs(332, 0).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.8727F, 0.0F, 0.0F));
        PartDefinition p27 = p26.addOrReplaceChild("tentacle_1_mid", CubeListBuilder.create()
                .texOffs(110, 39).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 13.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, 0.31F, 0.0F, -0.2475F));
        PartDefinition p28 = p27.addOrReplaceChild("tentacle_1_end", CubeListBuilder.create()
                .texOffs(74, 59).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.4266F, 0.0F, 0.386F));
        PartDefinition p29 = p28.addOrReplaceChild("tentacle_1_tip", CubeListBuilder.create()
                .texOffs(224, 120).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.3447F, 0.0F, 0.4868F));
        PartDefinition p30 = root.addOrReplaceChild("tentacle_2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 6.0F, 0.0F, -0.9425F, 0.0F));
        PartDefinition p31 = p30.addOrReplaceChild("tentacle_2_base", CubeListBuilder.create()
                .texOffs(356, 0).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.8727F, 0.0F, 0.0F));
        PartDefinition p32 = p31.addOrReplaceChild("tentacle_2_mid", CubeListBuilder.create()
                .texOffs(130, 39).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 13.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, 0.0727F, 0.0F, 0.1335F));
        PartDefinition p33 = p32.addOrReplaceChild("tentacle_2_end", CubeListBuilder.create()
                .texOffs(90, 59).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.1618F, 0.0F, 0.3623F));
        PartDefinition p34 = p33.addOrReplaceChild("tentacle_2_tip", CubeListBuilder.create()
                .texOffs(232, 120).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.1733F, 0.0F, 0.2636F));
        PartDefinition p35 = root.addOrReplaceChild("tentacle_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 6.0F, 0.0F, -1.5708F, 0.0F));
        PartDefinition p36 = p35.addOrReplaceChild("tentacle_3_base", CubeListBuilder.create()
                .texOffs(380, 0).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.8727F, 0.0F, 0.0F));
        PartDefinition p37 = p36.addOrReplaceChild("tentacle_3_mid", CubeListBuilder.create()
                .texOffs(150, 39).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 13.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, -0.149F, 0.0F, 0.1261F));
        PartDefinition p38 = p37.addOrReplaceChild("tentacle_3_end", CubeListBuilder.create()
                .texOffs(106, 59).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, -0.0472F, 0.0F, 0.0853F));
        PartDefinition p39 = p38.addOrReplaceChild("tentacle_3_tip", CubeListBuilder.create()
                .texOffs(240, 120).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.5477F, 0.0F, 0.208F));
        PartDefinition p40 = root.addOrReplaceChild("tentacle_4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 6.0F, 0.0F, -2.1991F, 0.0F));
        PartDefinition p41 = p40.addOrReplaceChild("tentacle_4_base", CubeListBuilder.create()
                .texOffs(404, 0).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.8727F, 0.0F, 0.0F));
        PartDefinition p42 = p41.addOrReplaceChild("tentacle_4_mid", CubeListBuilder.create()
                .texOffs(170, 39).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 13.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, 0.3111F, 0.0F, 0.3126F));
        PartDefinition p43 = p42.addOrReplaceChild("tentacle_4_end", CubeListBuilder.create()
                .texOffs(122, 59).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, -0.0928F, 0.0F, -0.0234F));
        PartDefinition p44 = p43.addOrReplaceChild("tentacle_4_tip", CubeListBuilder.create()
                .texOffs(248, 120).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.4533F, 0.0F, 0.1448F));
        PartDefinition p45 = root.addOrReplaceChild("tentacle_5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 6.0F, 0.0F, -2.8274F, 0.0F));
        PartDefinition p46 = p45.addOrReplaceChild("tentacle_5_base", CubeListBuilder.create()
                .texOffs(428, 0).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.8727F, 0.0F, 0.0F));
        PartDefinition p47 = p46.addOrReplaceChild("tentacle_5_mid", CubeListBuilder.create()
                .texOffs(190, 39).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 13.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, 0.5316F, 0.0F, -0.3085F));
        PartDefinition p48 = p47.addOrReplaceChild("tentacle_5_end", CubeListBuilder.create()
                .texOffs(138, 59).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.6109F, 0.0F, -0.267F));
        PartDefinition p49 = p48.addOrReplaceChild("tentacle_5_tip", CubeListBuilder.create()
                .texOffs(256, 120).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, -0.3775F, 0.0F, 0.2116F));
        PartDefinition p50 = root.addOrReplaceChild("tentacle_6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 6.0F, 0.0F, -3.4558F, 0.0F));
        PartDefinition p51 = p50.addOrReplaceChild("tentacle_6_base", CubeListBuilder.create()
                .texOffs(452, 0).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.8727F, 0.0F, 0.0F));
        PartDefinition p52 = p51.addOrReplaceChild("tentacle_6_mid", CubeListBuilder.create()
                .texOffs(210, 39).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 13.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, 0.4547F, 0.0F, 0.042F));
        PartDefinition p53 = p52.addOrReplaceChild("tentacle_6_end", CubeListBuilder.create()
                .texOffs(154, 59).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0794F, 0.0F, -0.3609F));
        PartDefinition p54 = p53.addOrReplaceChild("tentacle_6_tip", CubeListBuilder.create()
                .texOffs(264, 120).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, -0.1064F, 0.0F, 0.4661F));
        PartDefinition p55 = root.addOrReplaceChild("tentacle_7", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 6.0F, 0.0F, -4.0841F, 0.0F));
        PartDefinition p56 = p55.addOrReplaceChild("tentacle_7_base", CubeListBuilder.create()
                .texOffs(476, 0).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.8727F, 0.0F, 0.0F));
        PartDefinition p57 = p56.addOrReplaceChild("tentacle_7_mid", CubeListBuilder.create()
                .texOffs(230, 39).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 13.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, -0.0228F, 0.0F, 0.0633F));
        PartDefinition p58 = p57.addOrReplaceChild("tentacle_7_end", CubeListBuilder.create()
                .texOffs(170, 59).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.3761F, 0.0F, 0.2557F));
        PartDefinition p59 = p58.addOrReplaceChild("tentacle_7_tip", CubeListBuilder.create()
                .texOffs(272, 120).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, -0.4513F, 0.0F, -0.1409F));
        PartDefinition p60 = root.addOrReplaceChild("tentacle_8", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 6.0F, 0.0F, -4.7124F, 0.0F));
        PartDefinition p61 = p60.addOrReplaceChild("tentacle_8_base", CubeListBuilder.create()
                .texOffs(0, 39).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.8727F, 0.0F, 0.0F));
        PartDefinition p62 = p61.addOrReplaceChild("tentacle_8_mid", CubeListBuilder.create()
                .texOffs(250, 39).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 13.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, 0.3928F, 0.0F, 0.3255F));
        PartDefinition p63 = p62.addOrReplaceChild("tentacle_8_end", CubeListBuilder.create()
                .texOffs(186, 59).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.0154F, 0.0F, 0.1879F));
        PartDefinition p64 = p63.addOrReplaceChild("tentacle_8_tip", CubeListBuilder.create()
                .texOffs(280, 120).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, -0.4318F, 0.0F, 0.5116F));
        PartDefinition p65 = root.addOrReplaceChild("tentacle_9", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 6.0F, 0.0F, -5.3407F, 0.0F));
        PartDefinition p66 = p65.addOrReplaceChild("tentacle_9_base", CubeListBuilder.create()
                .texOffs(24, 39).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.8727F, 0.0F, 0.0F));
        PartDefinition p67 = p66.addOrReplaceChild("tentacle_9_mid", CubeListBuilder.create()
                .texOffs(270, 39).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 13.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, 0.4532F, 0.0F, -0.0699F));
        PartDefinition p68 = p67.addOrReplaceChild("tentacle_9_end", CubeListBuilder.create()
                .texOffs(202, 59).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.5053F, 0.0F, 0.4131F));
        PartDefinition p69 = p68.addOrReplaceChild("tentacle_9_tip", CubeListBuilder.create()
                .texOffs(288, 120).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.5869F, 0.0F, -0.2306F));
        PartDefinition p70 = root.addOrReplaceChild("tentacle_10", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -20.0F, 6.0F, 0.0F, -5.969F, 0.0F));
        PartDefinition p71 = p70.addOrReplaceChild("tentacle_10_base", CubeListBuilder.create()
                .texOffs(48, 39).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.8727F, 0.0F, 0.0F));
        PartDefinition p72 = p71.addOrReplaceChild("tentacle_10_mid", CubeListBuilder.create()
                .texOffs(290, 39).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 13.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, -0.1969F, 0.0F, -0.0268F));
        PartDefinition p73 = p72.addOrReplaceChild("tentacle_10_end", CubeListBuilder.create()
                .texOffs(218, 59).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, 0.3618F, 0.0F, 0.3713F));
        PartDefinition p74 = p73.addOrReplaceChild("tentacle_10_tip", CubeListBuilder.create()
                .texOffs(296, 120).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.5045F, 0.0F, -0.2415F));
        PartDefinition p75 = root.addOrReplaceChild("floating_cubes", CubeListBuilder.create()
                .texOffs(130, 140).addBox(-43.9524F, -28.9379F, 0.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(142, 140).addBox(-42.4565F, -15.4538F, 11.4004F, 3.0F, 3.0F, 3.0F)
                .texOffs(384, 120).addBox(-32.874F, 13.0886F, 21.7229F, 4.0F, 4.0F, 4.0F)
                .texOffs(304, 120).addBox(-13.0986F, -29.5334F, 21.2856F, 5.0F, 5.0F, 5.0F)
                .texOffs(324, 120).addBox(4.8874F, -24.3986F, 25.998F, 5.0F, 5.0F, 5.0F)
                .texOffs(154, 140).addBox(25.4509F, 18.6405F, 21.4087F, 3.0F, 3.0F, 3.0F)
                .texOffs(400, 120).addBox(37.2123F, -38.7373F, 11.9105F, 4.0F, 4.0F, 4.0F)
                .texOffs(416, 120).addBox(34.6193F, -19.4973F, 0.0021F, 4.0F, 4.0F, 4.0F)
                .texOffs(166, 140).addBox(35.3127F, -25.5163F, -11.0673F, 3.0F, 3.0F, 3.0F)
                .texOffs(178, 140).addBox(20.4067F, -33.0158F, -17.6063F, 3.0F, 3.0F, 3.0F)
                .texOffs(190, 140).addBox(6.3851F, 26.8041F, -24.6562F, 3.0F, 3.0F, 3.0F)
                .texOffs(432, 120).addBox(-13.1282F, -7.9501F, -24.0121F, 4.0F, 4.0F, 4.0F)
                .texOffs(344, 120).addBox(-28.4057F, -27.5556F, -17.6156F, 5.0F, 5.0F, 5.0F)
                .texOffs(364, 120).addBox(-39.0648F, -12.6372F, -9.8472F, 5.0F, 5.0F, 5.0F), PartPose.offset(0.0F, -48.0F, 0.0F));
        PartDefinition p76 = root.addOrReplaceChild("small_rift_1", CubeListBuilder.create()
                .texOffs(236, 0).addBox(-3.0F, -11.0F, 0.0F, 6.0F, 22.0F, 1.0F)
                .texOffs(322, 0).addBox(-2.0F, -10.0F, -0.5F, 4.0F, 20.0F, 1.0F), PartPose.offsetAndRotation(-44.0F, -88.0F, -6.0F, 0.0F, 0.3491F, 0.0F));
        PartDefinition p77 = root.addOrReplaceChild("small_rift_2", CubeListBuilder.create()
                .texOffs(72, 39).addBox(-3.0F, -9.0F, 0.0F, 6.0F, 18.0F, 1.0F)
                .texOffs(64, 59).addBox(-2.0F, -8.0F, -0.5F, 4.0F, 16.0F, 1.0F), PartPose.offsetAndRotation(50.0F, -22.0F, -4.0F, 0.0F, -0.3491F, 0.0F));
        PartDefinition p78 = root.addOrReplaceChild("small_rift_3", CubeListBuilder.create()
                .texOffs(36, 91).addBox(-3.0F, -7.0F, 0.0F, 6.0F, 14.0F, 1.0F)
                .texOffs(214, 120).addBox(-2.0F, -6.0F, -0.5F, 4.0F, 12.0F, 1.0F), PartPose.offsetAndRotation(-40.0F, -6.0F, 10.0F, 0.0F, 0.3491F, 0.0F));
        return LayerDefinition.create(mesh, 512, 256);
    }

    static LayerDefinition skyWhale() {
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
        PartDefinition p3 = p2.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 180).addBox(-10.0F, -3.0F, -25.0F, 20.0F, 4.0F, 14.0F), PartPose.offset(0.0F, 10.0F, -8.0F));
        PartDefinition p4 = p1.addOrReplaceChild("fin_left", CubeListBuilder.create()
                .texOffs(300, 152).addBox(-12.0F, -2.0F, -7.0F, 13.0F, 4.0F, 16.0F)
                .texOffs(252, 180).addBox(-23.0F, -1.5F, -5.0F, 11.0F, 3.0F, 14.0F), PartPose.offsetAndRotation(-18.0F, 9.0F, -7.0F, 0.0F, 0.2793F, -0.2094F));
        PartDefinition p5 = p4.addOrReplaceChild("fin_left_tip", CubeListBuilder.create()
                .texOffs(60, 198).addBox(-10.0F, -1.0F, -5.0F, 10.0F, 2.0F, 11.0F)
                .texOffs(298, 198).addBox(-17.0F, -1.0F, -2.0F, 7.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(-23.0F, 0.0F, 2.0F, 0.0F, 0.2094F, 0.1571F));
        PartDefinition p6 = p1.addOrReplaceChild("fin_right", CubeListBuilder.create()
                .texOffs(358, 152).addBox(-1.0F, -2.0F, -7.0F, 13.0F, 4.0F, 16.0F)
                .texOffs(302, 180).addBox(12.0F, -1.5F, -5.0F, 11.0F, 3.0F, 14.0F), PartPose.offsetAndRotation(18.0F, 9.0F, -7.0F, 0.0F, -0.2793F, 0.2094F));
        PartDefinition p7 = p6.addOrReplaceChild("fin_right_tip", CubeListBuilder.create()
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
        PartDefinition p11 = p10.addOrReplaceChild("fluke_left", CubeListBuilder.create()
                .texOffs(128, 180).addBox(-12.0F, -2.0F, -4.0F, 13.0F, 4.0F, 14.0F)
                .texOffs(368, 180).addBox(-22.0F, -1.5F, -2.0F, 10.0F, 3.0F, 13.0F)
                .texOffs(156, 198).addBox(-29.0F, -1.0F, 2.0F, 7.0F, 2.0F, 10.0F), PartPose.offsetAndRotation(-2.0F, 0.0F, 8.0F, 0.0F, 0.3491F, 0.1745F));
        PartDefinition p12 = p10.addOrReplaceChild("fluke_right", CubeListBuilder.create()
                .texOffs(182, 180).addBox(-1.0F, -2.0F, -4.0F, 13.0F, 4.0F, 14.0F)
                .texOffs(414, 180).addBox(12.0F, -1.5F, -2.0F, 10.0F, 3.0F, 13.0F)
                .texOffs(190, 198).addBox(22.0F, -1.0F, 2.0F, 7.0F, 2.0F, 10.0F), PartPose.offsetAndRotation(2.0F, 0.0F, 8.0F, 0.0F, -0.3491F, -0.1745F));
        PartDefinition p13 = p9.addOrReplaceChild("ridge", CubeListBuilder.create()
                .texOffs(414, 198).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -9.0F, 4.0F, -0.6283F, 0.0F, 0.0F));
        PartDefinition p14 = p8.addOrReplaceChild("ridge_2", CubeListBuilder.create()
                .texOffs(224, 198).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 8.0F, 4.0F)
                .texOffs(492, 198).addBox(-1.0F, -8.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -13.0F, 5.0F, -0.4887F, 0.0F, 0.0F));
        PartDefinition p15 = p8.addOrReplaceChild("ridge_3", CubeListBuilder.create()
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
        PartDefinition p18 = p17.addOrReplaceChild("lantern", CubeListBuilder.create()
                .texOffs(508, 198).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(354, 198).addBox(-2.0F, 2.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(-7.0F, -7.0F, 0.0F));
        PartDefinition p19 = p16.addOrReplaceChild("crystal", CubeListBuilder.create()
                .texOffs(352, 180).addBox(-2.0F, -11.0F, -2.0F, 4.0F, 13.0F, 4.0F)
                .texOffs(484, 198).addBox(-1.0F, -13.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(7.0F, -3.0F, -7.0F, 0.1745F, 0.0F, 0.2443F));
        PartDefinition p20 = p16.addOrReplaceChild("crystal_2", CubeListBuilder.create()
                .texOffs(264, 198).addBox(-1.5F, -6.0F, -1.5F, 3.0F, 8.0F, 3.0F)
                .texOffs(0, 213).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(10.0F, -3.0F, -3.0F, -0.0698F, 0.0F, 0.5236F));
        PartDefinition p21 = p16.addOrReplaceChild("crystal_3", CubeListBuilder.create()
                .texOffs(286, 198).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 7.0F, 3.0F)
                .texOffs(4, 213).addBox(-0.5F, -7.0F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(3.0F, -3.0F, -10.0F, 0.4538F, 0.0F, 0.0349F));
        return LayerDefinition.create(mesh, 512, 256);
    }

    static LayerDefinition prismMoth() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 7).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 3.0F, 4.0F)
                .texOffs(14, 7).addBox(-1.0F, -0.5F, 2.0F, 2.0F, 2.0F, 5.0F)
                .texOffs(40, 14).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 18.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(22, 14).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 2.0F), PartPose.offset(0.0F, -0.5F, -2.0F));
        PartDefinition p3 = p2.addOrReplaceChild("antenna_left", CubeListBuilder.create()
                .texOffs(32, 14).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(52, 14).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-0.5F, -1.5F, -1.5F, 0.6981F, 0.0F, -0.4363F));
        PartDefinition p4 = p2.addOrReplaceChild("antenna_right", CubeListBuilder.create()
                .texOffs(36, 14).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                .texOffs(8, 19).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.5F, -1.5F, -1.5F, 0.6981F, 0.0F, 0.4363F));
        PartDefinition p5 = p1.addOrReplaceChild("wing_front_left", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, 0.0F, -4.0F, 8.0F, 0.0F, 7.0F), PartPose.offsetAndRotation(-1.5F, -1.5F, -1.0F, 0.0F, 0.0F, -0.2094F));
        PartDefinition p6 = p1.addOrReplaceChild("wing_back_left", CubeListBuilder.create()
                .texOffs(28, 7).addBox(-6.0F, 0.0F, 0.0F, 6.0F, 0.0F, 5.0F)
                .texOffs(0, 19).addBox(-5.0F, 0.0F, 5.0F, 1.0F, 0.0F, 3.0F), PartPose.offsetAndRotation(-1.5F, -1.3F, 1.0F, 0.0F, 0.0F, -0.1047F));
        PartDefinition p7 = p1.addOrReplaceChild("wing_front_right", CubeListBuilder.create()
                .texOffs(30, 0).addBox(0.0F, 0.0F, -4.0F, 8.0F, 0.0F, 7.0F), PartPose.offsetAndRotation(1.5F, -1.5F, -1.0F, 0.0F, 0.0F, 0.2094F));
        PartDefinition p8 = p1.addOrReplaceChild("wing_back_right", CubeListBuilder.create()
                .texOffs(0, 14).addBox(0.0F, 0.0F, 0.0F, 6.0F, 0.0F, 5.0F)
                .texOffs(16, 19).addBox(4.0F, 0.0F, 5.0F, 1.0F, 0.0F, 3.0F), PartPose.offsetAndRotation(1.5F, -1.3F, 1.0F, 0.0F, 0.0F, 0.1047F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    static LayerDefinition isleGlider() {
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
        PartDefinition p4 = p3.addOrReplaceChild("frill_left", CubeListBuilder.create()
                .texOffs(52, 98).addBox(-8.0F, -4.0F, -1.0F, 8.0F, 8.0F, 0.0F), PartPose.offsetAndRotation(-5.0F, -1.0F, -2.0F, 0.0F, 0.6109F, -0.3491F));
        PartDefinition p5 = p3.addOrReplaceChild("frill_right", CubeListBuilder.create()
                .texOffs(100, 98).addBox(0.0F, -4.0F, -1.0F, 8.0F, 8.0F, 0.0F), PartPose.offsetAndRotation(5.0F, -1.0F, -2.0F, 0.0F, -0.6109F, 0.3491F));
        PartDefinition p6 = p1.addOrReplaceChild("membrane_left", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-20.0F, 0.0F, -10.0F, 20.0F, 0.0F, 22.0F), PartPose.offsetAndRotation(-6.0F, -2.0F, 0.0F, 0.0F, 0.0F, -0.1396F));
        PartDefinition p7 = p1.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(80, 106).addBox(-6.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F)
                .texOffs(68, 98).addBox(-6.0F, -1.0F, -3.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-6.0F, 2.0F, -10.0F, 0.0F, 0.0F, -1.0472F));
        PartDefinition p8 = p1.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(96, 106).addBox(-6.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F)
                .texOffs(84, 98).addBox(-6.0F, -1.0F, -3.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-6.0F, 2.0F, 10.0F, 0.0F, 0.0F, -1.0472F));
        PartDefinition p9 = p1.addOrReplaceChild("membrane_right", CubeListBuilder.create()
                .texOffs(0, 56).addBox(0.0F, 0.0F, -10.0F, 20.0F, 0.0F, 22.0F), PartPose.offsetAndRotation(6.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.1396F));
        PartDefinition p10 = p1.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(112, 106).addBox(0.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F)
                .texOffs(0, 106).addBox(4.0F, -1.0F, -3.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(6.0F, 2.0F, -10.0F, 0.0F, 0.0F, 1.0472F));
        PartDefinition p11 = p1.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(0, 114).addBox(0.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F)
                .texOffs(16, 106).addBox(4.0F, -1.0F, -3.0F, 2.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(6.0F, 2.0F, 10.0F, 0.0F, 0.0F, 1.0472F));
        PartDefinition p12 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 78).addBox(-3.0F, -2.0F, 0.0F, 6.0F, 4.0F, 16.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 14.0F, 0.0698F, 0.0F, 0.0F));
        PartDefinition p13 = p12.addOrReplaceChild("tail_end", CubeListBuilder.create()
                .texOffs(84, 56).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 20.0F)
                .texOffs(0, 98).addBox(-4.0F, 0.0F, 14.0F, 8.0F, 0.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 16.0F, 0.0698F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}

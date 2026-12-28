package fr.luc.therift.dimension.client;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Creatures des recifs. FICHIER GENERE par tools/make_reef_creatures.py : ne pas modifier a la main. */
final class ReefModels {
    static final Map<String, Supplier<LayerDefinition>> LAYERS = new LinkedHashMap<>();
    static final Map<String, Map<String, AnimationDefinition>> ANIMATIONS = new HashMap<>();

    static {
        LAYERS.put("tide_grazer", ReefModels::tideGrazer);
        LAYERS.put("tide_grazer_baby", ReefModels::tideGrazerBaby);
        LAYERS.put("air_minnow", ReefModels::airMinnow);
        LAYERS.put("coralback_turtle", ReefModels::coralbackTurtle);
        LAYERS.put("mist_seahorse", ReefModels::mistSeahorse);
        LAYERS.put("lantern_jelly", ReefModels::lanternJelly);
        LAYERS.put("rift_moray", ReefModels::riftMoray);
        LAYERS.put("reef_angelfish", ReefModels::reefAngelfish);
        ANIMATIONS.put("tide_grazer", new HashMap<>());
        tideGrazer0(ANIMATIONS.get("tide_grazer"));
        tideGrazer1(ANIMATIONS.get("tide_grazer"));
        tideGrazer2(ANIMATIONS.get("tide_grazer"));
        ANIMATIONS.put("tide_grazer_baby", new HashMap<>());
        tideGrazerBaby0(ANIMATIONS.get("tide_grazer_baby"));
        tideGrazerBaby1(ANIMATIONS.get("tide_grazer_baby"));
        tideGrazerBaby2(ANIMATIONS.get("tide_grazer_baby"));
        ANIMATIONS.put("air_minnow", new HashMap<>());
        airMinnow0(ANIMATIONS.get("air_minnow"));
        airMinnow1(ANIMATIONS.get("air_minnow"));
        ANIMATIONS.put("coralback_turtle", new HashMap<>());
        coralbackTurtle0(ANIMATIONS.get("coralback_turtle"));
        coralbackTurtle1(ANIMATIONS.get("coralback_turtle"));
        coralbackTurtle2(ANIMATIONS.get("coralback_turtle"));
        coralbackTurtle3(ANIMATIONS.get("coralback_turtle"));
        coralbackTurtle4(ANIMATIONS.get("coralback_turtle"));
        coralbackTurtle5(ANIMATIONS.get("coralback_turtle"));
        ANIMATIONS.put("mist_seahorse", new HashMap<>());
        mistSeahorse0(ANIMATIONS.get("mist_seahorse"));
        mistSeahorse1(ANIMATIONS.get("mist_seahorse"));
        mistSeahorse2(ANIMATIONS.get("mist_seahorse"));
        ANIMATIONS.put("lantern_jelly", new HashMap<>());
        lanternJelly0(ANIMATIONS.get("lantern_jelly"));
        ANIMATIONS.put("rift_moray", new HashMap<>());
        riftMoray0(ANIMATIONS.get("rift_moray"));
        riftMoray1(ANIMATIONS.get("rift_moray"));
        riftMoray2(ANIMATIONS.get("rift_moray"));
        riftMoray3(ANIMATIONS.get("rift_moray"));
        riftMoray4(ANIMATIONS.get("rift_moray"));
        ANIMATIONS.put("reef_angelfish", new HashMap<>());
        reefAngelfish0(ANIMATIONS.get("reef_angelfish"));
        reefAngelfish1(ANIMATIONS.get("reef_angelfish"));
    }

    private ReefModels() {
    }

    private static LayerDefinition tideGrazer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -4.0F, -7.0F, 12.0F, 7.0F, 14.0F)
                .texOffs(0, 21).addBox(-5.0F, -6.0F, -6.0F, 10.0F, 2.0F, 11.0F), PartPose.offsetAndRotation(0.0F, 20.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                .texOffs(52, 0).addBox(-2.0F, -0.5F, -7.0F, 2.0F, 2.0F, 14.0F), PartPose.offsetAndRotation(-6.0F, 2.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p1.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                .texOffs(84, 0).addBox(0.0F, -0.5F, -7.0F, 2.0F, 2.0F, 14.0F), PartPose.offsetAndRotation(6.0F, 2.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p4 = p1.addOrReplaceChild("gills", CubeListBuilder.create()
                .texOffs(108, 21).addBox(2.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(100, 21).addBox(-1.0F, -7.0F, -2.0F, 2.0F, 7.0F, 2.0F)
                .texOffs(116, 21).addBox(-4.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(14, 34).addBox(1.0F, -4.0F, 2.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(22, 34).addBox(-3.0F, -4.0F, 2.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(104, 34).addBox(1.0F, -3.0F, -2.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(108, 34).addBox(-2.0F, -4.0F, -2.0F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -6.0F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(42, 21).addBox(-5.0F, -3.0F, -5.0F, 10.0F, 6.0F, 5.0F)
                .texOffs(46, 34).addBox(-6.0F, 2.0F, -7.0F, 12.0F, 2.0F, 3.0F)
                .texOffs(92, 34).addBox(4.0F, 3.0F, -8.0F, 2.0F, 1.0F, 1.0F)
                .texOffs(98, 34).addBox(-6.0F, 3.0F, -8.0F, 2.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("rhinophore_left", CubeListBuilder.create()
                .texOffs(30, 34).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(76, 34).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-3.0F, -3.0F, -3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p7 = p5.addOrReplaceChild("rhinophore_right", CubeListBuilder.create()
                .texOffs(38, 34).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(84, 34).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(3.0F, -3.0F, -3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p8 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(72, 21).addBox(-4.0F, -3.0F, 0.0F, 8.0F, 5.0F, 6.0F)
                .texOffs(0, 34).addBox(-2.0F, -1.0F, 6.0F, 4.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 1.0F, 7.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static void tideGrazer0(Map<String, AnimationDefinition> map) {
        map.put("idle", AnimationDefinition.Builder.withLength(3.0F).looping()
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(-0.75F, KeyframeAnimations.scaleVec(0.98F, 1.03F, 0.99F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.scaleVec(1.02F, 0.97F, 1.01F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.scaleVec(0.98F, 1.03F, 0.99F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.75F, KeyframeAnimations.scaleVec(1.02F, 0.97F, 1.01F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("gills", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.75F, KeyframeAnimations.degreeVec(4.0F, 0.0F, -3.242F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 5.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2833F, KeyframeAnimations.degreeVec(-2.2522F, 0.0F, 5.9696F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-4.0F, 0.0F, 3.242F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2833F, KeyframeAnimations.degreeVec(-1.7507F, 0.0F, -3.0753F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7833F, KeyframeAnimations.degreeVec(2.2522F, 0.0F, -5.9696F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(4.0F, 0.0F, -3.242F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 5.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.2833F, KeyframeAnimations.degreeVec(-2.2522F, 0.0F, 5.9696F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("gills", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(-0.375F, KeyframeAnimations.scaleVec(1.0F, 0.94F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.scaleVec(1.0F, 1.06F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.scaleVec(1.0F, 0.94F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.scaleVec(1.0F, 1.06F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.scaleVec(1.0F, 0.94F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.375F, KeyframeAnimations.scaleVec(1.0F, 1.06F, 1.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("rhinophore_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.375F, KeyframeAnimations.degreeVec(5.657F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -6.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(-5.657F, 0.0F, -12.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-8.0F, 0.0F, -6.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(-5.657F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(5.657F, 0.0F, -12.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(8.0F, 0.0F, -6.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.degreeVec(5.657F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -6.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.375F, KeyframeAnimations.degreeVec(-5.657F, 0.0F, -12.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("rhinophore_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.375F, KeyframeAnimations.degreeVec(-4.613F, 0.0F, 2.758F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-7.884F, 0.0F, 11.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(-6.536F, 0.0F, 9.242F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-1.36F, 0.0F, 0.951F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(4.613F, 0.0F, 2.758F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(7.884F, 0.0F, 11.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(6.536F, 0.0F, 9.242F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(1.36F, 0.0F, 0.951F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.degreeVec(-4.613F, 0.0F, 2.758F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(-7.884F, 0.0F, 11.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.375F, KeyframeAnimations.degreeVec(-6.536F, 0.0F, 9.242F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.75F, KeyframeAnimations.degreeVec(0.0F, 4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, 4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.75F, KeyframeAnimations.degreeVec(0.0F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.75F, KeyframeAnimations.degreeVec(0.0F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.75F, KeyframeAnimations.degreeVec(0.0F, 4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static void tideGrazer1(Map<String, AnimationDefinition> map) {
        map.put("walk", AnimationDefinition.Builder.withLength(1.5F).looping()
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.7F, KeyframeAnimations.posVec(0.0F, -0.0108F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.posVec(0.0F, 0.3F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.posVec(0.0F, -0.0108F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.posVec(0.0F, 0.3F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(-0.375F, KeyframeAnimations.scaleVec(1.04F, 0.96F, 0.92F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.scaleVec(0.96F, 1.04F, 1.08F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.scaleVec(1.04F, 0.96F, 0.92F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.scaleVec(0.96F, 1.04F, 1.08F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.375F, KeyframeAnimations.degreeVec(-6.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(6.0F, -3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(-6.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(6.0F, -3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.375F, KeyframeAnimations.posVec(0.0F, 0.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.posVec(0.0F, 0.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.375F, KeyframeAnimations.degreeVec(-0.146F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(4.998F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.146F, 4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-4.998F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(-0.146F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(4.998F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(0.146F, 4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.75F, KeyframeAnimations.posVec(0.0F, 0.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.posVec(0.0F, 0.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.posVec(0.0F, 0.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("skirt_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.375F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.625F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.124F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("skirt_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.661F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -11.781F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.441F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -0.661F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 11.781F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.441F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.661F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -11.781F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.441F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -0.661F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 11.781F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.441F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.375F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.661F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -11.781F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.625F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.441F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("gills", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.375F, KeyframeAnimations.degreeVec(-2.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(-10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(-2.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(-10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("rhinophore_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(14.0F, 0.0F, -8.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(14.0F, 0.0F, -8.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("rhinophore_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(14.0F, 0.0F, 8.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(14.0F, 0.0F, 8.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static void tideGrazer2(Map<String, AnimationDefinition> map) {
        map.put("graze", AnimationDefinition.Builder.withLength(2.0F).looping()
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.25F, KeyframeAnimations.degreeVec(-9.103F, 4.2352F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-13.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(-16.897F, -4.2353F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-13.0F, -6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-9.103F, -4.2352F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(-16.897F, 4.2352F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-13.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(-9.103F, 4.2352F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-13.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(-16.897F, -4.2353F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 1.2F, -0.5F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, 1.2F, -0.5F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-4.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-4.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(6.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(6.0F, -3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(6.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(6.0F, -3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("rhinophore_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.25F, KeyframeAnimations.degreeVec(16.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(10.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(4.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(16.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(4.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(16.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(10.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(4.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("rhinophore_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.25F, KeyframeAnimations.degreeVec(13.242F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(4.951F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(6.758F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(15.049F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(13.242F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(4.951F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(6.758F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(15.049F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(13.242F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(4.951F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(6.758F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("gills", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(3.0F, 0.0F, -4.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-3.0F, 0.0F, 4.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(3.0F, 0.0F, -4.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(-3.0F, 0.0F, 4.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static LayerDefinition tideGrazerBaby() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -2.5F, -4.0F, 6.0F, 4.0F, 8.0F)
                .texOffs(36, 12).addBox(-2.0F, -3.5F, -3.0F, 4.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 21.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("skirt_left", CubeListBuilder.create()
                .texOffs(0, 12).addBox(-1.0F, 0.0F, -4.0F, 1.0F, 1.0F, 8.0F), PartPose.offsetAndRotation(-3.0F, 1.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p1.addOrReplaceChild("skirt_right", CubeListBuilder.create()
                .texOffs(18, 12).addBox(0.0F, 0.0F, -4.0F, 1.0F, 1.0F, 8.0F), PartPose.offsetAndRotation(3.0F, 1.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p4 = p1.addOrReplaceChild("gills", CubeListBuilder.create()
                .texOffs(26, 21).addBox(1.0F, -3.0F, 0.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(14, 21).addBox(-1.0F, -4.0F, -1.0F, 1.0F, 4.0F, 1.0F)
                .texOffs(30, 21).addBox(-2.0F, -3.0F, 0.0F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -3.5F, 1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(28, 0).addBox(-3.0F, -3.5F, -4.0F, 6.0F, 5.0F, 4.0F)
                .texOffs(42, 21).addBox(-3.0F, 1.5F, -5.0F, 6.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("rhinophore_left", CubeListBuilder.create()
                .texOffs(34, 21).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-1.5F, -3.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p7 = p5.addOrReplaceChild("rhinophore_right", CubeListBuilder.create()
                .texOffs(38, 21).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(1.5F, -3.5F, -2.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p8 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 21).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 3.0F, 3.0F)
                .texOffs(18, 21).addBox(-1.0F, -1.0F, 3.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.5F, 4.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static void tideGrazerBaby0(Map<String, AnimationDefinition> map) {
        map.put("idle", AnimationDefinition.Builder.withLength(3.0F).looping()
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(-0.75F, KeyframeAnimations.scaleVec(0.98F, 1.03F, 0.99F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.scaleVec(1.02F, 0.97F, 1.01F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.scaleVec(0.98F, 1.03F, 0.99F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.75F, KeyframeAnimations.scaleVec(1.02F, 0.97F, 1.01F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("gills", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.75F, KeyframeAnimations.degreeVec(4.0F, 0.0F, -3.242F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 5.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2833F, KeyframeAnimations.degreeVec(-2.2522F, 0.0F, 5.9696F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-4.0F, 0.0F, 3.242F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2833F, KeyframeAnimations.degreeVec(-1.7507F, 0.0F, -3.0753F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7833F, KeyframeAnimations.degreeVec(2.2522F, 0.0F, -5.9696F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(4.0F, 0.0F, -3.242F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 5.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.2833F, KeyframeAnimations.degreeVec(-2.2522F, 0.0F, 5.9696F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("gills", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(-0.375F, KeyframeAnimations.scaleVec(1.0F, 0.94F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.scaleVec(1.0F, 1.06F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.scaleVec(1.0F, 0.94F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.scaleVec(1.0F, 1.06F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.scaleVec(1.0F, 0.94F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.375F, KeyframeAnimations.scaleVec(1.0F, 1.06F, 1.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("rhinophore_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.375F, KeyframeAnimations.degreeVec(5.657F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -6.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(-5.657F, 0.0F, -12.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-8.0F, 0.0F, -6.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(-5.657F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(5.657F, 0.0F, -12.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(8.0F, 0.0F, -6.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.degreeVec(5.657F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -6.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.375F, KeyframeAnimations.degreeVec(-5.657F, 0.0F, -12.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("rhinophore_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.375F, KeyframeAnimations.degreeVec(-4.613F, 0.0F, 2.758F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-7.884F, 0.0F, 11.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(-6.536F, 0.0F, 9.242F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-1.36F, 0.0F, 0.951F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(4.613F, 0.0F, 2.758F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(7.884F, 0.0F, 11.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(6.536F, 0.0F, 9.242F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(1.36F, 0.0F, 0.951F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.degreeVec(-4.613F, 0.0F, 2.758F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(-7.884F, 0.0F, 11.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.375F, KeyframeAnimations.degreeVec(-6.536F, 0.0F, 9.242F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.75F, KeyframeAnimations.degreeVec(0.0F, 4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, 4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.75F, KeyframeAnimations.degreeVec(0.0F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.75F, KeyframeAnimations.degreeVec(0.0F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.75F, KeyframeAnimations.degreeVec(0.0F, 4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static void tideGrazerBaby1(Map<String, AnimationDefinition> map) {
        map.put("walk", AnimationDefinition.Builder.withLength(1.5F).looping()
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.7F, KeyframeAnimations.posVec(0.0F, -0.0108F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.posVec(0.0F, 0.3F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.posVec(0.0F, -0.0108F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.posVec(0.0F, 0.3F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(-0.375F, KeyframeAnimations.scaleVec(1.04F, 0.96F, 0.92F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.scaleVec(0.96F, 1.04F, 1.08F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.scaleVec(1.04F, 0.96F, 0.92F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.scaleVec(0.96F, 1.04F, 1.08F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.375F, KeyframeAnimations.degreeVec(-6.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(6.0F, -3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(-6.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(6.0F, -3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.375F, KeyframeAnimations.posVec(0.0F, 0.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.posVec(0.0F, 0.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.375F, KeyframeAnimations.degreeVec(-0.146F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(4.998F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.146F, 4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-4.998F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(-0.146F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(4.998F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(0.146F, 4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.75F, KeyframeAnimations.posVec(0.0F, 0.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.posVec(0.0F, 0.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.posVec(0.0F, 0.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("skirt_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.375F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.625F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.124F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("skirt_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.661F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -11.781F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.441F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -0.661F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 11.781F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.441F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.661F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -11.781F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.441F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -0.661F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 11.781F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 12.441F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.375F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.661F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -11.781F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.625F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -12.441F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("gills", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.375F, KeyframeAnimations.degreeVec(-2.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(-10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(-2.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(-10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("rhinophore_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(14.0F, 0.0F, -8.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(14.0F, 0.0F, -8.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("rhinophore_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(14.0F, 0.0F, 8.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(14.0F, 0.0F, 8.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static void tideGrazerBaby2(Map<String, AnimationDefinition> map) {
        map.put("graze", AnimationDefinition.Builder.withLength(2.0F).looping()
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.25F, KeyframeAnimations.degreeVec(-9.103F, 4.2352F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-13.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(-16.897F, -4.2353F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-13.0F, -6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-9.103F, -4.2352F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(-16.897F, 4.2352F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-13.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(-9.103F, 4.2352F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-13.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(-16.897F, -4.2353F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 1.2F, -0.5F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, 1.2F, -0.5F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-4.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-4.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(6.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(6.0F, -3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(6.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(6.0F, -3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("rhinophore_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.25F, KeyframeAnimations.degreeVec(16.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(10.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(4.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(16.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(4.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(16.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(10.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(4.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("rhinophore_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.25F, KeyframeAnimations.degreeVec(13.242F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(4.951F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(6.758F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(15.049F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(13.242F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(4.951F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(6.758F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(15.049F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(13.242F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(4.951F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(6.758F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("gills", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(3.0F, 0.0F, -4.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-3.0F, 0.0F, 4.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(3.0F, 0.0F, -4.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(-3.0F, 0.0F, 4.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static LayerDefinition airMinnow() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -2.0F, -4.0F, 2.0F, 4.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 20.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("dorsal_fin", CubeListBuilder.create()
                .texOffs(0, 11).addBox(0.0F, -8.0F, -1.0F, 0.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("Dfin_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -8.0F, 3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p4 = p1.addOrReplaceChild("fin_right", CubeListBuilder.create()
                .texOffs(20, 12).addBox(0.0F, 0.0F, -1.0F, 3.0F, 0.0F, 3.0F), PartPose.offsetAndRotation(1.0F, 1.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p5 = p4.addOrReplaceChild("Rfin_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(3.0F, 0.0F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p6 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(20, 0).addBox(0.0F, -3.0F, 0.0F, 0.0F, 6.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("fin_left", CubeListBuilder.create()
                .texOffs(20, 16).addBox(-3.0F, 0.0F, -1.0F, 3.0F, 0.0F, 3.0F), PartPose.offsetAndRotation(-1.0F, 1.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p8 = p7.addOrReplaceChild("Lfin_tip", CubeListBuilder.create(), PartPose.offsetAndRotation(-3.0F, 0.0F, 2.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    private static void airMinnow0(Map<String, AnimationDefinition> map) {
        map.put("swim", AnimationDefinition.Builder.withLength(0.6F).looping()
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.075F, KeyframeAnimations.degreeVec(0.0F, -7.071F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.075F, KeyframeAnimations.degreeVec(0.0F, 7.071F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(0.0F, 10.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.225F, KeyframeAnimations.degreeVec(0.0F, 7.071F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, -7.071F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.45F, KeyframeAnimations.degreeVec(0.0F, -10.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.525F, KeyframeAnimations.degreeVec(0.0F, -7.071F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.675F, KeyframeAnimations.degreeVec(0.0F, 7.071F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.075F, KeyframeAnimations.degreeVec(0.0F, 29.803F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 23.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.075F, KeyframeAnimations.degreeVec(0.0F, 3.431F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(0.0F, -18.648F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.225F, KeyframeAnimations.degreeVec(0.0F, -29.803F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, -23.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, -3.431F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.45F, KeyframeAnimations.degreeVec(0.0F, 18.648F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.525F, KeyframeAnimations.degreeVec(0.0F, 29.803F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 23.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.675F, KeyframeAnimations.degreeVec(0.0F, 3.431F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.075F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 5.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 25.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.075F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 45.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 25.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.225F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 5.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 25.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 45.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.45F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 25.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.525F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 5.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 25.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.675F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 45.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.075F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -5.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -25.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.075F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -45.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -25.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.225F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -5.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -25.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -45.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.45F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -25.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.525F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -5.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -25.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.675F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -45.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("dorsal_fin", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR))).build());
    }

    private static void airMinnow1(Map<String, AnimationDefinition> map) {
        map.put("swimslow", AnimationDefinition.Builder.withLength(2.0F).looping()
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.25F, KeyframeAnimations.degreeVec(0.0F, -3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 7.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(0.0F, -3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, -7.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(0.0F, -3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.05F, KeyframeAnimations.degreeVec(0.0F, 0.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1F, KeyframeAnimations.degreeVec(0.0F, 1.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(0.0F, 1.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2F, KeyframeAnimations.degreeVec(0.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 5.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(0.0F, 10.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 15.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 10.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.05F, KeyframeAnimations.degreeVec(0.0F, -0.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.1F, KeyframeAnimations.degreeVec(0.0F, -1.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.15F, KeyframeAnimations.degreeVec(0.0F, -1.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, -3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(0.0F, -5.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, -10.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.05F, KeyframeAnimations.degreeVec(0.0F, 0.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.0333F, KeyframeAnimations.degreeVec(4.1439F, -0.2097F, 6.222F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(4.3699F, -0.2507F, 6.5628F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.0333F, KeyframeAnimations.degreeVec(4.2535F, -0.2439F, 6.3879F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.05F, KeyframeAnimations.degreeVec(4.1944F, -0.2322F, 6.2987F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.0667F, KeyframeAnimations.degreeVec(4.1345F, -0.2162F, 6.2081F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.degreeVec(4.0123F, -0.1749F, 6.023F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1333F, KeyframeAnimations.degreeVec(3.8866F, -0.1272F, 5.8325F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(3.8224F, -0.1032F, 5.7352F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1667F, KeyframeAnimations.degreeVec(3.7571F, -0.0804F, 5.6364F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.degreeVec(3.6234F, -0.0418F, 5.4344F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(3.4851F, -0.0187F, 5.2264F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(3.4142F, -0.0154F, 5.12F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2667F, KeyframeAnimations.degreeVec(3.1955F, -0.1659F, 4.7975F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(2.7523F, -0.58F, 4.145F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3333F, KeyframeAnimations.degreeVec(2.3034F, -1.0884F, 3.4822F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3667F, KeyframeAnimations.degreeVec(1.8502F, -1.6222F, 2.8085F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(1.3937F, -2.1112F, 2.1234F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4333F, KeyframeAnimations.degreeVec(0.9338F, -2.4835F, 1.4267F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.degreeVec(0.7023F, -2.6032F, 1.0741F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4667F, KeyframeAnimations.degreeVec(0.4697F, -2.6666F, 0.7187F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, -2.588F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5333F, KeyframeAnimations.degreeVec(-0.4697F, -2.6666F, -0.7187F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5667F, KeyframeAnimations.degreeVec(-0.9338F, -2.4835F, -1.4267F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(-1.3937F, -2.1112F, -2.1234F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6333F, KeyframeAnimations.degreeVec(-1.8502F, -1.6222F, -2.8085F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6667F, KeyframeAnimations.degreeVec(-2.3034F, -1.0884F, -3.4822F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.7F, KeyframeAnimations.degreeVec(-2.7523F, -0.58F, -4.145F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.7333F, KeyframeAnimations.degreeVec(-3.1955F, -0.1659F, -4.7975F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-3.4142F, -0.0154F, -5.12F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.7667F, KeyframeAnimations.degreeVec(-3.4851F, -0.0187F, -5.2264F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(-3.6234F, -0.0418F, -5.4344F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8333F, KeyframeAnimations.degreeVec(-3.7571F, -0.0804F, -5.6364F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8667F, KeyframeAnimations.degreeVec(-3.8866F, -0.1272F, -5.8325F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(-4.0123F, -0.1749F, -6.023F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.9333F, KeyframeAnimations.degreeVec(-4.1345F, -0.2162F, -6.2081F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.9667F, KeyframeAnimations.degreeVec(-4.2535F, -0.2439F, -6.3879F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(-4.3699F, -0.2507F, -6.5628F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.0333F, KeyframeAnimations.degreeVec(-4.1439F, -0.2097F, -6.222F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.05F, KeyframeAnimations.degreeVec(-4.0329F, -0.1914F, -6.0547F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.0667F, KeyframeAnimations.degreeVec(-3.9233F, -0.1733F, -5.8894F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.1F, KeyframeAnimations.degreeVec(-3.7079F, -0.1339F, -5.5648F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.1333F, KeyframeAnimations.degreeVec(-3.4978F, -0.0842F, -5.2478F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.15F, KeyframeAnimations.degreeVec(-3.3947F, -0.0531F, -5.0922F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.1667F, KeyframeAnimations.degreeVec(-3.2929F, -0.0166F, -4.9383F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(-3.0933F, 0.076F, -4.636F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.2333F, KeyframeAnimations.degreeVec(-2.8988F, 0.2012F, -4.3407F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(-2.8035F, 0.2783F, -4.1957F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.2667F, KeyframeAnimations.degreeVec(-2.6149F, 0.4886F, -3.9076F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.3F, KeyframeAnimations.degreeVec(-2.2401F, 1.014F, -3.3352F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.3333F, KeyframeAnimations.degreeVec(-1.8669F, 1.6218F, -2.7677F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.3667F, KeyframeAnimations.degreeVec(-1.4938F, 2.2438F, -2.205F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.4F, KeyframeAnimations.degreeVec(-1.1201F, 2.8124F, -1.6469F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.4333F, KeyframeAnimations.degreeVec(-0.7458F, 3.2611F, -1.0933F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.4667F, KeyframeAnimations.degreeVec(-0.3719F, 3.5239F, -0.5442F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 3.5347F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.5333F, KeyframeAnimations.degreeVec(0.3719F, 3.5239F, 0.5442F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.5667F, KeyframeAnimations.degreeVec(0.7458F, 3.2611F, 1.0933F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(1.1201F, 2.8124F, 1.6469F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.6333F, KeyframeAnimations.degreeVec(1.4938F, 2.2438F, 2.205F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.6667F, KeyframeAnimations.degreeVec(1.8669F, 1.6218F, 2.7677F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.7F, KeyframeAnimations.degreeVec(2.2401F, 1.014F, 3.3352F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.7333F, KeyframeAnimations.degreeVec(2.6149F, 0.4886F, 3.9076F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(2.8035F, 0.2783F, 4.1957F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.7667F, KeyframeAnimations.degreeVec(2.8988F, 0.2012F, 4.3407F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.8F, KeyframeAnimations.degreeVec(3.0933F, 0.076F, 4.636F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.8333F, KeyframeAnimations.degreeVec(3.2929F, -0.0166F, 4.9383F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.8667F, KeyframeAnimations.degreeVec(3.4978F, -0.0842F, 5.2478F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.9F, KeyframeAnimations.degreeVec(3.7079F, -0.1339F, 5.5648F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.9333F, KeyframeAnimations.degreeVec(3.9233F, -0.1733F, 5.8894F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.9667F, KeyframeAnimations.degreeVec(4.1439F, -0.2097F, 6.222F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(4.3699F, -0.2507F, 6.5628F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(2.0333F, KeyframeAnimations.degreeVec(4.2535F, -0.2439F, 6.3879F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("fin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.0333F, KeyframeAnimations.degreeVec(-4.2535F, 0.2439F, 6.3879F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-4.3699F, 0.2507F, 6.5628F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.0333F, KeyframeAnimations.degreeVec(-4.1439F, 0.2097F, 6.222F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.05F, KeyframeAnimations.degreeVec(-4.0329F, 0.1914F, 6.0547F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.0667F, KeyframeAnimations.degreeVec(-3.9233F, 0.1733F, 5.8894F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.degreeVec(-3.7079F, 0.1339F, 5.5648F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1333F, KeyframeAnimations.degreeVec(-3.4978F, 0.0842F, 5.2478F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(-3.3947F, 0.0531F, 5.0922F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1667F, KeyframeAnimations.degreeVec(-3.2929F, 0.0166F, 4.9383F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.degreeVec(-3.0933F, -0.076F, 4.636F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(-2.8988F, -0.2012F, 4.3407F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(-2.8035F, -0.2783F, 4.1957F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2667F, KeyframeAnimations.degreeVec(-2.6149F, -0.4886F, 3.9076F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(-2.2401F, -1.014F, 3.3352F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3333F, KeyframeAnimations.degreeVec(-1.8669F, -1.6218F, 2.7677F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3667F, KeyframeAnimations.degreeVec(-1.4938F, -2.2438F, 2.205F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(-1.1201F, -2.8124F, 1.6469F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4333F, KeyframeAnimations.degreeVec(-0.7458F, -3.2611F, 1.0933F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.degreeVec(-0.5588F, -3.4199F, 0.8182F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4667F, KeyframeAnimations.degreeVec(-0.3719F, -3.5239F, 0.5442F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, -3.5347F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5333F, KeyframeAnimations.degreeVec(0.3719F, -3.5239F, -0.5442F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5667F, KeyframeAnimations.degreeVec(0.7458F, -3.2611F, -1.0933F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(1.1201F, -2.8124F, -1.6469F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6333F, KeyframeAnimations.degreeVec(1.4938F, -2.2438F, -2.205F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6667F, KeyframeAnimations.degreeVec(1.8669F, -1.6218F, -2.7677F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.7F, KeyframeAnimations.degreeVec(2.2401F, -1.014F, -3.3352F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.7333F, KeyframeAnimations.degreeVec(2.6149F, -0.4886F, -3.9076F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(2.8035F, -0.2783F, -4.1957F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.7667F, KeyframeAnimations.degreeVec(2.8988F, -0.2012F, -4.3407F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(3.0933F, -0.076F, -4.636F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8333F, KeyframeAnimations.degreeVec(3.2929F, 0.0166F, -4.9383F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8667F, KeyframeAnimations.degreeVec(3.4978F, 0.0842F, -5.2478F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(3.7079F, 0.1339F, -5.5648F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.9333F, KeyframeAnimations.degreeVec(3.9233F, 0.1733F, -5.8894F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.9667F, KeyframeAnimations.degreeVec(4.1439F, 0.2097F, -6.222F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(4.3699F, 0.2507F, -6.5628F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.0333F, KeyframeAnimations.degreeVec(4.2535F, 0.2439F, -6.3879F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.05F, KeyframeAnimations.degreeVec(4.1944F, 0.2322F, -6.2987F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.0667F, KeyframeAnimations.degreeVec(4.1345F, 0.2162F, -6.2081F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.1F, KeyframeAnimations.degreeVec(4.0123F, 0.1749F, -6.023F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.1333F, KeyframeAnimations.degreeVec(3.8866F, 0.1272F, -5.8325F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.15F, KeyframeAnimations.degreeVec(3.8224F, 0.1032F, -5.7352F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.1667F, KeyframeAnimations.degreeVec(3.7571F, 0.0804F, -5.6364F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(3.6234F, 0.0418F, -5.4344F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.2333F, KeyframeAnimations.degreeVec(3.4851F, 0.0187F, -5.2264F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(3.4142F, 0.0154F, -5.12F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.2667F, KeyframeAnimations.degreeVec(3.1955F, 0.1659F, -4.7975F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.3F, KeyframeAnimations.degreeVec(2.7523F, 0.58F, -4.145F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.3333F, KeyframeAnimations.degreeVec(2.3034F, 1.0884F, -3.4822F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.3667F, KeyframeAnimations.degreeVec(1.8502F, 1.6222F, -2.8085F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.4F, KeyframeAnimations.degreeVec(1.3937F, 2.1112F, -2.1234F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.4333F, KeyframeAnimations.degreeVec(0.9338F, 2.4835F, -1.4267F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.4667F, KeyframeAnimations.degreeVec(0.4697F, 2.6666F, -0.7187F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 2.588F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.5333F, KeyframeAnimations.degreeVec(-0.4697F, 2.6666F, 0.7187F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.5667F, KeyframeAnimations.degreeVec(-0.9338F, 2.4835F, 1.4267F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(-1.3937F, 2.1112F, 2.1234F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.6333F, KeyframeAnimations.degreeVec(-1.8502F, 1.6222F, 2.8085F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.6667F, KeyframeAnimations.degreeVec(-2.3034F, 1.0884F, 3.4822F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.7F, KeyframeAnimations.degreeVec(-2.7523F, 0.58F, 4.145F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.7333F, KeyframeAnimations.degreeVec(-3.1955F, 0.1659F, 4.7975F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(-3.4142F, 0.0154F, 5.12F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.7667F, KeyframeAnimations.degreeVec(-3.4851F, 0.0187F, 5.2264F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.8F, KeyframeAnimations.degreeVec(-3.6234F, 0.0418F, 5.4344F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.8333F, KeyframeAnimations.degreeVec(-3.7571F, 0.0804F, 5.6364F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.8667F, KeyframeAnimations.degreeVec(-3.8866F, 0.1272F, 5.8325F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.9F, KeyframeAnimations.degreeVec(-4.0123F, 0.1749F, 6.023F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.9333F, KeyframeAnimations.degreeVec(-4.1345F, 0.2162F, 6.2081F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.9667F, KeyframeAnimations.degreeVec(-4.2535F, 0.2439F, 6.3879F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-4.3699F, 0.2507F, 6.5628F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(2.0333F, KeyframeAnimations.degreeVec(-4.1439F, 0.2097F, 6.222F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("dorsal_fin", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.0333F, KeyframeAnimations.degreeVec(-0.0319F, 0.0013F, 0.0034F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.0333F, KeyframeAnimations.degreeVec(-0.0319F, -0.0013F, -0.0034F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.05F, KeyframeAnimations.degreeVec(-0.0481F, -0.0014F, -0.0036F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.0667F, KeyframeAnimations.degreeVec(-0.0647F, -0.0012F, -0.0033F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.degreeVec(-0.0984F, -0.0008F, -0.0021F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1333F, KeyframeAnimations.degreeVec(-0.133F, -0.0008F, -0.002F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(-0.1507F, -0.0012F, -0.0032F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1667F, KeyframeAnimations.degreeVec(-0.1687F, -0.0021F, -0.0056F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.degreeVec(-0.2052F, -0.0057F, -0.0151F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(-0.2427F, -0.0124F, -0.0329F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(-0.2618F, -0.0173F, -0.0457F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2667F, KeyframeAnimations.degreeVec(-0.292F, 0.0206F, 0.0544F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(-0.3566F, 0.0837F, 0.2212F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3333F, KeyframeAnimations.degreeVec(-0.4276F, 0.1367F, 0.3604F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3667F, KeyframeAnimations.degreeVec(-0.5049F, 0.1875F, 0.4933F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(-0.5881F, 0.2442F, 0.6411F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4333F, KeyframeAnimations.degreeVec(-0.6756F, 0.3152F, 0.8256F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.degreeVec(-0.7202F, 0.3587F, 0.9384F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4667F, KeyframeAnimations.degreeVec(-0.6952F, 0.29F, 0.7592F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-0.6405F, 0.1772F, 0.4646F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5333F, KeyframeAnimations.degreeVec(-0.5828F, 0.101F, 0.2653F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5667F, KeyframeAnimations.degreeVec(-0.5256F, 0.0556F, 0.1463F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(-0.4706F, 0.0325F, 0.0855F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6333F, KeyframeAnimations.degreeVec(-0.4185F, 0.0232F, 0.0612F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6667F, KeyframeAnimations.degreeVec(-0.3697F, 0.0197F, 0.0519F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.7F, KeyframeAnimations.degreeVec(-0.3241F, 0.0137F, 0.0362F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.7333F, KeyframeAnimations.degreeVec(-0.2818F, -0.0027F, -0.0072F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-0.2618F, -0.0173F, -0.0457F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.7667F, KeyframeAnimations.degreeVec(-0.2427F, -0.0124F, -0.0329F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(-0.2052F, -0.0057F, -0.0151F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8333F, KeyframeAnimations.degreeVec(-0.1687F, -0.0021F, -0.0056F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8667F, KeyframeAnimations.degreeVec(-0.133F, -0.0008F, -0.002F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(-0.0984F, -0.0008F, -0.0021F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.9333F, KeyframeAnimations.degreeVec(-0.0647F, -0.0012F, -0.0033F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.9667F, KeyframeAnimations.degreeVec(-0.0319F, -0.0013F, -0.0034F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.0333F, KeyframeAnimations.degreeVec(-0.0319F, 0.0013F, 0.0034F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.05F, KeyframeAnimations.degreeVec(-0.0481F, 0.0014F, 0.0036F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.0667F, KeyframeAnimations.degreeVec(-0.0647F, 0.0012F, 0.0033F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.1F, KeyframeAnimations.degreeVec(-0.0984F, 0.0008F, 0.0021F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.1333F, KeyframeAnimations.degreeVec(-0.133F, 0.0008F, 0.002F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.15F, KeyframeAnimations.degreeVec(-0.1507F, 0.0012F, 0.0032F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.1667F, KeyframeAnimations.degreeVec(-0.1687F, 0.0021F, 0.0056F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(-0.2052F, 0.0057F, 0.0151F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.2333F, KeyframeAnimations.degreeVec(-0.2427F, 0.0124F, 0.0329F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(-0.2618F, 0.0173F, 0.0457F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.2667F, KeyframeAnimations.degreeVec(-0.2858F, -0.0066F, -0.0175F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.3F, KeyframeAnimations.degreeVec(-0.3371F, -0.0417F, -0.1101F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.3333F, KeyframeAnimations.degreeVec(-0.3929F, -0.0664F, -0.1752F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.3667F, KeyframeAnimations.degreeVec(-0.4532F, -0.0888F, -0.2339F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.4F, KeyframeAnimations.degreeVec(-0.5178F, -0.1169F, -0.3075F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.4333F, KeyframeAnimations.degreeVec(-0.5859F, -0.1591F, -0.4176F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.4667F, KeyframeAnimations.degreeVec(-0.656F, -0.2237F, -0.5862F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-0.7255F, -0.3193F, -0.8354F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.5333F, KeyframeAnimations.degreeVec(-0.656F, -0.2237F, -0.5862F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.5667F, KeyframeAnimations.degreeVec(-0.5859F, -0.1591F, -0.4176F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(-0.5178F, -0.1169F, -0.3075F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.6333F, KeyframeAnimations.degreeVec(-0.4532F, -0.0888F, -0.2339F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.6667F, KeyframeAnimations.degreeVec(-0.3929F, -0.0664F, -0.1752F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.7F, KeyframeAnimations.degreeVec(-0.3371F, -0.0417F, -0.1101F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.7333F, KeyframeAnimations.degreeVec(-0.2858F, -0.0066F, -0.0175F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(-0.2618F, 0.0173F, 0.0457F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.7667F, KeyframeAnimations.degreeVec(-0.2427F, 0.0124F, 0.0329F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.8F, KeyframeAnimations.degreeVec(-0.2052F, 0.0057F, 0.0151F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.8333F, KeyframeAnimations.degreeVec(-0.1687F, 0.0021F, 0.0056F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.8667F, KeyframeAnimations.degreeVec(-0.133F, 0.0008F, 0.002F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.9F, KeyframeAnimations.degreeVec(-0.0984F, 0.0008F, 0.0021F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.9333F, KeyframeAnimations.degreeVec(-0.0647F, 0.0012F, 0.0033F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.9667F, KeyframeAnimations.degreeVec(-0.0319F, 0.0013F, 0.0034F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(2.0333F, KeyframeAnimations.degreeVec(-0.0319F, -0.0013F, -0.0034F), AnimationChannel.Interpolations.LINEAR))).build());
    }

    private static LayerDefinition coralbackTurtle() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 33).addBox(-13.0F, 1.0F, -13.0F, 26.0F, 2.0F, 26.0F)
                .texOffs(0, 0).addBox(-15.0F, -1.0F, -15.0F, 30.0F, 3.0F, 30.0F)
                .texOffs(120, 0).addBox(-13.0F, -7.0F, -13.0F, 26.0F, 6.0F, 26.0F)
                .texOffs(104, 33).addBox(-10.0F, -11.0F, -10.0F, 20.0F, 4.0F, 20.0F)
                .texOffs(184, 33).addBox(-8.0F, -13.0F, -8.0F, 16.0F, 2.0F, 16.0F)
                .texOffs(184, 61).addBox(10.0F, -11.0F, -4.0F, 1.0F, 2.0F, 7.0F)
                .texOffs(80, 78).addBox(-11.0F, -11.0F, -2.0F, 1.0F, 2.0F, 5.0F)
                .texOffs(146, 78).addBox(-3.0F, -11.0F, 10.0F, 6.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("coral", CubeListBuilder.create()
                .texOffs(200, 61).addBox(4.0F, -7.0F, -5.0F, 2.0F, 7.0F, 2.0F)
                .texOffs(152, 61).addBox(1.0F, -8.0F, -8.0F, 8.0F, 1.0F, 8.0F)
                .texOffs(144, 61).addBox(-5.0F, -9.0F, 1.0F, 2.0F, 9.0F, 2.0F)
                .texOffs(160, 78).addBox(-8.0F, -5.0F, 1.0F, 3.0F, 1.0F, 1.0F)
                .texOffs(134, 78).addBox(-8.0F, -8.0F, 1.0F, 1.0F, 4.0F, 1.0F)
                .texOffs(168, 78).addBox(-3.0F, -7.0F, 1.0F, 2.0F, 1.0F, 1.0F)
                .texOffs(138, 78).addBox(-2.0F, -9.0F, 1.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(72, 78).addBox(3.0F, -6.0F, 3.0F, 2.0F, 6.0F, 2.0F)
                .texOffs(92, 78).addBox(0.0F, -4.0F, 5.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(142, 78).addBox(6.0F, -3.0F, 6.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(34, 78).addBox(-6.0F, -3.0F, -7.0F, 5.0F, 3.0F, 5.0F)
                .texOffs(100, 78).addBox(-7.0F, -5.0F, -5.0F, 1.0F, 5.0F, 1.0F)
                .texOffs(174, 78).addBox(-8.0F, -4.0F, -5.0F, 2.0F, 1.0F, 1.0F)
                .texOffs(120, 78).addBox(5.0F, -1.0F, -2.0F, 3.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(0.0F, -13.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(118, 61).addBox(-3.0F, -2.0F, -6.0F, 6.0F, 5.0F, 7.0F)
                .texOffs(0, 61).addBox(-5.0F, -4.0F, -15.0F, 10.0F, 8.0F, 9.0F)
                .texOffs(104, 78).addBox(-3.0F, 1.0F, -17.0F, 6.0F, 3.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p4 = p1.addOrReplaceChild("flipper_left", CubeListBuilder.create()
                .texOffs(208, 61).addBox(-11.0F, -1.0F, -3.0F, 11.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(-13.0F, 0.0F, -9.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
                .texOffs(38, 61).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 8.0F, 5.0F), PartPose.offsetAndRotation(-10.5F, 2.0F, -8.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p6 = p1.addOrReplaceChild("leg_back_left", CubeListBuilder.create()
                .texOffs(58, 61).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 8.0F, 5.0F), PartPose.offsetAndRotation(-10.5F, 2.0F, 8.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("flipper_right", CubeListBuilder.create()
                .texOffs(0, 78).addBox(0.0F, -1.0F, -3.0F, 11.0F, 2.0F, 6.0F), PartPose.offsetAndRotation(13.0F, 0.0F, -9.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p8 = p1.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
                .texOffs(78, 61).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 8.0F, 5.0F), PartPose.offsetAndRotation(10.5F, 2.0F, -8.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p9 = p1.addOrReplaceChild("leg_back_right", CubeListBuilder.create()
                .texOffs(98, 61).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 8.0F, 5.0F), PartPose.offsetAndRotation(10.5F, 2.0F, 8.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition p10 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(54, 78).addBox(-2.0F, -1.0F, 0.0F, 4.0F, 3.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 1.0F, 13.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    private static void coralbackTurtle0(Map<String, AnimationDefinition> map) {
        map.put("idle", AnimationDefinition.Builder.withLength(4.0F).looping()
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5333F, KeyframeAnimations.degreeVec(2.9709F, 0.383F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, -2.397F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3167F, KeyframeAnimations.degreeVec(-1.9123F, -6.2276F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7833F, KeyframeAnimations.degreeVec(-3.7628F, -9.5259F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(-4.0F, -8.776F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6167F, KeyframeAnimations.degreeVec(-2.2576F, -0.7721F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1F, KeyframeAnimations.degreeVec(0.6169F, 2.5647F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(4.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.4667F, KeyframeAnimations.degreeVec(2.9709F, 0.383F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.degreeVec(0.0F, -2.397F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.3167F, KeyframeAnimations.degreeVec(-1.9123F, -6.2276F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(-0.5F, KeyframeAnimations.scaleVec(1.0F, 0.985F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.scaleVec(1.0F, 1.015F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.scaleVec(1.0F, 0.985F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.scaleVec(1.0F, 1.015F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.5F, KeyframeAnimations.scaleVec(1.0F, 0.985F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.5F, KeyframeAnimations.scaleVec(1.0F, 1.015F, 1.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, -6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(0.0F, -6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.5F, KeyframeAnimations.degreeVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.5F, KeyframeAnimations.degreeVec(0.0F, -6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static void coralbackTurtle1(Map<String, AnimationDefinition> map) {
        map.put("walk", AnimationDefinition.Builder.withLength(2.0F).looping()
            .addAnimation("leg_front_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2333F, KeyframeAnimations.degreeVec(14.678F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1833F, KeyframeAnimations.degreeVec(-11.9459F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-22.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8833F, KeyframeAnimations.degreeVec(-7.9153F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2833F, KeyframeAnimations.degreeVec(17.1057F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(22.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7667F, KeyframeAnimations.degreeVec(14.678F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1833F, KeyframeAnimations.degreeVec(-11.9459F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_front_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.55F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.55F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.45F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, 1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.55F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_front_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2333F, KeyframeAnimations.degreeVec(-14.678F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1833F, KeyframeAnimations.degreeVec(11.9459F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(22.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8833F, KeyframeAnimations.degreeVec(7.9153F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2833F, KeyframeAnimations.degreeVec(-17.1057F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-22.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7667F, KeyframeAnimations.degreeVec(-14.678F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1833F, KeyframeAnimations.degreeVec(11.9459F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_front_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.45F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.45F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.posVec(0.0F, 1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.55F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.45F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_back_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2333F, KeyframeAnimations.degreeVec(-14.678F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1833F, KeyframeAnimations.degreeVec(11.9459F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(22.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8833F, KeyframeAnimations.degreeVec(7.9153F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2833F, KeyframeAnimations.degreeVec(-17.1057F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-22.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7667F, KeyframeAnimations.degreeVec(-14.678F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1833F, KeyframeAnimations.degreeVec(11.9459F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_back_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.45F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.45F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.posVec(0.0F, 1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.55F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.45F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_back_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2333F, KeyframeAnimations.degreeVec(14.678F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1833F, KeyframeAnimations.degreeVec(-11.9459F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-22.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8833F, KeyframeAnimations.degreeVec(-7.9153F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2833F, KeyframeAnimations.degreeVec(17.1057F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(22.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7667F, KeyframeAnimations.degreeVec(14.678F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1833F, KeyframeAnimations.degreeVec(-11.9459F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_back_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.55F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.55F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.45F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, 1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.55F, KeyframeAnimations.posVec(0.0F, -0.0441F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -2.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 2.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -2.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 2.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.5F, KeyframeAnimations.posVec(0.0F, 0.4F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.posVec(0.0F, 0.4F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.posVec(0.0F, 0.4F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.posVec(0.0F, 0.4F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.25F, KeyframeAnimations.degreeVec(2.9227F, 3.5294F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(-2.9228F, -3.5294F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, -5.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(2.9227F, -3.5294F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(-2.9227F, 3.5294F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 5.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(2.9227F, 3.5294F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(-2.9228F, -3.5294F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("flipper_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1833F, KeyframeAnimations.degreeVec(0.0F, 9.7739F, 5.656F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(0.0F, -12.0089F, 15.3373F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, -18.0F, 18.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7167F, KeyframeAnimations.degreeVec(0.0F, -13.9949F, 16.2199F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.1167F, KeyframeAnimations.degreeVec(0.0F, 6.4762F, 7.1217F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 18.0F, 2.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8167F, KeyframeAnimations.degreeVec(0.0F, 9.7739F, 5.656F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.2333F, KeyframeAnimations.degreeVec(0.0F, -12.0089F, 15.3373F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("flipper_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1833F, KeyframeAnimations.degreeVec(0.0F, 9.7739F, -5.656F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(0.0F, -12.0089F, -15.3373F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, -18.0F, -18.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7167F, KeyframeAnimations.degreeVec(0.0F, -13.9949F, -16.2199F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.1167F, KeyframeAnimations.degreeVec(0.0F, 6.4762F, -7.1217F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 18.0F, -2.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8167F, KeyframeAnimations.degreeVec(0.0F, 9.7739F, -5.656F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -10.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.2333F, KeyframeAnimations.degreeVec(0.0F, -12.0089F, -15.3373F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(0.0F, -8.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 8.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, -8.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(0.0F, 8.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static void coralbackTurtle2(Map<String, AnimationDefinition> map) {
        map.put("swim", AnimationDefinition.Builder.withLength(2.0F).looping()
            .addAnimation("leg_front_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(-42.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-50.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-58.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-42.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-50.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(-58.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_front_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_front_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(-42.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-50.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-58.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-42.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-50.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(-58.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_front_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_back_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(68.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(60.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(52.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(68.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(60.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(52.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_back_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_back_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(68.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(60.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(52.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(68.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(60.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(52.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_back_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, 3.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("flipper_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.3F, KeyframeAnimations.degreeVec(0.0F, 24.2958F, 20.4905F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 35.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2167F, KeyframeAnimations.degreeVec(0.0F, -18.8083F, 27.2131F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3333F, KeyframeAnimations.degreeVec(0.0F, -25.9823F, 17.4973F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6667F, KeyframeAnimations.degreeVec(0.0F, -25.9823F, -17.4973F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, -17.5633F, -28.3449F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -35.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2833F, KeyframeAnimations.degreeVec(0.0F, 23.3256F, -21.9429F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7F, KeyframeAnimations.degreeVec(0.0F, 24.2958F, 20.4905F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 35.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.2167F, KeyframeAnimations.degreeVec(0.0F, -18.8083F, 27.2131F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("flipper_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.3F, KeyframeAnimations.degreeVec(0.0F, 24.2958F, -20.4905F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -35.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2167F, KeyframeAnimations.degreeVec(0.0F, -18.8083F, -27.2131F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3333F, KeyframeAnimations.degreeVec(0.0F, -25.9823F, -17.4973F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6667F, KeyframeAnimations.degreeVec(0.0F, -25.9823F, 17.4973F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, -17.5633F, 28.3449F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 35.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2833F, KeyframeAnimations.degreeVec(0.0F, 23.3256F, 21.9429F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7F, KeyframeAnimations.degreeVec(0.0F, 24.2958F, -20.4905F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -35.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.2167F, KeyframeAnimations.degreeVec(0.0F, -18.8083F, -27.2131F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(3.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(3.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.15F, KeyframeAnimations.posVec(0.0F, -1.4332F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, -1.076F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3167F, KeyframeAnimations.posVec(0.0F, 0.293F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.posVec(0.0F, 1.497F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.posVec(0.0F, 0.2593F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4667F, KeyframeAnimations.posVec(0.0F, -0.9289F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.posVec(0.0F, -1.497F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7833F, KeyframeAnimations.posVec(0.0F, -1.4915F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.85F, KeyframeAnimations.posVec(0.0F, -1.4332F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, -1.076F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.3167F, KeyframeAnimations.posVec(0.0F, 0.293F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(12.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(8.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(4.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(12.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(8.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(4.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(0.0F, 10.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, -10.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 10.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(0.0F, -10.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static void coralbackTurtle3(Map<String, AnimationDefinition> map) {
        map.put("rest", AnimationDefinition.Builder.withLength(4.0F).looping()
            .addAnimation("leg_front_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 5.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.posVec(0.0F, 5.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_front_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 5.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.posVec(0.0F, 5.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_back_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 5.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.posVec(0.0F, 5.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_back_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 5.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.posVec(0.0F, 5.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-1.0F, KeyframeAnimations.posVec(0.0F, -6.7F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, -6.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.posVec(0.0F, -6.3F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.posVec(0.0F, -6.7F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.posVec(0.0F, -6.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(5.0F, KeyframeAnimations.posVec(0.0F, -6.3F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-14.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.degreeVec(-14.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, -0.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.posVec(0.0F, -0.5F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("flipper_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 10.0F, -6.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.degreeVec(0.0F, 10.0F, -6.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("flipper_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 10.0F, 6.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.degreeVec(0.0F, 10.0F, 6.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static void coralbackTurtle4(Map<String, AnimationDefinition> map) {
        map.put("hide", AnimationDefinition.Builder.withLength(0.6F)
            .addAnimation("leg_front_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.posVec(0.0F, 2.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 4.5F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.posVec(0.0F, 5.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.posVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_front_right", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.scaleVec(0.912F, 0.738F, 0.912F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.85F, 0.55F, 0.85F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.scaleVec(0.812F, 0.438F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.scaleVec(0.8F, 0.4F, 0.8F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.posVec(0.0F, -2.844F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, -4.875F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.posVec(0.0F, -6.094F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.posVec(0.0F, -6.5F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_back_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.posVec(0.0F, 2.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 4.5F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.posVec(0.0F, 5.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.posVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_back_right", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.scaleVec(0.912F, 0.738F, 0.912F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.85F, 0.55F, 0.85F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.scaleVec(0.812F, 0.438F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.scaleVec(0.8F, 0.4F, 0.8F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1167F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.3612F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 0.0F, -3.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.posVec(0.0F, 0.0F, -4.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.scaleVec(0.825F, 0.825F, 0.825F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.7F, 0.7F, 0.7F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.scaleVec(0.625F, 0.625F, 0.625F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.scaleVec(0.6F, 0.6F, 0.6F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.posVec(0.0F, -0.875F, 4.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, -1.5F, 8.25F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.posVec(0.0F, -1.875F, 10.312F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.posVec(0.0F, -2.0F, 11.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1167F, KeyframeAnimations.scaleVec(0.9152F, 0.9152F, 0.9152F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.812F, 0.812F, 0.812F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.scaleVec(0.75F, 0.75F, 0.75F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("leg_back_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.posVec(0.0F, 2.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 4.5F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.posVec(0.0F, 5.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.posVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_back_left", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.scaleVec(0.912F, 0.738F, 0.912F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.85F, 0.55F, 0.85F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.scaleVec(0.812F, 0.438F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.scaleVec(0.8F, 0.4F, 0.8F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("flipper_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.posVec(3.938F, 0.0F, 0.875F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(6.75F, 0.0F, 1.5F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.posVec(8.438F, 0.0F, 1.875F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.posVec(9.0F, 0.0F, 2.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("flipper_left", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.scaleVec(0.738F, 1.0F, 0.912F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.55F, 1.0F, 0.85F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.scaleVec(0.438F, 1.0F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.scaleVec(0.4F, 1.0F, 0.8F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_front_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.posVec(0.0F, 2.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 4.5F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.posVec(0.0F, 5.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.posVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_front_left", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.scaleVec(0.912F, 0.738F, 0.912F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.85F, 0.55F, 0.85F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.scaleVec(0.812F, 0.438F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.scaleVec(0.8F, 0.4F, 0.8F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("flipper_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.posVec(-3.938F, 0.0F, 0.875F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(-6.75F, 0.0F, 1.5F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.posVec(-8.438F, 0.0F, 1.875F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.posVec(-9.0F, 0.0F, 2.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("flipper_right", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.15F, KeyframeAnimations.scaleVec(0.738F, 1.0F, 0.912F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.55F, 1.0F, 0.85F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.45F, KeyframeAnimations.scaleVec(0.438F, 1.0F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.scaleVec(0.4F, 1.0F, 0.8F), AnimationChannel.Interpolations.LINEAR))).build());
    }

    private static void coralbackTurtle5(Map<String, AnimationDefinition> map) {
        map.put("emerge", AnimationDefinition.Builder.withLength(1.0F)
            .addAnimation("leg_front_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.posVec(0.0F, 5.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.posVec(0.0F, 4.5F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 2.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_front_right", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(0.8F, 0.4F, 0.8F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.scaleVec(0.812F, 0.438F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.scaleVec(0.85F, 0.55F, 0.85F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.912F, 0.738F, 0.912F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, -6.5F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.posVec(0.0F, -6.094F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.posVec(0.0F, -4.875F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, -2.844F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_back_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.posVec(0.0F, 5.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.posVec(0.0F, 4.5F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 2.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_back_right", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(0.8F, 0.4F, 0.8F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.scaleVec(0.812F, 0.438F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.scaleVec(0.85F, 0.55F, 0.85F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.912F, 0.738F, 0.912F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, -4.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.posVec(0.0F, 0.0F, -3.75F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.posVec(0.0F, 0.0F, -3.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.75F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(0.6F, 0.6F, 0.6F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.scaleVec(0.625F, 0.625F, 0.625F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.scaleVec(0.7F, 0.7F, 0.7F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.825F, 0.825F, 0.825F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, -2.0F, 11.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.posVec(0.0F, -1.875F, 10.312F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.posVec(0.0F, -1.5F, 8.25F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, -0.875F, 4.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(0.75F, 0.75F, 0.75F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.scaleVec(0.766F, 0.766F, 0.766F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.scaleVec(0.812F, 0.812F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.891F, 0.891F, 0.891F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_back_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.posVec(0.0F, 5.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.posVec(0.0F, 4.5F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 2.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_back_left", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(0.8F, 0.4F, 0.8F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.scaleVec(0.812F, 0.438F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.scaleVec(0.85F, 0.55F, 0.85F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.912F, 0.738F, 0.912F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("flipper_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(9.0F, 0.0F, 2.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.posVec(8.438F, 0.0F, 1.875F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.posVec(6.75F, 0.0F, 1.5F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(3.938F, 0.0F, 0.875F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("flipper_left", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(0.4F, 1.0F, 0.8F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.scaleVec(0.438F, 1.0F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.scaleVec(0.55F, 1.0F, 0.85F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.738F, 1.0F, 0.912F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_front_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.posVec(0.0F, 5.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.posVec(0.0F, 4.5F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 2.625F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("leg_front_left", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(0.8F, 0.4F, 0.8F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.scaleVec(0.812F, 0.438F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.scaleVec(0.85F, 0.55F, 0.85F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.912F, 0.738F, 0.912F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("flipper_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(-9.0F, 0.0F, 2.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.posVec(-8.438F, 0.0F, 1.875F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.posVec(-6.75F, 0.0F, 1.5F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.posVec(-3.938F, 0.0F, 0.875F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("flipper_right", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(0.4F, 1.0F, 0.8F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.scaleVec(0.438F, 1.0F, 0.812F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.scaleVec(0.55F, 1.0F, 0.85F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.3F, KeyframeAnimations.scaleVec(0.738F, 1.0F, 0.912F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.4F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR))).build());
    }

    private static LayerDefinition mistSeahorse() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -9.0F, -4.0F, 8.0F, 13.0F, 9.0F)
                .texOffs(26, 37).addBox(-1.0F, 0.0F, 5.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(34, 37).addBox(-1.0F, -3.0F, 5.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(42, 37).addBox(-1.0F, -6.0F, 5.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(50, 37).addBox(-1.0F, -9.0F, 5.0F, 2.0F, 2.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -3.0F, 0.0F, 0.1396F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-3.0F, -8.0F, -2.0F, 6.0F, 9.0F, 6.0F), PartPose.offsetAndRotation(0.0F, -8.0F, -1.0F, -0.3142F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-4.0F, -5.0F, -6.0F, 8.0F, 7.0F, 9.0F)
                .texOffs(42, 22).addBox(-2.0F, -2.0F, -13.0F, 4.0F, 4.0F, 7.0F)
                .texOffs(96, 22).addBox(-3.0F, -2.0F, -15.0F, 6.0F, 5.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, 0.1047F, 0.0F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("crown", CubeListBuilder.create()
                .texOffs(88, 22).addBox(-1.0F, -6.0F, -2.0F, 2.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p5 = p4.addOrReplaceChild("cube_0_crown", CubeListBuilder.create()
                .texOffs(10, 37).addBox(-1.0F, -5.0F, -3.0F, 2.0F, 5.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -2.0F, 0.2182F, 0.0F, 0.0F));
        PartDefinition p6 = p4.addOrReplaceChild("cube_1_crown", CubeListBuilder.create()
                .texOffs(18, 37).addBox(-1.0F, -4.0F, 3.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -2.0F, -0.2182F, 0.0F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("dorsal_fin", CubeListBuilder.create()
                .texOffs(33, 0).addBox(-0.2F, -6.0F, 0.0F, 0.4F, 10.0F, 7.0F), PartPose.offsetAndRotation(0.0F, -2.0F, 6.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p8 = p1.addOrReplaceChild("fin_left", CubeListBuilder.create()
                .texOffs(111, 21).addBox(-5.0F, -4.0F, 0.0F, 5.0F, 7.0F, 0.4F), PartPose.offsetAndRotation(-4.0F, -3.0F, -1.0F, 0.0F, 0.5236F, 0.0F));
        PartDefinition p9 = p1.addOrReplaceChild("fin_right", CubeListBuilder.create()
                .texOffs(0, 36).addBox(0.0F, -4.0F, 0.0F, 5.0F, 7.0F, 0.4F), PartPose.offsetAndRotation(4.0F, -3.0F, -1.0F, 0.0F, -0.5236F, 0.0F));
        PartDefinition p10 = root.addOrReplaceChild("tail_1", CubeListBuilder.create()
                .texOffs(82, 0).addBox(-3.0F, 0.0F, -2.0F, 6.0F, 8.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.2094F, 0.0F, 0.0F));
        PartDefinition p11 = p10.addOrReplaceChild("tail_2", CubeListBuilder.create()
                .texOffs(24, 22).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 8.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 7.0F, 1.0F, -0.5236F, 0.0F, 0.0F));
        PartDefinition p12 = p11.addOrReplaceChild("tail_3", CubeListBuilder.create()
                .texOffs(64, 22).addBox(-1.5F, -1.0F, -2.0F, 3.0F, 7.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, -0.9599F, 0.0F, 0.0F));
        PartDefinition p13 = p12.addOrReplaceChild("tail_4", CubeListBuilder.create()
                .texOffs(78, 22).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 6.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, -1.1345F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static void mistSeahorse0(Map<String, AnimationDefinition> map) {
        map.put("float", AnimationDefinition.Builder.withLength(3.0F).looping()
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-1.2167F, KeyframeAnimations.degreeVec(1.9898F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-1.683F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2833F, KeyframeAnimations.degreeVec(-1.9898F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7833F, KeyframeAnimations.degreeVec(1.9898F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(-1.683F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.2833F, KeyframeAnimations.degreeVec(-1.9898F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.75F, KeyframeAnimations.posVec(0.0F, -1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.posVec(0.0F, 1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.posVec(0.0F, -1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.75F, KeyframeAnimations.posVec(0.0F, 1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_1", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.75F, KeyframeAnimations.degreeVec(3.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-3.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(3.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.75F, KeyframeAnimations.degreeVec(-3.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_1", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.75F, KeyframeAnimations.posVec(0.0F, -1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.posVec(0.0F, 1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.posVec(0.0F, -1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.75F, KeyframeAnimations.posVec(0.0F, 1.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_2", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.45F, KeyframeAnimations.degreeVec(5.9755F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(3.388F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3333F, KeyframeAnimations.degreeVec(-0.6242F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.65F, KeyframeAnimations.degreeVec(-4.1513F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.05F, KeyframeAnimations.degreeVec(-5.9755F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(-2.315F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1333F, KeyframeAnimations.degreeVec(3.9912F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.55F, KeyframeAnimations.degreeVec(5.9755F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(3.388F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.3333F, KeyframeAnimations.degreeVec(-0.6242F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_3", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.375F, KeyframeAnimations.degreeVec(9.153F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(9.32F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(4.028F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-3.624F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(-9.153F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-9.32F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(-4.028F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(3.624F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.degreeVec(9.153F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(9.32F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.375F, KeyframeAnimations.degreeVec(4.028F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_4", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.375F, KeyframeAnimations.degreeVec(7.391F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(13.634F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(11.89F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(3.181F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(-7.391F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-13.634F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(-11.89F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(-3.181F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.degreeVec(7.391F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(13.634F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.375F, KeyframeAnimations.degreeVec(11.89F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("dorsal_fin", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, 18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, -18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, 18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, -18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, 18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, -18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.375F, KeyframeAnimations.degreeVec(0.0F, 18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.625F, KeyframeAnimations.degreeVec(0.0F, -18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(0.0F, 18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.125F, KeyframeAnimations.degreeVec(0.0F, -18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.375F, KeyframeAnimations.degreeVec(0.0F, 18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.degreeVec(0.0F, -18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.875F, KeyframeAnimations.degreeVec(0.0F, 18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.125F, KeyframeAnimations.degreeVec(0.0F, -18.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.375F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.625F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.125F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.375F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.875F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.125F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.375F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.625F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.125F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.375F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.875F, KeyframeAnimations.degreeVec(0.0F, -22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.125F, KeyframeAnimations.degreeVec(0.0F, 22.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2F, KeyframeAnimations.degreeVec(1.2136F, -5.9493F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, -5.456F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-3.0F, 2.497F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.3F, KeyframeAnimations.degreeVec(-1.2136F, 5.9493F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.9F, KeyframeAnimations.degreeVec(2.2193F, 1.8186F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(3.0F, -2.497F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.8F, KeyframeAnimations.degreeVec(1.2136F, -5.9493F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, -5.456F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.75F, KeyframeAnimations.degreeVec(-3.0F, 2.497F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("crown", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(-0.375F, KeyframeAnimations.scaleVec(1.0F, 0.92F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.scaleVec(1.0F, 1.08F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.scaleVec(1.0F, 0.92F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.scaleVec(1.0F, 1.08F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.scaleVec(1.0F, 0.92F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.375F, KeyframeAnimations.scaleVec(1.0F, 1.08F, 1.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static void mistSeahorse1(Map<String, AnimationDefinition> map) {
        map.put("move", AnimationDefinition.Builder.withLength(1.2F).looping()
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.3F, KeyframeAnimations.degreeVec(16.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(14.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(12.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(16.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(14.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(12.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.3F, KeyframeAnimations.posVec(0.0F, -0.6F, -1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 0.6F, -1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.posVec(0.0F, -0.6F, -1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.posVec(0.0F, 0.6F, -1.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_1", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.3F, KeyframeAnimations.degreeVec(12.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(8.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(4.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(12.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(8.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(4.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_1", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.3F, KeyframeAnimations.posVec(0.0F, -0.6F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 0.6F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.posVec(0.0F, -0.6F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.posVec(0.0F, 0.6F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_2", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.15F, KeyframeAnimations.degreeVec(17.999F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(16.304F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(12.088F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(7.82F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.45F, KeyframeAnimations.degreeVec(6.001F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(7.696F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(11.912F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(16.18F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.05F, KeyframeAnimations.degreeVec(17.999F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(16.304F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.35F, KeyframeAnimations.degreeVec(12.088F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_3", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.6F, KeyframeAnimations.degreeVec(8.003F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(23.997F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(8.003F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(23.997F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8F, KeyframeAnimations.degreeVec(8.003F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_4", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1333F, KeyframeAnimations.degreeVec(18.3718F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(24.755F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(27.99F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3333F, KeyframeAnimations.degreeVec(24.1281F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5333F, KeyframeAnimations.degreeVec(14.1847F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(8.01F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9333F, KeyframeAnimations.degreeVec(11.8719F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0667F, KeyframeAnimations.degreeVec(18.3718F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(24.755F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.35F, KeyframeAnimations.degreeVec(27.99F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("dorsal_fin", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.06F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.06F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.12F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.18F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.24F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.36F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.42F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.48F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.54F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.66F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.72F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.78F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.84F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.96F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.02F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.08F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.14F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.26F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.06F, KeyframeAnimations.degreeVec(0.0F, 34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.06F, KeyframeAnimations.degreeVec(0.0F, -34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.12F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.18F, KeyframeAnimations.degreeVec(0.0F, 34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.24F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, -34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.36F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.42F, KeyframeAnimations.degreeVec(0.0F, 34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.48F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.54F, KeyframeAnimations.degreeVec(0.0F, -34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.66F, KeyframeAnimations.degreeVec(0.0F, 34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.72F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.78F, KeyframeAnimations.degreeVec(0.0F, -34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.84F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(0.0F, 34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.96F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.02F, KeyframeAnimations.degreeVec(0.0F, -34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.08F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.14F, KeyframeAnimations.degreeVec(0.0F, 34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.26F, KeyframeAnimations.degreeVec(0.0F, -34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.06F, KeyframeAnimations.degreeVec(0.0F, -34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.06F, KeyframeAnimations.degreeVec(0.0F, 34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.12F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.18F, KeyframeAnimations.degreeVec(0.0F, -34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.24F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, 34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.36F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.42F, KeyframeAnimations.degreeVec(0.0F, -34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.48F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.54F, KeyframeAnimations.degreeVec(0.0F, 34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.66F, KeyframeAnimations.degreeVec(0.0F, -34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.72F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.78F, KeyframeAnimations.degreeVec(0.0F, 34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.84F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(0.0F, -34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.96F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.02F, KeyframeAnimations.degreeVec(0.0F, 34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.08F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.14F, KeyframeAnimations.degreeVec(0.0F, -34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.26F, KeyframeAnimations.degreeVec(0.0F, 34.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("neck", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(-6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(-6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static void mistSeahorse2(Map<String, AnimationDefinition> map) {
        map.put("cling", AnimationDefinition.Builder.withLength(3.0F).looping()
            .addAnimation("tail_2", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-25.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(-25.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_3", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-40.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(-40.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_4", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-55.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(-55.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_1", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.75F, KeyframeAnimations.degreeVec(-3.0F, 0.0F, -4.388F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-6.0F, 0.0F, 2.397F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-8.5711F, 0.0F, 4.9647F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-9.0F, 0.0F, 4.388F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4667F, KeyframeAnimations.degreeVec(-6.193F, 0.0F, -2.1076F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-3.4289F, 0.0F, -4.9647F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(-3.0F, 0.0F, -4.388F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(-6.0F, 0.0F, 2.397F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.5F, KeyframeAnimations.degreeVec(-8.5711F, 0.0F, 4.9647F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail_1", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, -2.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.posVec(0.0F, -2.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.75F, KeyframeAnimations.degreeVec(-3.0F, 0.0F, -5.265F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-8.0F, 0.0F, 2.877F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-12.2859F, 0.0F, 5.957F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-13.0F, 0.0F, 5.265F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4667F, KeyframeAnimations.degreeVec(-8.3217F, 0.0F, -2.5298F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-3.7141F, 0.0F, -5.957F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(-3.0F, 0.0F, -5.265F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(-8.0F, 0.0F, 2.877F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.5F, KeyframeAnimations.degreeVec(-12.2859F, 0.0F, 5.957F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, -2.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.posVec(0.0F, -2.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("neck", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.5F, KeyframeAnimations.degreeVec(6.9791F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(5.438F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(1.0209F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(6.9791F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(5.438F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(4.0F, KeyframeAnimations.degreeVec(1.0209F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("dorsal_fin", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, 12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, -12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, 12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, -12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, 12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, -12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.375F, KeyframeAnimations.degreeVec(0.0F, 12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.625F, KeyframeAnimations.degreeVec(0.0F, -12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(0.0F, 12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.125F, KeyframeAnimations.degreeVec(0.0F, -12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.375F, KeyframeAnimations.degreeVec(0.0F, 12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.degreeVec(0.0F, -12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.875F, KeyframeAnimations.degreeVec(0.0F, 12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.125F, KeyframeAnimations.degreeVec(0.0F, -12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.375F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.625F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.125F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.375F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.875F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.125F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.375F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.625F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.125F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.25F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.375F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.625F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.75F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.875F, KeyframeAnimations.degreeVec(0.0F, -14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(3.125F, KeyframeAnimations.degreeVec(0.0F, 14.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static LayerDefinition lanternJelly() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("bell", CubeListBuilder.create()
                .texOffs(56, 40).addBox(-1.0F, -10.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(0, 30).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 2.0F, 8.0F)
                .texOffs(0, 0).addBox(-5.0F, -6.0F, -5.0F, 10.0F, 6.0F, 10.0F)
                .texOffs(32, 30).addBox(-3.0F, -5.0F, -3.0F, 6.0F, 4.0F, 6.0F)
                .texOffs(0, 16).addBox(-6.0F, -1.0F, -6.0F, 12.0F, 2.0F, 12.0F), PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("tentacle_1", CubeListBuilder.create()
                .texOffs(12, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(4.0F, 1.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("tentacle_1_end", CubeListBuilder.create()
                .texOffs(36, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p4 = p1.addOrReplaceChild("tentacle_2", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, 1.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p5 = p4.addOrReplaceChild("tentacle_2_end", CubeListBuilder.create()
                .texOffs(16, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p6 = p1.addOrReplaceChild("tentacle_3", CubeListBuilder.create()
                .texOffs(40, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(4.0F, 1.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p7 = p6.addOrReplaceChild("tentacle_3_end", CubeListBuilder.create()
                .texOffs(0, 47).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p8 = p1.addOrReplaceChild("tentacle_4", CubeListBuilder.create()
                .texOffs(20, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(-4.0F, 1.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p9 = p8.addOrReplaceChild("tentacle_4_end", CubeListBuilder.create()
                .texOffs(44, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p10 = p1.addOrReplaceChild("tentacle_5", CubeListBuilder.create()
                .texOffs(4, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 1.0F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p11 = p10.addOrReplaceChild("tentacle_5_end", CubeListBuilder.create()
                .texOffs(24, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p12 = p1.addOrReplaceChild("tentacle_6", CubeListBuilder.create()
                .texOffs(48, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 1.0F, 5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p13 = p12.addOrReplaceChild("tentacle_6_end", CubeListBuilder.create()
                .texOffs(4, 47).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p14 = p1.addOrReplaceChild("tentacle_7", CubeListBuilder.create()
                .texOffs(28, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(5.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p15 = p14.addOrReplaceChild("tentacle_7_end", CubeListBuilder.create()
                .texOffs(52, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p16 = p1.addOrReplaceChild("tentacle_8", CubeListBuilder.create()
                .texOffs(8, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 6.0F, 1.0F), PartPose.offsetAndRotation(-5.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p17 = p16.addOrReplaceChild("tentacle_8_end", CubeListBuilder.create()
                .texOffs(32, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p18 = p1.addOrReplaceChild("oral_arms", CubeListBuilder.create()
                .texOffs(56, 30).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 7.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void lanternJelly0(Map<String, AnimationDefinition> map) {
        map.put("pulse", AnimationDefinition.Builder.withLength(2.0F).looping()
            .addAnimation("bell", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.2F, KeyframeAnimations.posVec(0.0F, -1.4121F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, -0.847F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, 0.5033F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6833F, KeyframeAnimations.posVec(0.0F, 1.4987F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9667F, KeyframeAnimations.posVec(0.0F, 0.9703F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.1333F, KeyframeAnimations.posVec(0.0F, 0.2713F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4F, KeyframeAnimations.posVec(0.0F, -0.9146F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6833F, KeyframeAnimations.posVec(0.0F, -1.4987F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7167F, KeyframeAnimations.posVec(0.0F, -1.4943F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8F, KeyframeAnimations.posVec(0.0F, -1.4121F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.posVec(0.0F, -0.847F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.3F, KeyframeAnimations.posVec(0.0F, 0.5033F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("bell", new AnimationChannel(AnimationChannel.Targets.SCALE,
                new Keyframe(-0.1F, KeyframeAnimations.scaleVec(1.0119F, 0.9917F, 1.0119F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1F, KeyframeAnimations.scaleVec(0.9185F, 1.0585F, 0.9185F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.scaleVec(0.86F, 1.1F, 0.86F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3833F, KeyframeAnimations.scaleVec(0.9061F, 1.0674F, 0.9061F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5667F, KeyframeAnimations.scaleVec(1.0121F, 0.9915F, 1.0121F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.scaleVec(1.049F, 0.965F, 1.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.9F, KeyframeAnimations.scaleVec(1.0119F, 0.9917F, 1.0119F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1F, KeyframeAnimations.scaleVec(0.9185F, 1.0585F, 0.9185F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("oral_arms", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2F, KeyframeAnimations.degreeVec(3.5535F, 0.0F, 2.1275F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 5.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1833F, KeyframeAnimations.degreeVec(-3.2897F, 0.0F, 5.9685F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-6.0F, 0.0F, 3.242F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8333F, KeyframeAnimations.degreeVec(-3.0129F, 0.0F, -2.7F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.1833F, KeyframeAnimations.degreeVec(3.2897F, 0.0F, -5.9685F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(6.0F, 0.0F, -3.242F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8F, KeyframeAnimations.degreeVec(3.5535F, 0.0F, 2.1275F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 5.049F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1833F, KeyframeAnimations.degreeVec(-3.2897F, 0.0F, 5.9685F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_1", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.15F, KeyframeAnimations.degreeVec(1.2621F, 0.0F, 6.7337F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-1.584F, 0.0F, 3.943F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0833F, KeyframeAnimations.degreeVec(-2.4039F, 0.0F, 2.6194F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(-4.9072F, 0.0F, -0.5264F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2167F, KeyframeAnimations.degreeVec(-9.9846F, 0.0F, -6.4529F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3167F, KeyframeAnimations.degreeVec(-16.3792F, 0.0F, -14.3816F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(-18.5672F, 0.0F, -17.9997F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(-15.251F, 0.0F, -16.456F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6167F, KeyframeAnimations.degreeVec(-4.6313F, 0.0F, -7.7401F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7167F, KeyframeAnimations.degreeVec(0.6709F, 0.0F, -3.7465F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9333F, KeyframeAnimations.degreeVec(5.798F, 0.0F, 0.1446F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2667F, KeyframeAnimations.degreeVec(9.0621F, 0.0F, 6.2555F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5833F, KeyframeAnimations.degreeVec(6.2984F, 0.0F, 8.8956F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.85F, KeyframeAnimations.degreeVec(1.2621F, 0.0F, 6.7337F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-1.584F, 0.0F, 3.943F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0833F, KeyframeAnimations.degreeVec(-2.4039F, 0.0F, 2.6194F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_1_end", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.0833F, KeyframeAnimations.degreeVec(4.678F, 0.0F, 8.9131F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(2.65F, 0.0F, 8.65F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(-2.9819F, 0.0F, 5.4908F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.35F, KeyframeAnimations.degreeVec(-6.2572F, 0.0F, 1.808F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4833F, KeyframeAnimations.degreeVec(-14.3845F, 0.0F, -8.0843F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(-16.9779F, 0.0F, -13.1341F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7F, KeyframeAnimations.degreeVec(-13.7984F, 0.0F, -12.4759F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.85F, KeyframeAnimations.degreeVec(-3.5482F, 0.0F, -6.1774F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9333F, KeyframeAnimations.degreeVec(-0.1742F, 0.0F, -4.7917F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.95F, KeyframeAnimations.degreeVec(0.1678F, 0.0F, -4.8205F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9667F, KeyframeAnimations.degreeVec(0.489F, 0.0F, -4.8553F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0167F, KeyframeAnimations.degreeVec(1.6616F, 0.0F, -4.6387F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.1833F, KeyframeAnimations.degreeVec(5.8094F, 0.0F, -2.4864F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5167F, KeyframeAnimations.degreeVec(9.8905F, 0.0F, 4.2081F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7667F, KeyframeAnimations.degreeVec(7.7398F, 0.0F, 8.1766F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.9167F, KeyframeAnimations.degreeVec(4.678F, 0.0F, 8.9131F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(2.65F, 0.0F, 8.65F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.2333F, KeyframeAnimations.degreeVec(-2.9819F, 0.0F, 5.4908F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_2", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.7F, KeyframeAnimations.degreeVec(6.0952F, 0.0F, -1.3835F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-1.856F, 0.0F, -3.446F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0667F, KeyframeAnimations.degreeVec(-1.6723F, 0.0F, -3.9209F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(-3.4154F, 0.0F, -2.2034F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(-8.8613F, 0.0F, 3.6035F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3833F, KeyframeAnimations.degreeVec(-15.0854F, 0.0F, 11.341F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5167F, KeyframeAnimations.degreeVec(-10.2793F, 0.0F, 8.5822F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(-0.383F, 0.0F, 0.59F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7833F, KeyframeAnimations.degreeVec(5.4805F, 0.0F, -2.6072F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0667F, KeyframeAnimations.degreeVec(7.3121F, 0.0F, -1.719F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.3F, KeyframeAnimations.degreeVec(6.0952F, 0.0F, -1.3835F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-1.856F, 0.0F, -3.446F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0667F, KeyframeAnimations.degreeVec(-1.6723F, 0.0F, -3.9209F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_2_end", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2833F, KeyframeAnimations.degreeVec(3.1788F, 0.0F, 2.1193F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-2.398F, 0.0F, 0.591F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3167F, KeyframeAnimations.degreeVec(-5.6069F, 0.0F, -2.3265F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5667F, KeyframeAnimations.degreeVec(-13.0941F, 0.0F, 5.365F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-5.38F, 0.0F, 0.796F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(4.5794F, 0.0F, -5.4307F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2667F, KeyframeAnimations.degreeVec(8.8198F, 0.0F, -1.4541F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7167F, KeyframeAnimations.degreeVec(3.1788F, 0.0F, 2.1193F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-2.398F, 0.0F, 0.591F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.3167F, KeyframeAnimations.degreeVec(-5.6069F, 0.0F, -2.3265F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_3", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2F, KeyframeAnimations.degreeVec(-6.5048F, 0.0F, 0.851F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-2.346F, 0.0F, -2.178F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1333F, KeyframeAnimations.degreeVec(1.0792F, 0.0F, -3.8335F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(9.5082F, 0.0F, -10.5933F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3333F, KeyframeAnimations.degreeVec(16.8158F, 0.0F, -16.1331F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4167F, KeyframeAnimations.degreeVec(19.116F, 0.0F, -17.0119F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5333F, KeyframeAnimations.degreeVec(14.8868F, 0.0F, -11.0428F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6167F, KeyframeAnimations.degreeVec(7.7207F, 0.0F, -2.9284F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7F, KeyframeAnimations.degreeVec(3.7638F, 0.0F, 1.641F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8167F, KeyframeAnimations.degreeVec(0.6951F, 0.0F, 4.9464F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.1833F, KeyframeAnimations.degreeVec(-6.5284F, 0.0F, 8.4729F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-9.306F, 0.0F, 5.911F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8F, KeyframeAnimations.degreeVec(-6.5048F, 0.0F, 0.851F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-2.346F, 0.0F, -2.178F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1333F, KeyframeAnimations.degreeVec(1.0792F, 0.0F, -3.8335F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_3_end", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2F, KeyframeAnimations.degreeVec(-9.4961F, 0.0F, 4.8073F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-8.106F, 0.0F, 0.154F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(-3.415F, 0.0F, -4.4717F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.35F, KeyframeAnimations.degreeVec(0.6637F, 0.0F, -6.9036F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(3.6986F, 0.0F, -8.9755F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4833F, KeyframeAnimations.degreeVec(10.6057F, 0.0F, -13.9699F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(15.571F, 0.0F, -15.261F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7667F, KeyframeAnimations.degreeVec(11.5386F, 0.0F, -7.6145F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(5.1747F, 0.0F, 1.4676F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9833F, KeyframeAnimations.degreeVec(4.44F, 0.0F, 3.3482F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(1.929F, 0.0F, 6.55F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4167F, KeyframeAnimations.degreeVec(-4.6656F, 0.0F, 9.585F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8F, KeyframeAnimations.degreeVec(-9.4961F, 0.0F, 4.8073F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-8.106F, 0.0F, 0.154F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.2333F, KeyframeAnimations.degreeVec(-3.415F, 0.0F, -4.4717F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_4", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.15F, KeyframeAnimations.degreeVec(-1.7692F, 0.0F, -6.9841F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(1.246F, 0.0F, -4.396F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0833F, KeyframeAnimations.degreeVec(2.1944F, 0.0F, -3.1444F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.15F, KeyframeAnimations.degreeVec(4.8102F, 0.0F, -0.0306F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2167F, KeyframeAnimations.degreeVec(10.0069F, 0.0F, 5.8878F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3167F, KeyframeAnimations.degreeVec(16.5753F, 0.0F, 13.8512F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(18.894F, 0.0F, 17.5376F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(15.705F, 0.0F, 16.117F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6167F, KeyframeAnimations.degreeVec(5.1765F, 0.0F, 7.5861F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7167F, KeyframeAnimations.degreeVec(-0.1047F, 0.0F, 3.7689F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.95F, KeyframeAnimations.degreeVec(-5.6968F, 0.0F, -0.062F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.3F, KeyframeAnimations.degreeVec(-9.1952F, 0.0F, -6.2123F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(-6.562F, 0.0F, -8.7023F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.85F, KeyframeAnimations.degreeVec(-1.7692F, 0.0F, -6.9841F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(1.246F, 0.0F, -4.396F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0833F, KeyframeAnimations.degreeVec(2.1944F, 0.0F, -3.1444F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_4_end", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1833F, KeyframeAnimations.degreeVec(-7.5013F, 0.0F, -8.0777F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-3.497F, 0.0F, -8.59F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(2.3132F, 0.0F, -6.0131F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.35F, KeyframeAnimations.degreeVec(5.8206F, 0.0F, -2.5351F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(8.3998F, 0.0F, 0.3706F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4833F, KeyframeAnimations.degreeVec(14.281F, 0.0F, 7.2416F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(17.1836F, 0.0F, 12.3108F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7667F, KeyframeAnimations.degreeVec(10.4217F, 0.0F, 9.6589F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.85F, KeyframeAnimations.degreeVec(4.2753F, 0.0F, 5.7408F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9167F, KeyframeAnimations.degreeVec(1.3769F, 0.0F, 4.5331F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9833F, KeyframeAnimations.degreeVec(0.0149F, 0.0F, 4.7512F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(-5.4565F, 0.0F, 2.6502F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.55F, KeyframeAnimations.degreeVec(-9.9338F, 0.0F, -4.0271F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8167F, KeyframeAnimations.degreeVec(-7.5013F, 0.0F, -8.0777F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-3.497F, 0.0F, -8.59F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.2333F, KeyframeAnimations.degreeVec(2.3132F, 0.0F, -6.0131F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_5", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.3333F, KeyframeAnimations.degreeVec(9.5049F, 0.0F, -2.7558F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(6.355F, 0.0F, 1.135F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1333F, KeyframeAnimations.degreeVec(3.0636F, 0.0F, 2.5948F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(-8.2012F, 0.0F, 3.4116F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3333F, KeyframeAnimations.degreeVec(-18.398F, 0.0F, 3.8883F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4167F, KeyframeAnimations.degreeVec(-21.9357F, 0.0F, 3.9971F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5333F, KeyframeAnimations.degreeVec(-16.9279F, 0.0F, 3.6967F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6167F, KeyframeAnimations.degreeVec(-7.8412F, 0.0F, 3.1733F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7F, KeyframeAnimations.degreeVec(-3.4983F, 0.0F, 2.4336F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7833F, KeyframeAnimations.degreeVec(-1.4175F, 0.0F, 1.5352F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4F, KeyframeAnimations.degreeVec(7.5884F, 0.0F, -3.9977F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6667F, KeyframeAnimations.degreeVec(9.5049F, 0.0F, -2.7558F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(6.355F, 0.0F, 1.135F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1333F, KeyframeAnimations.degreeVec(3.0636F, 0.0F, 2.5948F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_5_end", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2667F, KeyframeAnimations.degreeVec(5.5119F, 0.0F, -5.9979F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(8.289F, 0.0F, -3.922F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(7.463F, 0.0F, 0.1293F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.35F, KeyframeAnimations.degreeVec(4.2655F, 0.0F, 2.2701F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4167F, KeyframeAnimations.degreeVec(-0.7853F, 0.0F, 3.3656F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4833F, KeyframeAnimations.degreeVec(-7.7198F, 0.0F, 4.3325F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(-13.92F, 0.0F, 5.696F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7333F, KeyframeAnimations.degreeVec(-10.6349F, 0.0F, 5.9979F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.85F, KeyframeAnimations.degreeVec(-3.4443F, 0.0F, 5.5524F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9167F, KeyframeAnimations.degreeVec(-1.9784F, 0.0F, 4.9639F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0333F, KeyframeAnimations.degreeVec(-2.8263F, 0.0F, 3.4294F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4F, KeyframeAnimations.degreeVec(-0.0206F, 0.0F, -3.1006F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7333F, KeyframeAnimations.degreeVec(5.5119F, 0.0F, -5.9979F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(8.289F, 0.0F, -3.922F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.2333F, KeyframeAnimations.degreeVec(7.463F, 0.0F, 0.1293F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_6", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(-1.814F, 0.0F, 3.121F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-1.402F, 0.0F, 3.841F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(-0.988F, 0.0F, 3.976F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(9.961F, 0.0F, 3.506F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(18.375F, 0.0F, 2.502F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(14.672F, 0.0F, 1.118F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.709F, 0.0F, -0.437F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-4.962F, 0.0F, -1.925F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(-5.866F, 0.0F, -3.121F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(-6.159F, 0.0F, -3.841F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(-5.939F, 0.0F, -3.976F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(-5.351F, 0.0F, -3.506F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.375F, KeyframeAnimations.degreeVec(-4.56F, 0.0F, -2.502F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-3.72F, 0.0F, -1.118F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.625F, KeyframeAnimations.degreeVec(-2.95F, 0.0F, 0.437F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(-2.314F, 0.0F, 1.925F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(-1.814F, 0.0F, 3.121F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-1.402F, 0.0F, 3.841F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.125F, KeyframeAnimations.degreeVec(-0.988F, 0.0F, 3.976F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_6_end", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.25F, KeyframeAnimations.degreeVec(-0.055F, 0.0F, -2.865F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(2.005F, 0.0F, 1.702F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0833F, KeyframeAnimations.degreeVec(2.1444F, 0.0F, 3.1354F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(1.6671F, 0.0F, 5.1169F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.35F, KeyframeAnimations.degreeVec(2.3762F, 0.0F, 5.899F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(4.4297F, 0.0F, 5.9965F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4833F, KeyframeAnimations.degreeVec(10.4666F, 0.0F, 5.8333F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5833F, KeyframeAnimations.degreeVec(12.6797F, 0.0F, 5.1124F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6667F, KeyframeAnimations.degreeVec(10.1382F, 0.0F, 4.133F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7667F, KeyframeAnimations.degreeVec(2.812F, 0.0F, 2.5894F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8667F, KeyframeAnimations.degreeVec(-5.826F, 0.0F, 0.7817F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.95F, KeyframeAnimations.degreeVec(-7.5044F, 0.0F, -0.7837F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.1F, KeyframeAnimations.degreeVec(-7.7415F, 0.0F, -3.4005F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4F, KeyframeAnimations.degreeVec(-5.2791F, 0.0F, -5.9965F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(-0.055F, 0.0F, -2.865F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(2.005F, 0.0F, 1.702F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0833F, KeyframeAnimations.degreeVec(2.1444F, 0.0F, 3.1354F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_7", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.4F, KeyframeAnimations.degreeVec(2.0518F, 0.0F, 10.5239F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-2.628F, 0.0F, 5.535F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1333F, KeyframeAnimations.degreeVec(-3.6263F, 0.0F, 1.7077F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2667F, KeyframeAnimations.degreeVec(-3.9994F, 0.0F, -13.3389F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.35F, KeyframeAnimations.degreeVec(-3.8785F, 0.0F, -21.4006F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4167F, KeyframeAnimations.degreeVec(-3.5931F, 0.0F, -23.5895F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5167F, KeyframeAnimations.degreeVec(-2.8763F, 0.0F, -19.9313F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(-2.0518F, 0.0F, -10.5645F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6833F, KeyframeAnimations.degreeVec(-1.0976F, 0.0F, -4.9072F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7833F, KeyframeAnimations.degreeVec(0.1408F, 0.0F, -1.7215F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2667F, KeyframeAnimations.degreeVec(3.9994F, 0.0F, 7.2906F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(2.0518F, 0.0F, 10.5239F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-2.628F, 0.0F, 5.535F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1333F, KeyframeAnimations.degreeVec(-3.6263F, 0.0F, 1.7077F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_7_end", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.4167F, KeyframeAnimations.degreeVec(5.9961F, 0.0F, 5.4722F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(1.676F, 0.0F, 9.509F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2333F, KeyframeAnimations.degreeVec(-2.6131F, 0.0F, 6.8652F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.35F, KeyframeAnimations.degreeVec(-4.3751F, 0.0F, 2.8175F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4167F, KeyframeAnimations.degreeVec(-5.1263F, 0.0F, -2.6357F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4833F, KeyframeAnimations.degreeVec(-5.6664F, 0.0F, -9.8987F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5833F, KeyframeAnimations.degreeVec(-5.9961F, 0.0F, -15.6913F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.65F, KeyframeAnimations.degreeVec(-5.8939F, 0.0F, -16.2887F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(-5.259F, 0.0F, -12.304F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.85F, KeyframeAnimations.degreeVec(-4.1045F, 0.0F, -5.5484F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9167F, KeyframeAnimations.degreeVec(-3.1131F, 0.0F, -3.7383F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9833F, KeyframeAnimations.degreeVec(-1.9703F, 0.0F, -4.0594F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2167F, KeyframeAnimations.degreeVec(2.3269F, 0.0F, -1.6386F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5833F, KeyframeAnimations.degreeVec(5.9961F, 0.0F, 5.4722F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(1.676F, 0.0F, 9.509F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.2333F, KeyframeAnimations.degreeVec(-2.6131F, 0.0F, 6.8652F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_8", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(-3.879F, 0.0F, -3.34F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-3.957F, 0.0F, -3.101F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(-3.433F, 0.0F, -2.602F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(-2.387F, 0.0F, 8.677F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(-0.977F, 0.0F, 17.616F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.582F, 0.0F, 14.555F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(2.052F, 0.0F, 1.252F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(3.21F, 0.0F, -3.843F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(3.879F, 0.0F, -4.34F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(3.957F, 0.0F, -4.46F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(3.433F, 0.0F, -4.324F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.25F, KeyframeAnimations.degreeVec(2.387F, 0.0F, -4.066F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.375F, KeyframeAnimations.degreeVec(0.977F, 0.0F, -3.801F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(-0.582F, 0.0F, -3.604F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.625F, KeyframeAnimations.degreeVec(-2.052F, 0.0F, -3.493F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.75F, KeyframeAnimations.degreeVec(-3.21F, 0.0F, -3.433F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.875F, KeyframeAnimations.degreeVec(-3.879F, 0.0F, -3.34F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-3.957F, 0.0F, -3.101F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.125F, KeyframeAnimations.degreeVec(-3.433F, 0.0F, -2.602F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tentacle_8_end", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1167F, KeyframeAnimations.degreeVec(-2.056F, 0.0F, 0.9924F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(-3.942F, 0.0F, 0.775F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2667F, KeyframeAnimations.degreeVec(-5.9986F, 0.0F, -0.7427F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3833F, KeyframeAnimations.degreeVec(-5.637F, 0.0F, 0.9477F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4667F, KeyframeAnimations.degreeVec(-4.9055F, 0.0F, 7.0656F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5833F, KeyframeAnimations.degreeVec(-3.3441F, 0.0F, 10.8363F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6833F, KeyframeAnimations.degreeVec(-1.6471F, 0.0F, 7.8646F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7833F, KeyframeAnimations.degreeVec(0.2113F, 0.0F, 0.8556F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.85F, KeyframeAnimations.degreeVec(1.4642F, 0.0F, -4.6434F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9167F, KeyframeAnimations.degreeVec(2.6318F, 0.0F, -6.7766F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.95F, KeyframeAnimations.degreeVec(3.1868F, 0.0F, -6.6394F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0167F, KeyframeAnimations.degreeVec(4.1692F, 0.0F, -6.226F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2667F, KeyframeAnimations.degreeVec(5.9986F, 0.0F, -4.3905F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6167F, KeyframeAnimations.degreeVec(2.8077F, 0.0F, -0.2945F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8833F, KeyframeAnimations.degreeVec(-2.056F, 0.0F, 0.9924F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(-3.942F, 0.0F, 0.775F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.2667F, KeyframeAnimations.degreeVec(-5.9986F, 0.0F, -0.7427F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static LayerDefinition riftMoray() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 19.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -3.0F, -11.0F, 6.0F, 6.0F, 11.0F)
                .texOffs(66, 31).addBox(-2.0F, -2.0F, -13.0F, 4.0F, 4.0F, 2.0F)
                .texOffs(78, 31).addBox(1.0F, 3.0F, -13.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(82, 31).addBox(-2.0F, 3.0F, -13.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(52, 31).addBox(0.0F, -5.0F, -7.0F, 0.0F, 2.0F, 7.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(12, 17).addBox(-2.5F, 0.0F, -10.0F, 5.0F, 2.0F, 10.0F)
                .texOffs(86, 31).addBox(1.5F, -1.0F, -10.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(90, 31).addBox(1.5F, -1.0F, -7.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(94, 31).addBox(1.5F, -1.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(98, 31).addBox(-2.5F, -1.0F, -10.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(102, 31).addBox(-2.5F, -1.0F, -7.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(106, 31).addBox(-2.5F, -1.0F, -4.0F, 1.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(0.0F, 3.0F, -2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p4 = p1.addOrReplaceChild("segment_1", CubeListBuilder.create()
                .texOffs(34, 0).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 10.0F)
                .texOffs(88, 17).addBox(0.0F, -5.0F, 0.0F, 0.0F, 2.0F, 10.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p5 = p4.addOrReplaceChild("segment_2", CubeListBuilder.create()
                .texOffs(66, 0).addBox(-2.5F, -2.5F, 0.0F, 5.0F, 5.0F, 10.0F)
                .texOffs(108, 17).addBox(0.0F, -4.5F, 0.0F, 0.0F, 2.0F, 10.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p6 = p5.addOrReplaceChild("segment_3", CubeListBuilder.create()
                .texOffs(96, 0).addBox(-2.5F, -2.5F, 0.0F, 5.0F, 5.0F, 10.0F)
                .texOffs(0, 31).addBox(0.0F, -4.5F, 0.0F, 0.0F, 2.0F, 10.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p7 = p6.addOrReplaceChild("segment_4", CubeListBuilder.create()
                .texOffs(42, 17).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 8.0F)
                .texOffs(20, 31).addBox(0.0F, -4.0F, 0.0F, 0.0F, 2.0F, 8.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 10.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p8 = p7.addOrReplaceChild("segment_5", CubeListBuilder.create()
                .texOffs(66, 17).addBox(-1.5F, -2.0F, 0.0F, 3.0F, 4.0F, 8.0F)
                .texOffs(36, 31).addBox(0.0F, -4.0F, 0.0F, 0.0F, 2.0F, 8.0F)
                .texOffs(0, 17).addBox(0.0F, -4.0F, 8.0F, 0.0F, 8.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 8.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static void riftMoray0(Map<String, AnimationDefinition> map) {
        map.put("emerge", AnimationDefinition.Builder.withLength(0.8F)
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 16.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(8.0F, -6.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("jaw", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.7F, KeyframeAnimations.degreeVec(14.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(8.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR))).build());
    }

    private static void riftMoray1(Map<String, AnimationDefinition> map) {
        map.put("idle", AnimationDefinition.Builder.withLength(2.4F).looping()
            .addAnimation("jaw", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2F, KeyframeAnimations.degreeVec(5.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2F, KeyframeAnimations.degreeVec(15.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(18.66F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(20.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(18.66F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(15.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4F, KeyframeAnimations.degreeVec(5.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(1.34F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(1.34F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.2F, KeyframeAnimations.degreeVec(5.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.4F, KeyframeAnimations.degreeVec(10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.6F, KeyframeAnimations.degreeVec(15.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2F, KeyframeAnimations.degreeVec(1.0F, -4.34F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, -8.415F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2F, KeyframeAnimations.degreeVec(-1.0F, -9.454F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(-1.732F, -7.109F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(-2.0F, -3.242F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(-1.732F, -0.189F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(-1.0F, 1.163F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, 1.683F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4F, KeyframeAnimations.degreeVec(1.0F, 2.533F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(1.732F, 3.555F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8F, KeyframeAnimations.degreeVec(2.0F, 3.242F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.0F, KeyframeAnimations.degreeVec(1.732F, 0.377F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.2F, KeyframeAnimations.degreeVec(1.0F, -4.34F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.4F, KeyframeAnimations.degreeVec(0.0F, -8.415F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.6F, KeyframeAnimations.degreeVec(-1.0F, -9.454F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("segment_1", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.3F, KeyframeAnimations.degreeVec(0.0F, 1.065F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 4.207F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, 4.885F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 2.702F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(0.0F, -1.065F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, -4.207F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, -4.885F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8F, KeyframeAnimations.degreeVec(0.0F, -2.702F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1F, KeyframeAnimations.degreeVec(0.0F, 1.065F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.4F, KeyframeAnimations.degreeVec(0.0F, 4.207F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.7F, KeyframeAnimations.degreeVec(0.0F, 4.885F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("segment_2", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.3F, KeyframeAnimations.degreeVec(0.0F, 1.128F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, -1.168F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, -2.78F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, -2.763F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(0.0F, -1.128F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, 1.168F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.5F, KeyframeAnimations.degreeVec(0.0F, 2.78F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8F, KeyframeAnimations.degreeVec(0.0F, 2.763F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.1F, KeyframeAnimations.degreeVec(0.0F, 1.128F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.4F, KeyframeAnimations.degreeVec(0.0F, -1.168F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(2.7F, KeyframeAnimations.degreeVec(0.0F, -2.78F, 0.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static void riftMoray2(Map<String, AnimationDefinition> map) {
        map.put("bite", AnimationDefinition.Builder.withLength(0.5F)
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.12F, KeyframeAnimations.posVec(0.0F, 0.0F, 2.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.22F, KeyframeAnimations.posVec(0.0F, 0.0F, -9.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.35F, KeyframeAnimations.posVec(0.0F, 0.0F, -8.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.12F, KeyframeAnimations.degreeVec(10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.22F, KeyframeAnimations.degreeVec(-6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("jaw", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.12F, KeyframeAnimations.degreeVec(38.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.22F, KeyframeAnimations.degreeVec(2.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.35F, KeyframeAnimations.degreeVec(4.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR))).build());
    }

    private static void riftMoray3(Map<String, AnimationDefinition> map) {
        map.put("retract", AnimationDefinition.Builder.withLength(0.5F)
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.1F, KeyframeAnimations.posVec(0.0F, 0.0F, -1.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.5F, KeyframeAnimations.posVec(0.0F, 0.0F, 16.0F), AnimationChannel.Interpolations.LINEAR)))
            .addAnimation("jaw", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
                new Keyframe(0.2F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR))).build());
    }

    private static void riftMoray4(Map<String, AnimationDefinition> map) {
        map.put("swim", AnimationDefinition.Builder.withLength(1.6F).looping()
            .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1333F, KeyframeAnimations.degreeVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1333F, KeyframeAnimations.degreeVec(0.0F, -6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2667F, KeyframeAnimations.degreeVec(0.0F, -10.392F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(0.0F, -12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5333F, KeyframeAnimations.degreeVec(0.0F, -10.392F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6667F, KeyframeAnimations.degreeVec(0.0F, -6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9333F, KeyframeAnimations.degreeVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0667F, KeyframeAnimations.degreeVec(0.0F, 10.392F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, 12.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.3333F, KeyframeAnimations.degreeVec(0.0F, 10.392F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4667F, KeyframeAnimations.degreeVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7333F, KeyframeAnimations.degreeVec(0.0F, -6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("jaw", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.2F, KeyframeAnimations.degreeVec(2.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2F, KeyframeAnimations.degreeVec(10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(2.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4F, KeyframeAnimations.degreeVec(2.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(6.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.8F, KeyframeAnimations.degreeVec(10.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("segment_1", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1333F, KeyframeAnimations.degreeVec(0.0F, -17.805F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, -14.1F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1333F, KeyframeAnimations.degreeVec(0.0F, -6.616F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2667F, KeyframeAnimations.degreeVec(0.0F, 2.64F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(0.0F, 11.189F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5333F, KeyframeAnimations.degreeVec(0.0F, 16.74F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6667F, KeyframeAnimations.degreeVec(0.0F, 17.805F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, 14.1F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9333F, KeyframeAnimations.degreeVec(0.0F, 6.616F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0667F, KeyframeAnimations.degreeVec(0.0F, -2.64F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, -11.189F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.3333F, KeyframeAnimations.degreeVec(0.0F, -16.74F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4667F, KeyframeAnimations.degreeVec(0.0F, -17.805F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(0.0F, -14.1F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7333F, KeyframeAnimations.degreeVec(0.0F, -6.616F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("segment_2", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1333F, KeyframeAnimations.degreeVec(0.0F, -16.055F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, -21.425F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1333F, KeyframeAnimations.degreeVec(0.0F, -21.054F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2667F, KeyframeAnimations.degreeVec(0.0F, -15.041F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(0.0F, -4.998F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5333F, KeyframeAnimations.degreeVec(0.0F, 6.384F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6667F, KeyframeAnimations.degreeVec(0.0F, 16.055F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, 21.425F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9333F, KeyframeAnimations.degreeVec(0.0F, 21.054F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0667F, KeyframeAnimations.degreeVec(0.0F, 15.041F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, 4.998F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.3333F, KeyframeAnimations.degreeVec(0.0F, -6.384F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4667F, KeyframeAnimations.degreeVec(0.0F, -16.055F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(0.0F, -21.425F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7333F, KeyframeAnimations.degreeVec(0.0F, -21.054F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("segment_3", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1333F, KeyframeAnimations.degreeVec(0.0F, 2.13F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, -11.112F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1333F, KeyframeAnimations.degreeVec(0.0F, -21.376F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2667F, KeyframeAnimations.degreeVec(0.0F, -25.913F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(0.0F, -23.506F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5333F, KeyframeAnimations.degreeVec(0.0F, -14.801F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6667F, KeyframeAnimations.degreeVec(0.0F, -2.13F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, 11.112F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9333F, KeyframeAnimations.degreeVec(0.0F, 21.376F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0667F, KeyframeAnimations.degreeVec(0.0F, 25.913F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, 23.506F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.3333F, KeyframeAnimations.degreeVec(0.0F, 14.801F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4667F, KeyframeAnimations.degreeVec(0.0F, 2.13F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(0.0F, -11.112F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7333F, KeyframeAnimations.degreeVec(0.0F, -21.376F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("segment_4", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1333F, KeyframeAnimations.degreeVec(0.0F, 24.948F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 13.276F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1333F, KeyframeAnimations.degreeVec(0.0F, -1.954F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2667F, KeyframeAnimations.degreeVec(0.0F, -16.661F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(0.0F, -26.903F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5333F, KeyframeAnimations.degreeVec(0.0F, -29.936F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6667F, KeyframeAnimations.degreeVec(0.0F, -24.948F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, -13.276F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9333F, KeyframeAnimations.degreeVec(0.0F, 1.954F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0667F, KeyframeAnimations.degreeVec(0.0F, 16.661F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, 26.903F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.3333F, KeyframeAnimations.degreeVec(0.0F, 29.936F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4667F, KeyframeAnimations.degreeVec(0.0F, 24.948F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(0.0F, 13.276F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7333F, KeyframeAnimations.degreeVec(0.0F, -1.954F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("segment_5", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1333F, KeyframeAnimations.degreeVec(0.0F, 32.367F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 33.236F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1333F, KeyframeAnimations.degreeVec(0.0F, 25.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2667F, KeyframeAnimations.degreeVec(0.0F, 10.411F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(0.0F, -7.167F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5333F, KeyframeAnimations.degreeVec(0.0F, -22.825F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6667F, KeyframeAnimations.degreeVec(0.0F, -32.367F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, -33.236F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9333F, KeyframeAnimations.degreeVec(0.0F, -25.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0667F, KeyframeAnimations.degreeVec(0.0F, -10.411F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.2F, KeyframeAnimations.degreeVec(0.0F, 7.167F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.3333F, KeyframeAnimations.degreeVec(0.0F, 22.825F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.4667F, KeyframeAnimations.degreeVec(0.0F, 32.367F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.6F, KeyframeAnimations.degreeVec(0.0F, 33.236F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.7333F, KeyframeAnimations.degreeVec(0.0F, 25.2F, 0.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static LayerDefinition reefAngelfish() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p1 = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.0F, -4.0F, -3.0F, 2.0F, 8.0F, 7.0F)
                .texOffs(24, 15).addBox(-1.0F, -3.0F, -5.0F, 2.0F, 6.0F, 2.0F)
                .texOffs(12, 26).addBox(-0.5F, 0.0F, -6.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(0, 15).addBox(0.0F, -9.0F, -2.0F, 0.0F, 5.0F, 6.0F)
                .texOffs(12, 15).addBox(0.0F, 4.0F, -2.0F, 0.0F, 4.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 16.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("fin_left", CubeListBuilder.create()
                .texOffs(0, 26).addBox(0.0F, -2.0F, -1.0F, 0.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(-1.0F, 1.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p1.addOrReplaceChild("fin_right", CubeListBuilder.create()
                .texOffs(6, 26).addBox(0.0F, -2.0F, -1.0F, 0.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(1.0F, 1.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition p4 = p1.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(18, 0).addBox(0.0F, -4.0F, 0.0F, 0.0F, 8.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    private static void reefAngelfish0(Map<String, AnimationDefinition> map) {
        map.put("swim", AnimationDefinition.Builder.withLength(1.0F).looping()
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, 4.243F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, -4.243F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, -6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, -4.243F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, 4.243F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 6.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, 4.243F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, -4.243F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.125F, KeyframeAnimations.posVec(0.0F, -0.283F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.posVec(0.0F, 0.283F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.posVec(0.0F, 0.4F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.posVec(0.0F, 0.283F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.posVec(0.0F, -0.283F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.posVec(0.0F, -0.4F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.posVec(0.0F, -0.283F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.posVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.posVec(0.0F, 0.283F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, -23.449F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, -20.195F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, -5.111F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 12.967F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, 23.449F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 20.195F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, 5.111F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, -12.967F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, -23.449F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, -20.195F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, -5.111F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, -5.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, -55.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, -5.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, -55.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, -5.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, -30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, -55.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.125F, KeyframeAnimations.degreeVec(0.0F, 5.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.125F, KeyframeAnimations.degreeVec(0.0F, 55.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.25F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.375F, KeyframeAnimations.degreeVec(0.0F, 5.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.625F, KeyframeAnimations.degreeVec(0.0F, 55.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.75F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.875F, KeyframeAnimations.degreeVec(0.0F, 5.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.0F, KeyframeAnimations.degreeVec(0.0F, 30.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(1.125F, KeyframeAnimations.degreeVec(0.0F, 55.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }

    private static void reefAngelfish1(Map<String, AnimationDefinition> map) {
        map.put("flop", AnimationDefinition.Builder.withLength(0.8F).looping()
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1F, KeyframeAnimations.degreeVec(0.0F, 17.678F, 90.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 90.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1F, KeyframeAnimations.degreeVec(0.0F, -17.678F, 90.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2F, KeyframeAnimations.degreeVec(0.0F, -25.0F, 90.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, -17.678F, 90.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 90.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 17.678F, 90.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 25.0F, 90.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7F, KeyframeAnimations.degreeVec(0.0F, 17.678F, 90.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 90.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(0.0F, -17.678F, 90.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
                new Keyframe(-0.1F, KeyframeAnimations.posVec(0.0F, -7.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.posVec(0.0F, -7.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1F, KeyframeAnimations.posVec(0.0F, -4.879F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2F, KeyframeAnimations.posVec(0.0F, -4.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.posVec(0.0F, -4.879F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.posVec(0.0F, -7.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.posVec(0.0F, -7.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.posVec(0.0F, -7.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7F, KeyframeAnimations.posVec(0.0F, -7.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.posVec(0.0F, -7.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.posVec(0.0F, -4.879F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1F, KeyframeAnimations.degreeVec(0.0F, -39.315F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, -22.586F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1F, KeyframeAnimations.degreeVec(0.0F, 7.374F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2F, KeyframeAnimations.degreeVec(0.0F, 33.013F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, 39.315F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(0.0F, 22.586F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, -7.374F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, -33.013F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7F, KeyframeAnimations.degreeVec(0.0F, -39.315F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, -22.586F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(0.0F, 7.374F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1F, KeyframeAnimations.degreeVec(0.0F, 40.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1F, KeyframeAnimations.degreeVec(0.0F, -40.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, 40.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, -40.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7F, KeyframeAnimations.degreeVec(0.0F, 40.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(0.0F, -40.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM)))
            .addAnimation("fin_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
                new Keyframe(-0.1F, KeyframeAnimations.degreeVec(0.0F, -40.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.1F, KeyframeAnimations.degreeVec(0.0F, 40.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.2F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.3F, KeyframeAnimations.degreeVec(0.0F, -40.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.4F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 40.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.6F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.7F, KeyframeAnimations.degreeVec(0.0F, -40.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.8F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM),
                new Keyframe(0.9F, KeyframeAnimations.degreeVec(0.0F, 40.0F, 0.0F), AnimationChannel.Interpolations.CATMULLROM))).build());
    }
}

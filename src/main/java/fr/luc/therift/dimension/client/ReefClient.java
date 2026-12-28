package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.entity.AirMinnow;
import fr.luc.therift.dimension.entity.CoralbackTurtle;
import fr.luc.therift.dimension.entity.LanternJelly;
import fr.luc.therift.dimension.entity.MistSeahorse;
import fr.luc.therift.dimension.entity.ReefAngelfish;
import fr.luc.therift.dimension.entity.ReefCreature;
import fr.luc.therift.dimension.entity.ReefCreatures;
import fr.luc.therift.dimension.entity.RiftMoray;
import fr.luc.therift.dimension.entity.TideGrazer;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Vector3f;

/** Rendu des creatures des recifs : modeles et animations lus dans leurs fichiers Blockbench ({@link ReefModels}). */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class ReefClient {

    private ReefClient() {
    }

    /** Ce qu'une creature joue a cette image. */
    private interface Motion<T extends Mob> {
        void play(T entity, Model<T> model, float step, float stride, float age);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        ReefModels.LAYERS.forEach((id, layer) -> event.registerLayerDefinition(layer(id), layer));
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ReefCreatures.TIDE_GRAZER.get(), GrazerRenderer::new);
        event.registerEntityRenderer(ReefCreatures.REEF_ANGELFISH.get(), AngelfishRenderer::new);
        add(event, ReefCreatures.AIR_MINNOW, "air_minnow", 0.15f, ReefClient::minnow);
        add(event, ReefCreatures.CORALBACK_TURTLE, "coralback_turtle", 1.4f, ReefClient::turtle);
        add(event, ReefCreatures.MIST_SEAHORSE, "mist_seahorse", 0.45f, ReefClient::seahorse);
        add(event, ReefCreatures.LANTERN_JELLY, "lantern_jelly", 0.3f, (e, m, step, stride, age) -> m.play("pulse", age, 1));
        add(event, ReefCreatures.RIFT_MORAY, "rift_moray", 0, ReefClient::moray);
    }

    private static <T extends Mob> void add(EntityRenderersEvent.RegisterRenderers event, Supplier<EntityType<T>> type, String id, float shadow,
                                            Motion<T> motion) {
        event.registerEntityRenderer(type.get(), context -> new Renderer<>(context, id, shadow, true, motion));
    }

    private static ModelLayerLocation layer(String id) {
        return new ModelLayerLocation(TheRift.id(id), "main");
    }

    private static ResourceLocation texture(String id) {
        return TheRift.id("textures/entity/" + id + ".png");
    }

    private static float since(ReefCreature creature, Mob mob, float age) {
        return age - creature.actionStart();
    }

    /** Allure de nage lissee de chaque petit poisson (0 = nage lente, 1 = nage rapide), et le tick ou elle a ete revue. */
    private static final Map<AirMinnow, float[]> MINNOW_PACE = new WeakHashMap<>();
    /** Vitesses en blocs par tick : le banc croise a 0,2 au plus (nage lente), il fuit un joueur a 0,36 (nage rapide). */
    private static final float MINNOW_CALM = 0.2f, MINNOW_FAST = 0.32f;

    // nage lente (swimslow) quand il est tranquille, rapide (swim) quand il file ou fuit ; passage doux en une demi-seconde environ
    private static void minnow(AirMinnow e, Model<AirMinnow> m, float step, float stride, float age) {
        final float[] pace = MINNOW_PACE.computeIfAbsent(e, k -> new float[] {0, -1});
        if (pace[1] != e.tickCount) {
            final double speed = Math.sqrt(e.distanceToSqr(e.xo, e.yo, e.zo));
            final float target = Mth.clamp((float) (speed - MINNOW_CALM) / (MINNOW_FAST - MINNOW_CALM), 0, 1);
            pace[0] = pace[1] < 0 ? target : pace[0] + (target - pace[0]) * 0.12f;
            pace[1] = e.tickCount;
        }
        final float fast = pace[0] * pace[0] * (3 - 2 * pace[0]);
        m.play("swimslow", age, 1 - fast);
        m.play("swim", age, fast);
    }

    private static void grazer(TideGrazer e, Model<TideGrazer> m, float step, float stride, float age) {
        final float walk = Math.min(1, stride * 3);
        if (e.action() == TideGrazer.GRAZE) {
            m.play("graze", since(e, e, age), 1);
        } else {
            m.play("idle", age, 1 - walk);
            m.play("walk", step * 4, walk);
        }
    }

    private static void turtle(CoralbackTurtle e, Model<CoralbackTurtle> m, float step, float stride, float age) {
        final float walk = Math.min(1, stride * 4);
        switch (e.action()) {
            case CoralbackTurtle.REST -> m.play("rest", age, 1);
            case CoralbackTurtle.HIDE -> m.play("hide", since(e, e, age), 1);
            case CoralbackTurtle.EMERGE -> m.play("emerge", since(e, e, age), 1);
            default -> {
                if (e.isInWater() && !e.onGround()) {
                    m.play("swim", age, 1);
                } else {
                    m.play("idle", age, 1 - walk);
                    m.play("walk", step * 4, walk);
                }
            }
        }
    }

    private static void seahorse(MistSeahorse e, Model<MistSeahorse> m, float step, float stride, float age) {
        final float cling = e.action() == MistSeahorse.CLING ? Math.min(1, since(e, e, age) / 15f) : 0;
        final float move = Math.min(1, stride * 3) * (1 - cling);
        m.play("cling", age, cling);
        m.play("float", age, 1 - cling - move);
        m.play("move", age, move);
    }

    private static void moray(RiftMoray e, Model<RiftMoray> m, float step, float stride, float age) {
        final float since = since(e, e, age);
        switch (e.action()) {
            case RiftMoray.SWIM -> m.play("swim", age, 1);
            case RiftMoray.RETRACT -> m.play("retract", since, 1);
            case RiftMoray.EMERGE -> m.play("emerge", since, 1);
            case RiftMoray.BITE -> m.play("bite", since, 1);
            default -> m.play("idle", age, 1);
        }
    }

    private static final class Model<T extends Mob> extends HierarchicalModel<T> {
        private final ModelPart root;
        private final Map<String, AnimationDefinition> animations;
        private final Motion<T> motion;
        private final Vector3f cache = new Vector3f();

        Model(ModelPart root, String id, Motion<T> motion) {
            // faces arriere cachees : une nageoire ou une aile plate (cube d'epaisseur 0) a deux faces au meme endroit, qui clignotaient sans ca
            super(RenderType::entityTranslucentCull);
            this.root = root;
            this.animations = ReefModels.ANIMATIONS.get(id);
            this.motion = motion;
        }

        @Override
        public ModelPart root() {
            return root;
        }

        void play(String name, float ticks, float weight) {
            if (weight > 0) {
                KeyframeAnimations.animate(this, animations.get(name), (long) (Math.max(0, ticks) * 50), weight, cache);
            }
        }

        @Override
        public void setupAnim(T entity, float step, float stride, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            // une nuee ne bat pas d'un seul coup ; les gestes, eux, comptent depuis leur debut
            motion.play(entity, this, step, stride, entity instanceof ReefCreature ? age : age + entity.getId() % 64 * 7);
        }
    }

    private static class Renderer<T extends Mob> extends MobRenderer<T, Model<T>> {
        private final ResourceLocation texture;

        Renderer(EntityRendererProvider.Context context, String id, float shadow, boolean glow, Motion<T> motion) {
            super(context, new Model<>(context.bakeLayer(layer(id)), id, motion), shadow);
            texture = texture(id);
            if (glow) {
                addLayer(new EyesLayer<>(this) {
                    @Override
                    public RenderType renderType() {
                        return RenderType.eyes(glow());
                    }
                });
            }
        }

        /** Texture lumineuse du modele dessine. */
        ResourceLocation glow() {
            return ResourceLocation.fromNamespaceAndPath(texture.getNamespace(), texture.getPath().replace(".png", "_glow.png"));
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }

        @Override
        protected void scale(T entity, PoseStack stack, float partial) {
            final float age = entity.getAgeScale();
            stack.scale(age, age, age);
        }
    }

    /** Le petit a son propre modele, deja a sa taille. */
    private static final class GrazerRenderer extends Renderer<TideGrazer> {
        private final Model<TideGrazer> adult, baby;
        private boolean small;

        GrazerRenderer(EntityRendererProvider.Context context) {
            super(context, "tide_grazer", 0.6f, true, ReefClient::grazer);
            adult = model;
            baby = new Model<>(context.bakeLayer(layer("tide_grazer_baby")), "tide_grazer_baby", ReefClient::grazer);
        }

        @Override
        public void render(TideGrazer entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffer, int light) {
            small = entity.isBaby();
            model = small ? baby : adult;
            super.render(entity, yaw, partial, stack, buffer, light);
        }

        @Override
        ResourceLocation glow() {
            return texture(small ? "tide_grazer_baby_glow" : "tide_grazer_glow");
        }

        @Override
        public ResourceLocation getTextureLocation(TideGrazer entity) {
            return texture(entity.isBaby() ? "tide_grazer_baby" : "tide_grazer");
        }

        @Override
        protected void scale(TideGrazer entity, PoseStack stack, float partial) {
        }
    }

    private static final class AngelfishRenderer extends Renderer<ReefAngelfish> {
        AngelfishRenderer(EntityRendererProvider.Context context) {
            super(context, "reef_angelfish", 0.2f, false,
                    (e, m, step, stride, age) -> m.play(e.isInWater() ? "swim" : "flop", age, 1));
        }

        @Override
        public ResourceLocation getTextureLocation(ReefAngelfish entity) {
            return texture("reef_angelfish_" + (entity.coat() + 1));
        }
    }
}

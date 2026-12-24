package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.entity.BarkGolem;
import fr.luc.therift.dimension.entity.RiftCreatures;
import fr.luc.therift.dimension.entity.RootSpike;
import fr.luc.therift.dimension.entity.SylvanGuardian;
import java.util.Locale;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Vector3f;

/** Rendu du Gardien sylvestre et de ses racines : modeles et animations lus dans leurs fichiers Blockbench. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class GuardianClient {
    private static final ModelLayerLocation GUARDIAN = new ModelLayerLocation(TheRift.id("sylvan_guardian"), "main");
    private static final ModelLayerLocation SPIKE = new ModelLayerLocation(TheRift.id("petrified_root_spike"), "main");
    private static final ModelLayerLocation GOLEM = new ModelLayerLocation(TheRift.id("bark_golem"), "main");

    private GuardianClient() {
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GUARDIAN, GuardianModels::sylvanGuardian);
        event.registerLayerDefinition(SPIKE, GuardianModels::petrifiedRootSpike);
        event.registerLayerDefinition(GOLEM, GuardianModels::barkGolem);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(RiftCreatures.SYLVAN_GUARDIAN.get(), GuardianRenderer::new);
        event.registerEntityRenderer(RiftCreatures.ROOT_SPIKE.get(), SpikeRenderer::new);
        event.registerEntityRenderer(RiftCreatures.BARK_GOLEM.get(), GolemRenderer::new);
        // un bloc pose au sol est dessine au quart de sa taille : le rocher fait un bloc et demi
        event.registerEntityRenderer(RiftCreatures.HURLED_STONE.get(),
                context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 6f, false));
    }

    private static void play(HierarchicalModel<?> model, AnimationDefinition animation, float ticks, float weight) {
        if (animation != null && weight > 0) {
            KeyframeAnimations.animate(model, animation, (long) (Math.max(0, ticks) * 50), weight, new Vector3f());
        }
    }

    /** Les attaques a distance reprennent des animations existantes : bras abattus pour le rocher, rugissement pour les eclats et le souffle. */
    private static String pose(SylvanGuardian.Action action) {
        return switch (action) {
            case IMMORTAL, GATHER -> "roots";
            case HURL -> "slam";
            case VOLLEY, BURST -> "roar";
            default -> action.name().toLowerCase(Locale.ROOT);
        };
    }

    private static final class GuardianModel extends HierarchicalModel<SylvanGuardian> {
        private final ModelPart root;

        GuardianModel(ModelPart root) {
            this.root = root;
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(SylvanGuardian guardian, float step, float stride, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            final float partial = age - guardian.tickCount;
            final var animations = GuardianModels.SYLVAN_GUARDIAN;
            if (guardian.deathTime > 0) {
                play(this, animations.get("death"), guardian.deathTime + partial, 1);
                return;
            }
            final SylvanGuardian.Action action = guardian.action();
            final float since = guardian.since(partial);
            if (action == SylvanGuardian.Action.IDLE) {
                final float walk = Math.min(1, stride * 2.5f);
                play(this, animations.get("idle"), age, 1 - walk);
                play(this, animations.get("walk"), step * 2.4f, walk);
                getAnyDescendantWithName("head").ifPresent(head -> {
                    head.yRot += Mth.clamp(headYaw, -40, 40) * Mth.DEG_TO_RAD;
                    head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5f;
                });
            } else {
                // enracine : l'animation des racines, en boucle
                final boolean rooted = action == SylvanGuardian.Action.IMMORTAL || action == SylvanGuardian.Action.GATHER;
                play(this, animations.get(pose(action)), rooted ? since % 70 : since, 1);
            }
            // derniere phase : l'ecorce se referme sur le coeur, meme quand les animations l'ouvrent
            if (guardian.sealed()) {
                getAnyDescendantWithName("heart_bark_left").ifPresent(p -> p.yRot = 0);
                getAnyDescendantWithName("heart_bark_right").ifPresent(p -> p.yRot = 0);
            }
        }
    }

    private static final class GuardianRenderer extends MobRenderer<SylvanGuardian, GuardianModel> {
        private static final ResourceLocation TEXTURE = TheRift.id("textures/entity/sylvan_guardian.png");
        private static final RenderType GLOW = RenderType.eyes(TheRift.id("textures/entity/sylvan_guardian_glow.png"));

        private static final ResourceLocation SHELL = ResourceLocation.withDefaultNamespace("textures/entity/wither/wither_armor.png");

        GuardianRenderer(EntityRendererProvider.Context context) {
            super(context, new GuardianModel(context.bakeLayer(GUARDIAN)), 2.4f);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return GLOW;
                }
            });
            // coque de cristal pendant l'enigme et la derniere phase (elle tombe quand un pilier l'assomme) : comme l'armure du Wither
            addLayer(new RenderLayer<>(this) {
                @Override
                public void render(PoseStack stack, MultiBufferSource buffers, int light, SylvanGuardian guardian, float step, float stride,
                                   float partial, float age, float headYaw, float headPitch) {
                    if (guardian.action() == SylvanGuardian.Action.IMMORTAL
                            || guardian.sealed() && guardian.action() != SylvanGuardian.Action.STUNNED && guardian.deathTime == 0) {
                        final float shift = age * 0.01f % 1;
                        stack.pushPose();
                        stack.scale(1.04f, 1.02f, 1.04f);
                        getParentModel().renderToBuffer(stack, buffers.getBuffer(RenderType.energySwirl(SHELL, shift, shift)), light,
                                OverlayTexture.NO_OVERLAY, 0xFF60D8E8);
                        stack.popPose();
                    }
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(SylvanGuardian entity) {
            return TEXTURE;
        }

        /** Sa mort est une animation, pas une bascule sur le cote. */
        @Override
        protected float getFlipDegrees(SylvanGuardian entity) {
            return 0;
        }

        /** Sans la teinte rouge pendant toute la chute. */
        @Override
        protected float getWhiteOverlayProgress(SylvanGuardian entity, float partial) {
            return 0;
        }
    }

    private static final class GolemModel extends HierarchicalModel<BarkGolem> {
        private final ModelPart root;

        GolemModel(ModelPart root) {
            this.root = root;
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(BarkGolem golem, float step, float stride, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            final var animations = GuardianModels.BARK_GOLEM;
            if (golem.isCrumbling() || golem.deathTime > 0) {
                play(this, animations.get("crumble"), golem.deathTime > 0 ? golem.deathTime + age - golem.tickCount
                        : golem.crumbledAt < 0 ? 0 : age - golem.crumbledAt, 1);
                return;
            }
            if (age < 20) {
                play(this, animations.get("spawn"), age, 1);
                return;
            }
            final float walk = Math.min(1, stride * 2.5f);
            play(this, animations.get("idle"), age, 1 - walk);
            play(this, animations.get("walk"), step * 1.5f, walk);
            if (age - golem.struckAt < 10) {
                play(this, animations.get("attack"), age - golem.struckAt, 1);
            }
            getAnyDescendantWithName("head").ifPresent(head -> head.yRot += Mth.clamp(headYaw, -40, 40) * Mth.DEG_TO_RAD);
        }
    }

    private static final class GolemRenderer extends MobRenderer<BarkGolem, GolemModel> {
        private static final ResourceLocation TEXTURE = TheRift.id("textures/entity/bark_golem.png");
        private static final RenderType GLOW = RenderType.eyes(TheRift.id("textures/entity/bark_golem_glow.png"));

        GolemRenderer(EntityRendererProvider.Context context) {
            super(context, new GolemModel(context.bakeLayer(GOLEM)), 0.4f);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return GLOW;
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(BarkGolem golem) {
            return TEXTURE;
        }

        /** Il s'effondre, il ne bascule pas. */
        @Override
        protected float getFlipDegrees(BarkGolem golem) {
            return 0;
        }
    }

    private static final class SpikeModel extends HierarchicalModel<Entity> {
        private final ModelPart root;

        SpikeModel(ModelPart root) {
            this.root = root;
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(Entity entity, float step, float stride, float age, float headYaw, float headPitch) {
        }

        void rise(float ticks) {
            root.getAllParts().forEach(ModelPart::resetPose);
            play(this, GuardianModels.PETRIFIED_ROOT_SPIKE.get("rise"), ticks, 1);
        }
    }

    private static final class SpikeRenderer extends EntityRenderer<RootSpike> {
        private static final ResourceLocation TEXTURE = TheRift.id("textures/entity/petrified_root_spike.png");
        private static final RenderType GLOW = RenderType.eyes(TheRift.id("textures/entity/petrified_root_spike_glow.png"));
        private final SpikeModel model;

        SpikeRenderer(EntityRendererProvider.Context context) {
            super(context);
            model = new SpikeModel(context.bakeLayer(SPIKE));
        }

        @Override
        public void render(RootSpike spike, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
            final float out = spike.out(partial);
            if (out < 0) {
                return;
            }
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(180 - spike.getYRot()));
            stack.scale(-1, -1, 1);
            stack.translate(0, -1.501f, 0);
            model.rise(out);
            model.renderToBuffer(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY, -1);
            model.renderToBuffer(stack, buffers.getBuffer(GLOW), light, OverlayTexture.NO_OVERLAY, -1);
            stack.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(RootSpike spike) {
            return TEXTURE;
        }
    }
}

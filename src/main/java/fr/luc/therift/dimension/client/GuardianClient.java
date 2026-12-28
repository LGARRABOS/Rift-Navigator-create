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
        event.registerEntityRenderer(RiftCreatures.HURLED_STONE.get(), BossEffects.BoulderRenderer::new);
    }

    static void play(HierarchicalModel<?> model, AnimationDefinition animation, float ticks, float weight) {
        if (animation != null && weight > 0) {
            KeyframeAnimations.animate(model, animation, (long) (Math.max(0, ticks) * 50), weight, new Vector3f());
        }
    }

    private static final class GuardianModel extends HierarchicalModel<SylvanGuardian> {
        private final ModelPart root;

        GuardianModel(ModelPart root) {
            super(RenderType::entityCutout); // faces arriere cachees : les lumieres plates du gardien clignotaient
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
            if (action == SylvanGuardian.Action.IDLE || action == SylvanGuardian.Action.RETURN || action == SylvanGuardian.Action.RETREAT) {
                final float walk = Math.min(1, stride * 2.5f);
                play(this, animations.get("idle"), age, 1 - walk);
                play(this, animations.get("walk"), step * 2.4f, walk);
                getAnyDescendantWithName("head").ifPresent(head -> {
                    head.yRot += Mth.clamp(headYaw, -40, 40) * Mth.DEG_TO_RAD;
                    head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5f;
                });
            } else if (action == SylvanGuardian.Action.CHARGE) {
                // une seconde d'elan, puis la course
                if (since < 20) {
                    play(this, animations.get("charge_start"), since, 1);
                } else {
                    play(this, animations.get("charge"), since - 20, 1);
                }
            } else if (action == SylvanGuardian.Action.IMMORTAL) {
                play(this, animations.get("rooted"), since, Math.min(1, since / 10));
            } else if (action == SylvanGuardian.Action.RECHARGE) {
                play(this, animations.get(since < 20 ? "recharge_start" : "recharge"), since < 20 ? since : since - 20, 1);
            } else if (action == SylvanGuardian.Action.STUNNED && guardian.unplugged()) {
                // les bobines viennent de lacher : le sursaut finit la ou commence l'etourdissement
                play(this, animations.get(since < 20 ? "recharge_break" : "stunned"), since < 20 ? since : since - 20, 1);
            } else {
                play(this, animations.get(action.name().toLowerCase(Locale.ROOT)), since, 1);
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

        /** Match retour : la meme machine, abimee (demande de Luc du 25 decembre 2026). */
        private static final ResourceLocation REACTIVATED = TheRift.id("textures/entity/sylvan_guardian_reactivated.png");
        private static final RenderType REACTIVATED_GLOW = RenderType.eyes(TheRift.id("textures/entity/sylvan_guardian_reactivated_glow.png"));

        GuardianRenderer(EntityRendererProvider.Context context) {
            super(context, new GuardianModel(context.bakeLayer(GUARDIAN)), 2.4f);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return GLOW;
                }

                @Override
                public void render(PoseStack stack, MultiBufferSource buffers, int light, SylvanGuardian guardian, float step, float stride,
                                   float partial, float age, float headYaw, float headPitch) {
                    // la machine eteinte n'a aucune lueur
                    if (guardian.awakened() && guardian.action() != SylvanGuardian.Action.SLEEP) {
                        getParentModel().renderToBuffer(stack, buffers.getBuffer(REACTIVATED_GLOW), 0xF00000, OverlayTexture.NO_OVERLAY);
                    } else if (!guardian.awakened()) {
                        super.render(stack, buffers, light, guardian, step, stride, partial, age, headYaw, headPitch);
                    }
                    // coup critique sur le coeur : toutes ses lueurs flamboient un instant
                    final float flash = guardian.critFlash(partial);
                    for (int i = 0; i < 2 && flash > 0; i++) {
                        final int v = (int) (255 * flash);
                        getParentModel().renderToBuffer(stack, buffers.getBuffer(guardian.awakened() ? REACTIVATED_GLOW : GLOW), 0xF00000,
                                OverlayTexture.NO_OVERLAY, 0xFF000000 | v << 16 | v << 8 | v);
                    }
                }
            });
            // coque de cristal pendant l'enigme et la phase des charges, meme assomme par un pilier : il reste intouchable
            addLayer(new RenderLayer<>(this) {
                @Override
                public void render(PoseStack stack, MultiBufferSource buffers, int light, SylvanGuardian guardian, float step, float stride,
                                   float partial, float age, float headYaw, float headPitch) {
                    if (guardian.action() == SylvanGuardian.Action.IMMORTAL || guardian.action() == SylvanGuardian.Action.RECHARGE || guardian.action() == SylvanGuardian.Action.RETREAT
                            || guardian.sealed() && guardian.deathTime == 0) {
                        final float shift = age * 0.01f % 1;
                        stack.pushPose();
                        stack.scale(1.04f, 1.02f, 1.04f);
                        getParentModel().renderToBuffer(stack, buffers.getBuffer(BossEffects.shell(guardian.awakened(), shift)), light,
                                OverlayTexture.NO_OVERLAY, 0xFFB0B0B0);
                        stack.popPose();
                    }
                }
            });
            final BossEffects.Carried carried = new BossEffects.Carried(context);
            addLayer(new RenderLayer<>(this) {
                @Override
                public void render(PoseStack stack, MultiBufferSource buffers, int light, SylvanGuardian guardian, float step, float stride,
                                   float partial, float age, float headYaw, float headPitch) {
                    if (guardian.deathTime == 0) {
                        if (guardian.awakened()) {
                            ZoneRenderer.hands(guardian, stack.last().pose().transformPosition(BossEffects.Carried.tip(getParentModel().root(), "left")),
                                    stack.last().pose().transformPosition(BossEffects.Carried.tip(getParentModel().root(), "right")));
                        }
                        carried.render(getParentModel().root(), guardian.action(), guardian.since(partial) / 20, BossEffects.tint(guardian), stack, buffers, light, getTextureLocation(guardian));
                    }
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(SylvanGuardian entity) {
            return entity.awakened() ? REACTIVATED : TEXTURE;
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

        private static final RenderType CHARGE = RenderType.eyes(TEXTURE);

        GolemRenderer(EntityRendererProvider.Context context) {
            super(context, new GolemModel(context.bakeLayer(GOLEM)), 0.4f);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return GLOW;
                }

                @Override
                public void render(com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light, BarkGolem golem,
                                   float step, float stride, float partial, float age, float headYaw, float headPitch) {
                    super.render(pose, buffers, light, golem, step, stride, partial, age, headYaw, headPitch);
                    if (golem.isCharged() && !golem.isCrumbling()) {
                        // charge : le bleu des bobines allumees court sur toute l'ecorce
                        final int beat = (int) (110 + 70 * Mth.sin(age * 0.6f));
                        getParentModel().renderToBuffer(pose, buffers.getBuffer(CHARGE), 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                                0xFF000000 | beat / 4 << 16 | beat * 3 / 4 << 8 | beat);
                    }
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
        /** Racines du Gardien reactive : ce qui luit passe au bleu. */
        private static final ResourceLocation BLUE = TheRift.id("textures/entity/petrified_root_spike_blue.png");
        private static final RenderType BLUE_GLOW = RenderType.eyes(TheRift.id("textures/entity/petrified_root_spike_blue_glow.png"));
        private final SpikeModel model;

        SpikeRenderer(EntityRendererProvider.Context context) {
            super(context);
            model = new SpikeModel(context.bakeLayer(SPIKE));
        }

        @Override
        public void render(RootSpike spike, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
            final float out = spike.out(partial);
            if (out < 0) {
                if (out > -RootSpike.WARN) {
                    ZoneRenderer.root(stack, buffers, 1 + out / RootSpike.WARN);
                }
                return;
            }
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(180 - spike.getYRot()));
            stack.scale(-1, -1, 1);
            stack.translate(0, -1.501f, 0);
            model.rise(out);
            model.renderToBuffer(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(spike))), light, OverlayTexture.NO_OVERLAY, -1);
            model.renderToBuffer(stack, buffers.getBuffer(spike.isBlue() ? BLUE_GLOW : GLOW), light, OverlayTexture.NO_OVERLAY, -1);
            stack.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(RootSpike spike) {
            return spike.isBlue() ? BLUE : TEXTURE;
        }
    }
}

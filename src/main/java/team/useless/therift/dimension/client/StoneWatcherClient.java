package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.entity.RiftCreatures;
import team.useless.therift.dimension.entity.StoneWatcher;
import java.util.Locale;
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
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Stone watcher: model and animations from {@link GuardianModels}, sleeping texture while it is a statue. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class StoneWatcherClient {
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(TheRift.id("stone_watcher"), "main");
    /** Ticks of the awakening during which the stone is still cold. */
    private static final int COLD = 8;

    private StoneWatcherClient() {
    }

    @SubscribeEvent
    static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, GuardianModels::stoneWatcher);
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(RiftCreatures.STONE_WATCHER.get(), Renderer::new);
    }

    private static boolean cold(StoneWatcher watcher) {
        return watcher.isAsleep() || watcher.stance() == StoneWatcher.Pose.AWAKEN && watcher.tickCount - watcher.changedAt < COLD;
    }

    private static final class Model extends HierarchicalModel<StoneWatcher> {
        private final ModelPart root;

        Model(ModelPart root) {
            this.root = root;
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(StoneWatcher watcher, float step, float stride, float age, float headYaw, float headPitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            final var all = GuardianModels.STONE_WATCHER;
            final float partial = age - watcher.tickCount, since = age - watcher.changedAt;
            if (watcher.deathTime > 0) {
                GuardianClient.play(this, all.get("death"), watcher.deathTime + partial, 1);
                return;
            }
            switch (watcher.stance()) {
                case SLEEP -> GuardianClient.play(this, all.get("dormant"), 0, 1);
                case QUICK, HEAVY -> GuardianClient.play(this, all.get("attack_" + watcher.stance().name().toLowerCase(Locale.ROOT)), since, 1);
                case AWAKEN, TO_STATUE -> GuardianClient.play(this, all.get(watcher.stance().name().toLowerCase(Locale.ROOT)), since, 1);
                default -> {
                    final float walk = Math.min(1, stride * 2.5f);
                    GuardianClient.play(this, all.get("idle"), age, 1 - walk);
                    GuardianClient.play(this, all.get("walk"), step * 2f, walk);
                    getAnyDescendantWithName("head").ifPresent(head -> {
                        head.yRot += Mth.clamp(headYaw, -40, 40) * Mth.DEG_TO_RAD;
                        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5f;
                    });
                    if (age - watcher.hurtAt < 7) {
                        GuardianClient.play(this, all.get("hurt"), age - watcher.hurtAt, 1);
                    }
                }
            }
        }
    }

    private static final class Renderer extends MobRenderer<StoneWatcher, Model> {
        private static final ResourceLocation TEXTURE = TheRift.id("textures/entity/stone_watcher.png"), DORMANT = TheRift.id("textures/entity/stone_watcher_dormant.png");
        private static final RenderType GLOW = RenderType.eyes(TheRift.id("textures/entity/stone_watcher_glow.png"));

        Renderer(EntityRendererProvider.Context context) {
            super(context, new Model(context.bakeLayer(LAYER)), 0.7f);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return GLOW;
                }

                @Override
                public void render(PoseStack stack, MultiBufferSource buffers, int light, StoneWatcher watcher, float step, float stride, float partial, float age,
                                   float headYaw, float headPitch) {
                    if (!cold(watcher) && watcher.deathTime < 20) {
                        super.render(stack, buffers, light, watcher, step, stride, partial, age, headYaw, headPitch);
                    }
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(StoneWatcher watcher) {
            return cold(watcher) ? DORMANT : TEXTURE;
        }

        /** Its death is an animation, not a tip onto its side. */
        @Override
        protected float getFlipDegrees(StoneWatcher watcher) {
            return 0;
        }
    }
}

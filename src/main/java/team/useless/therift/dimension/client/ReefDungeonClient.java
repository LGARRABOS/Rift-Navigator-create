package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ReefDungeonContent;
import team.useless.therift.dimension.entity.HermitBoss;
import team.useless.therift.dimension.entity.HermitBoss.Action;
import team.useless.therift.dimension.entity.MossCrab;
import team.useless.therift.dimension.entity.ReefCreatures;
import team.useless.therift.dimension.entity.ReefShell;
import team.useless.therift.dimension.entity.RollingBoulder;
import team.useless.therift.dimension.entity.RollingUrchin;
import team.useless.therift.dimension.entity.SpearFish;
import team.useless.therift.dimension.entity.SpittingJar;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Rendering and animations of the reef dungeon's creatures ({@link ReefDungeonModels}). */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class ReefDungeonClient {
    private static final ModelLayerLocation HERMIT = layer("reef_hermit"), BARE = layer("reef_hermit_bare"), DEEP = layer("deep_hermit"), CRAB = layer("moss_crab"),
            JAR = layer("spitting_jar"), SHELL = layer("reef_shell"), SPEAR = layer("spear_fish"), URCHIN = layer("rolling_urchin");
    /** The models are made at a convenient scale; wanted sizes: about 9 and 13 blocks high. */
    private static final float SCALE = 1.4f, DEEP_SCALE = 2.2f;

    private ReefDungeonClient() {
    }

    private static ModelLayerLocation layer(String id) {
        return new ModelLayerLocation(TheRift.id(id), "main");
    }

    private static ResourceLocation texture(String id) {
        return TheRift.id("textures/entity/" + id + ".png");
    }

    @SubscribeEvent
    public static void models(net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional event) {
        event.register(ReefWheelRenderer.BRONZE);
        event.register(ReefWheelRenderer.TRIM);
        for (int i = 1; i < ReefGearRenderer.MODELS.length; i++) {
            event.register(ReefGearRenderer.MODELS[i]);
        }
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HERMIT, ReefDungeonModels::reefHermit);
        event.registerLayerDefinition(BARE, ReefDungeonModels::reefHermitBare);
        event.registerLayerDefinition(DEEP, ReefDungeonModels::reefHermitDeep);
        event.registerLayerDefinition(CRAB, ReefDungeonModels::mossCrab);
        event.registerLayerDefinition(JAR, ReefDungeonModels::spittingJar);
        event.registerLayerDefinition(SPEAR, ReefDungeonModels::spearFish);
        event.registerLayerDefinition(URCHIN, ReefDungeonModels::rollingUrchin);
        event.registerLayerDefinition(SHELL, ReefDungeonModels::reefShell);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ReefCreatures.REEF_HERMIT.get(), c -> new HermitRenderer(c, false));
        event.registerEntityRenderer(ReefCreatures.DEEP_HERMIT.get(), c -> new HermitRenderer(c, true));
        event.registerEntityRenderer(ReefCreatures.MOSS_CRAB.get(), CrabRenderer::new);
        event.registerEntityRenderer(ReefCreatures.SPITTING_JAR.get(), JarRenderer::new);
        event.registerEntityRenderer(ReefCreatures.SPEAR_FISH.get(), SpearRenderer::new);
        event.registerEntityRenderer(ReefCreatures.ROLLING_URCHIN.get(), UrchinRenderer::new);
        event.registerEntityRenderer(ReefCreatures.REEF_SHELL.get(), ShellRenderer::new);
        event.registerEntityRenderer(ReefCreatures.ROLLING_BOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(ReefCreatures.WATER_BALL.get(), c -> new ThrownItemRenderer<>(c, 1.3f, false));
        event.registerBlockEntityRenderer(ReefDungeonContent.WHEEL_BE.get(), ReefWheelRenderer::new);
        event.registerBlockEntityRenderer(ReefDungeonContent.GEAR_BE.get(), ReefGearRenderer::new);
    }

    /** 0 at the start, 1 after {@code ticks}, without a jolt. */
    private static float ease(float time, float from, float ticks) {
        final float t = Mth.clamp((time - from) / ticks, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private abstract static class Model<T extends Mob> extends HierarchicalModel<T> {
        private final ModelPart root;

        Model(ModelPart root) {
            this.root = root;
        }

        @Override
        public ModelPart root() {
            return root;
        }

        ModelPart part(String name) {
            final Optional<ModelPart> part = getAnyDescendantWithName(name);
            return part.orElseThrow();
        }

        boolean has(String name) {
            return getAnyDescendantWithName(name).isPresent();
        }

        void reset() {
            root.getAllParts().forEach(ModelPart::resetPose);
        }

        /**
         * Plays the Blockbench clip {@code animation.<creature>.<clip>} (see {@link CreatureClips}) at {@code ticks}.
         */
        void play(String creature, String clip, float ticks, float weight) {
            final var definition = CreatureClips.get(creature, clip);
            if (definition != null && weight > 0) {
                KeyframeAnimations.animate(this, definition, (long) (Math.max(0, ticks) * 50), weight, CACHE);
            }
        }
    }

    private static final org.joml.Vector3f CACHE = new org.joml.Vector3f();

    // --- The Hermits ---

    private static final class HermitModel extends Model<HermitBoss> {
        /** Clips of the .bbmodel: reef_hermit, reef_hermit_bare or reef_hermit_deep. */
        private final String id;
        /** Dying: no red veil during the whole fall. */
        private boolean dying;

        HermitModel(ModelPart root, String id) {
            super(root);
            this.id = id;
        }

        @Override
        public void renderToBuffer(PoseStack stack, com.mojang.blaze3d.vertex.VertexConsumer out, int light, int overlay, int color) {
            super.renderToBuffer(stack, out, light, dying ? OverlayTexture.NO_OVERLAY : overlay, color);
        }

        // Movements: clips made in Blockbench, one per server action, played from the start of the action. "idle"
        // (antennae, breath) always; "waddle" (shell, small hops) and "walk" (legs) depending on the step.
        @Override
        public void setupAnim(HermitBoss boss, float step, float stride, float age, float headYaw, float headPitch) {
            reset();
            final float partial = age - boss.tickCount, since = boss.since(partial);
            final Action action = boss.action();
            final float walk = Math.min(1, stride * 3f);
            play(id, "idle", age, 1);
            play(id, "waddle", step * 0.55f * 20 / Mth.TWO_PI, walk);
            if (boss.deathTime > 0) {
                play(id, "death", boss.deathTime + partial, 1);
                return;
            }
            switch (action) {
                case IDLE, RETURN -> play(id, "rest", age, 1);
                default -> play(id, action.name().toLowerCase(java.util.Locale.ROOT), since, 1);
            }
            if (action != Action.BACK && action != Action.RUN) {
                play(id, "walk", step * 0.8f * 20 / Mth.TWO_PI, walk);
            }
        }
    }

    private static final class HermitRenderer extends MobRenderer<HermitBoss, HermitModel> {
        private final HermitModel dressed;
        @org.jetbrains.annotations.Nullable
        private final HermitModel naked;
        private final boolean deep;
        private boolean bare;

        HermitRenderer(EntityRendererProvider.Context context, boolean deep) {
            super(context, new HermitModel(context.bakeLayer(deep ? DEEP : HERMIT), deep ? "reef_hermit_deep" : "reef_hermit"), deep ? 4.5f : 3f);
            this.deep = deep;
            dressed = model;
            naked = deep ? null : new HermitModel(context.bakeLayer(BARE), "reef_hermit_bare");
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return RenderType.eyes(texture(name() + "_glow"));
                }
            });
        }

        private String name() {
            return deep ? "reef_hermit_deep" : bare ? "reef_hermit_bare" : "reef_hermit";
        }

        @Override
        public void render(HermitBoss boss, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
            bare = naked != null && boss.bare();
            model = bare ? naked : dressed;
            model.dying = boss.deathTime > 0;
            super.render(boss, yaw, partial, stack, buffers, light);
        }

        @Override
        protected float getFlipDegrees(HermitBoss boss) {
            return 0;
        }

        @Override
        protected void scale(HermitBoss boss, PoseStack stack, float partial) {
            final float k = deep ? DEEP_SCALE : SCALE, since = boss.since(partial), middle = 2.4f;
            stack.scale(k, k, k);
            if (boss.action() == Action.ROLL) {
                final float turning = Math.max(0, since - 45);
                spin(stack, middle, Axis.XP.rotationDegrees(turning > 0 ? turning * 19 : -14 * ease(since, 10, 30)));
            } else if (boss.action() == Action.BACK) {
                final float over = ease(since, 0, 12) * (1 - ease(since, 146, 12));
                spin(stack, 2.1f, Axis.ZP.rotationDegrees(168 * over + Mth.sin(since * 0.25f) * 5 * over));
            }
        }

        private static void spin(PoseStack stack, float middle, org.joml.Quaternionf turn) {
            stack.translate(0, -middle, 0);
            stack.mulPose(turn);
            stack.translate(0, middle, 0);
        }

        @Override
        public boolean shouldRender(HermitBoss boss, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
            return true;
        }

        @Override
        public ResourceLocation getTextureLocation(HermitBoss boss) {
            return texture(name());
        }
    }

    // --- Small creatures ---

    private static final class CrabRenderer extends MobRenderer<MossCrab, Model<MossCrab>> {
        CrabRenderer(EntityRendererProvider.Context context) {
            super(context, new Model<>(context.bakeLayer(CRAB)) {
                @Override
                public void setupAnim(MossCrab crab, float step, float stride, float age, float headYaw, float headPitch) {
                    reset();
                    play("moss_crab", "idle", age, 1);
                    play("moss_crab", "walk", step * 1.6f * 20 / Mth.TWO_PI, Math.min(1, stride * 3));
                    play("moss_crab", "attack", attackTime * 6, attackTime > 0 ? 1 : 0);
                }
            }, 0.5f);
            addLayer(glow(this, "moss_crab_glow"));
        }

        @Override
        public ResourceLocation getTextureLocation(MossCrab crab) {
            return texture("moss_crab");
        }
    }

    private static <T extends Mob> EyesLayer<T, Model<T>> glow(MobRenderer<T, Model<T>> renderer, String id) {
        final RenderType type = RenderType.eyes(texture(id));
        return new EyesLayer<>(renderer) {
            @Override
            public RenderType renderType() {
                return type;
            }
        };
    }

    private static final class JarRenderer extends MobRenderer<SpittingJar, Model<SpittingJar>> {
        JarRenderer(EntityRendererProvider.Context context) {
            super(context, new Model<>(context.bakeLayer(JAR)) {
                @Override
                public void setupAnim(SpittingJar jar, float step, float stride, float age, float headYaw, float headPitch) {
                    reset();
                    final float partial = age - jar.tickCount;
                    if (jar.deathTime > 0) {
                        play("spitting_jar", "death", jar.deathTime + partial, 1);
                        return;
                    }
                    play("spitting_jar", jar.swollen() ? "swollen" : "idle", age + jar.getId() * 13, 1);
                    if (jar.sinceSpit() < 12) {
                        play("spitting_jar", "spit", jar.sinceSpit() + partial, 1);
                    }
                    if (jar.hurtTime > 0) {
                        play("spitting_jar", "hurt", jar.hurtDuration - jar.hurtTime + partial, 1);
                    }
                }
            }, 0.45f);
            addLayer(glow(this, "spitting_jar_glow"));
        }

        /** It collapses on the spot: its clip replaces the fall onto its side. */
        @Override
        protected float getFlipDegrees(SpittingJar jar) {
            return CreatureClips.get("spitting_jar", "death") == null ? super.getFlipDegrees(jar) : 0;
        }

        @Override
        public ResourceLocation getTextureLocation(SpittingJar jar) {
            return texture("spitting_jar");
        }
    }

    private static final class SpearRenderer extends MobRenderer<SpearFish, Model<SpearFish>> {
        private static final String[] CLIPS = {"swim", "aim", "charge", "stuck"};

        SpearRenderer(EntityRendererProvider.Context context) {
            super(context, new Model<>(context.bakeLayer(SPEAR)) {
                @Override
                public void setupAnim(SpearFish fish, float step, float stride, float age, float headYaw, float headPitch) {
                    reset();
                    play("spear_fish", CLIPS[fish.action()], age, 1);
                }
            }, 0.4f);
            addLayer(glow(this, "spear_fish_glow"));
        }

        /** The whole body follows the slope of the swim, around its middle. */
        @Override
        protected void setupRotations(SpearFish fish, PoseStack stack, float bob, float yaw, float partial, float scale) {
            super.setupRotations(fish, stack, bob, yaw, partial, scale);
            stack.translate(0, 0.3, 0);
            stack.mulPose(Axis.XP.rotationDegrees(-fish.getViewXRot(partial)));
            stack.translate(0, -0.3, 0);
        }

        @Override
        public ResourceLocation getTextureLocation(SpearFish fish) {
            return texture("spear_fish");
        }
    }

    private static final class UrchinRenderer extends MobRenderer<RollingUrchin, Model<RollingUrchin>> {
        UrchinRenderer(EntityRendererProvider.Context context) {
            super(context, new Model<>(context.bakeLayer(URCHIN)) {
                @Override
                public void setupAnim(RollingUrchin urchin, float step, float stride, float age, float headYaw, float headPitch) {
                    reset();
                    final float since = urchin.since(age - urchin.tickCount);
                    switch (urchin.action()) {
                        case RollingUrchin.SWELL -> play("rolling_urchin", "swell", since, 1);
                        case RollingUrchin.FIRE -> play("rolling_urchin", "fire", since, 1);
                        case RollingUrchin.BARE -> play("rolling_urchin", "bare", age, 1);
                        // one turn of the clip per turn of the ball: it rolls as much as it moves forward
                        default -> play("rolling_urchin", "roll", step * 1.5f, 1);
                    }
                }
            }, 0.5f);
            addLayer(glow(this, "rolling_urchin_glow"));
        }

        @Override
        public ResourceLocation getTextureLocation(RollingUrchin urchin) {
            return texture("rolling_urchin");
        }
    }

    private static final class ShellRenderer extends MobRenderer<ReefShell, Model<ReefShell>> {
        ShellRenderer(EntityRendererProvider.Context context) {
            super(context, new Model<>(context.bakeLayer(SHELL)) {
                @Override
                public void setupAnim(ReefShell shell, float step, float stride, float age, float headYaw, float headPitch) {
                    reset();
                    if (shell.hurtTime > 0) {
                        play("reef_shell", "hurt", age, 1);
                    }
                }
            }, 0.6f);
        }

        @Override
        protected void scale(ReefShell shell, PoseStack stack, float partial) {
            final float k = shell.isLarge() ? 1.45f : 0.42f;
            stack.scale(k, k, k);
        }

        @Override
        public ResourceLocation getTextureLocation(ReefShell shell) {
            return texture("reef_shell");
        }
    }

    /** Ball of the lesson room: blocks of the room, cut into a ball. */
    private static final class BoulderRenderer extends EntityRenderer<RollingBoulder> {
        private static final float[][] SLABS = {{2.4f, 1.5f, 1.5f}, {1.5f, 2.4f, 1.5f}, {1.5f, 1.5f, 2.4f}, {2.05f, 2.05f, 1.2f}, {1.2f, 2.05f, 2.05f}, {2.05f, 1.2f, 2.05f}};

        BoulderRenderer(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius = 1.1f;
        }

        @Override
        public void render(RollingBoulder boulder, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
            final BlockState stone = ReefDungeonContent.MOSSY_BRICKS.get().defaultBlockState();
            stack.pushPose();
            stack.translate(0, 1.2, 0);
            stack.mulPose(Axis.YP.rotationDegrees(-boulder.getYRot()));
            stack.mulPose(Axis.XP.rotationDegrees(Math.max(0, boulder.tickCount + partial - RollingBoulder.AIM) * 29));
            for (float[] s : SLABS) {
                block(stack, buffers, stone, s[0], s[1], s[2], light);
            }
            stack.popPose();
            super.render(boulder, yaw, partial, stack, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(RollingBoulder boulder) {
            return net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS;
        }
    }

    /** A stretched block, centred on the origin. */
    static void block(PoseStack stack, MultiBufferSource buffers, BlockState state, float x, float y, float z, int light) {
        stack.pushPose();
        stack.scale(x, y, z);
        stack.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, stack, buffers, light, OverlayTexture.NO_OVERLAY,
                net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
        stack.popPose();
    }
}

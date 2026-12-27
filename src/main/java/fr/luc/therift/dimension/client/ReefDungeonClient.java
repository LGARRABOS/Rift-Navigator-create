package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ReefDungeonContent;
import fr.luc.therift.dimension.entity.HermitBoss;
import fr.luc.therift.dimension.entity.HermitBoss.Action;
import fr.luc.therift.dimension.entity.MossCrab;
import fr.luc.therift.dimension.entity.ReefCreatures;
import fr.luc.therift.dimension.entity.ReefShell;
import fr.luc.therift.dimension.entity.RollingBoulder;
import fr.luc.therift.dimension.entity.SpittingJar;
import java.util.Optional;
import net.minecraft.client.Minecraft;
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

/** Rendu et animations des creatures du donjon des recifs ({@link ReefDungeonModels}). */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class ReefDungeonClient {
    private static final ModelLayerLocation HERMIT = layer("reef_hermit"), BARE = layer("reef_hermit_bare"), DEEP = layer("deep_hermit"), CRAB = layer("moss_crab"),
            JAR = layer("spitting_jar"), SHELL = layer("reef_shell");
    /** Les modeles sont faits a une echelle commode ; tailles voulues : environ 9 et 13 blocs de haut. */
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
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HERMIT, ReefDungeonModels::reefHermit);
        event.registerLayerDefinition(BARE, ReefDungeonModels::reefHermitBare);
        event.registerLayerDefinition(DEEP, ReefDungeonModels::reefHermitDeep);
        event.registerLayerDefinition(CRAB, ReefDungeonModels::mossCrab);
        event.registerLayerDefinition(JAR, ReefDungeonModels::spittingJar);
        event.registerLayerDefinition(SHELL, ReefDungeonModels::reefShell);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ReefCreatures.REEF_HERMIT.get(), c -> new HermitRenderer(c, false));
        event.registerEntityRenderer(ReefCreatures.DEEP_HERMIT.get(), c -> new HermitRenderer(c, true));
        event.registerEntityRenderer(ReefCreatures.MOSS_CRAB.get(), CrabRenderer::new);
        event.registerEntityRenderer(ReefCreatures.SPITTING_JAR.get(), JarRenderer::new);
        event.registerEntityRenderer(ReefCreatures.REEF_SHELL.get(), ShellRenderer::new);
        event.registerEntityRenderer(ReefCreatures.ROLLING_BOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(ReefCreatures.WATER_BALL.get(), c -> new ThrownItemRenderer<>(c, 1.3f, false));
        event.registerBlockEntityRenderer(ReefDungeonContent.WHEEL_BE.get(), ReefWheelRenderer::new);
    }

    /** 0 au debut, 1 apres {@code ticks}, sans a-coup. */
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
    }

    // --- Les Ermites ---

    private static final class HermitModel extends Model<HermitBoss> {
        private final boolean deep;
        /** Mourant : pas de voile rouge pendant toute la chute. */
        private boolean dying;

        HermitModel(ModelPart root, boolean deep) {
            super(root);
            this.deep = deep;
        }

        @Override
        public void renderToBuffer(PoseStack stack, com.mojang.blaze3d.vertex.VertexConsumer out, int light, int overlay, int color) {
            super.renderToBuffer(stack, out, light, dying ? OverlayTexture.NO_OVERLAY : overlay, color);
        }

        /** Pattes : {@code walk} avance en alternance, {@code fold} les replie sous la coquille. */
        private void legs(float phase, float walk, float fold) {
            for (int side : new int[]{1, -1}) {
                for (int i = 0; i < 3; i++) {
                    final ModelPart leg = part("leg_" + side + "_" + i), foot = part("foot_" + side + "_" + i);
                    final float p = phase + i * Mth.PI * 0.66f + (side > 0 ? 0 : Mth.PI);
                    leg.yRot += side * Mth.sin(p) * 0.34f * walk;
                    leg.zRot += side * (Math.max(0, Mth.cos(p)) * 0.3f * walk + fold * 0.7f);
                    foot.zRot -= side * fold * 1.5f;
                }
            }
        }

        /** Leve une pince ({@code side} 1 : la grosse) de {@code up} radians, l'ouvre de {@code open}. */
        private void claw(int side, float up, float in, float open) {
            part("arm" + side).xRot -= up;
            part("arm" + side).yRot -= side * in;
            part("claw" + side).xRot -= up * 0.35f;
            part("jaw" + side).xRot += open;
        }

        private void sink(float blocks) {
            part("root").y += blocks * 16 / (deep ? DEEP_SCALE : SCALE);
        }

        @Override
        public void setupAnim(HermitBoss boss, float step, float stride, float age, float headYaw, float headPitch) {
            reset();
            final float partial = age - boss.tickCount, since = boss.since(partial);
            final Action action = boss.action();
            final float breath = Mth.sin(age * 0.07f), walk = Math.min(1, stride * 3f);
            for (int side : new int[]{1, -1}) {
                part("ant" + side).xRot += Mth.sin(age * 0.11f + side) * 0.12f;
                part("ant" + side).zRot += Mth.cos(age * 0.09f + side) * 0.08f;
            }
            part("body").y += breath * 0.5f;
            if (has("shell")) {
                part("shell").y += breath * 0.4f;
                part("shell").zRot += Mth.sin(step * 0.55f) * 0.05f * walk;
            }
            final float hop = Math.abs(Mth.sin(step * 0.55f)) * walk;
            part("root").y -= hop * 1.2f;
            float legSpeed = step * 0.8f, legs = walk, fold = 0;
            if (boss.deathTime > 0) {
                final float t = ease(boss.deathTime + partial, 0, 50);
                legs(0, 0, t);
                claw(1, -0.35f * t, 0, 0.4f * t);
                claw(-1, -0.35f * t, 0, 0.4f * t);
                part("root").zRot += 0.28f * t + Mth.sin(age * 1.4f) * 0.05f * (1 - t);
                sink(1.3f * t);
                return;
            }
            switch (action) {
                case SLEEP -> {
                    fold = 1;
                    claw(1, -0.1f, 0.5f, 0);
                    claw(-1, -0.1f, 0.5f, 0);
                    sink(1.1f);
                }
                case WAKE, ROAR -> {
                    final float rise = action == Action.WAKE ? ease(since, 0, 28) : 1;
                    fold = 1 - rise;
                    sink(1.1f * (1 - rise));
                    final float up = action == Action.WAKE ? ease(since, 26, 14) * (1 - ease(since, 58, 12)) : ease(since, 0, 10) * (1 - ease(since, 30, 10));
                    claw(1, 0.6f * up - 0.1f * fold, -0.7f * up + 0.5f * fold, 0.6f * up * (0.7f + 0.3f * Mth.sin(age * 1.1f)));
                    claw(-1, 0.6f * up - 0.1f * fold, -0.7f * up + 0.5f * fold, 0.6f * up * (0.7f + 0.3f * Mth.sin(age * 1.1f)));
                    part("root").xRot -= 0.14f * up;
                }
                case CLAW, VICE -> {
                    final float hit = action == Action.CLAW ? 28 : 28, up = ease(since, 2, 18) * (1 - ease(since, hit - 3, 4)), down = ease(since, hit - 3, 4) * (1 - ease(since, 46, 8));
                    claw(1, 1.1f * up - 0.42f * down, action == Action.VICE ? -0.5f * up + 0.45f * down : 0, 0.55f * up);
                    if (action == Action.VICE) {
                        claw(-1, 1.1f * up - 0.42f * down, -0.5f * up + 0.45f * down, 0.55f * up);
                    } else {
                        claw(-1, 0.2f * up, 0, 0.2f);
                    }
                    part("root").xRot += -0.16f * up + 0.12f * down;
                }
                case STUCK -> {
                    final float out = ease(since, 88, 12), tug = Mth.sin(age * 0.8f) * 0.08f * (1 - out);
                    claw(1, -0.42f * (1 - out) + tug, 0, 0);
                    claw(-1, 0.35f * (1 - out) + tug, 0.2f, 0.3f);
                    part("root").xRot += (0.12f - tug) * (1 - out);
                    part("root").yRot += tug * 1.2f;
                }
                case SWEEP -> {
                    final float back = ease(since, 2, 18) * (1 - ease(since, 24, 6)), through = ease(since, 24, 6) * (1 - ease(since, 34, 8));
                    claw(1, 0.15f * back, -1.0f * back + 1.1f * through, 0.5f * back);
                    part("root").yRot += 0.35f * back - 0.45f * through;
                }
                case JETS, INK, SWELL -> {
                    final float swell = ease(since, 4, 30) * (1 - ease(since, action.ordinal() == Action.SWELL.ordinal() ? 90 : 40, 10));
                    claw(1, 0.25f * swell, -0.5f * swell, 0.2f);
                    claw(-1, 0.25f * swell, -0.5f * swell, 0.2f);
                    part("body").xScale = 1 + 0.12f * swell;
                    part("body").yScale = 1 + 0.12f * swell;
                    part("root").xRot -= 0.12f * swell;
                    part("root").z += Mth.sin(age * 2) * 0.4f * swell;
                }
                case ROLL, FLOOD -> {
                    fold = ease(since, 0, 16);
                    hide(fold);
                }
                case BACK -> {
                    legs = 1;
                    legSpeed = age * 0.7f;
                    claw(1, 0.5f + Mth.sin(age * 0.5f) * 0.3f, -0.4f, 0.4f);
                    claw(-1, 0.5f + Mth.cos(age * 0.5f) * 0.3f, -0.4f, 0.4f);
                }
                case STUNNED -> {
                    final float t = ease(since, 0, 6) * (1 - ease(since, Math.max(80, 90), 10) * (deep ? 0 : 1));
                    claw(1, -0.3f * t, -0.5f * t, 0.5f * t);
                    claw(-1, -0.3f * t, -0.5f * t, 0.5f * t);
                    part("root").zRot += Mth.sin(age * 0.18f) * 0.09f * t;
                    part("root").xRot += 0.13f * t;
                    fold = 0.35f * t;
                    sink(0.7f * t);
                }
                case RUN -> {
                    claw(1, 0.7f, -0.2f, 0.3f);
                    claw(-1, 0.7f, -0.2f, 0.3f);
                    legSpeed = age * 1.1f;
                    legs = 1.2f;
                }
                case DRESS -> {
                    final float t = ease(since, 0, 24);
                    fold = 0.6f * (1 - Math.abs(2 * t - 1));
                    sink(0.8f * fold);
                }
                case SURGE -> {
                    final float beat = Math.max(0, Mth.sin((since - 8) * Mth.PI / 12));
                    claw(1, 0.9f * beat - 0.2f, 0, 0.2f);
                    claw(-1, 0.9f * beat - 0.2f, 0, 0.2f);
                    part("root").y -= 3 * beat;
                }
                case BUBBLES, PEARLS -> {
                    final float up = ease(since, 0, 12);
                    claw(1, 0.8f * up + Mth.sin(age * 0.3f) * 0.1f, -0.2f, 0.3f);
                    claw(-1, 0.8f * up + Mth.cos(age * 0.3f) * 0.1f, -0.2f, 0.3f);
                }
                case MAELSTROM -> {
                    final float up = ease(since, 0, 20) * (1 - ease(since, 174, 5));
                    claw(1, 0.5f * up, -0.9f * up, 0.4f * up);
                    claw(-1, 0.5f * up, -0.9f * up, 0.4f * up);
                }
                default -> {
                    claw(1, breath * 0.04f, 0, 0.08f + breath * 0.06f);
                    claw(-1, -breath * 0.04f, 0, 0.08f - breath * 0.06f);
                }
            }
            legs(legSpeed, legs, fold);
        }

        /** Rentre dans la coquille : corps, pattes et pinces se tassent. */
        private void hide(float t) {
            final float k = Math.max(0.05f, 1 - t);
            for (String name : new String[]{"body", "arm1", "arm-1"}) {
                final ModelPart part = part(name);
                part.xScale = k;
                part.yScale = k;
                part.zScale = k;
                part.z += 14 * t;
            }
            for (int side : new int[]{1, -1}) {
                for (int i = 0; i < 3; i++) {
                    final ModelPart leg = part("leg_" + side + "_" + i);
                    leg.xScale = k;
                    leg.yScale = k;
                    leg.zScale = k;
                }
            }
            if (has("shell")) {
                part("shell").y += 14 * t;
                part("shell").z -= 14 * t;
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
            super(context, new HermitModel(context.bakeLayer(deep ? DEEP : HERMIT), deep), deep ? 4.5f : 3f);
            this.deep = deep;
            dressed = model;
            naked = deep ? null : new HermitModel(context.bakeLayer(BARE), false);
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

    // --- Petites creatures ---

    private static final class CrabRenderer extends MobRenderer<MossCrab, Model<MossCrab>> {
        CrabRenderer(EntityRendererProvider.Context context) {
            super(context, new Model<>(context.bakeLayer(CRAB)) {
                @Override
                public void setupAnim(MossCrab crab, float step, float stride, float age, float headYaw, float headPitch) {
                    reset();
                    final float walk = Math.min(1, stride * 3);
                    for (int side : new int[]{1, -1}) {
                        for (int i = 0; i < 3; i++) {
                            final ModelPart leg = part("l" + side * (10 + i));
                            final float p = step * 1.6f + i * 2.1f + (side > 0 ? 0 : Mth.PI);
                            leg.yRot += side * Mth.sin(p) * 0.4f * walk;
                            leg.zRot += side * Math.max(0, Mth.cos(p)) * 0.4f * walk;
                        }
                        final ModelPart claw = part("c" + side);
                        claw.xRot -= 0.15f + Mth.sin(age * 0.12f + side) * 0.08f + Mth.sin(attackTime * Mth.PI) * 0.9f;
                    }
                    part("body").y -= Math.abs(Mth.sin(step * 0.8f)) * walk;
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
                    final ModelPart body = part("body");
                    final float k = jar.swollen() ? 1 + 0.08f * Mth.sin(age * 1.6f) : 1;
                    body.xScale = jar.swollen() ? 1.12f * k : 1;
                    body.zScale = body.xScale;
                    body.yScale = jar.swollen() ? 0.94f / k : 1 + 0.01f * Mth.sin(age * 0.1f);
                    body.zRot = jar.swollen() ? Mth.sin(age * 2.2f) * 0.06f : 0;
                }
            }, 0.45f);
            addLayer(glow(this, "spitting_jar_glow"));
        }

        @Override
        public ResourceLocation getTextureLocation(SpittingJar jar) {
            return texture("spitting_jar");
        }
    }

    private static final class ShellRenderer extends MobRenderer<ReefShell, Model<ReefShell>> {
        ShellRenderer(EntityRendererProvider.Context context) {
            super(context, new Model<>(context.bakeLayer(SHELL)) {
                @Override
                public void setupAnim(ReefShell shell, float step, float stride, float age, float headYaw, float headPitch) {
                    reset();
                    if (shell.hurtTime > 0) {
                        part("shell").zRot += Mth.sin(age * 2.5f) * 0.05f;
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

    /** Boule de la salle d'apprentissage : des blocs de la salle, tailles en boule. */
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
            stack.mulPose(Axis.XP.rotationDegrees(Math.max(0, boulder.tickCount + partial - 26) * 29));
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

    /** Un bloc etire, centre sur l'origine. */
    static void block(PoseStack stack, MultiBufferSource buffers, BlockState state, float x, float y, float z, int light) {
        stack.pushPose();
        stack.scale(x, y, z);
        stack.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, stack, buffers, light, OverlayTexture.NO_OVERLAY,
                net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
        stack.popPose();
    }
}

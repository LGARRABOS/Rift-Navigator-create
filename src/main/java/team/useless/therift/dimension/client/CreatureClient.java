package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.entity.CrystalBramble;
import team.useless.therift.dimension.entity.RiftCreatures;
import team.useless.therift.dimension.entity.RiftRay;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Rendering of The Rift's creatures: generated model, texture, glowing layer; stamina gauge of the ray. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class CreatureClient {
    private static final List<Look<?>> LOOKS = new ArrayList<>();
    private static final ModelLayerLocation SADDLE = layer("rift_ray_saddle");

    /** @param glow the texture {@code <id>_glow.png} exists */
    private record Look<T extends Mob>(String id, Supplier<EntityType<T>> type, float shadow, boolean glow,
                                       CreatureModel.Animation<? super T> animation) {
        void register(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(type.get(), context -> new Renderer<>(context, this));
        }
    }

    static {
        look("rift_gleaner", RiftCreatures.RIFT_GLEANER, 0.6f, CreatureAnimations::gleaner);
        look("cloud_bird", RiftCreatures.CLOUD_BIRD, 0.3f, CreatureAnimations::bird);
        look("crystal_turtle", RiftCreatures.CRYSTAL_TURTLE, 0.6f, CreatureAnimations::turtle);
        look("rift_fish", RiftCreatures.RIFT_FISH, 0.2f, CreatureAnimations::fish);
        look("rift_firefly", RiftCreatures.RIFT_FIREFLY, 0.2f, CreatureAnimations::firefly);
        look("prism_moth", RiftCreatures.PRISM_MOTH, 0.25f, CreatureAnimations::moth);
        look("isle_glider", RiftCreatures.ISLE_GLIDER, 1f, CreatureAnimations::glider);
        look("rift_ray", RiftCreatures.RIFT_RAY, 1.1f, CreatureAnimations::ray);
        look("sky_whale", RiftCreatures.SKY_WHALE, 2.5f, CreatureAnimations::whale);
        look("petrified_sentinel", RiftCreatures.PETRIFIED_SENTINEL, 0.7f, CreatureAnimations::sentinel);
        look("crystal_bramble", RiftCreatures.CRYSTAL_BRAMBLE, 0.5f, CreatureAnimations::bramble);
        look("bark_larva", RiftCreatures.BARK_LARVA, 0.45f, CreatureAnimations::larva);
        look("shard_swarm", RiftCreatures.SHARD_SWARM, 0.3f, CreatureAnimations::swarm);
        look("prismatic_strider", RiftCreatures.PRISMATIC_STRIDER, 0.7f, CreatureAnimations::strider);
        look("crystal_shooter", RiftCreatures.CRYSTAL_SHOOTER, 0.4f, CreatureAnimations::shooter);
        look("abyss_prowler", RiftCreatures.ABYSS_PROWLER, 0.7f, CreatureAnimations::prowler);
        look("void_jelly", RiftCreatures.VOID_JELLY, 0.6f, CreatureAnimations::jelly);
        look("torn_shade", RiftCreatures.TORN_SHADE, 0.4f, CreatureAnimations::shade);
    }

    private CreatureClient() {
    }

    private static <T extends Mob> void look(String id, Supplier<EntityType<T>> type, float shadow,
                                             CreatureModel.Animation<? super T> animation) {
        LOOKS.add(new Look<>(id, type, shadow, true, animation));
    }

    private static ModelLayerLocation layer(String id) {
        return new ModelLayerLocation(TheRift.id(id), "main");
    }

    private static ResourceLocation texture(String id) {
        return TheRift.id("textures/entity/" + id + ".png");
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        LOOKS.forEach(look -> event.registerLayerDefinition(layer(look.id),
                () -> look.id.equals("abyss_prowler") ? GuardianModels.abyssProwler() : BlockbenchMeshes.get(look.id)));
        event.registerLayerDefinition(SADDLE, () -> CreatureMeshes.get("rift_ray_saddle"));
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        LOOKS.forEach(look -> look.register(event));
        event.registerEntityRenderer(RiftCreatures.CLOUD_EGG_ENTITY.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(RiftCreatures.CRYSTAL_SPIKE.get(), BossEffects.ShardRenderer::new);
    }

    /** Blockbench clips, read again after F3+T. */
    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(CreatureClips.RELOAD);
    }

    @SubscribeEvent
    public static void hud(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, TheRift.id("ray_stamina"), (graphics, delta) -> stamina(graphics));
    }

    /** Stamina of the ridden ray, in place of the experience bar; orange when it is out of breath. */
    private static void stamina(GuiGraphics graphics) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !(mc.player.getVehicle() instanceof RiftRay ray)) {
            return;
        }
        final int x = graphics.guiWidth() / 2 - 91, y = graphics.guiHeight() - 29;
        graphics.fill(x, y, x + 182, y + 5, 0xFF17101F);
        final int filled = Math.round(180f * ray.stamina() / RiftRay.MAX_STAMINA);
        graphics.fill(x + 1, y + 1, x + 1 + filled, y + 4, ray.tired() ? 0xFFFF9A4A : 0xFF9A5AF0);
        graphics.fill(x + 1, y + 1, x + 1 + filled, y + 2, ray.tired() ? 0xFFFFC890 : 0xFFC89CFF);
    }

    private static final class Renderer<T extends Mob> extends MobRenderer<T, CreatureModel<T>> {
        private final ResourceLocation texture;

        Renderer(EntityRendererProvider.Context context, Look<T> look) {
            super(context, new CreatureModel<>(context.bakeLayer(layer(look.id)), look.animation), look.shadow);
            texture = texture(look.id);
            if (look.id.equals("rift_ray")) {
                addLayer(new SaddleLayer<>(this, new CreatureModel<>(context.bakeLayer(SADDLE), look.animation)));
            }
            if (look.glow) {
                final RenderType glow = RenderType.eyes(texture(look.id + "_glow"));
                addLayer(new EyesLayer<>(this) {
                    @Override
                    public RenderType renderType() {
                        return glow;
                    }
                });
            }
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }

        @Override
        protected float getShadowRadius(T entity) {
            if (entity instanceof CrystalBramble bramble && bramble.phase() != CrystalBramble.OUT) {
                return 0f;
            }
            return super.getShadowRadius(entity) * entity.getAgeScale();
        }

        @Override
        protected void scale(T entity, PoseStack stack, float partial) {
            final float age = entity.getAgeScale();
            stack.scale(age, age, age);
        }
    }

    /** Saddle of the ray: separate model, same body animation. */
    private static final class SaddleLayer<T extends Mob> extends RenderLayer<T, CreatureModel<T>> {
        private final CreatureModel<T> model;

        SaddleLayer(LivingEntityRenderer<T, CreatureModel<T>> parent, CreatureModel<T> model) {
            super(parent);
            this.model = model;
        }

        @Override
        public void render(PoseStack stack, MultiBufferSource buffer, int light, T entity, float step, float stride, float partial,
                           float age, float headYaw, float headPitch) {
            if (!(entity instanceof RiftRay ray) || !ray.isSaddled()) {
                return;
            }
            model.prepareMobModel(entity, step, stride, partial);
            model.setupAnim(entity, step, stride, age, headYaw, headPitch);
            model.renderToBuffer(stack, buffer.getBuffer(RenderType.entityCutoutNoCull(texture("rift_ray_saddle"))), light,
                    LivingEntityRenderer.getOverlayCoords(entity, 0f), -1);
        }
    }
}

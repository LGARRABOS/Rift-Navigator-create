package team.useless.therift.dimension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.entity.CrystalSpike;
import team.useless.therift.dimension.entity.HurledStone;
import team.useless.therift.dimension.entity.SylvanGuardian;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Our own boss effects: particles, thrown boulder, fired shards, crystals of the arm, roots around the fists, crystal shell. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class BossEffects {
    static final int PINK = 0xFFFF96E1, BLUE = 0xFF78D2FF;
    private static final int BRIGHT = 0xF000F0;
    private static final ModelLayerLocation BOULDER = new ModelLayerLocation(TheRift.id("guardian_boulder"), "main");
    private static final ModelLayerLocation SHARD = new ModelLayerLocation(TheRift.id("guardian_shard"), "main");
    private static final ResourceLocation BOULDER_TEXTURE = TheRift.id("textures/entity/guardian_boulder.png");
    private static final RenderType BOULDER_GLOW = RenderType.eyes(TheRift.id("textures/entity/guardian_boulder_glow.png"));
    private static final ResourceLocation SHARD_TEXTURE = TheRift.id("textures/entity/guardian_shard.png");
    /** Centre of the boulder above the origin of its model, in blocks. */
    private static final float BOULDER_MIDDLE = 12 / 16f;

    private BossEffects() {
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BOULDER, GuardianModels::guardianBoulder);
        event.registerLayerDefinition(SHARD, BossEffects::shard);
    }

    /** 15-pixel crystal, pointed at both ends, standing on y and centred. */
    static LayerDefinition shard() {
        final MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("shard", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5f, -4.5f, -1.5f, 3, 9, 3)
                .texOffs(12, 0).addBox(-0.5f, -7.5f, -0.5f, 1, 3, 1).texOffs(12, 4).addBox(-0.5f, 4.5f, -0.5f, 1, 3, 1), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16);
    }

    // --- What the Guardian carries ---

    /** Drawn over the Guardian, in its coordinates (y down), depending on its attack. */
    static final class Carried {
        /** Crystals of the right arm, in the forearm's coordinates: place in pixels, rotation in degrees. */
        private static final float[][] CRYSTALS = {{0, 8, -9, 50, 0, 20}, {5.5f, 14, -6, 30, 0, 50}, {-5.5f, 18, -9.5f, 70, 0, -15}, {7.5f, 22, 2, 0, 0, 60},
                {0.5f, 4, 9, -40, 0, 30}};
        private final ModelPart boulder, shard;

        Carried(EntityRendererProvider.Context context) {
            this(context.bakeLayer(BOULDER), context.bakeLayer(SHARD));
        }

        Carried(ModelPart boulder, ModelPart shard) {
            this.boulder = boulder;
            this.shard = shard;
        }

        void render(ModelPart model, SylvanGuardian.Action action, float seconds, int tint, PoseStack stack, MultiBufferSource buffers, int light, ResourceLocation skin) {
            switch (action) {
                case HURL -> {
                    // torn off at 0.4 s, released at 1.1 s: the entity then takes over
                    if (seconds > 0.4f && seconds < 1.1f) {
                        final Vector3f at = fist(model, "left").add(fist(model, "right")).mul(0.5f);
                        final float grow = Mth.clamp((seconds - 0.4f) / 0.12f, 0, 1);
                        stack.pushPose();
                        stack.translate(at.x, at.y - (seconds < 0.7f ? 0.25f : 0), at.z);
                        stack.mulPose(Axis.YP.rotationDegrees(25));
                        stack.scale(grow, grow, grow);
                        boulder(boulder, stack, buffers, light);
                        stack.popPose();
                    }
                }
                case VOLLEY -> {
                    final float size = seconds < 1 ? Mth.clamp((seconds - 0.2f) / 0.7f, 0, 1) : Mth.clamp((2.1f - seconds) / 0.3f, 0, 1);
                    if (size <= 0.02f) {
                        return;
                    }
                    stack.pushPose();
                    to(model, stack, "root", "body", "arm_right", "forearm_right");
                    for (float[] c : CRYSTALS) {
                        stack.pushPose();
                        stack.translate(c[0] / 16, c[1] / 16, c[2] / 16);
                        stack.mulPose(new Quaternionf().rotationZYX(c[5] * Mth.DEG_TO_RAD, c[4] * Mth.DEG_TO_RAD, c[3] * Mth.DEG_TO_RAD));
                        stack.scale(1.3f * size, size, 1.3f * size);
                        shard.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(SHARD_TEXTURE)), BRIGHT, OverlayTexture.NO_OVERLAY, tint);
                        stack.popPose();
                    }
                    stack.popPose();
                }
                case IMMORTAL -> {
                    // roots open in a star around each planted fist
                    final float out = Mth.clamp((seconds - 0.3f) / 0.5f, 0, 1);
                    if (out <= 0) {
                        return;
                    }
                    final ModelPart root = part(model, "root", "leg_left", "shin_left", "root_left_1");
                    final PartPose pose = root.storePose();
                    for (String side : new String[]{"left", "right"}) {
                        final Vector3f at = fist(model, side);
                        for (int k = 0; k < 5; k++) {
                            root.loadPose(PartPose.offsetAndRotation(at.x * 16, 23 + 3 * (1 - out), at.z * 16, 0, (k * 72 + 20) * Mth.DEG_TO_RAD, 0));
                            stack.pushPose();
                            root.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(skin)), light, OverlayTexture.NO_OVERLAY);
                            stack.popPose();
                        }
                    }
                    root.loadPose(pose);
                }
                default -> {
                }
            }
        }

        private static ModelPart part(ModelPart model, String... path) {
            for (String name : path) {
                model = model.getChild(name);
            }
            return model;
        }

        private static void to(ModelPart model, PoseStack stack, String... path) {
            for (String name : path) {
                model = model.getChild(name);
                model.translateAndRotate(stack);
            }
        }

        /**
         * Tip of the fist (palm when the arm is raised), where its arcs start, in blocks, in the model's coordinates.
         */
        static Vector3f tip(ModelPart model, String side) {
            final PoseStack stack = new PoseStack();
            to(model, stack, "root", "body", "arm_" + side, "forearm_" + side, "fist_" + side);
            return stack.last().pose().transformPosition(new Vector3f(0, 13 / 16f, 0));
        }

        /** Middle of a fist, in blocks, in the model's coordinates. */
        private static Vector3f fist(ModelPart model, String side) {
            final PoseStack stack = new PoseStack();
            to(model, stack, "root", "body", "arm_" + side, "forearm_" + side, "fist_" + side);
            return stack.last().pose().transformPosition(new Vector3f(0, 6.5f / 16, 0));
        }
    }

    static int tint(SylvanGuardian guardian) {
        return guardian.awakened() ? BLUE : PINK;
    }

    /** Around the origin, in model coordinates. */
    private static void boulder(ModelPart boulder, PoseStack stack, MultiBufferSource buffers, int light) {
        stack.translate(0, -BOULDER_MIDDLE, 0);
        boulder.render(stack, buffers.getBuffer(RenderType.entityCutout(BOULDER_TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        boulder.render(stack, buffers.getBuffer(BOULDER_GLOW), light, OverlayTexture.NO_OVERLAY);
    }

    // --- Projectiles ---

    static final class BoulderRenderer extends EntityRenderer<HurledStone> {
        private final ModelPart model;

        BoulderRenderer(EntityRendererProvider.Context context) {
            super(context);
            model = context.bakeLayer(BOULDER);
        }

        @Override
        public void render(HurledStone stone, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
            final Vec3 way = stone.getDeltaMovement();
            stack.pushPose();
            stack.translate(0, stone.getBbHeight() / 2, 0);
            // it rolls forwards, as if thrown over the head
            stack.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
            stack.mulPose(Axis.XP.rotationDegrees((stone.tickCount + partial) * 18));
            stack.scale(-1, -1, 1);
            boulder(model, stack, buffers, light);
            stack.popPose();
            super.render(stone, yaw, partial, stack, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(HurledStone stone) {
            return BOULDER_TEXTURE;
        }
    }

    /** The Guardian's are long crystals; the crystal shooter keeps its shards. */
    static final class ShardRenderer extends ThrownItemRenderer<CrystalSpike> {
        private final ModelPart model;

        ShardRenderer(EntityRendererProvider.Context context) {
            super(context, 0.8f, true);
            model = context.bakeLayer(SHARD);
        }

        @Override
        public void render(CrystalSpike spike, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
            final Vec3 way = spike.getDeltaMovement();
            if (!(spike.getOwner() instanceof SylvanGuardian guardian) || way.lengthSqr() < 1e-6) {
                super.render(spike, yaw, partial, stack, buffers, light);
                return;
            }
            stack.pushPose();
            stack.translate(0, spike.getBbHeight() / 2, 0);
            stack.mulPose(new Quaternionf().rotationTo(0, 1, 0, (float) way.x, (float) way.y, (float) way.z));
            stack.mulPose(Axis.YP.rotationDegrees((spike.tickCount + partial) * 25));
            model.render(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(SHARD_TEXTURE)), BRIGHT, OverlayTexture.NO_OVERLAY, tint(guardian));
            stack.popPose();
        }
    }

    // --- Shell ---

    /** Faceted crystal shell sliding over it while it is untouchable: one texture pixel per model pixel. */
    static RenderType shell(boolean electric, float shift) {
        return Shell.type(electric ? "reactivated_shell" : "crystal_shell", shift);
    }

    private static final class Shell extends RenderType {
        static RenderType type(String texture, float shift) {
            return create("therift_" + texture, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true, CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENERGY_SWIRL_SHADER)
                    .setTextureState(new TextureStateShard(TheRift.id("textures/effect/" + texture + ".png"), false, false))
                    .setTexturingState(new TexturingStateShard("therift_shell", () -> RenderSystem.setTextureMatrix(new Matrix4f().translation(shift, shift, 0).scale(8, 4, 1)),
                            RenderSystem::resetTextureMatrix))
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .createCompositeState(false));
        }

        private Shell(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }

    // --- Particles ---

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ParticleContent.CRYSTAL_SHARD.get(), sprites -> new Kind(sprites, PINK, 26, 0.13f, 0.6f, false, true, 0.35f));
        event.registerSpriteSet(ParticleContent.CRYSTAL_SHARD_BLUE.get(), sprites -> new Kind(sprites, BLUE, 26, 0.13f, 0.6f, false, true, 0.35f));
        event.registerSpriteSet(ParticleContent.BARK_CHIP.get(), sprites -> new Kind(sprites, -1, 34, 0.13f, 0.9f, false, false, 0.3f));
        event.registerSpriteSet(ParticleContent.SAP_GLOW.get(), sprites -> new Kind(sprites, PINK, 22, 0.12f, -0.02f, true, true, 0));
        event.registerSpriteSet(ParticleContent.SAP_GLOW_BLUE.get(), sprites -> new Kind(sprites, BLUE, 22, 0.12f, -0.02f, true, true, 0));
        event.registerSpriteSet(ParticleContent.RIFT_DUST_PUFF.get(), sprites -> new Kind(sprites, -1, 24, 0.5f, -0.015f, true, false, 0));
        event.registerSpriteSet(ParticleContent.HEART_FLARE.get(), sprites -> new Kind(sprites, PINK, 10, 1.1f, 0, true, true, 0));
        event.registerSpriteSet(ParticleContent.HEART_FLARE_BLUE.get(), sprites -> new Kind(sprites, BLUE, 10, 1.1f, 0, true, true, 0));
        event.registerSpriteSet(ParticleContent.ELECTRIC_SPARK.get(), sprites -> new Kind(sprites, -1, 12, 0.2f, 0, true, true, 0));
        event.registerSpriteSet(ParticleContent.RIFT_DROP.get(), sprites -> new Kind(sprites, 0xC49AFF, 26, 0.16f, 0.8f, false, false, 0));
        event.registerSpriteSet(ParticleContent.TEMPLE_BLAZE.get(), sprites -> new Fire(sprites, -1, 22, 1.25f, -0.03f, true, true, 0.04f));
        event.registerSpriteSet(ParticleContent.TEMPLE_FLAME.get(), sprites -> new Fire(sprites, -1, 16, 0.34f, -0.03f, true, true, 0));
        event.registerSpriteSet(ParticleContent.TEMPLE_EMBER.get(), sprites -> new Kind(sprites, -1, 28, 0.09f, 0.35f, false, true, 0));
        event.registerSpriteSet(ParticleContent.TEMPLE_SPARK.get(), sprites -> new Kind(sprites, -1, 46, 0.1f, -0.03f, false, true, 0));
        event.registerSpriteSet(ParticleContent.CRIT_FLARE.get(), sprites -> new Kind(sprites, PINK, 14, 2.6f, 0, true, true, 0));
        event.registerSpriteSet(ParticleContent.CRIT_FLARE_BLUE.get(), sprites -> new Kind(sprites, BLUE, 14, 2.6f, 0, true, true, 0));
    }

    /**
     * @param frames the images follow each other during the particle's life; otherwise a random shape
     * @param spin   maximum rotation, in radians per tick
     */
    private record Kind(SpriteSet sprites, int color, int life, float size, float weight, boolean frames, boolean bright, float spin)
            implements ParticleProvider<SimpleParticleType> {
        @Override
        public TextureSheetParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new Bit(level, x, y, z, dx, dy, dz, this);
        }
    }

    /** Puff of fire: it swells as it ages, one in two is mirrored, and its smoke takes the light of the place. */
    private record Fire(SpriteSet sprites, int color, int life, float size, float weight, boolean frames, boolean bright, float spin)
            implements ParticleProvider<SimpleParticleType> {
        @Override
        public TextureSheetParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            final Kind kind = new Kind(sprites, color, life, size, weight, frames, bright, spin);
            return new Bit(level, x, y, z, dx, dy, dz, kind) {
                private final boolean flipped = random.nextBoolean();

                @Override
                public float getQuadSize(float partial) {
                    return super.getQuadSize(partial) * (0.4f + 0.6f * Math.min(1, (age + partial) / lifetime));
                }

                @Override
                protected float getU0() {
                    return flipped ? super.getU1() : super.getU0();
                }

                @Override
                protected float getU1() {
                    return flipped ? super.getU0() : super.getU1();
                }

                @Override
                protected int getLightColor(float partial) {
                    return age * 8 >= lifetime * 5 ? level.getRawBrightness(net.minecraft.core.BlockPos.containing(x, y, z), 0) << 4 | level.getRawBrightness(net.minecraft.core.BlockPos.containing(x, y, z), 0) << 20
                            : super.getLightColor(partial);
                }
            };
        }
    }

    private static class Bit extends TextureSheetParticle {
        private final Kind kind;
        private final float turn;

        Bit(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, Kind kind) {
            super(level, x, y, z);
            this.kind = kind;
            xd = dx;
            yd = dy;
            zd = dz;
            gravity = kind.weight;
            friction = 0.94f;
            hasPhysics = kind.weight > 0;
            lifetime = (int) (kind.life * (0.8f + random.nextFloat() * 0.4f));
            quadSize = kind.size * (0.75f + random.nextFloat() * 0.5f);
            turn = (random.nextFloat() - 0.5f) * 2 * kind.spin;
            roll = oRoll = kind.spin == 0 ? 0 : random.nextFloat() * Mth.TWO_PI;
            setColor((kind.color >> 16 & 255) / 255f, (kind.color >> 8 & 255) / 255f, (kind.color & 255) / 255f);
            if (kind.frames) {
                setSpriteFromAge(kind.sprites);
            } else {
                pickSprite(kind.sprites);
            }
        }

        @Override
        public void tick() {
            super.tick();
            oRoll = roll;
            if (!onGround) {
                roll += turn;
            }
            if (kind.frames) {
                setSpriteFromAge(kind.sprites);
            }
        }

        @Override
        public float getQuadSize(float partial) {
            // shards and chips shrink at the end instead of vanishing at once
            return kind.frames ? quadSize : quadSize * Mth.clamp((lifetime - age - partial) / 8, 0, 1);
        }

        @Override
        protected int getLightColor(float partial) {
            return kind.bright ? BRIGHT : super.getLightColor(partial);
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }
}

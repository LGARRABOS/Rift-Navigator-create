package team.useless.therift.dimension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.TempleContent;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/**
 * Large fires of the temple, at the summit, in the middle of the nave (asked by the team, 28 December 2026) and on the facade, torch towers and great hearth (31
 * December 2026). Each burns as long as the ember in the middle is lit; if it lights before the player's eyes, it bursts out and a wave of fire sweeps the
 * floor. The fire is a real shape, fixed in the world ({@link FireVolume}), never an image turned towards the camera.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class SummitFire {
    /** Middle of the altar, like {@code sommet} in {@code tools/temple/interieur.js}. */
    private static final SummitFire ALTAR = new SummitFire(FireVolume.ALTAR, RiftWorld.ISLAND_ORIGIN.offset(196, 169, 87), 0.5f, -1.9f, 512);
    /** Middle of the nave's hearth. */
    private static final SummitFire HEARTH = new SummitFire(FireVolume.HEARTH, RiftWorld.ISLAND_ORIGIN.offset(196, 112, 140), 1, -2.9f, 80);
    /**
     * Basins of the facade's two torch towers ({@code pylon} in {@code tools/temple/facade/atre.js}): the tracked ember is in the pile, the flame starts from
     * the bottom of the basin.
     */
    private static final SummitFire WEST = new SummitFire(FireVolume.HEARTH, RiftWorld.ISLAND_ORIGIN.offset(155, 174, 204), 1.8f, 512, 1.6f, 1.7f, -2, 0);
    private static final SummitFire EAST = new SummitFire(FireVolume.HEARTH, RiftWorld.ISLAND_ORIGIN.offset(237, 174, 204), 1.8f, 512, 1.6f, 1.7f, -2, 17);
    /** Great hearth at the top of the facade, the largest of the three. */
    private static final SummitFire CROWN = new SummitFire(FireVolume.HEARTH, RiftWorld.ISLAND_ORIGIN.offset(196, 203, 201), 2.2f, 512, 1.9f, 2.3f, -2, 9);
    private static final SummitFire[] ALL = {ALTAR, HEARTH, CROWN, WEST, EAST};
    /** Share of the render distance where it is drawn with the blocks. */
    private static final float NEAR = 0.4f;
    private static final int RISE = 26, RING = 24;
    private static final ResourceLocation RING_TEXTURE = TheRift.id("textures/effect/summit_ring.png");

    private final FireVolume shape;
    private final BlockPos pos;
    /** Spread of the sparks, 1 for the nave's hearth; height of the floor under the altar, for the wave. */
    private final float spread, floor;
    /** Distance up to which it is drawn. */
    private final int seen;
    /**
     * Enlargement of the shape; offset of the foot, in blocks; head start in ticks, so that two neighbouring fires do not move
     * together.
     */
    private final float wide, tall, lift;
    private final int shift;
    /** Ground wave when lit. */
    private final boolean ring;
    /** Ticks since it was lit; -1: out. */
    private int age = -1;
    private boolean seenCold;

    private SummitFire(FireVolume shape, BlockPos pos, float spread, float floor, int seen) {
        this.shape = shape;
        this.pos = pos;
        this.spread = spread;
        this.floor = floor;
        this.seen = seen;
        this.wide = 1;
        this.tall = 1;
        this.lift = 0;
        this.shift = 0;
        this.ring = true;
    }

    /** Raised fire, without floor around it: no wave. */
    private SummitFire(FireVolume shape, BlockPos pos, float spread, int seen, float wide, float tall, float lift, int shift) {
        this.shape = shape;
        this.pos = pos;
        this.spread = spread;
        this.floor = 0;
        this.seen = seen;
        this.wide = wide;
        this.tall = tall;
        this.lift = lift;
        this.shift = shift;
        this.ring = false;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        for (SummitFire fire : ALL) {
            fire.tick();
        }
    }

    private void tick() {
        final Minecraft mc = Minecraft.getInstance();
        final ClientLevel level = mc.level;
        if (level == null || !RiftWorld.isRift(level) || !level.isLoaded(pos)) {
            age = -1;
            seenCold = false;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        final BlockState state = level.getBlockState(pos);
        if (!state.is(TempleContent.EMBER_CHANNEL.get()) || !state.getValue(TempleContent.LIT)) {
            age = -1;
            seenCold = true;
            return;
        }
        // already lit on arrival: no burst
        age = age < 0 && !seenCold ? RISE + RING : age + 1;
        final Vec3 at = Vec3.atBottomCenterOf(pos.above());
        if (mc.gameRenderer.getMainCamera().getPosition().distanceTo(at) > 96) {
            return;
        }
        final RandomSource random = level.random;
        final int burst = age < RISE ? 10 : 3;
        for (int i = 0; i < burst; i++) {
            level.addParticle(ParticleContent.TEMPLE_SPARK.get(), true, at.x + (random.nextDouble() - 0.5) * 6 * spread, at.y + 1 + random.nextDouble() * 5, at.z + (random.nextDouble() - 0.5) * 6 * spread,
                    (random.nextDouble() - 0.5) * 0.12, 0.25 + random.nextDouble() * 0.3, (random.nextDouble() - 0.5) * 0.12);
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleContent.TEMPLE_EMBER.get(), at.x, at.y + 2, at.z, (random.nextDouble() - 0.5) * 0.4, 0.4, (random.nextDouble() - 0.5) * 0.4);
        }
        if (age % 26 == 0) {
            level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 3f, 0.6f + random.nextFloat() * 0.2f, false);
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        final RenderLevelStageEvent.Stage stage = event.getStage();
        final boolean last = stage == RenderLevelStageEvent.Stage.AFTER_LEVEL;
        if ((last || stage == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) && anyLit()) {
            final Matrix4fStack view = RenderSystem.getModelViewStack();
            view.pushMatrix();
            view.set(event.getModelViewMatrix());
            RenderSystem.applyModelViewMatrix();
            for (SummitFire fire : ALL) {
                fire.draw(event, last);
            }
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private static boolean anyLit() {
        for (SummitFire fire : ALL) {
            if (fire.age >= 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Up close, before the clouds, water and glass, which would hide it entirely. From afar, at the very end: Distant Horizons finishes its
     * terrain after the blocks, and blends in whatever is far away, flame included.
     */
    private void draw(RenderLevelStageEvent event, boolean last) {
        final Vec3 center = Vec3.atCenterOf(pos);
        final boolean far = !event.getCamera().getPosition().closerThan(center, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 * NEAR);
        if (age < 0 || far != last || !event.getCamera().getPosition().closerThan(center, seen)) {
            return;
        }
        final Vec3 eye = event.getCamera().getPosition();
        final float time = age + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        final PoseStack stack = new PoseStack();
        stack.pushPose();
        stack.translate(pos.getX() + 0.5 - eye.x, pos.getY() + 0.96 + lift - eye.y, pos.getZ() + 0.5 - eye.z);
        // it bursts higher than it will stay, then falls back
        final float t = Mth.clamp(time / RISE, 0, 1), height = t >= 1 ? 1 : (float) (Math.sin(t * Math.PI * 0.5) * (1 + 0.45 * Math.sin(t * Math.PI)));
        final float open = 0.35f + 0.65f * Math.min(1, t * 2);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        shape.draw(new Matrix4f(RenderSystem.getModelViewMatrix()).mul(stack.last().pose()).scale(open * wide, height * tall, open * wide), time + shift);
        final Matrix4f pose = stack.last().pose();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        if (ring && time < RING) {
            final float r = 1.5f + time / RING * 13, fade = 1 - time / RING;
            RenderSystem.setShaderTexture(0, RING_TEXTURE);
            final BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            final float y = floor;
            b.addVertex(pose, -r, y, -r).setUv(0, 0).setColor(1, 1, 1, fade);
            b.addVertex(pose, -r, y, r).setUv(0, 1).setColor(1, 1, 1, fade);
            b.addVertex(pose, r, y, r).setUv(1, 1).setColor(1, 1, 1, fade);
            b.addVertex(pose, r, y, -r).setUv(1, 0).setColor(1, 1, 1, fade);
            BufferUploader.drawWithShader(b.buildOrThrow());
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        stack.popPose();
    }
}

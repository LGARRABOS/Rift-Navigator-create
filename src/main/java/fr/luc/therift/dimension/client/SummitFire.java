package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.TempleContent;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * Grands feux du temple, au sommet et au milieu de la nef (demandes de Luc, 28 decembre 2026). Chacun brule tant que la braise du milieu est allumee ; s'il s'allume sous les yeux du joueur, il jaillit et une onde de feu balaie le sol.
 * Le feu est une vraie forme, fixe dans le monde ({@link FireVolume}), jamais une image tournee vers la camera.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class SummitFire {
    /** Milieu de l'autel, comme {@code sommet} dans {@code tools/temple/interieur.js}. */
    private static final SummitFire ALTAR = new SummitFire(FireVolume.ALTAR, RiftWorld.ISLAND_ORIGIN.offset(196, 169, 87), 0.5f, -1.9f, 512);
    /** Milieu du foyer de la nef. */
    private static final SummitFire HEARTH = new SummitFire(FireVolume.HEARTH, RiftWorld.ISLAND_ORIGIN.offset(196, 112, 140), 1, -2.9f, 80);
    /** Part de la distance d'affichage ou il se dessine avec les blocs. */
    private static final float NEAR = 0.4f;
    private static final int RISE = 26, RING = 24;
    private static final ResourceLocation RING_TEXTURE = TheRift.id("textures/effect/summit_ring.png");

    private final FireVolume shape;
    private final BlockPos pos;
    /** Etalement des etincelles, 1 pour le foyer de la nef ; hauteur du sol sous l'autel, pour l'onde. */
    private final float spread, floor;
    /** Distance jusqu'ou il se dessine. */
    private final int seen;
    /** Ticks depuis l'allumage ; -1 : eteint. */
    private int age = -1;
    private boolean seenCold;

    private SummitFire(FireVolume shape, BlockPos pos, float spread, float floor, int seen) {
        this.shape = shape;
        this.pos = pos;
        this.spread = spread;
        this.floor = floor;
        this.seen = seen;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ALTAR.tick();
        HEARTH.tick();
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
        // deja allume quand on arrive : pas de jaillissement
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
        if ((last || stage == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) && (ALTAR.age >= 0 || HEARTH.age >= 0)) {
            final Matrix4fStack view = RenderSystem.getModelViewStack();
            view.pushMatrix();
            view.set(event.getModelViewMatrix());
            RenderSystem.applyModelViewMatrix();
            ALTAR.draw(event, last);
            HEARTH.draw(event, last);
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    /**
     * De pres, avant les nuages, l'eau et le verre, qui le cacheraient tout entier. De loin, tout a la fin : Distant Horizons finit son terrain
     * apres les blocs, et le fond dans ce qui est loin, flamme comprise.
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
        stack.translate(pos.getX() + 0.5 - eye.x, pos.getY() + 0.96 - eye.y, pos.getZ() + 0.5 - eye.z);
        // il jaillit plus haut qu'il ne restera, puis retombe
        final float t = Mth.clamp(time / RISE, 0, 1), height = t >= 1 ? 1 : (float) (Math.sin(t * Math.PI * 0.5) * (1 + 0.45 * Math.sin(t * Math.PI)));
        final float wide = 0.35f + 0.65f * Math.min(1, t * 2);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        shape.draw(new Matrix4f(RenderSystem.getModelViewMatrix()).mul(stack.last().pose()).scale(wide, height, wide), time);
        final Matrix4f pose = stack.last().pose();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        if (time < RING) {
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

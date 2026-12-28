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

/**
 * Grand feu du sommet du temple (demande de Luc, 28 decembre 2026 : plus spectaculaire que celui de Minecraft). Il brule tant que la braise du
 * milieu de l'autel est allumee ; s'il s'allume sous les yeux du joueur, il jaillit et une onde de feu balaie la terrasse.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class SummitFire {
    /** Milieu de l'autel, comme {@code sommet} dans {@code tools/temple/interieur.js}. */
    private static final BlockPos ALTAR = RiftWorld.ISLAND_ORIGIN.offset(196, 169, 87);
    private static final int FRAMES = 16, RISE = 26, RING = 24;
    private static final ResourceLocation[] FIRE = new ResourceLocation[FRAMES];
    private static final ResourceLocation RING_TEXTURE = TheRift.id("textures/effect/summit_ring.png");

    static {
        for (int i = 0; i < FRAMES; i++) {
            FIRE[i] = TheRift.id("textures/effect/summit_fire_" + i + ".png");
        }
    }

    /** Ticks depuis l'allumage ; -1 : eteint. */
    private static int age = -1;
    private static boolean seenCold;

    private SummitFire() {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        final ClientLevel level = mc.level;
        if (level == null || !RiftWorld.isRift(level) || !level.isLoaded(ALTAR)) {
            age = -1;
            seenCold = false;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        final BlockState state = level.getBlockState(ALTAR);
        if (!state.is(TempleContent.EMBER_CHANNEL.get()) || !state.getValue(TempleContent.LIT)) {
            age = -1;
            seenCold = true;
            return;
        }
        // deja allume quand on arrive : pas de jaillissement
        age = age < 0 && !seenCold ? RISE + RING : age + 1;
        final Vec3 at = Vec3.atBottomCenterOf(ALTAR.above());
        if (mc.gameRenderer.getMainCamera().getPosition().distanceTo(at) > 96) {
            return;
        }
        final RandomSource random = level.random;
        final int burst = age < RISE ? 7 : 2;
        for (int i = 0; i < burst; i++) {
            level.addParticle(ParticleContent.TEMPLE_SPARK.get(), true, at.x + (random.nextDouble() - 0.5) * 3, at.y + 1 + random.nextDouble() * 5, at.z + (random.nextDouble() - 0.5) * 3,
                    (random.nextDouble() - 0.5) * 0.12, 0.25 + random.nextDouble() * 0.3, (random.nextDouble() - 0.5) * 0.12);
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleContent.TEMPLE_EMBER.get(), at.x, at.y + 2, at.z, (random.nextDouble() - 0.5) * 0.4, 0.4, (random.nextDouble() - 0.5) * 0.4);
        }
        if (age % 26 == 0) {
            level.playLocalSound(ALTAR, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 3f, 0.6f + random.nextFloat() * 0.2f, false);
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (age < 0 || event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        final Vec3 eye = event.getCamera().getPosition();
        final float time = age + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        final PoseStack stack = event.getPoseStack();
        stack.pushPose();
        stack.translate(ALTAR.getX() + 0.5 - eye.x, ALTAR.getY() + 0.96 - eye.y, ALTAR.getZ() + 0.5 - eye.z);
        final Matrix4f pose = stack.last().pose();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        // il jaillit plus haut qu'il ne restera, puis retombe
        final float t = Mth.clamp(time / RISE, 0, 1), height = t >= 1 ? 1 : (float) (Math.sin(t * Math.PI * 0.5) * (1 + 0.45 * Math.sin(t * Math.PI)));
        final float facing = (float) Math.atan2(eye.x - ALTAR.getX() - 0.5, eye.z - ALTAR.getZ() - 0.5);
        for (int k = 0; k < 4; k++) {
            final double a = k * Math.PI / 2 + Math.PI / 4;
            plume(pose, (float) Math.cos(a) * 1.2f, (float) Math.sin(a) * 1.2f, (float) a, 2.4f, 4.4f * height, time, k * 5 + 3);
        }
        // un plan tourne vers le joueur, deux autres de biais derriere lui : de loin comme de pres, le feu a du corps
        for (int k = 2; k >= 0; k--) {
            plume(pose, 0, 0, facing + (k == 0 ? 0 : k == 1 ? 1.05f : -1.05f), k == 0 ? 5.4f : 4.6f, (k == 0 ? 10.5f : 8.6f) * height, time, k * 6);
        }
        if (time < RING) {
            final float r = 1.5f + time / RING * 13, fade = 1 - time / RING;
            RenderSystem.setShaderTexture(0, RING_TEXTURE);
            final BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            final float y = -1.9f;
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

    /** Une flamme droite : {@code turn} oriente son plan, {@code shift} decale son image pour qu'aucune ne batte avec les autres. */
    private static void plume(Matrix4f pose, float x, float z, float turn, float width, float height, float time, int shift) {
        RenderSystem.setShaderTexture(0, FIRE[Math.floorMod((int) (time / 2) + shift, FRAMES)]);
        final float dx = (float) Math.cos(turn) * width / 2, dz = (float) -Math.sin(turn) * width / 2;
        final BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        b.addVertex(pose, x - dx, height, z - dz).setUv(0, 0).setColor(-1);
        b.addVertex(pose, x - dx, 0, z - dz).setUv(0, 1).setColor(-1);
        b.addVertex(pose, x + dx, 0, z + dz).setUv(1, 1).setColor(-1);
        b.addVertex(pose, x + dx, height, z + dz).setUv(1, 0).setColor(-1);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }
}

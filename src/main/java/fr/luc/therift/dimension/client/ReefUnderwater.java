package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.Arrays;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Sous l'eau des recifs (demande de Luc, 27 decembre 2026) : vue plus longue et plus claire, reflets qui bougent sur le fond, rayons de
 * lumiere sous la surface, poussieres qui flottent. Tout s'eteint pendant la phase sombre.
 * Le fond autour de la camera est lu petit a petit ({@link #PER_TICK} colonnes par tick) dans une grille qui glisse avec elle.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class ReefUnderwater {
    private static final ResourceLocation CAUSTICS = TheRift.id("textures/effect/water/caustics.png"), RAY = TheRift.id("textures/effect/water/ray.png"),
            MOTE = TheRift.id("textures/effect/water/mote.png");
    private static final float[] FOG = {0.33f, 0.20f, 0.58f}, LIGHT = {0.90f, 0.72f, 1f};
    private static final float FOG_START = -6f, FOG_END = 62f;
    /** Cote de la grille (puissance de 2), et hauteurs lues au-dessus et au-dessous de la camera. */
    private static final int SIZE = 64, HALF = SIZE / 2, PER_TICK = 256, UP = 30, DOWN = 34;
    private static final int FRAMES = 32, MOTES = 110, BOX = 20, RAY_CELL = 6;
    private static final int NONE = Integer.MIN_VALUE;
    /** Par colonne : coordonnees lues, hauteur du premier fond sous l'eau et de la surface au-dessus. */
    private static final int[] AT_X = new int[SIZE * SIZE], AT_Z = new int[SIZE * SIZE], FLOOR = new int[SIZE * SIZE], SURFACE = new int[SIZE * SIZE];
    private static int next;
    private static float under, underBefore;
    private static ClientLevel last;

    private ReefUnderwater() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        if (last != mc.level) {
            last = mc.level;
            under = underBefore = 0f;
            Arrays.fill(FLOOR, NONE);
        }
        final Camera camera = mc.gameRenderer.getMainCamera();
        final BlockPos eye = camera.getBlockPosition();
        final boolean reefs = mc.level.dimension() == RiftWorld.LEVEL && mc.level.getBiome(eye).is(RiftWorld.REEFS);
        underBefore = under;
        under = Mth.approach(under, reefs && isUnder(mc.level, camera) ? 1f : 0f, 0.2f);
        if (reefs) {
            final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
            for (int n = 0; n < PER_TICK; n++, next = (next + 1) % (SIZE * SIZE)) {
                // la case (i, j) garde la colonne la plus proche de la camera qui tombe dessus
                final int x = nearest(next / SIZE, eye.getX()), z = nearest(next % SIZE, eye.getZ());
                read(mc.level, at, next, x, eye.getY(), z);
            }
        }
    }

    private static int nearest(int cell, int center) {
        return center - HALF + Math.floorMod(cell - (center - HALF), SIZE);
    }

    private static void read(ClientLevel level, BlockPos.MutableBlockPos at, int k, int x, int eye, int z) {
        AT_X[k] = x;
        AT_Z[k] = z;
        FLOOR[k] = NONE;
        int surface = NONE;
        for (int y = eye + UP; y >= eye - DOWN; y--) {
            final BlockState state = level.getBlockState(at.set(x, y, z));
            if (ReefWater.isWater(state)) {
                if (surface == NONE) {
                    surface = y;
                }
            } else if (surface != NONE) {
                final int depth = surface - y;
                // un fond plein, eclaire par le ciel a travers l'eau (pas un creux sous un rocher)
                if (state.isFaceSturdy(level, at, Direction.UP) && level.getBrightness(LightLayer.SKY, at.set(x, y + 1, z)) >= Math.min(15 - depth - 3, 9)) {
                    FLOOR[k] = y;
                    SURFACE[k] = surface;
                    return;
                }
                surface = NONE;
            }
        }
    }

    private static boolean isUnder(ClientLevel level, Camera camera) {
        final BlockPos eye = camera.getBlockPosition();
        final BlockState state = level.getBlockState(eye);
        return ReefWater.isWater(state) && camera.getPosition().y < eye.getY() + state.getFluidState().getHeight(level, eye);
    }

    private static float amount(float partialTick) {
        return Mth.lerp(partialTick, underBefore, under);
    }

    /** Clarte du moment : 1 dans la phase calme, presque rien au plus noir. */
    private static float day(ClientLevel level, float partialTick) {
        return 1f - 0.9f * RiftSky.darkness(level, partialTick);
    }

    // ---- brouillard et lumiere

    static Vector3f fogColor(ClientLevel level, float partialTick) {
        final float k = 1f - 0.85f * RiftSky.darkness(level, partialTick);
        return new Vector3f(FOG[0] * k, FOG[1] * k, FOG[2] * k);
    }

    static void fog(ClientLevel level, float partialTick) {
        RenderSystem.setShaderFogStart(FOG_START);
        RenderSystem.setShaderFogEnd(Mth.lerp(RiftSky.darkness(level, partialTick), FOG_END, 34f));
    }

    /** L'eau arrete la lumiere du ciel au bout de 15 blocs : sans ceci, le fond des mers serait noir en plein jour. */
    static void lightmap(ClientLevel level, float partialTick, float sky, Vector3f colors) {
        final float k = amount(partialTick) * day(level, partialTick);
        if (k <= 0f) {
            return;
        }
        final float open = Mth.lerp(sky, 0.42f, 0.95f);
        colors.set(Mth.lerp(k, colors.x(), Math.max(colors.x(), open * 0.9f)), Mth.lerp(k, colors.y(), Math.max(colors.y(), open)),
                Mth.lerp(k, colors.z(), Math.max(colors.z(), open)));
    }

    // ---- dessin

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        final boolean floor = event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS;
        if (!floor && event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != RiftWorld.LEVEL) {
            return;
        }
        final float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false), deep = amount(partial), day = day(mc.level, partial);
        final Vec3 eye = event.getCamera().getPosition();
        if (day <= 0.02f || !floor && deep <= 0f || !mc.level.getBiome(event.getCamera().getBlockPosition()).is(RiftWorld.REEFS)) {
            return;
        }
        // entre deux couches de blocs, Minecraft n'a pas encore applique l'orientation de la camera ; apres les particules, si
        final Matrix4f m = floor ? event.getModelViewMatrix() : event.getPoseStack().last().pose();
        final float time = (mc.level.getGameTime() % 72000L) + partial;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        if (floor) {
            RenderSystem.enablePolygonOffset();
            RenderSystem.polygonOffset(-1f, -4f);
            caustics(m, eye, time, deep, day);
            RenderSystem.polygonOffset(0f, 0f);
            RenderSystem.disablePolygonOffset();
        } else {
            rays(m, eye, time, deep * day);
            motes(m, eye, time, deep * day, new Vector3f(event.getCamera().getLeftVector()), new Vector3f(event.getCamera().getUpVector()));
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static BufferBuilder begin() {
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    private static void end(BufferBuilder buffer, ResourceLocation texture) {
        final MeshData mesh = buffer.build();
        if (mesh != null) {
            RenderSystem.setShaderTexture(0, texture);
            BufferUploader.drawWithShader(mesh);
        }
    }

    /** L'intensite est dans la couleur : le shader jette ce qui a une opacite sous 0,1. */
    private static void vertex(BufferBuilder buffer, Matrix4f m, double x, double y, double z, float u, float v, float power) {
        buffer.addVertex(m, (float) x, (float) y, (float) z).setUv(u, v).setColor(LIGHT[0] * power, LIGHT[1] * power, LIGHT[2] * power, 1f);
    }

    private static float fade(double distance, double far) {
        return Mth.clamp((float) ((far - distance) / (far * 0.45)), 0f, 1f);
    }

    private static void caustics(Matrix4f m, Vec3 eye, float time, float deep, float day) {
        final BufferBuilder buffer = begin();
        final int frame = Mth.floor(time / 3f) % FRAMES;
        for (int k = 0; k < FLOOR.length; k++) {
            if (FLOOR[k] == NONE) {
                continue;
            }
            final int x = AT_X[k], z = AT_Z[k], depth = SURFACE[k] - FLOOR[k];
            final double y = FLOOR[k] + 1.004 - eye.y;
            // vu du dessus, seulement dans l'eau peu profonde
            final float power = day * (float) Math.exp(-depth / 16f) * Mth.lerp(deep, 0.3f * Math.max(0f, 1f - depth / 6f), 0.62f);
            if (power < 0.02f || y > 0) {
                continue;
            }
            final float u = (x & 3) / 4f, v = (z & 3) / 4f;
            for (int c = 0; c < 4; c++) {
                final int i = c >> 1, j = c == 1 || c == 2 ? 1 : 0;
                final double dx = x + i - eye.x, dz = z + j - eye.z;
                vertex(buffer, m, dx, y, dz, u + i / 4f, (frame + v + j / 4f) / FRAMES, power * fade(Math.sqrt(dx * dx + dz * dz), HALF - 1));
            }
        }
        end(buffer, CAUSTICS);
    }

    private static void rays(Matrix4f m, Vec3 eye, float time, float power) {
        final BufferBuilder buffer = begin();
        final int ex = Mth.floor(eye.x), ez = Mth.floor(eye.z);
        for (int i = Math.floorDiv(ex - HALF + 1, RAY_CELL); i <= Math.floorDiv(ex + HALF - 1, RAY_CELL); i++) {
            for (int j = Math.floorDiv(ez - HALF + 1, RAY_CELL); j <= Math.floorDiv(ez + HALF - 1, RAY_CELL); j++) {
                final int seed = Mth.murmurHash3Mixer(i * 73856093 ^ j * 19349663);
                final float a = (seed & 255) / 255f, b = (seed >>> 8 & 255) / 255f, c = (seed >>> 16 & 255) / 255f, d = (seed >>> 24) / 255f;
                if (d > 0.6f) {
                    continue;
                }
                final double x = (i + a) * RAY_CELL, z = (j + b) * RAY_CELL;
                final int bx = Mth.floor(x), bz = Mth.floor(z), k = (bx & SIZE - 1) * SIZE + (bz & SIZE - 1);
                if (AT_X[k] != bx || AT_Z[k] != bz || FLOOR[k] == NONE || SURFACE[k] - FLOOR[k] < 4) {
                    continue;
                }
                final double dx = x - eye.x, dz = z - eye.z, far = Math.sqrt(dx * dx + dz * dz), top = SURFACE[k] + 0.86 - eye.y;
                // chaque rayon s'allume et s'eteint a son rythme ; aucun tout contre la camera
                final float beat = 0.5f + 0.5f * Mth.sin(time * (0.012f + 0.014f * c) + d * 40f);
                final float light = power * 0.3f * beat * fade(far, HALF - 1) * Mth.clamp((float) (far - 2.5) / 4f, 0f, 1f);
                if (light < 0.01f) {
                    continue;
                }
                final double wide = 0.5 + 1.6 * c, length = Math.min(SURFACE[k] - FLOOR[k] + 1, 9 + 12 * a), px = -dz / far * wide, pz = dx / far * wide, lean = length * 0.28;
                vertex(buffer, m, dx - px, top, dz - pz, 0f, 0f, light);
                vertex(buffer, m, dx - px * 1.5 + lean, top - length, dz - pz * 1.5, 0f, 1f, light);
                vertex(buffer, m, dx + px * 1.5 + lean, top - length, dz + pz * 1.5, 1f, 1f, light);
                vertex(buffer, m, dx + px, top, dz + pz, 1f, 0f, light);
            }
        }
        end(buffer, RAY);
    }

    /** Poussieres : points fixes dans le monde qui derivent lentement, repris de l'autre cote d'un cube centre sur la camera. */
    private static void motes(Matrix4f m, Vec3 eye, float time, float power, Vector3f left, Vector3f up) {
        final BufferBuilder buffer = begin();
        final ClientLevel level = Minecraft.getInstance().level;
        final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int n = 0; n < MOTES; n++) {
            final int seed = Mth.murmurHash3Mixer(n * 0x9E3779B9 + 77);
            final float a = (seed & 1023) / 1023f, b = (seed >>> 10 & 1023) / 1023f, c = (seed >>> 20 & 1023) / 1023f;
            final double x = wrap(a * BOX + 0.6 * Mth.sin(time * 0.011f + n) - eye.x), y = wrap(b * BOX + 0.7 * Mth.sin(time * 0.007f + n * 1.7f) - eye.y),
                    z = wrap(c * BOX + 0.6 * Mth.sin(time * 0.009f + n * 2.3f) - eye.z);
            final double far = Math.sqrt(x * x + y * y + z * z);
            final float light = power * 0.55f * fade(far, BOX / 2.0) * Mth.clamp((float) (far - 0.8), 0f, 1f) * (0.6f + 0.4f * Mth.sin(time * 0.05f + n * 3f));
            if (light < 0.02f || !ReefWater.isWater(level.getBlockState(at.set(Mth.floor(x + eye.x), Mth.floor(y + eye.y + 0.12), Mth.floor(z + eye.z))))) {
                continue;
            }
            final float size = 0.025f + 0.03f * a;
            for (int k = 0; k < 4; k++) {
                final float s = k < 2 ? -size : size, t = k == 1 || k == 2 ? -size : size;
                vertex(buffer, m, x + left.x() * s + up.x() * t, y + left.y() * s + up.y() * t, z + left.z() * s + up.z() * t, k < 2 ? 0f : 1f,
                        k == 1 || k == 2 ? 1f : 0f, light);
            }
        }
        end(buffer, MOTE);
    }

    private static double wrap(double v) {
        return v - BOX * Math.floor(v / BOX + 0.5);
    }
}

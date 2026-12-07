package fr.luc.riftnavigator.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Ciel du sous-espace (dimension {@code riftnavigator:subspace}) : fond violet tres sombre et traînees de lumiere qui
 * filent le long du sens de la course, de plus en plus vite pendant le transit, dans l'esprit d'un saut
 * hyperspatial. Purement visuel.
 */
public final class SubspaceSky extends DimensionSpecialEffects {

    private static final int STREAKS = 420;
    /** Sens de la course (normale de la faille de depart), recu du serveur. */
    private static Vec3 direction = new Vec3(0, 0, -1);
    private static long startTick = -1;
    private static int durationTicks = 100;

    public SubspaceSky() {
        super(Float.NaN, false, SkyType.NONE, false, true);
    }

    /** Debut (ou fin, si {@code ticks} vaut 0) d'un transit. */
    public static void start(float nx, float ny, float nz, int ticks) {
        if (ticks < 0) {
            // Changement de monde imminent : l'ecran de chargement sera habille en sous-espace.
            SubspaceTransition.expectLoading();
            return;
        }
        SubspaceTransition.trigger();
        final Vec3 n = new Vec3(nx, ny, nz);
        if (ticks > 0 && n.lengthSqr() > 1.0e-4) {
            direction = n.normalize();
            durationTicks = ticks;
            final ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
            startTick = level == null ? 0 : level.getGameTime();
        } else {
            startTick = -1;
        }
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return new Vec3(0.06, 0.02, 0.12);
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTicks) {
        return null;
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, com.mojang.blaze3d.vertex.PoseStack poseStack,
                                double camX, double camY, double camZ, Matrix4f modelViewMatrix, Matrix4f projectionMatrix) {
        return true;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix, Camera camera,
                             Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
        final float time = level.getGameTime() + partialTick;
        // Vitesse : monte en 1 s, file pendant le transit, ralentit la derniere seconde.
        float speed = 1.0f;
        if (startTick >= 0) {
            final float age = time - startTick;
            speed = 1.0f + 5.0f * Mth.clamp(age / 20f, 0f, 1f) * Mth.clamp((durationTicks - age) / 20f, 0.2f, 1f);
        }
        final Vector3f axis = new Vector3f((float) direction.x, (float) direction.y, (float) direction.z);
        final Vector3f u = new Vector3f(Math.abs(axis.y) > 0.9f ? 1 : 0, Math.abs(axis.y) > 0.9f ? 0 : 1, 0)
                .cross(axis).normalize();
        final Vector3f v = new Vector3f(axis).cross(u).normalize();

        final Matrix4f matrix = new Matrix4f(modelViewMatrix);
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
                DefaultVertexFormat.POSITION_COLOR);
        final java.util.Random random = new java.util.Random(0x5EED);
        final Vector3f a = new Vector3f();
        final Vector3f b = new Vector3f();
        final Vector3f side = new Vector3f();
        for (int i = 0; i < STREAKS; i++) {
            final float angle = random.nextFloat() * Mth.TWO_PI;
            final float radius = 12f + random.nextFloat() * 70f;
            final float offset = random.nextFloat() * 300f;
            final float rate = 0.6f + random.nextFloat() * 0.8f;
            // Position le long de l'axe : les traînees viennent de l'avant et passent derriere la camera.
            final float along = 150f - ((offset + time * rate * speed * 3f) % 300f);
            final float length = 4f + 10f * speed * rate;
            final float px = Mth.cos(angle) * radius;
            final float py = Mth.sin(angle) * radius;
            a.set(u).mul(px).add(new Vector3f(v).mul(py)).add(new Vector3f(axis).mul(along));
            b.set(a).sub(new Vector3f(axis).mul(length));
            side.set(Mth.cos(angle + Mth.HALF_PI), Mth.sin(angle + Mth.HALF_PI), 0);
            final Vector3f w = new Vector3f(u).mul(side.x).add(new Vector3f(v).mul(side.y)).mul(0.15f + 0.1f * rate);
            final float fade = 1f - Math.abs(along) / 150f;
            final int alpha = (int) (200 * fade);
            final boolean violet = i % 3 != 0;
            final int r = violet ? 190 : 150;
            final int g = violet ? 110 : 200;
            final int bl = 255;
            buffer.addVertex(matrix, a.x - w.x, a.y - w.y, a.z - w.z).setColor(r, g, bl, alpha);
            buffer.addVertex(matrix, a.x + w.x, a.y + w.y, a.z + w.z).setColor(r, g, bl, alpha);
            buffer.addVertex(matrix, b.x + w.x, b.y + w.y, b.z + w.z).setColor(r, g, bl, 0);
            buffer.addVertex(matrix, b.x - w.x, b.y - w.y, b.z - w.z).setColor(r, g, bl, 0);
        }
        final MeshData mesh = buffer.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        return true;
    }
}

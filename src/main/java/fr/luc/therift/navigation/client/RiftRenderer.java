package fr.luc.therift.navigation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.luc.therift.navigation.rift.RiftEntity;
import fr.luc.therift.navigation.rift.RiftShape;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/**
 * Rendu d'une faille : une dechirure en gros pixels lumineux. Interieur sombre et chatoyant de la couleur de la
 * faille, bord clair presque blanc, et le tout repasse dans la lueur de Veil. Se forme en trois temps (fissure,
 * contour, remplissage), entouree de trainees lumineuses, et se referme en sens inverse.
 */
public class RiftRenderer extends EntityRenderer<RiftEntity> {

    /** Masques deja calcules, par faille. */
    private static final Map<Integer, Mask> MASKS = new HashMap<>();

    private record Mask(int columns, int rows, byte[][] cells) {
    }

    public RiftRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(RiftEntity entity, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(entity.getBoundingBoxForCulling());
    }

    /** Fin de la fissure (hauteur complete), puis fin de l'ecartement du contour, en fraction de l'ouverture. */
    private static final float CRACK_END = RiftEntity.CRACK_END;
    private static final float WIDEN_END = 0.75f;
    /** Largeur de la fissure, en fraction de la largeur finale. */
    private static final float CRACK_WIDTH = 0.06f;
    private static final int STREAKS = 48;

    @Override
    public void render(RiftEntity rift, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        final float open = rift.openness(partialTick);
        if (open <= 0.005f) {
            return;
        }
        // Trois temps : une fissure qui s'allonge, son contour qui s'ecarte, l'interieur qui se remplit.
        final float crack = smooth(Math.min(1f, open / CRACK_END));
        final float widen = smooth(clamp((open - CRACK_END) / (WIDEN_END - CRACK_END)));
        final float fill = smooth(clamp((open - WIDEN_END) / (1f - WIDEN_END)));

        final float width = rift.riftWidth();
        final float height = rift.riftHeight();
        final Mask mask = mask(rift, width, height);
        final Vec3 n = rift.normal();
        final Vec3[] axes = RiftEntity.axes(n);
        final float widthScale = CRACK_WIDTH + (1f - CRACK_WIDTH) * widen;
        final float cellW = width / mask.columns() * widthScale;
        final float cellH = height / mask.rows() * crack;
        final float time = rift.tickCount + partialTick;
        final long seed = rift.getUUID().getLeastSignificantBits();
        // La fissure serpente un peu, puis se redresse en s'ouvrant.
        final float meander = width * 0.08f * (1f - widen);
        final float phase = (seed & 0xFF) / 40f;

        final int color = rift.color();
        final float r = ((color >> 16) & 0xFF) / 255f;
        final float g = ((color >> 8) & 0xFF) / 255f;
        final float b = (color & 0xFF) / 255f;
        final float er = r + (1 - r) * 0.55f;
        final float eg = g + (1 - g) * 0.55f;
        final float eb = b + (1 - b) * 0.55f;
        // Eclat du contour juste a la fin de la formation.
        final float flash = fill > 0f && fill < 1f ? (float) Math.sin(fill * Math.PI) * 0.6f : 0f;

        final Matrix4f matrix = pose.last().pose();
        final float x0 = -mask.columns() / 2f;
        final float y0 = -mask.rows() / 2f;
        final float interiorAlpha = 0.3f * widen + 0.58f * fill;
        // Deux passes, l'une apres l'autre : demander le second tampon termine le premier (sinon « Not building! »).
        for (int pass = 0; pass < 2; pass++) {
            final boolean glowPass = pass == 0;
            final VertexConsumer out = buffers.getBuffer(glowPass ? RiftRenderTypes.GLOW : RiftRenderTypes.BLOOM);
            for (int row = 0; row < mask.rows(); row++) {
                final float shift = meander * (float) Math.sin(row * 0.55 + phase);
                for (int col = 0; col < mask.columns(); col++) {
                    final byte cell = mask.cells()[row][col];
                    if (cell == 0) {
                        continue;
                    }
                    final float u0 = (x0 + col) * cellW + shift;
                    final float v0 = (y0 + row) * cellH;
                    if (cell == 2 || widen <= 0f) {
                        // Bord (et toute la fissure) : couleur eclaircie vers le blanc, tres lumineuse.
                        final float w = Math.min(1f, flash);
                        if (glowPass) {
                            quad(out, matrix, axes, u0, v0, cellW, cellH, er + (1 - er) * w, eg + (1 - eg) * w,
                                    eb + (1 - eb) * w, 1f);
                        } else {
                            quad(out, matrix, axes, u0, v0, cellW, cellH, er, eg, eb, Math.min(1f, 0.9f + flash));
                        }
                    } else if (interiorAlpha > 0.01f) {
                        // Interieur : la spirale du vortex (client/RiftPassage), vue de face. Coordonnees polaires
                        // du centre de la cellule, normalisees sur l'ellipse de la faille.
                        final float nu = (x0 + col + 0.5f) / (mask.columns() / 2f);
                        final float nv = (y0 + row + 0.5f) / (mask.rows() / 2f);
                        final float d = (float) Math.sqrt(nu * nu + nv * nv);
                        final float theta = (float) Math.atan2(nv, nu);
                        // Profondeur apparente : le tunnel s'enfonce vers le centre.
                        final float depth = 1f / (d + 0.15f);
                        final float twist = depth * 1.6f - time * 0.12f;
                        final float swirl = 0.5f + 0.5f * (float) Math.sin(3 * theta + twist);
                        // Anneaux qui defilent vers le fond.
                        final float band = 0.6f + 0.4f * (0.5f + 0.5f * (float) Math.sin(depth * 4f - time * 0.3f));
                        final float lit = 0.2f + 0.6f * swirl * band;
                        final float accent = 0.35f * Math.max(0f, (float) Math.sin(2 * theta - twist * 1.3f));
                        // Coeur blanc au centre.
                        final float core = (float) Math.pow(clamp(1f - d / 0.45f), 1.6) * 0.85f;
                        float cr = r * 0.25f + (er - r * 0.25f) * lit;
                        float cg = g * 0.25f + (eg - g * 0.25f) * lit;
                        float cb = b * 0.25f + (eb - b * 0.25f) * lit;
                        cr += (1 - cr) * accent * 0.5f;
                        cg += (1 - cg) * accent * 0.7f;
                        cb += (1 - cb) * accent;
                        cr += (1 - cr) * core;
                        cg += (1 - cg) * core;
                        cb += (1 - cb) * core;
                        if (glowPass) {
                            quad(out, matrix, axes, u0, v0, cellW, cellH, cr, cg, cb,
                                    Math.min(1f, interiorAlpha + core * 0.4f));
                        } else {
                            final float glow = Math.max(core, (lit - 0.6f) * 1.5f + accent);
                            if (glow > 0.05f && fill > 0f) {
                                quad(out, matrix, axes, u0, v0, cellW, cellH, cr, cg, cb, Math.min(1f, glow) * fill);
                            }
                        }
                    }
                }
            }
            if (widen > 0f) {
                streaks(out, glowPass, matrix, n, axes, Math.max(width, height), time, seed, widen, r, g, b);
            }
            if (fill > 0f && !rift.isPreview()) {
                tunnel(out, glowPass, matrix, axes, width * widthScale, height * crack, time, seed, fill);
            }
        }
        super.render(rift, yaw, partialTick, pose, buffers, light);
    }

    /**
     * Trainees lumineuses qui jaillissent de la faille et filent vers l'arriere, comme des etoiles en
     * acceleration. Calculees a chaque image a partir du temps : rien a garder d'une image a l'autre.
     */
    private static void streaks(VertexConsumer out, boolean glowPass, Matrix4f matrix, Vec3 n, Vec3[] axes,
                                float size, float time, long seed, float intensity, float r, float g, float b) {
        final float radius = size * 0.9f + 4f;
        final float span = 48f;
        for (int i = 0; i < STREAKS; i++) {
            long state = seed * 31 + i * 0x9E3779B97F4A7C15L;
            state = next(state);
            final double angle = unit(state) * Math.PI * 2;
            state = next(state);
            final double dist = radius * (0.25 + 0.75 * Math.sqrt(unit(state)));
            state = next(state);
            final float speed = 0.5f + 0.7f * (float) unit(state);
            state = next(state);
            final float offset = (float) unit(state) * span;
            state = next(state);
            final float length = 1.5f + 2.5f * (float) unit(state);
            state = next(state);
            final boolean blue = unit(state) < 0.4;
            // Position le long de la normale : de la faille (+4) vers l'arriere (-span), en boucle.
            final float along = 4f - ((offset + time * speed) % span);
            final float fade = Math.min(1f, Math.min((4f - along) / 4f, (along + span) / 8f)) * intensity;
            if (fade <= 0.02f) {
                continue;
            }
            final double du = Math.cos(angle) * dist;
            final double dv = Math.sin(angle) * dist;
            final Vec3 base = axes[0].scale(du).add(axes[1].scale(dv));
            final Vec3 head = base.add(n.scale(along));
            final Vec3 tail = base.add(n.scale(along + length));
            final float sr = blue ? 0.45f : r + (1 - r) * 0.3f;
            final float sg = blue ? 0.65f : g + (1 - g) * 0.3f;
            final float sb = blue ? 1.0f : b + (1 - b) * 0.3f;
            if (glowPass) {
                line(out, matrix, head, tail, axes, 0.035f, sr, sg, sb, 0.9f * fade);
            } else {
                line(out, matrix, head, tail, axes, 0.06f, sr, sg, sb, 0.7f * fade);
            }
        }
    }

    private static void line(VertexConsumer consumer, Matrix4f matrix, Vec3 a, Vec3 b, Vec3[] axes, float half,
                             float r, float g, float bl, float alpha) {
        for (Vec3 side : axes) {
            final Vec3 o = side.scale(half);
            point(consumer, matrix, a.subtract(o), r, g, bl, alpha);
            point(consumer, matrix, a.add(o), r, g, bl, alpha);
            point(consumer, matrix, b.add(o), r, g, bl, 0f);
            point(consumer, matrix, b.subtract(o), r, g, bl, 0f);
        }
    }

    private static void point(VertexConsumer consumer, Matrix4f matrix, Vec3 p, float r, float g, float b, float a) {
        consumer.addVertex(matrix, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
    }

    private static long next(long state) {
        return state * 6364136223846793005L + 1442695040888963407L;
    }

    private static double unit(long state) {
        return ((state >>> 33) & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    /**
     * Le vortex vu a travers la faille : des traînees de lumiere jaillissent du centre et filent vers le bord en
     * accelerant (effet de tunnel), comme le vortex du passage (client/RiftPassage). Dessine dans le
     * monde actuel : le vrai changement de monde se cache dans le fondu du passage (vrais portails : jalon bonus).
     */
    private static void tunnel(VertexConsumer out, boolean glowPass, Matrix4f matrix, Vec3[] axes, float width,
                               float height, float time, long seed, float fill) {
        final float rx = width * 0.42f;
        final float ry = height * 0.42f;
        long state = seed ^ 0x7A11E5L;
        for (int i = 0; i < 40; i++) {
            state = next(state);
            final float angle = (float) (unit(state) * Math.PI * 2);
            state = next(state);
            final float rate = 0.012f + (float) unit(state) * 0.02f;
            state = next(state);
            final float offset = (float) unit(state);
            final float t = (offset + time * rate) % 1f;
            final float d0 = t * t;
            final float d1 = Math.min(1f, d0 + 0.05f + 0.25f * t);
            final float cx = (float) Math.cos(angle);
            final float cy = (float) Math.sin(angle);
            final float u0 = cx * rx * d0;
            final float v0 = cy * ry * d0;
            final float u1 = cx * rx * d1;
            final float v1 = cy * ry * d1;
            final float half = 0.04f + 0.08f * t;
            final float pu = -cy * half;
            final float pv = cx * half;
            final float alpha = fill * Math.min(1f, t * 3f) * (1f - t * 0.5f) * (glowPass ? 0.9f : 0.6f);
            final boolean cyan = (i % 4) == 0;
            final float cr = cyan ? 0.6f : 0.85f;
            final float cg = cyan ? 0.85f : 0.7f;
            vertex(out, matrix, axes, u0 - pu, v0 - pv, cr, cg, 1f, alpha * 0.2f);
            vertex(out, matrix, axes, u0 + pu, v0 + pv, cr, cg, 1f, alpha * 0.2f);
            vertex(out, matrix, axes, u1 + pu, v1 + pv, cr, cg, 1f, alpha);
            vertex(out, matrix, axes, u1 - pu, v1 - pv, cr, cg, 1f, alpha);
        }
    }

    private static float smooth(float v) {
        return v * v * (3f - 2f * v);
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, Vec3[] axes, float u, float v, float w, float h,
                             float r, float g, float b, float a) {
        vertex(consumer, matrix, axes, u, v, r, g, b, a);
        vertex(consumer, matrix, axes, u + w, v, r, g, b, a);
        vertex(consumer, matrix, axes, u + w, v + h, r, g, b, a);
        vertex(consumer, matrix, axes, u, v + h, r, g, b, a);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, Vec3[] axes, float u, float v,
                               float r, float g, float b, float a) {
        final float x = (float) (axes[0].x * u + axes[1].x * v);
        final float y = (float) (axes[0].y * u + axes[1].y * v);
        final float z = (float) (axes[0].z * u + axes[1].z * v);
        consumer.addVertex(matrix, x, y, z).setColor(r, g, b, a);
    }

    private static Mask mask(RiftEntity rift, float width, float height) {
        // Pixels d'environ un demi-bloc pour une petite faille, plus gros pour une grande (40 colonnes au plus).
        final float pixel = Math.max(0.5f, Math.max(width, height) / 40f);
        final int columns = Math.max(6, Math.round(width / pixel));
        final int rows = Math.max(8, Math.round(height / pixel));
        Mask mask = MASKS.get(rift.getId());
        if (mask == null || mask.columns() != columns || mask.rows() != rows) {
            if (MASKS.size() > 64) {
                MASKS.clear();
            }
            mask = new Mask(columns, rows, RiftShape.mask(columns, rows, rift.getUUID().getLeastSignificantBits()));
            MASKS.put(rift.getId(), mask);
        }
        return mask;
    }

    @Override
    public ResourceLocation getTextureLocation(RiftEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}

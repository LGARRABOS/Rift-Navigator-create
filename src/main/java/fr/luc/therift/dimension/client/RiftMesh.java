package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.luc.therift.dimension.rift.RiftShape;
import fr.luc.therift.dimension.rift.RiftView;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Dessin d'une faille, commun aux failles des vaisseaux et aux failles naturelles : le ciel se fissure comme une vitre, des morceaux
 * sautent, puis la toile se dechire et laisse voir l'autre monde (images decalees selon le regard, pas une vue en direct). A la
 * fermeture, des fils recousent la dechirure et les eclats reviennent.
 * <p>
 * Repere local : a = largeur, b = hauteur, c = le long de la normale. Tout est calcule a chaque image d'apres le temps et la graine.
 */
public final class RiftMesh {

    /**
     * Tout ce qu'il faut pour dessiner une faille ; {@code eye} est la camera vue du centre de la faille, dans le monde.
     * {@code bare} : la dechirure seule, sans vitre fissuree ni eclats autour (ecran titre, choix de Luc).
     * {@code home} : on voit le monde normal dans la faille, quelle que soit sa couleur (dans The Rift, et a l'ecran titre dont le decor
     * est The Rift).
     */
    public record Look(float width, float height, int color, Vec3 normal, int seed, float open, float closing,
                       boolean preview, float seconds, Vec3 eye, boolean bare, boolean home) {
        public Look(float width, float height, int color, Vec3 normal, int seed, float open, float closing, boolean preview,
                    float seconds, Vec3 eye) {
            this(width, height, color, normal, seed, open, closing, preview, seconds, eye, false, false);
        }
    }

    private static final float TAU = (float) (Math.PI * 2);
    /** Vitre : secteurs, et rayon de chaque anneau (2 = bord de la dechirure). */
    private static final int SECTORS = 17;
    private static final float[] RINGS = {0f, 0.52f, 1f, 1.42f, 2f};
    /** Une faille d'annonce s'arrete a la vitre fissuree, juste avant que le premier morceau saute. */
    private static final float PREVIEW_END = 0.29f;
    private static final int LIPS = 13;

    private final Look look;
    private final Matrix4f matrix;
    private final MultiBufferSource buffers;
    private final Vec3 sideAxis;
    private final Vec3 upAxis;
    private final float w;
    private final float h;
    /** Unite des details : 1 bloc pour une faille de 58 blocs de haut. */
    private final float s;
    private final int seed;
    private final float t;
    private final float ea;
    private final float eb;
    private final float ec;
    /** Cote de la camera : 1 devant (sens de la normale), -1 derriere. */
    private final float front;
    /** Distance de la camera au plan, jamais trop petite : de tres pres ou de biais, le decor resterait lisible. */
    private final float reach;
    private final float[] deep;
    private final float[] mid;
    private final float[] hot;
    private final float[] lite;
    private final float[] rim;
    private final RiftLayers.View view;
    private VertexConsumer out;

    /** Etat de l'ouverture. */
    private final float o;
    private final float q;
    private final float crack;
    private final float wide;
    private final float tearFade;
    private final float halfHeight;
    /** Ouverture de la dechirure seule, de 0 a 1. */
    private final float opening;

    /**
     * @param second couche additive des bords (tampon de lueur de Veil pour la navigation)
     */
    public static <T extends Entity & RiftView> void render(T rift, float partialTick, PoseStack pose, MultiBufferSource buffers,
                                                            RenderType second) {
        final float open = rift.openness(partialTick);
        if (open <= 0.005f) {
            return;
        }
        final Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(rift.getPosition(partialTick));
        draw(new Look(rift.riftWidth(), rift.riftHeight(), rift.color(), rift.normal(),
                (int) (rift.getUUID().getLeastSignificantBits() & 0x3FF), open, rift.closing(partialTick), rift.isPreview(),
                (rift.tickCount + partialTick) / 20f, eye, rift.isBare(), rift.leadsHome() && RiftWorld.isRift(rift.level())), pose.last().pose(), buffers, second);
    }

    public static void draw(Look look, Matrix4f matrix, MultiBufferSource buffers, RenderType second) {
        new RiftMesh(look, matrix, buffers).draw(second);
    }

    private RiftMesh(Look look, Matrix4f matrix, MultiBufferSource buffers) {
        this.look = look;
        this.matrix = matrix;
        this.buffers = buffers;
        final Vec3[] axes = RiftShape.axes(look.normal());
        sideAxis = axes[0];
        upAxis = axes[1];
        w = look.width();
        h = look.height();
        s = h / 58f;
        seed = look.seed();
        t = look.seconds();
        ea = (float) look.eye().dot(sideAxis);
        eb = (float) look.eye().dot(upAxis);
        ec = (float) look.eye().dot(look.normal());
        front = ec < 0 ? -1f : 1f;
        reach = Math.max(Math.abs(ec), Math.max(0.22f * (float) look.eye().length(), 0.12f * h));

        final int c = look.color();
        final float[] base = {(c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f};
        deep = mix(new float[]{0.03f, 0.015f, 0.06f}, base, 0.12f);
        mid = scale(base, 0.62f);
        hot = mix(base, new float[]{1f, 0.8f, 1f}, 0.28f);
        lite = mix(base, new float[]{1f, 1f, 1f}, 0.78f);
        rim = mix(base, new float[]{1f, 1f, 1f}, 0.93f);
        // Decor : celui dont la couleur est la plus proche (The Rift, Nether, End ; couleurs reglables dans la config)
        view = look.home() ? RiftLayers.OVERWORLD : base[0] > base[2] * 1.2f ? RiftLayers.NETHER : base[1] > base[2] * 1.1f ? RiftLayers.END : RiftLayers.RIFT;

        q = clamp(look.closing());
        o = q > 0 ? 1f : look.preview() ? look.open() / RiftView.CRACK_END * PREVIEW_END : look.open();
        // Dechirure : une fente des que la vitre cede, grande ouverte aux trois quarts de la formation
        final float od = q > 0 ? 1f : clamp((o - 0.2f) / 0.5f);
        crack = smooth(od / 0.35f) * (1 - 0.35f * smooth((q - 0.55f) / 0.45f));
        wide = (0.03f + 0.97f * smooth((od - 0.35f) / 0.5f)) * (1 - smooth(q) * 0.985f);
        tearFade = q > 0.8f ? 1 - smooth((q - 0.8f) / 0.2f) : 1f;
        halfHeight = h / 2 * crack;
        opening = od;
    }

    private void draw(RenderType second) {
        final List<Shard> shards = look.bare() ? List.of() : shards();
        // 1. derriere le plan
        shardFaces(shards, false, view.backShards());
        out = buffers.getBuffer(RiftLayers.BACK);
        shardEdges(shards, false);
        lips(false);
        motes(false);
        // 2. dans le plan : halo, vitre, dechirure
        out = buffers.getBuffer(RiftLayers.GLASS);
        halo();
        if (!look.bare()) {
            glass();
        }
        final Row[] rows = crack > 0 && tearFade > 0 ? rows() : new Row[0];
        for (Row row : rows) {
            row.outerGlow();
        }
        if (rows.length > 0) {
            // Ciel (deplace de .95), voile qui defile, iles lointaines et proches : plus c'est loin, plus ca suit le regard
            interior(rows, view.sky(), 0.95f, 0.95f, 5.2f, 1.3f, 0, 0, 1f);
            interior(rows, RiftLayers.VEIL, 0.80f, 0.80f, 1.3f, 0, t * 0.012f, t * 0.03f, 0.2f);
            interior(rows, view.far(), 0.62f, 0.62f, view.span(), view.span() / 2, 0, 0, 1f);
            interior(rows, view.near(), 0.27f, 0.50f, view.span(), view.span() / 2, 0, 0, 1f);
            out = buffers.getBuffer(RiftLayers.EDGE);
            for (Row row : rows) {
                row.edge();
            }
        }
        out = buffers.getBuffer(second);
        for (Row row : rows) {
            row.bloom();
        }
        if (rows.length > 0) {
            out = buffers.getBuffer(RiftLayers.DEPTH);
            for (Row row : rows) {
                flat(row.left, row.b0, row.right, row.b1, rim, 1);
            }
        }
        // 3. devant le plan
        out = buffers.getBuffer(RiftLayers.FRONT);
        threads();
        lips(true);
        motes(true);
        shardFaces(shards, true, view.frontShards());
        out = buffers.getBuffer(RiftLayers.FRONT_EDGES);
        shardEdges(shards, true);
    }

    // --- vitre fissuree ---------------------------------------------------------------------------------------------

    /** Point de la vitre : secteur {@code j}, anneau {@code k}. */
    private float[] node(int j, int k) {
        j = Math.floorMod(j, SECTORS);
        final float angle = (j + (rnd(j, seed) - 0.5f) * 0.6f) / SECTORS * TAU + 0.1f
                + (k > 1 ? (rnd(j, seed + k + 31) - 0.5f) * 0.13f : 0);
        final float r = RINGS[k] * (1 + (rnd(j, seed + k * 7 + 200) - 0.5f) * (k < 2 ? 0.35f : 0.26f));
        final float v = (float) Math.sin(angle), x = (float) Math.cos(angle);
        // les anneaux interieurs suivent le fuseau, ceux du dehors s'arrondissent
        final float px = w * 0.5f * (k <= 2 ? Math.signum(x) * (float) Math.pow(Math.abs(x), 0.95) * (1 - 0.42f * v * v)
                : x * (1 - 0.16f * Math.abs(v)));
        return new float[]{px * r + (float) Math.sin(v * 2.2f) * w * 0.04f, v * h * 0.5f * (k <= 2 ? r : 1 + (r - 1) * 0.42f), 0};
    }

    private float[][] cell(int j, int k) {
        return k == 0 ? new float[][]{node(j, 1), node(j + 1, 1), new float[3], new float[3]}
                : new float[][]{node(j, k), node(j + 1, k), node(j + 1, k + 1), node(j, k + 1)};
    }

    private boolean loose(int j, int k) {
        return k < 2 || k == 2 && rnd(j, seed + 77) < 0.55f;
    }

    /** Part du chemin parcouru par un morceau de vitre : 0 en place, 1 flottant au bord. */
    private float away(int j, int k) {
        if (!loose(j, k)) {
            return 0;
        }
        final float start = 0.30f + 0.10f * k + 0.16f * rnd(j, seed + k + 40);
        return q > 0 ? 1 - smooth((q - 0.15f - 0.25f * rnd(j, seed + k + 90)) / 0.5f) : smooth((o - start) / (1 - start));
    }

    /** Ce qui reste visible d'un morceau de vitre a cette distance du centre (la fissure s'etend, puis tout s'efface). */
    private float shown(float[][] cell) {
        float x = 0, y = 0;
        final int n = cell[2][0] == 0 && cell[2][1] == 0 ? 3 : 4;
        for (int i = 0; i < n; i++) {
            x += cell[i][0] / n;
            y += cell[i][1] / n;
        }
        final float spread = q > 0 ? 2.3f : smooth(o / 0.22f) * 2.3f;
        final float heal = q > 0 ? 1 - smooth((q - 0.45f) / 0.5f) : 1;
        return clamp((spread - (float) Math.hypot(x / (w / 2), y / (h / 2))) * 2.5f) * heal;
    }

    private void halo() {
        final float wake = q > 0 ? 1 : smooth(o / 0.3f), heal = q > 0 ? 1 - smooth((q - 0.45f) / 0.5f) : 1;
        final float flash = q > 0 ? 0 : (float) Math.exp(-Math.pow((o - 0.27f) / 0.05f, 2));
        final float glass = (0.16f * wake + (look.preview() ? 0 : 0.7f * flash)) * heal;
        disc(w * 0.95f, h * 0.72f, Math.min(0.8f, glass), mix(hot, lite, 0.4f));
        if (crack > 0) {
            disc(w * (0.5f + 0.75f * wide), h * 0.68f * crack, 0.55f * tearFade * (0.45f + 0.55f * wide), mix(mid, hot, 0.55f));
        }
    }

    private void disc(float rx, float ry, float strength, float[] color) {
        if (strength < 0.01f) {
            return;
        }
        final int sectors = 32, rings = 5;
        for (int k = 0; k < rings; k++) {
            final float r0 = k / (float) rings, r1 = (k + 1f) / rings;
            final float a0 = strength * (float) Math.pow(1 - r0, 2.2), a1 = strength * (float) Math.pow(1 - r1, 2.2);
            for (int i = 0; i < sectors; i++) {
                final float t0 = i * TAU / sectors, t1 = (i + 1) * TAU / sectors;
                final float x0 = (float) Math.cos(t0) * rx, y0 = (float) Math.sin(t0) * ry;
                final float x1 = (float) Math.cos(t1) * rx, y1 = (float) Math.sin(t1) * ry;
                put(x0 * r0, y0 * r0, 0, color, a0);
                put(x1 * r0, y1 * r0, 0, color, a0);
                put(x1 * r1, y1 * r1, 0, color, a1);
                put(x0 * r1, y0 * r1, 0, color, a1);
            }
        }
    }

    private void glass() {
        final float calm = q > 0 ? 0.85f + 0.15f * (float) Math.sin(Math.min(1, q * 1.6f) * Math.PI) : 1 - 0.15f * smooth((o - 0.6f) / 0.4f);
        for (int j = 0; j < SECTORS; j++) {
            for (int k = 0; k < 4; k++) {
                final float[][] cell = cell(j, k);
                final float gone = away(j, k);
                final float shown = shown(cell) * (k == 3 ? 0.6f : 1) * (k < 2 ? 1 : calm);
                if (shown <= 0.02f || k < 2 && gone > 0) {
                    continue;
                }
                if (gone <= 0.02f) {
                    // reflet : une teinte par morceau, et une bande plus claire
                    final float tone = rnd(j, seed + k + 11);
                    final float[] tint = mix(new float[]{1, 1, 1}, hot, 0.4f + 0.5f * tone);
                    final float alpha = Math.max(0, tone - 0.3f) * 0.34f * shown;
                    quad(cell[0], cell[1], cell[2], cell[3], tint, alpha + 0.02f, alpha + 0.02f);
                    if (k > 0) {
                        final float u = 0.2f + 0.4f * tone, d = 0.16f + 0.1f * tone;
                        quad(lerp(cell[0], cell[1], u), lerp(cell[0], cell[1], u + d), lerp(cell[3], cell[2], u + d),
                                lerp(cell[3], cell[2], u), tint, 0.13f * shown, 0.13f * shown);
                    }
                }
                // traits : le rayon et l'arc de ce morceau (les voisins dessinent les autres)
                seam(k == 0 ? new float[3] : cell[0], k == 0 ? cell[0] : cell[3], shown);
                if (k > 0) {
                    seam(cell[0], cell[1], shown);
                }
                if (k == 3) {
                    seam(cell[3], cell[2], shown * 0.7f);
                }
            }
        }
    }

    /** Fissure de la vitre, dans le plan : un trait clair et sa lueur, plus vifs pres de la dechirure. */
    private void seam(float[] p, float[] r, float alpha) {
        final float dx = r[0] - p[0], dy = r[1] - p[1], length = (float) Math.hypot(dx, dy);
        if (length < 1e-4f) {
            return;
        }
        final float nx = -dy / length, ny = dx / length;
        final float a0 = alpha * near(p), a1 = alpha * near(r);
        for (int side = -1; side <= 1; side += 2) {
            final float g = 0.42f * s * side;
            put(p[0], p[1], 0, hot, 0.5f * a0);
            put(r[0], r[1], 0, hot, 0.5f * a1);
            put(r[0] + nx * g, r[1] + ny * g, 0, hot, 0);
            put(p[0] + nx * g, p[1] + ny * g, 0, hot, 0);
        }
        final float e = 0.115f * s;
        put(p[0] - nx * e, p[1] - ny * e, 0, rim, a0);
        put(p[0] + nx * e, p[1] + ny * e, 0, rim, a0);
        put(r[0] + nx * e, r[1] + ny * e, 0, rim, a1);
        put(r[0] - nx * e, r[1] - ny * e, 0, rim, a1);
    }

    private float near(float[] p) {
        final float r = (float) Math.hypot(p[0] / (w / 2), p[1] / (h / 2));
        return clamp(1.45f - 0.42f * r + (o < 0.5f && q <= 0 ? 0.3f : 0));
    }

    // --- eclats qui flottent ----------------------------------------------------------------------------------------

    private record Shard(float[][] corners, float depth, float life, float tone, float shift) {
    }

    private List<Shard> shards() {
        final List<Shard> list = new ArrayList<>();
        for (int j = 0; j < SECTORS; j++) {
            for (int k = 0; k < 3; k++) {
                final float u = away(j, k);
                if (u <= 0) {
                    continue;
                }
                final boolean stays = k == 2 || rnd(j, seed + k + 120) < 0.3f;
                final float life = (stays ? 1 : q > 0 ? 0 : 1 - smooth((o - 0.72f) / 0.26f))
                        * (q > 0 ? 1 - smooth((q - 0.85f) / 0.15f) : 1);
                if (life <= 0) {
                    continue;
                }
                final float[][] cell = cell(j, k);
                final int n = k == 0 ? 3 : 4;
                float cx = 0, cy = 0;
                for (int i = 0; i < n; i++) {
                    cx += cell[i][0] / n;
                    cy += cell[i][1] / n;
                }
                final float tone = rnd(j, seed + k + 70);
                final float angle = (float) Math.atan2(cy / h, cx / w);
                final float px = cx * (1 - u) + (float) Math.cos(angle) * w * (0.60f + 0.26f * rnd(j, seed + k + 71)) * u;
                final float py = cy * (1 - u) + (float) Math.sin(angle) * h * (0.50f + 0.10f * rnd(j, seed + k + 72)) * u
                        + (float) Math.sin(t * 0.8f + j * 2 + k) * 0.7f * s * u;
                final float pz = (tone < 0.6f ? 1 : -1) * u * (3.5f + 6 * rnd(j, seed + k + 73)) * s;
                final float rx = u * (rnd(j, seed + k + 74) * 2.2f - 1.1f) + (float) Math.sin(t * 0.5f + j) * 0.12f * u;
                final float ry = u * (rnd(j, seed + k + 75) * 2.6f - 1.3f) + (float) Math.sin(t * 0.4f + k + j) * 0.15f * u;
                final float size = (1 - (k == 2 ? 0.62f : 0.48f) * u) * (0.4f + 0.6f * life);
                final float cosX = (float) Math.cos(rx), sinX = (float) Math.sin(rx), cosY = (float) Math.cos(ry), sinY = (float) Math.sin(ry);
                final float[][] corners = new float[4][];
                for (int i = 0; i < 4; i++) {
                    final float a = (cell[i][0] - cx) * size, b = (cell[i][1] - cy) * size;
                    final float c = b * sinX;
                    corners[i] = new float[]{a * cosY + c * sinY + px, b * cosX + py, -a * sinY + c * cosY + pz};
                }
                list.add(new Shard(corners, pz, life, tone, tone * 0.8f));
            }
        }
        return list;
    }

    private void shardFaces(List<Shard> shards, boolean ahead, RenderType type) {
        VertexConsumer faces = null;
        for (Shard shard : shards) {
            if (shard.depth() * front > 0 != ahead) {
                continue;
            }
            if (faces == null) {
                faces = buffers.getBuffer(type);
            }
            for (float[] p : shard.corners()) {
                final float u = (p[0] + (p[0] - ea) / reach * 0.95f * h) / (0.95f * h) * front;
                final float v = (p[1] + (p[1] - eb) / reach * 0.95f * h) / (0.95f * h);
                faces.addVertex(matrix, x(p[0], p[1], p[2]), y(p[0], p[1], p[2]), z(p[0], p[1], p[2]))
                        .setUv((u + 1.3f) / 5.2f + shard.shift(), (1.3f - v) / 5.2f)
                        .setColor(1f, 1f, 1f, 0.94f * shard.life());
            }
        }
    }

    private void shardEdges(List<Shard> shards, boolean ahead) {
        for (Shard shard : shards) {
            if (shard.depth() * front > 0 != ahead) {
                continue;
            }
            final float[][] c = shard.corners();
            // reflets du verre
            final float[] tint = mix(hot, rim, 0.6f);
            quad(c[0], c[1], c[2], c[3], tint, 0.13f * shard.life(), 0.13f * shard.life());
            final float u = 0.15f + 0.5f * shard.tone();
            quad(lerp(c[0], c[1], u), lerp(c[0], c[1], u + 0.22f), lerp(c[3], c[2], u + 0.22f), lerp(c[3], c[2], u), tint,
                    0.34f * shard.life(), 0.34f * shard.life());
            for (int i = 0; i < 4; i++) {
                line(c[i], c[(i + 1) % 4], 0.1f * s, rim, 0.95f * shard.life());
            }
        }
    }

    // --- dechirure --------------------------------------------------------------------------------------------------

    /** Milieu de la dechirure a cette hauteur : elle serpente, puis se redresse en s'ouvrant. */
    private float middle(float b) {
        final float v = b / h;
        return (float) Math.sin(v * 4.4f + seed % 7) * w * 0.06f + (noise(v * 9 + 50, seed + 3) - 0.5f) * w * 0.07f * (1 - 0.6f * wide);
    }

    /** Demi-largeur du cote {@code side} (-1 ou 1), dents comprises. */
    private float half(float b, int side) {
        final float v = Math.abs(b / halfHeight);
        if (v >= 1) {
            return 0;
        }
        final float y0 = b / (h / 2) * 7 + 60, y = y0 + noise(y0 * 0.8f, seed + side + 20) * 2.2f;
        final int i = (int) Math.floor(y);
        final float u = y - i, big = rnd(i, seed + side + 5);
        final float tooth = (Math.min(u / 0.72f, (1 - u) / 0.28f) - 0.5f) * (0.15f + 1.5f * big * big) * 0.19f
                + (noise(y * 3.1f, seed + side + 9) - 0.5f) * 0.03f;
        final float profile = (float) Math.pow(Math.sin(Math.PI * Math.pow((b / halfHeight + 1) / 2, 0.88)), 1.15);
        return Math.max(0, w / 2 * profile * wide * (1 + tooth * 1.6f) + 0.12f * s * (1 - v));
    }

    private Row[] rows() {
        // Gros pixels ; moins nombreux de loin, ou ils ne se verraient plus
        final double distance = look.eye().length() / h;
        final int full = h > 12 ? 208 : 112;
        final int count = Math.max(8, (int) (full * crack / (distance > 8 ? 4 : distance > 4 ? 2 : 1)));
        final float step = 2 * halfHeight / count, grid = h / full;
        final Row[] rows = new Row[count];
        for (int i = 0; i < count; i++) {
            rows[i] = new Row(-halfHeight + i * step, step, grid);
        }
        return rows;
    }

    /** Bords gauche et droit de la dechirure a {@code count + 1} hauteurs, de bas en haut, sans les pixels : pour raccorder un decor autour. */
    static float[][] outline(Look look, int count) {
        final RiftMesh mesh = new RiftMesh(look, null, null);
        final float[][] sides = new float[count + 1][];
        for (int i = 0; i <= count; i++) {
            final float b = mesh.halfHeight * (2f * i / count - 1) * 0.999f, m = mesh.middle(b);
            sides[i] = new float[]{m - mesh.half(b, -1), m + mesh.half(b, 1)};
        }
        return sides;
    }

    /** Une ligne de pixels de la dechirure. */
    private final class Row {
        final float b0;
        final float b1;
        /** Bords de la toile, puis de l'ouverture une fois retiree l'epaisseur visible de la toile. */
        final float left;
        final float right;
        final float holeLeft;
        final float holeRight;

        Row(float b0, float step, float grid) {
            this.b0 = b0;
            this.b1 = b0 + step;
            final float b = b0 + step / 2;
            final float l = middle(b) - half(b, -1), r = middle(b) + half(b, 1);
            left = Math.round(l / grid) * grid;
            right = Math.max(left + grid * 0.5f, Math.round(r / grid) * grid);
            // La toile a une epaisseur : on voit sa tranche du cote oppose au regard
            final float k = 2.6f * s * (0.3f + 0.7f * wide) / reach;
            final float far = b + (b - eb) * k;
            final boolean inside = Math.abs(far) < halfHeight;
            final float l2 = inside ? (middle(far) - half(far, -1) + ea * k) / (1 + k) : right;
            final float r2 = inside ? (middle(far) + half(far, 1) + ea * k) / (1 + k) : right;
            holeLeft = Math.min(right, Math.max(left, Math.round(l2 / grid) * grid));
            holeRight = Math.max(holeLeft, Math.min(right, Math.round(r2 / grid) * grid));
        }

        /** Unite des lueurs : fines tant que la fente est etroite, et vers les pointes. */
        private float soft() {
            return s * (0.3f + 0.7f * wide) * Math.min(1, 0.15f + 5 * (1 - Math.abs(b0 + b1) / 2 / halfHeight));
        }

        void outerGlow() {
            final float f = tearFade, s = soft();
            for (int side = -1; side <= 1; side += 2) {
                final float x = side < 0 ? left : right;
                band(x, x + side * 1.1f * s, lite, 0.62f * f, 0.24f * f);
                band(x + side * 1.1f * s, x + side * 4.5f * s, hot, 0.24f * f, 0);
            }
        }

        void edge() {
            wall(left, holeLeft);
            wall(right, holeRight);
            final float width = (holeRight - holeLeft) / 2, glow = Math.min(1.9f * s, width), wide = Math.min(6 * s, width);
            band(holeLeft, holeLeft + wide, hot, 0.26f * tearFade, 0);
            band(holeRight, holeRight - wide, hot, 0.26f * tearFade, 0);
            band(holeLeft, holeLeft + glow, lite, 0.75f * tearFade, 0);
            band(holeRight, holeRight - glow, lite, 0.75f * tearFade, 0);
            final float e = Math.min(0.4f * s, (right - left) / 2);
            band(left, left + e, rim, tearFade, tearFade);
            band(right, right - e, rim, tearFade, tearFade);
            // eclair blanc au moment ou la dechirure finit de s'ouvrir
            if (q <= 0 && opening > 0.7f && opening < 1) {
                flat(left, b0, right, b1, lite, 0.45f * (float) Math.sin((opening - 0.7f) / 0.3f * Math.PI));
            }
        }

        private void wall(float from, float to) {
            if (Math.abs(to - from) < 1e-4f) {
                return;
            }
            final float m = from + (to - from) * 0.45f;
            final float grain = noise(b0 / s * 1.4f + 300, seed + 61) * 0.35f;
            quadBand(from, m, lite, mix(hot, mid, grain), tearFade);
            quadBand(m, to, mix(hot, mid, grain), mix(mid, deep, 0.25f + grain), tearFade);
        }

        void bloom() {
            final float s = soft();
            final float e = Math.min(0.5f * s, (right - left) / 2);
            band(left, left + e, hot, 0.8f * tearFade, 0.4f * tearFade);
            band(right, right - e, hot, 0.8f * tearFade, 0.4f * tearFade);
            band(left, left - 1.6f * s, hot, 0.3f * tearFade, 0);
            band(right, right + 1.6f * s, hot, 0.3f * tearFade, 0);
        }

        private void band(float from, float to, float[] color, float a0, float a1) {
            put(from, b0, 0, color, a0);
            put(to, b0, 0, color, a1);
            put(to, b1, 0, color, a1);
            put(from, b1, 0, color, a0);
        }

        private void quadBand(float from, float to, float[] c0, float[] c1, float alpha) {
            put(from, b0, 0, c0, alpha);
            put(to, b0, 0, c1, alpha);
            put(to, b1, 0, c1, alpha);
            put(from, b1, 0, c0, alpha);
        }
    }

    /**
     * Une image du decor, dans l'ouverture. {@code depth} : distance derriere la faille ; {@code size} : demi-taille de l'image
     * (en hauteurs de faille). Le point vu a travers (a, b) se calcule sans angle : l'image reste droite.
     */
    private void interior(Row[] rows, RenderType type, float depth, float size, float span, float offset, float du, float dv, float bright) {
        final VertexConsumer image = buffers.getBuffer(type);
        final float k = depth * h / reach, scale = 1 / (h * size);
        for (Row row : rows) {
            if (row.holeRight - row.holeLeft < 1e-4f) {
                continue;
            }
            for (int i = 0; i < 4; i++) {
                final float a = i == 0 || i == 3 ? row.holeLeft : row.holeRight, b = i < 2 ? row.b0 : row.b1;
                final float u = (a + (a - ea) * k) * scale * front, v = (b + (b - eb) * k) * scale;
                image.addVertex(matrix, x(a, b, 0), y(a, b, 0), z(a, b, 0)).setUv((u + offset) / span + du, (offset - v) / span + dv)
                        .setColor(bright, bright, bright, tearFade);
            }
        }
    }

    /** Lambeaux de toile qui s'enroulent vers l'exterieur, devant ou derriere la faille. */
    private void lips(boolean ahead) {
        if (crack <= 0 || tearFade <= 0) {
            return;
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < LIPS; i++) {
                final int key = seed + side * 3;
                final boolean toFront = rnd(i, key + 31) < 0.4f;
                if (toFront == (front > 0) != ahead) {
                    continue;
                }
                final float r = rnd(i, key), b0 = knot(i, key), b1 = knot(i + 1, key), bm = b0 + (b1 - b0) * (0.25f + 0.5f * r);
                final float profile = half(bm, side) / (w / 2);
                final float length = 0.7f * (1.6f + 6.6f * (float) Math.pow(rnd(i, key + 20), 1.5)) * s * wide * (0.35f + profile * 0.9f)
                        * (ahead ? 0.65f : 1);
                if (length < 0.25f * s) {
                    continue;
                }
                final float curl = 1.75f + (float) Math.sin(t * 1.7f + i * 1.3f) * 0.16f;
                final int parts = 5;
                float[] p0 = lip(b0, bm, side, 0, length, curl, r, toFront), p1 = lip(b1, bm, side, 0, length, curl, r, toFront);
                for (int m = 0; m < parts; m++) {
                    final float k = (m + 1f) / parts;
                    final float[] n0 = lip(b0, bm, side, k, length, curl, r, toFront), n1 = lip(b1, bm, side, k, length, curl, r, toFront);
                    final float lit = clamp(0.92f - m / (float) parts * 1.25f + (rnd(i * 7 + m, key + 55) - 0.5f) * 0.25f);
                    final float[] color = lit > 0.75f ? mix(hot, rim, (lit - 0.75f) * 4) : mix(mix(deep, mid, 0.35f), hot, lit / 0.75f);
                    final float alpha = tearFade * (0.97f - 0.25f * m / parts);
                    quad(p0, p1, n1, n0, color, alpha, alpha);
                    p0 = n0;
                    p1 = n1;
                }
            }
        }
    }

    private float knot(int i, int key) {
        return ((i + (rnd(i, key + 44) - 0.5f) * 0.75f) / LIPS * 2 - 1) * halfHeight * 0.95f;
    }

    private float[] lip(float b, float bm, int side, float k, float length, float curl, float r, boolean toFront) {
        final float narrow = 1 - (float) Math.pow(k, 1.4), bb = bm + (b - bm) * narrow, angle = k * curl, radius = length / 1.75f;
        return new float[]{middle(b) + side * (half(b, side) + (float) Math.sin(angle) * radius),
                bb + k * k * length * 0.48f * (r - 0.5f), (toFront ? 1 : -1) * (1 - (float) Math.cos(angle)) * radius * 1.25f};
    }

    /** Fils tendus en travers : ils cassent a l'ouverture, et recousent la dechirure a la fermeture. */
    private void threads() {
        final float shown = q > 0 ? smooth(q * 2.2f) * (1 - smooth((q - 0.8f) / 0.2f))
                : smooth((opening - 0.3f) / 0.1f) * (1 - smooth((opening - 0.62f) / 0.33f));
        if (shown <= 0.01f || crack <= 0) {
            return;
        }
        final int count = 26;
        for (int i = 0; i < count; i++) {
            final float b = ((i + 0.5f) / count * 2 - 1) * halfHeight * 0.9f, b2 = b + (rnd(i, seed + 8) - 0.5f) * h * 0.05f * crack;
            final float a = middle(b) - half(b, -1), a2 = middle(b2) + half(b2, 1);
            final float whole = q > 0 ? 1 : clamp((rnd(i, seed + 17) * 0.9f + 0.35f - (opening - 0.35f) * 1.5f) * 4);
            final float cut = (1 - whole) * 0.42f, sag = 0.8f * s * (1 - whole), c = 0.4f * s * front;
            for (int part = 0; part < 2; part++) {
                final float k0 = part == 0 ? 0 : 0.5f + cut, k1 = part == 0 ? 0.5f - cut : 1;
                line(new float[]{a + (a2 - a) * k0, b + (b2 - b) * k0 - (float) Math.sin(k0 * Math.PI) * sag, c},
                        new float[]{a + (a2 - a) * k1, b + (b2 - b) * k1 - (float) Math.sin(k1 * Math.PI) * sag, c}, 0.13f * s, rim, shown * 0.95f);
            }
        }
    }

    /** Poussieres carrees aspirees vers la faille, des deux cotes. */
    private void motes(boolean ahead) {
        final float strength = wide * tearFade;
        if (strength <= 0.05f || crack <= 0) {
            return;
        }
        final Vec3 eye = look.eye().normalize();
        final Vec3 across = Math.abs(eye.y) > 0.95 ? new Vec3(1, 0, 0) : eye.cross(new Vec3(0, 1, 0)).normalize();
        final Vec3 over = across.cross(eye);
        for (int i = 0; i < 60; i++) {
            final float side = rnd(i, seed + 61) < 0.5f ? 1 : -1;
            if (side * front > 0 != ahead) {
                continue;
            }
            final float u = (rnd(i, seed + 63) + t * (0.10f + 0.12f * rnd(i, seed + 64))) % 1f;
            final float c = side * (9 + 16 * rnd(i, seed + 62)) * s * (float) Math.pow(1 - u, 1.3), spread = 1 + 0.9f * (1 - u);
            final float a = (rnd(i, seed + 4) * 2 - 1) * w * 0.75f * spread, b = (rnd(i, seed + 3) * 2 - 1) * h * 0.5f * spread;
            final float alpha = Math.min(1, u * 4) * clamp((1 - u) * 5) * strength * 0.95f, size = (0.13f + 0.2f * rnd(i, seed + 65)) * s;
            final float[] color = rnd(i, seed + 66) < 0.35f ? rim : hot;
            final float x = x(a, b, c), y = y(a, b, c), z = z(a, b, c);
            for (int k = 0; k < 4; k++) {
                final double m = (k == 0 || k == 3 ? -1 : 1) * size, n = (k < 2 ? -1 : 1) * size;
                out.addVertex(matrix, x + (float) (across.x * m + over.x * n), y + (float) (across.y * m + over.y * n),
                        z + (float) (across.z * m + over.z * n)).setColor(color[0], color[1], color[2], alpha);
            }
        }
    }

    // --- outils -----------------------------------------------------------------------------------------------------

    /** Trait tourne vers la camera. */
    private void line(float[] p, float[] r, float half, float[] color, float alpha) {
        final float dx = r[0] - p[0], dy = r[1] - p[1], dz = r[2] - p[2];
        final float vx = ea - (p[0] + r[0]) / 2, vy = eb - (p[1] + r[1]) / 2, vz = ec - (p[2] + r[2]) / 2;
        float nx = dy * vz - dz * vy, ny = dz * vx - dx * vz, nz = dx * vy - dy * vx;
        final float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 1e-6f) {
            return;
        }
        nx *= half / length;
        ny *= half / length;
        nz *= half / length;
        put(p[0] - nx, p[1] - ny, p[2] - nz, color, alpha);
        put(p[0] + nx, p[1] + ny, p[2] + nz, color, alpha);
        put(r[0] + nx, r[1] + ny, r[2] + nz, color, alpha);
        put(r[0] - nx, r[1] - ny, r[2] - nz, color, alpha);
    }

    private void flat(float a0, float b0, float a1, float b1, float[] color, float alpha) {
        put(a0, b0, 0, color, alpha);
        put(a1, b0, 0, color, alpha);
        put(a1, b1, 0, color, alpha);
        put(a0, b1, 0, color, alpha);
    }

    private void quad(float[] p0, float[] p1, float[] p2, float[] p3, float[] color, float a0, float a1) {
        put(p0[0], p0[1], p0[2], color, a0);
        put(p1[0], p1[1], p1[2], color, a0);
        put(p2[0], p2[1], p2[2], color, a1);
        put(p3[0], p3[1], p3[2], color, a1);
    }

    private void put(float a, float b, float c, float[] color, float alpha) {
        out.addVertex(matrix, x(a, b, c), y(a, b, c), z(a, b, c)).setColor(color[0], color[1], color[2], clamp(alpha));
    }

    private float x(float a, float b, float c) {
        return (float) (sideAxis.x * a + upAxis.x * b + look.normal().x * c);
    }

    private float y(float a, float b, float c) {
        return (float) (sideAxis.y * a + upAxis.y * b + look.normal().y * c);
    }

    private float z(float a, float b, float c) {
        return (float) (sideAxis.z * a + upAxis.z * b + look.normal().z * c);
    }

    private static float[] lerp(float[] p, float[] r, float k) {
        return new float[]{p[0] + (r[0] - p[0]) * k, p[1] + (r[1] - p[1]) * k, p[2] + (r[2] - p[2]) * k};
    }

    private static float[] mix(float[] a, float[] b, float k) {
        return lerp(a, b, k);
    }

    private static float[] scale(float[] a, float k) {
        return new float[]{a[0] * k, a[1] * k, a[2] * k};
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float smooth(float v) {
        v = clamp(v);
        return v * v * (3f - 2f * v);
    }

    /** Hasard stable, de 0 a 1. */
    private static float rnd(int i, int k) {
        int n = (i + 0x9E37) * 0x85EBCA6B ^ (k + 0x3C6F) * 0xC2B2AE35;
        n = (n ^ n >>> 15) * 0x2C1B3C6D;
        n = (n ^ n >>> 12) * 0x297A2D39;
        n ^= n >>> 15;
        return (n >>> 8) / (float) 0xFFFFFF;
    }

    /** Bruit doux a une dimension, de 0 a 1. */
    private static float noise(float v, int k) {
        final int i = (int) Math.floor(v);
        final float u = smooth(v - i);
        return rnd(i, k) * (1 - u) + rnd(i + 1, k) * u;
    }
}

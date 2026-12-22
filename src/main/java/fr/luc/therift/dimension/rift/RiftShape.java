package fr.luc.therift.dimension.rift;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Forme de la dechirure, commune au rendu et aux particules : un fuseau pointu aux deux bouts, un peu
 * dissymetrique, dont le bord est decoupe en gros pixels irreguliers (masque calcule une fois par faille).
 */
public final class RiftShape {

    private RiftShape() {
    }

    /**
     * Axes du plan d'une faille : [0] = largeur, [1] = hauteur. La hauteur suit la verticale du monde, sauf pour
     * une faille horizontale (vaisseau qui monte ou descend), ou elle suit le nord.
     */
    public static Vec3[] axes(Vec3 normal) {
        final Vec3 reference = Math.abs(normal.y) > 0.9 ? new Vec3(0, 0, -1) : new Vec3(0, 1, 0);
        final Vec3 widthAxis = reference.cross(normal).normalize();
        final Vec3 heightAxis = normal.cross(widthAxis).normalize();
        return new Vec3[]{widthAxis, heightAxis};
    }

    /**
     * Demi-largeur relative (0 a 1) de la dechirure a la hauteur relative {@code v} (-1 en bas, 1 en haut).
     * Plus large un peu au-dessus du centre, pointue aux extremites.
     */
    public static double profile(double v) {
        final double t = Mth.clamp((v + 1) / 2, 0, 1);
        final double base = Math.sin(Math.PI * Math.pow(t, 0.85));
        return Math.pow(Math.max(0, base), 1.3);
    }

    /**
     * Masque en pixels : {@code mask[y][x]} vaut 0 hors de la faille, 1 a l'interieur, 2 sur le bord.
     *
     * @param seed graine (identifiant de la faille), pour un decoupage stable mais different par faille
     */
    public static byte[][] mask(int columns, int rows, long seed) {
        final byte[][] mask = new byte[rows][columns];
        long state = seed * 0x9E3779B97F4A7C15L + 1;
        double drift = 0;
        for (int y = 0; y < rows; y++) {
            final double v = (y + 0.5) / rows * 2 - 1;
            state = state * 6364136223846793005L + 1442695040888963407L;
            final double noise = ((state >>> 33) & 0xFFFF) / 65535.0 - 0.5;
            // Bord qui ondule doucement (marche aleatoire amortie) plus un petit bruit par ligne.
            drift = drift * 0.7 + noise * 0.25;
            final double half = profile(v) * (1.0 + drift + noise * 0.12) * columns / 2.0;
            final double center = columns / 2.0 + Math.sin(v * 2.1 + seed % 7) * columns * 0.05;
            for (int x = 0; x < columns; x++) {
                final double dx = Math.abs(x + 0.5 - center);
                if (dx <= half) {
                    mask[y][x] = 1;
                }
            }
        }
        // Bord : pixel interieur touchant l'exterieur.
        final byte[][] out = new byte[rows][columns];
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                if (mask[y][x] == 0) {
                    continue;
                }
                final boolean edge = x == 0 || y == 0 || x == columns - 1 || y == rows - 1
                        || mask[y][x - 1] == 0 || mask[y][x + 1] == 0 || mask[y - 1][x] == 0 || mask[y + 1][x] == 0;
                out[y][x] = (byte) (edge ? 2 : 1);
            }
        }
        return out;
    }
}

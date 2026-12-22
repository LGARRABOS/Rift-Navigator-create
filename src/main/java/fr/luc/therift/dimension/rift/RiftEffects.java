package fr.luc.therift.dimension.rift;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Particules d'une faille, cote client : etincelles de sa couleur sur le bord de la dechirure, qui s'echappent
 * dans le sens de la traversee, et quelques eclats de portail autour.
 */
public final class RiftEffects {

    private RiftEffects() {
    }

    /** A appeler a chaque tick client par l'entite de la faille. */
    public static <T extends Entity & RiftView> void clientTick(T rift) {
        final Level level = rift.level();
        final float open = rift.openness(0f);
        if (open <= 0.05f) {
            return;
        }
        final RandomSource random = level.random;
        final Vec3 n = rift.normal();
        final Vec3[] axes = RiftShape.axes(n);
        // Memes etapes que le rendu : fissure qui s'allonge, puis contour qui s'ecarte.
        final double widen = Math.max(0.0, Math.min(1.0, (open - 0.35) / 0.4));
        final double hw = rift.riftWidth() / 2.0 * (0.06 + 0.94 * widen);
        final double hh = rift.riftHeight() / 2.0 * Math.min(1.0, open / 0.35);
        final int color = rift.color();
        final DustParticleOptions dust = new DustParticleOptions(
                new Vector3f(((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f),
                1.6f);
        final int count = (int) (Math.min(24, 4 + rift.riftWidth() * rift.riftHeight() / 40) * (0.3 + 0.7 * widen));
        for (int i = 0; i < count; i++) {
            // Point du bord : profil de la dechirure (voir RiftShape), avec un peu de dispersion.
            final double v = random.nextDouble() * 2 - 1;
            final double side = random.nextBoolean() ? 1 : -1;
            final double u = side * RiftShape.profile(v) * (0.9 + random.nextDouble() * 0.2);
            final Vec3 p = rift.position().add(axes[0].scale(u * hw)).add(axes[1].scale(v * hh));
            final double push = 0.05 + random.nextDouble() * 0.15;
            final double dir = random.nextBoolean() ? 1 : -1;
            level.addParticle(dust, p.x, p.y, p.z, n.x * push * dir, n.y * push * dir, n.z * push * dir);
        }
        if (open > 0.75f && random.nextInt(3) == 0) {
            final double u = (random.nextDouble() * 2 - 1) * hw * 0.6;
            final double v = (random.nextDouble() * 2 - 1) * hh * 0.8;
            final Vec3 p = rift.position().add(axes[0].scale(u)).add(axes[1].scale(v));
            level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z,
                    n.x * 0.2 + (random.nextDouble() - 0.5) * 0.1,
                    n.y * 0.2 + (random.nextDouble() - 0.5) * 0.1,
                    n.z * 0.2 + (random.nextDouble() - 0.5) * 0.1);
        }
    }
}

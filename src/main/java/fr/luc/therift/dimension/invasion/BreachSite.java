package fr.luc.therift.dimension.invasion;

import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Ou une breche perce le sol, et de quel cote elle regarde (Luc, 29 decembre 2026 : certaines s'ouvraient contre un mur ou dans le sol). Chaque place est
 * jugee sur les blocs du moment, dans seize directions : tout le volume du modele doit etre libre, le sol plat dessous, et la rue degagee devant la gueule.
 * La moins mauvaise est gardee s'il n'y en a pas de bonne : une attaque a toujours sa breche.
 */
record BreachSite(Vec3 floor, float yaw, double flaw) {
    /** Emprise du modele : demi-largeur, demi-profondeur, recul de son milieu, hauteur. */
    private static final double WIDE = 3.7, DEEP = 3.2, BACK = 1.1;
    private static final int TALL = 8;
    /** Ce qu'elle doit voir de libre devant elle, en blocs. */
    private static final int AHEAD = 14, CLEAR = 9;
    private static final int TURNS = 16, SAMPLES = 220, REACH = 16;
    private static final double APART = 9, ALIKE = 1.2;
    /** Assez de bonnes places vues : inutile de chercher plus. */
    private static final int ENOUGH = 6;

    /**
     * @param places cases ou se tenir a pied
     * @param route  vers ou l'on part de cette case, ou null
     * @param taken  breches deja la
     */
    @Nullable
    static BreachSite find(ServerLevel level, List<BlockPos> places, Function<BlockPos, Vec3> route, List<Vec3> taken, RandomSource random) {
        final List<BlockPos> left = new ArrayList<>(places);
        final List<BreachSite> good = new ArrayList<>();
        double best = Double.MAX_VALUE;
        for (int seen = 0, fine = 0; seen < SAMPLES && fine < ENOUGH && !left.isEmpty(); ) {
            final int i = random.nextInt(left.size());
            final BlockPos at = left.get(i);
            left.set(i, left.getLast());
            left.removeLast();
            if (taken.stream().anyMatch(t -> t.closerThan(Vec3.atCenterOf(at), APART)) || !FlowField.standable(level, at)) {
                continue;
            }
            seen++;
            final BreachSite site = judge(level, at, route.apply(at));
            fine += site.flaw < 1 ? 1 : 0;
            if (site.flaw < best + ALIKE) {
                best = Math.min(best, site.flaw);
                good.add(site);
            }
        }
        final double limit = best + ALIKE;
        good.removeIf(s -> s.flaw > limit);
        return good.isEmpty() ? null : good.get(random.nextInt(good.size()));
    }

    static BreachSite judge(ServerLevel level, BlockPos at, @Nullable Vec3 towards) {
        final Ground ground = new Ground(level, at);
        final double base = ground.floor(0, 0);
        final double roof = level.canSeeSky(at.above(2)) ? 0 : 6;
        BreachSite best = null;
        for (int turn = 0; turn < TURNS; turn++) {
            final double angle = turn * Mth.TWO_PI / TURNS, fx = -Math.sin(angle), fz = Math.cos(angle);
            double flaw = roof;
            if (towards != null) {
                final Vec3 way = towards.subtract(Vec3.atBottomCenterOf(at)).multiply(1, 0, 1).normalize();
                flaw += 3 * (1 - way.x * fx - way.z * fz);
            }
            flaw += 4 * Math.max(0, CLEAR - ground.ahead(base, fx, fz)) + ground.body(base, fx, fz);
            if (best == null || flaw < best.flaw) {
                best = new BreachSite(new Vec3(at.getX() + 0.5, at.getY() + base, at.getZ() + 0.5), (float) (angle * Mth.RAD_TO_DEG), flaw);
            }
        }
        return best;
    }

    /** Colonnes autour d'une place, lues une seule fois. */
    static final class Ground {
        private static final int SIDE = 2 * REACH + 1, LOW = -6, HIGH = TALL + 2;
        private final ServerLevel level;
        private final BlockPos at;
        /** Dessus de chaque bloc, de LOW a HIGH ; 0 = vide, 2 = liquide. */
        private final float[][] columns = new float[SIDE * SIDE][];

        Ground(ServerLevel level, BlockPos at) {
            this.level = level;
            this.at = at;
        }

        private float[] column(int x, int z) {
            final int key = (x + REACH) * SIDE + z + REACH;
            if (columns[key] == null) {
                final float[] tops = columns[key] = new float[HIGH - LOW + 1];
                final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(at.getX() + x, at.getY(), at.getZ() + z);
                if (!RiftWorld.here(level, p)) {
                    Arrays.fill(tops, 2);
                    return tops;
                }
                for (int y = LOW; y <= HIGH; y++) {
                    p.setY(at.getY() + y);
                    final BlockState state = level.getBlockState(p);
                    if (!state.getFluidState().isEmpty()) {
                        tops[y - LOW] = 2;
                    } else if (!state.isAir()) {
                        final VoxelShape shape = state.getCollisionShape(level, p);
                        tops[y - LOW] = shape.isEmpty() ? 0 : (float) shape.max(Direction.Axis.Y);
                    }
                }
            }
            return columns[key];
        }

        /** Sol de la colonne a cette hauteur environ ; -9 : trou ou liquide. */
        double floor(int x, int z) {
            return floor(x, z, 0);
        }

        double floor(int x, int z, double near) {
            final float[] tops = column(x, z);
            for (int y = Math.min(HIGH, (int) Math.ceil(near)); y >= LOW; y--) {
                final float top = tops[y - LOW];
                if (top > 0) {
                    return top > 1 ? -9 : y + top;
                }
            }
            return -9;
        }

        /** Blocs que le modele traverserait, et sol trop haut ou trop bas sous lui. */
        double body(double base, double fx, double fz) {
            double flaw = 0;
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    final double along = (x * fx + z * fz + BACK) / DEEP, side = (x * -fz + z * fx) / WIDE;
                    if (along * along + side * side > 1) {
                        continue;
                    }
                    final float[] tops = column(x, z);
                    for (int y = 0; y <= TALL; y++) {
                        final float top = tops[y - LOW];
                        flaw += top <= 0 || y + top <= base + 0.5 ? 0 : 1;
                    }
                    final double floor = floor(x, z, base);
                    flaw += floor < base - 1.05 ? 2 : floor < base - 0.55 ? 0.3 : 0;
                }
            }
            return flaw;
        }

        /** Longueur de rue libre devant la gueule, sur trois blocs de large, une marche a la fois ; plus haute pres d'elle, pour qu'on la voie. */
        int ahead(double base, double fx, double fz) {
            double walk = base;
            for (int d = 1; d <= AHEAD; d++) {
                double next = -9;
                for (int s = -1; s <= 1; s++) {
                    final int x = Mth.floor(0.5 + fx * d - fz * s), z = Mth.floor(0.5 + fz * d + fx * s);
                    final double floor = floor(x, z, walk + 0.5);
                    if (floor < walk - 1.05 || floor > walk + 1.05) {
                        return d - 1;
                    }
                    final float[] tops = column(x, z);
                    for (int y = Mth.ceil(floor); y < floor + (d <= 7 ? 6 : 3) && y <= HIGH; y++) {
                        if (tops[y - LOW] > 0) {
                            return d - 1;
                        }
                    }
                    next = s == 0 ? floor : next;
                }
                walk = next;
            }
            return AHEAD;
        }
    }
}

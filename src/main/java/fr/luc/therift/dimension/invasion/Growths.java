package fr.luc.therift.dimension.invasion;

import fr.luc.therift.dimension.content.BiomeContent;
import fr.luc.therift.dimension.content.InvasionContent;
import fr.luc.therift.dimension.content.ReefContent;
import fr.luc.therift.dimension.content.WoodContent;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

/** Les grandes pousses d'un quartier pris, vues par-dessus les toits : coraux branchus des recifs, epines petrifiees de la foret. Du pied a la pointe. */
final class Growths {
    private Growths() {
    }

    /**
     * @param foot    premiere case, posee sur un sol ou un toit
     * @param towards direction (horizontale) ou elle penche, longueur 0 a 1
     * @param thick   demi-largeur du pied, en blocs ; sous 0,8, le pied ne tient qu'une case
     */
    static Map<BlockPos, BlockState> grow(Attacker kind, RandomSource random, BlockPos foot, Vec3 towards, int height, double thick) {
        final Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        if (kind == Attacker.REEF) {
            coral(out, random, foot, towards, height, thick);
        } else {
            thorn(out, random, foot, towards, height, thick);
        }
        return out;
    }

    static BlockState bulb(Attacker kind) {
        return InvasionContent.BULB.get().defaultBlockState().setValue(GraftBlock.KIND, kind);
    }

    /** Un tronc qui se courbe, et des bras qui s'ecartent puis montent, chacun termine par un bulbe. */
    private static void coral(Map<BlockPos, BlockState> out, RandomSource random, BlockPos foot, Vec3 towards, int height, double thick) {
        final BlockState rose = ReefContent.ROSE_CORAL_BLOCK.get().defaultBlockState(), amber = ReefContent.AMBER_CORAL_BLOCK.get().defaultBlockState();
        // les petites varient ; les grandes ont toutes la couleur du recif
        final BlockState skin = thick < 1.5 && random.nextInt(5) == 0 ? ReefContent.TURQUOISE_CORAL_BLOCK.get().defaultBlockState() : rose;
        Vec3 at = Vec3.atCenterOf(foot);
        final double first = random.nextDouble() * Math.PI * 2;
        int arms = 0;
        for (int i = 0; i < height; i++) {
            final double done = i / (double) height;
            ball(out, at, Math.max(0.45, thick * (1 - done * 0.8)), skin == rose && done > 0.75 ? amber : skin);
            if (i > height * 0.3 && i % Math.max(2, height / 6) == 0) {
                final double angle = first + arms++ * 2.4;
                arm(out, random, at, angle, (int) Math.round(height * (0.45 - 0.2 * done)), skin, thick > 1.2);
            }
            at = at.add(towards.x * 0.55 * done, 1, towards.z * 0.55 * done);
        }
        tip(out, at, Attacker.REEF, false);
    }

    private static void arm(Map<BlockPos, BlockState> out, RandomSource random, Vec3 from, double angle, int length, BlockState skin, boolean big) {
        Vec3 at = from;
        for (int i = 0; i < length; i++) {
            final double rise = Math.min(1, 0.15 + 1.3 * i / length), out2 = Math.sqrt(Math.max(0.03, 1 - rise * rise));
            at = at.add(Math.cos(angle) * out2, rise, Math.sin(angle) * out2);
            ball(out, at, big && i < length / 2 ? 0.8 : 0.45, skin);
        }
        tip(out, at.add(0, 0.9, 0), Attacker.REEF, false);
    }

    /** Une griffe qui s'affine et se recourbe au-dessus de ce qu'elle etreint, herissee d'os. */
    private static void thorn(Map<BlockPos, BlockState> out, RandomSource random, BlockPos foot, Vec3 towards, int height, double thick) {
        final BlockState bark = WoodContent.PETRIFIED.wood.get().defaultBlockState(), bone = BiomeContent.BONE_LOG.get().defaultBlockState();
        final double lean = towards.horizontalDistance(), out0 = lean < 0.05 ? random.nextDouble() * Math.PI * 2 : Math.atan2(towards.z, towards.x);
        final Vec3 way = new Vec3(Math.cos(out0), 0, Math.sin(out0));
        Vec3 at = Vec3.atCenterOf(foot);
        for (int i = 0; i < height; i++) {
            final double done = i / (double) height;
            ball(out, at, Math.max(0.45, thick * (1.05 - done)), done > 0.72 ? bone : bark);
            if (i > 2 && i % 4 == 1 && done < 0.8) {
                // epine, du cote du dehors
                final double side = out0 + Math.PI + (random.nextDouble() - 0.5) * 2;
                Vec3 spike = at;
                for (int k = 0; k < 2 + (int) (thick * 2 * (1 - done)); k++) {
                    spike = spike.add(Math.cos(side) * 0.8, 0.6, Math.sin(side) * 0.8);
                    ball(out, spike, 0.45, bone);
                }
            }
            // d'abord vers le dehors, puis de plus en plus vers le but
            final double bend = lean * (-0.35 + 1.25 * done * done);
            at = at.add(way.x * bend, 1 - 0.35 * done * lean, way.z * bend);
        }
        tip(out, at, Attacker.FOREST, false);
    }

    private static void tip(Map<BlockPos, BlockState> out, Vec3 at, Attacker kind, boolean big) {
        ball(out, at, big ? 1.05 : 0.45, bulb(kind));
    }

    private static void ball(Map<BlockPos, BlockState> out, Vec3 at, double radius, BlockState state) {
        final BlockPos middle = BlockPos.containing(at);
        final int r = (int) Math.ceil(radius);
        for (BlockPos p : BlockPos.betweenClosed(middle.offset(-r, -r, -r), middle.offset(r, r, r))) {
            if (p.equals(middle) || Vec3.atCenterOf(p).distanceToSqr(at) <= radius * radius) {
                out.putIfAbsent(p.immutable(), state);
            }
        }
    }
}

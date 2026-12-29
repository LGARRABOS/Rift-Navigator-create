package fr.luc.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Aides communes aux creatures volantes et marcheuses de The Rift : trouver le sol, ne pas finir dans le vide. */
public final class Flight {
    /** Pas de sol sous ce point, dans la profondeur cherchee. */
    public static final int NONE = Integer.MIN_VALUE;

    private Flight() {
    }

    /** Hauteur du dessus du premier bloc solide (ou de l'eau) sous le point, sur {@code depth} blocs ; {@link #NONE} sinon. */
    public static int floor(Level level, double x, double y, double z, int depth) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        // un troncon seulement demande compterait comme present, et le lire figerait le serveur jusqu'a sa generation
        if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
            return NONE;
        }
        final int bottom = Math.max(level.getMinBuildHeight(), pos.getY() - depth);
        for (int by = pos.getY(); by >= bottom; by--) {
            pos.setY(by);
            final var state = level.getBlockState(pos);
            if (!state.isAir() && (!state.getFluidState().isEmpty() || !state.getCollisionShape(level, pos).isEmpty())) {
                return by + 1;
            }
        }
        return NONE;
    }

    /**
     * Recul des volantes : juste apres un coup, l'elan recu les emporte (il faiblit comme dans l'air) et elles ne pilotent
     * plus ; sinon leur vol l'effacerait aussitot.
     */
    static boolean thrownBack(Mob mob) {
        if (mob.hurtTime <= 2) {
            return false;
        }
        mob.setDeltaMovement(mob.getDeltaMovement().scale(0.88));
        return true;
    }

    /** Trajet libre, en ligne droite, jusqu'a ce point ? */
    public static boolean clear(Mob mob, Vec3 to) {
        final Vec3 from = mob.position().add(0, mob.getBbHeight() / 2, 0);
        return mob.level().clip(new ClipContext(from, to.add(0, mob.getBbHeight() / 2, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, mob)).getType() == HitResult.Type.MISS;
    }

    /**
     * But de vol au hasard : a {@code range} blocs au plus, entre {@code low} et {@code high} blocs au-dessus d'un sol.
     *
     * @param around centre des tirages (la nuee reste groupee autour)
     */
    @Nullable
    public static Vec3 pick(Mob mob, Vec3 around, double range, double low, double high) {
        for (int i = 0; i < 12; i++) {
            final double angle = mob.getRandom().nextDouble() * Math.PI * 2;
            final double d = range * (0.3 + 0.7 * mob.getRandom().nextDouble());
            final double x = around.x + Math.cos(angle) * d;
            final double z = around.z + Math.sin(angle) * d;
            final int floor = floor(mob.level(), x, mob.getY() + 12, z, 48);
            if (floor == NONE) {
                continue;
            }
            final double y = floor + low + (high - low) * mob.getRandom().nextDouble();
            final Vec3 to = new Vec3(x, Math.min(y, mob.level().getMaxBuildHeight() - 8), z);
            if (mob.level().getBlockState(BlockPos.containing(to)).isAir() && clear(mob, to)) {
                return to;
            }
        }
        return null;
    }

    /**
     * Garde-fou des marcheuses : au bord d'un vide de plus de {@code drop} blocs, le deplacement est arrete, sauf si un
     * coup vient de la pousser (un joueur peut toujours la faire tomber).
     */
    static Vec3 holdEdge(Mob mob, Vec3 motion, int drop) {
        if (mob.level().isClientSide || !mob.onGround() || mob.hurtTime > 0 || motion.y > 0.05
                || motion.x == 0 && motion.z == 0) {
            return motion;
        }
        final double x = holds(mob, motion.x, 0, drop) ? motion.x : 0;
        final double z = holds(mob, x, motion.z, drop) ? motion.z : 0;
        return x == motion.x && z == motion.z ? motion : new Vec3(x, motion.y, z);
    }

    private static boolean holds(Mob mob, double dx, double dz, int drop) {
        // le centre doit garder du sol dessous ; la moitie du corps peut depasser
        final double x = mob.getX() + dx * 2, z = mob.getZ() + dz * 2;
        return floor(mob.level(), x, mob.getY() + 0.2, z, drop + 1) != NONE
                || floor(mob.level(), mob.getX(), mob.getY() + 0.2, mob.getZ(), drop + 1) == NONE;
    }
}

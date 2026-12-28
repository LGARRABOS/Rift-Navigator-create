package fr.luc.therift.dimension.temple;

import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.TempleContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Ce qu'il reste a faire, sans un mot (demande de Luc, 28 decembre 2026 : objectifs pas clairs) : des etincelles montent en colonne au-dessus de
 * chaque feu a rallumer, puis de la vasque, du coeur, de l'autel du sommet et de la forge.
 */
final class TempleGuide {
    private static final double SEEN = 44;

    private TempleGuide() {
    }

    static void tick(ServerLevel level, TempleData data) {
        if (level.getGameTime() % 4 != 0) {
            return;
        }
        final TempleLayout plan = TempleLayout.get();
        for (BlockPos p : goals(level, data, plan)) {
            column(level, p, 1, 0.13, SEEN);
        }
        torches(level, data, plan);
        if (data.has(Temple.FORGE)) {
            return;
        }
        for (ServerPlayer p : level.players()) {
            if (Temple.hasHeart(p)) {
                if (!data.has(Temple.SUMMIT)) {
                    column(level, plan.summit.get(4), 4, 0.3, 90);
                }
                column(level, plan.forge.above(), 2, 0.13, SEEN);
                break;
            }
        }
    }

    private static List<BlockPos> goals(ServerLevel level, TempleData data, TempleLayout plan) {
        final List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < plan.bowls.size(); i++) {
            if (!data.has("bowl_" + i)) {
                if (TempleTrials.done(level, data, i)) {
                    out.add(plan.bowls.get(i));
                } else {
                    out.addAll(TempleTrials.missing(level, data, i));
                }
            }
        }
        if (Temple.offers(level, data)) {
            out.add(plan.plinth.above());
        }
        if (data.has("won_coeur") && data.has(Temple.BRIDGES)) {
            // plus de pont : la corniche ou le filet renvoie, puis le balcon du nord
            out.add(plan.ledge);
            out.add(plan.balcony);
        }
        return out;
    }

    /** A chacun selon sa main : sans flambeau, les supports luisent ; flambeau eteint, le feu ou l'allumer. */
    private static void torches(ServerLevel level, TempleData data, TempleLayout plan) {
        final List<BlockPos> stands = new ArrayList<>(), fires = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            if (data.has("bowl_" + i) || i == 2 && !TempleTrials.done(level, data, i)) {
                continue;
            }
            final BlockPos bowl = plan.bowls.get(i);
            plan.stands.stream().filter(p -> p.closerThan(bowl, 48) && Math.abs(p.getZ() - bowl.getZ()) < 13).forEach(stands::add);
            if (i < 2) {
                fires.add(i == 0 ? plan.cloudSource : plan.source);
            } else {
                plan.sources.stream().filter(p -> p.closerThan(bowl, 48) && Math.abs(p.getZ() - bowl.getZ()) < 13).forEach(fires::add);
            }
        }
        for (ServerPlayer p : level.players()) {
            if (!TempleFlame.carries(p)) {
                (TempleFlame.holds(p) ? fires : stands).forEach(at -> column(level, p, at, 1, 0.13, SEEN));
            }
        }
    }

    private static void column(ServerLevel level, ServerPlayer p, BlockPos pos, int count, double speed, double seen) {
        final Vec3 at = Vec3.atCenterOf(pos);
        if (p.position().distanceTo(at) > seen) {
            return;
        }
        for (int k = 0; k < count; k++) {
            level.sendParticles(p, ParticleContent.TEMPLE_SPARK.get(), true, at.x + (level.random.nextDouble() - 0.5) * 0.7, at.y + 0.5, at.z + (level.random.nextDouble() - 0.5) * 0.7,
                    0, 0, 1, 0, speed * (0.7 + 0.6 * level.random.nextDouble()));
        }
    }

    static void column(ServerLevel level, BlockPos pos, int count, double speed, double seen) {
        level.players().forEach(p -> column(level, p, pos, count, speed, seen));
    }
}

package fr.luc.therift.dimension.town;

import fr.luc.therift.dimension.invasion.Invasion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.Arrays;

/**
 * Le coursier de l'Albatros (demande de Luc, 31 decembre 2026) : il va chercher les recoltes dans les quartiers et les rapporte a l'entrepot, ou a la table de
 * la ville tant qu'il est en ruine. Sans lui, c'est aux joueurs de le faire. Vu de pres, il prend et pose quand il est vraiment arrive ; de loin, apres
 * le temps du trajet.
 */
final class Courier {
    /** Ce qu'il porte au plus, et assez pour qu'il se deplace. */
    private static final int LOAD = 32, WORTH = 8;
    /** Blocs par seconde, de loin. */
    private static final double SPEED = 3.5;

    private Courier() {
    }

    static boolean loaded(TownData.Folk folk) {
        return folk.job == Job.COURIER && carried(folk) > 0;
    }

    private static double carried(TownData.Folk folk) {
        return Arrays.stream(folk.load).sum();
    }

    /** Ou il doit etre pendant ses heures de travail. */
    @Nullable
    static TownPlan.Spot spot(ServerLevel level, TownData data, TownData.Folk folk) {
        final TownPlan.Pile pile = folk.from == null || loaded(folk) ? null : TownPlan.piles().get(folk.from);
        return pile == null ? store(level, data) : pile.front();
    }

    @Nullable
    private static TownPlan.Spot store(ServerLevel level, TownData data) {
        final TownPlan.Level warehouse = TownPlan.level(Town.WAREHOUSE, data.level(Town.WAREHOUSE));
        if (warehouse != null && Invasion.isFree(level, Town.WAREHOUSE) && !warehouse.posts().isEmpty()) {
            return new TownPlan.Spot(warehouse.posts().getFirst().pos(), warehouse.posts().getFirst().facing(), "idle");
        }
        final TownPlan.Hall hall = TownPlan.hall(data.site(TownPlan.AIRSHIP).shown);
        final TownPlan.Spot table = hall == null ? Residents.captain(level) : hall.council().getFirst();
        return table == null ? null : new TownPlan.Spot(table.pos(), table.facing(), "idle");
    }

    /** Une seconde. */
    static void tick(ServerLevel level, TownData data) {
        for (TownData.Folk folk : data.folks) {
            if (folk.job != Job.COURIER || Residents.activity(level, data, folk) != Activity.WORK) {
                continue;
            }
            folk.walked++;
            if (!loaded(folk) && (folk.from == null || due(level, data, folk.from) < 1)) {
                final String next = TownPlan.piles().keySet().stream().filter(id -> due(level, data, id) >= WORTH)
                        .max(java.util.Comparator.comparingDouble(id -> due(level, data, id))).orElse(null);
                if (!java.util.Objects.equals(next, folk.from)) {
                    folk.from = next;
                    folk.walked = 0;
                }
                continue;
            }
            final TownPlan.Spot goal = spot(level, data, folk);
            if (goal == null || !arrived(level, data, folk, goal.pos())) {
                continue;
            }
            if (loaded(folk)) {
                for (Resource resource : Resource.values()) {
                    final double put = Math.min(folk.load[resource.ordinal()], room(data, resource));
                    Town.add(data, resource, put);
                    folk.load[resource.ordinal()] -= put;
                }
                if (carried(folk) < 1e-3) {
                    Arrays.fill(folk.load, 0);
                    folk.from = null;
                    folk.walked = 0;
                }
            } else {
                final double[] pile = data.pile(folk.from);
                double left = LOAD;
                for (Resource resource : Resource.values()) {
                    final double got = Math.min(left, Math.min(pile[resource.ordinal()], room(data, resource)));
                    pile[resource.ordinal()] -= got;
                    folk.load[resource.ordinal()] += got;
                    left -= got;
                }
                folk.walked = 0;
            }
            data.setDirty();
        }
    }

    private static double room(TownData data, Resource resource) {
        return Math.max(0, Town.capacity(data) - data.reserve[resource.ordinal()]);
    }

    /** Ce qui attend la-bas et tient encore dans la reserve. */
    private static double due(ServerLevel level, TownData data, String quarter) {
        if (data.level(quarter) == 0 || !Invasion.isFree(level, quarter)) {
            return 0;
        }
        final double[] pile = data.pile(quarter);
        return Arrays.stream(Resource.values()).mapToDouble(r -> Math.min(pile[r.ordinal()], room(data, r))).sum();
    }

    private static boolean arrived(ServerLevel level, TownData data, TownData.Folk folk, BlockPos goal) {
        final TownPlan.Pile pile = folk.from == null ? null : TownPlan.piles().get(folk.from);
        final TownPlan.Spot store = store(level, data);
        final double trip = pile == null || store == null ? 0 : pile.front().pos().distManhattan(store.pos()) / SPEED;
        final Resident body = Residents.body(folk.id);
        // bloque en route sous les yeux d'un joueur : la ville n'attend pas eternellement
        return body == null ? folk.walked >= trip : body.reached(goal) && folk.walked > 1 || folk.walked > 4 * trip + 60;
    }
}

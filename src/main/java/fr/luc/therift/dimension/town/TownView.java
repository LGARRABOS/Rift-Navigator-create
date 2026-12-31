package fr.luc.therift.dimension.town;

import fr.luc.therift.dimension.invasion.Invasion;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.network.TownActionPayload;
import fr.luc.therift.dimension.network.TownPayload;
import fr.luc.therift.dimension.village.Quarter;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** L'ecran de la ville, vu du serveur : ce qu'il montre, a qui, et ce qu'on y decide. */
public final class TownView {
    private static final Set<UUID> OPEN = new HashSet<>();

    private TownView() {
    }

    static void clear() {
        OPEN.clear();
    }

    static void close(UUID player) {
        OPEN.remove(player);
    }

    static void open(ServerPlayer player) {
        final TownData data = TownData.get(player.serverLevel());
        if (!data.started) {
            NoticePayload.show(player, "town_nobody");
            return;
        }
        OPEN.add(player.getUUID());
        send(player, data, true);
    }

    static void refresh(ServerLevel level, TownData data) {
        OPEN.removeIf(id -> !(level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) || player.level() != level);
        level.players().stream().filter(p -> OPEN.contains(p.getUUID())).forEach(p -> send(p, data, false));
    }

    /** Un joueur a choisi quelque chose a l'ecran. */
    public static void receive(ServerPlayer player, TownActionPayload action) {
        if (!OPEN.contains(player.getUUID()) || player.isSpectator()) {
            return;
        }
        final ServerLevel level = player.serverLevel();
        final TownData data = TownData.get(level);
        switch (action.what()) {
            case "close" -> {
                OPEN.remove(player.getUUID());
                return;
            }
            case "read" -> {
                data.read.put(player.getUUID(), data.pages);
                data.setDirty();
            }
            case "store" -> {
                for (Resource resource : Resource.values()) {
                    if (resource.id().equals(action.who())) {
                        // la barre d'objets reste au joueur
                        for (int i = 9; i < 36; i++) {
                            final ItemStack stack = player.getInventory().getItem(i);
                            Town.deposit(data, resource, stack);
                        }
                        player.getInventory().setChanged();
                    }
                }
            }
            case "rights" -> {
                if (player.hasPermissions(2)) {
                    data.everyone = !data.everyone;
                    data.setDirty();
                }
            }
            default -> {
                if (Town.manages(player, data)) {
                    decide(level, data, action);
                }
            }
        }
        send(player, data, false);
    }

    private static void decide(ServerLevel level, TownData data, TownActionPayload action) {
        switch (action.what()) {
            case "start" -> Town.start(level, data, action.who());
            case "share" -> Town.share(data);
            case "job" -> {
                for (Job job : Job.values()) {
                    if (job.id().equals(action.value())) {
                        Town.assign(data, action.who(), job);
                    }
                }
            }
            default -> {
            }
        }
    }

    private static void send(ServerPlayer player, TownData data, boolean open) {
        final ServerLevel level = player.serverLevel();
        final List<TownPayload.Site> sites = new ArrayList<>();
        for (String id : TownPlan.ids()) {
            final int now = data.level(id);
            final TownPlan.Level next = TownPlan.level(id, now + 1), here = TownPlan.level(id, now);
            final TownData.Yard yard = data.yard != null && data.yard.quarter.equals(id) ? data.yard : null;
            final Quarter target = Invasion.target();
            final String why = Town.refusal(level, data, id);
            final var stuck = Builder.obstacle(id);
            sites.add(new TownPayload.Site(id, now, TownPlan.top(id), why == null ? "" : why, next == null ? new int[Resource.values().length] : next.cost(), next == null ? 0 : next.work(),
                    yard == null || next == null ? -1 : (int) (yard.done * 1000 / next.work()), yard == null || next == null ? 0 : (int) Math.ceil((next.work() - yard.done) / pace(level, data)),
                    !Invasion.isFree(level, id) ? 2 : target != null && target.id().equals(id) && !Invasion.hunting() ? 1 : 0, stuck == null ? "" : stuck.getX() + " " + stuck.getY() + " " + stuck.getZ(),
                    here == null ? 0 : here.jobs(), next == null ? 0 : next.jobs(), here == null ? 0 : here.beds().size(), next == null ? 0 : next.beds().size()));
        }
        final int tier = data.level(TownPlan.AIRSHIP), top = TownPlan.top(TownPlan.AIRSHIP);
        sites.add(new TownPayload.Site(TownPlan.AIRSHIP, tier, top, tier >= top ? "top" : "airship_" + (tier + 1), new int[Resource.values().length], 0, -1, 0, 0, "", 0, 0, 0, 0));
        final List<TownPayload.Person> people = new ArrayList<>();
        for (TownData.Folk folk : data.folks) {
            final Roster.Person person = Roster.get(folk.id);
            final Activity activity = Residents.activity(level, data, folk);
            people.add(new TownPayload.Person(folk.id, folk.job.id(), person == null ? "none" : person.gift().id(), activity.id(), (int) Math.max(0, folk.healed - data.seconds)));
        }
        final List<Component> pages = new ArrayList<>();
        for (int i = data.journal.size() - 1; i >= 0; i--) {
            final TownData.Page page = data.journal.get(i);
            pages.add(Component.translatable("town.therift.journal." + page.key(), page.args().stream().map(a -> a.startsWith("#") ? Component.translatable(a.substring(1)) : a).toArray()));
        }
        final int[] reserve = new int[Resource.values().length];
        for (int i = 0; i < reserve.length; i++) {
            reserve[i] = (int) data.reserve[i];
        }
        PacketDistributor.sendToPlayer(player, new TownPayload(open, Town.manages(player, data), player.hasPermissions(2), data.everyone, reserve, perCycle(data), (int) Math.round(data.morale),
                data.shortage, Town.beds(data).size() + 1, sites, people, pages, Math.min(data.journal.size(), data.pages - data.read.getOrDefault(player.getUUID(), 0))));
    }

    /** Secondes de chantier faites en une seconde, en moyenne sur la journee. */
    private static double pace(ServerLevel level, TownData data) {
        return Town.speed(data, folk -> Residents.activity(level, data, folk) == Activity.WORK);
    }

    private static int[] perCycle(TownData data) {
        final double[] sum = Town.income(data);
        final int[] out = new int[sum.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = (int) Math.round(sum[i]);
        }
        return out;
    }
}

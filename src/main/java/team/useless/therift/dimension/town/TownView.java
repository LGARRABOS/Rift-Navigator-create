package team.useless.therift.dimension.town;

import team.useless.therift.dimension.invasion.Invasion;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.network.TownActionPayload;
import team.useless.therift.dimension.network.TownPayload;
import team.useless.therift.dimension.village.Quarter;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** The town screen, as seen by the server: what it shows, to whom, and what is decided there. */
public final class TownView {
    private static final Set<UUID> OPEN = new HashSet<>();
    /** Those who opened it at the warehouse: they alone can take items back there. */
    private static final Set<UUID> TAKING = new HashSet<>();

    private TownView() {
    }

    static void clear() {
        OPEN.clear();
        TAKING.clear();
    }

    /** The town goes to sleep: nobody keeps its screen open. */
    static void closeAll(ServerLevel level) {
        level.players().stream().filter(p -> OPEN.contains(p.getUUID())).forEach(ServerPlayer::closeContainer);
        clear();
    }

    static void close(UUID player) {
        OPEN.remove(player);
    }

    /**
     * At the warehouse ledger, or on a pile: a click with something for the reserve deposits it, otherwise the screen opens.
     */
    public static void openStore(ServerPlayer player, ItemStack stack) {
        if (TownDesk.store(player, player.blockPosition(), stack)) {
            return;
        }
        open(player);
        if (OPEN.contains(player.getUUID())) {
            TAKING.add(player.getUUID());
            send(player, TownData.get(player.serverLevel()), true);
        }
    }

    static void open(ServerPlayer player) {
        TAKING.remove(player.getUUID());
        final TownData data = TownData.get(player.serverLevel());
        if (!data.started || !data.isAwake()) {
            NoticePayload.show(player, "town_nobody");
            return;
        }
        OPEN.add(player.getUUID());
        // the compass no longer needs to lead to the table
        if (data.read.putIfAbsent(player.getUUID(), 0) == null) {
            data.setDirty();
        }
        send(player, data, true);
    }

    static void refresh(ServerLevel level, TownData data) {
        OPEN.removeIf(id -> !(level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) || player.level() != level);
        level.players().stream().filter(p -> OPEN.contains(p.getUUID())).forEach(p -> send(p, data, false));
    }

    /** A player has chosen something on the screen. */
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
            case "take" -> {
                if (Town.manages(player, data) && takes(player)) {
                    for (Resource resource : Resource.values()) {
                        if (resource.id().equals(action.who())) {
                            final int taken = Town.withdraw(player, data, resource, action.value().equals("64") ? 64 : 8);
                            if (taken > 0) {
                                level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 1, 0.8f);
                            }
                        }
                    }
                }
            }
            case "read" -> {
                data.read.put(player.getUUID(), data.pages);
                data.setDirty();
            }
            case "store" -> {
                for (Resource resource : Resource.values()) {
                    if (resource.id().equals(action.who())) {
                        // the hotbar stays with the player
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

    /** Still in front of the warehouse, and it is neither attacked nor captured. */
    private static boolean takes(ServerPlayer player) {
        final Quarter quarter = Quarter.byId(Town.WAREHOUSE);
        return TAKING.contains(player.getUUID()) && quarter != null && quarter.area().inflate(8).contains(player.position()) && Town.isRebuilt(player.serverLevel(), Town.WAREHOUSE)
                && Invasion.isFree(player.serverLevel(), Town.WAREHOUSE);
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
                    here == null ? 0 : here.jobs(), next == null ? 0 : next.jobs(), here == null ? 0 : here.beds().size(), next == null ? 0 : next.beds().size(),
                    (int) java.util.Arrays.stream(data.pile(id)).sum(), TownPlan.piles().containsKey(id) ? Town.heap(data, id) : 0));
        }
        final int tier = data.level(TownPlan.AIRSHIP), top = TownPlan.top(TownPlan.AIRSHIP);
        sites.add(new TownPayload.Site(TownPlan.AIRSHIP, tier, top, tier >= top ? "top" : "airship_" + (tier + 1), new int[Resource.values().length], 0, -1, 0, 0, "", 0, 0, 0, 0, 0, 0));
        final List<TownPayload.Person> people = new ArrayList<>();
        for (TownData.Folk folk : data.folks) {
            final Roster.Person person = Roster.get(folk.id);
            final Activity activity = Residents.activity(level, data, folk);
            people.add(new TownPayload.Person(folk.id, folk.job.id(), person == null ? "none" : person.gift().id(), activity.id(), (int) Math.max(0, folk.healed - data.seconds), Residents.where(level, data, folk)));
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
        PacketDistributor.sendToPlayer(player, new TownPayload(open, Town.manages(player, data), player.hasPermissions(2), data.everyone, Town.capacity(data), takes(player), reserve, perCycle(data), (int) Math.round(data.morale),
                data.shortage, Town.beds(data).size() + 1, sites, people, pages, Math.min(data.journal.size(), data.pages - data.read.getOrDefault(player.getUUID(), 0))));
    }

    /** Seconds of construction done in one second, on average over the day. */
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

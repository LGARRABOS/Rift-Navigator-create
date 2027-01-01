package team.useless.therift.dimension.town;

import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.RiftPulse;
import team.useless.therift.dimension.invasion.Invasion;
import team.useless.therift.dimension.progress.Milestones;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.temple.Temple;
import team.useless.therift.dimension.village.Quarter;
import team.useless.therift.dimension.village.QuarterServices;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * The living town (asked by the team, 29 December 2026): once the forge is relit, the scattered crew comes back, raises the quarters again one by one,
 * works there and defends them. Here: time, resources, morale, constructions, arrivals and what players can decide. The bodies of the residents:
 * {@link Residents}; the blocks: {@link Builder}; the levels: {@link TownPlan}.
 */
public final class Town {
    /** Town seconds: first arrival after Varga, then between two; between two requests, and patience of someone asking; convalescence. */
    private static final int FIRST = 60, FREED_NEXT = 45, NEXT = 300, ASKS = 600, PATIENCE = 1500, HEALING = 780;
    /** Morale: per cycle, then at each event. */
    private static final double COOKED = 3, BEDDED = 2, HUNGRY = -8, RESTLESS = -3, VICTORY = 10, DEFEAT = -20, FREED = 15, KINDNESS = 2;
    private static final double GIFTED = 1.2;
    /** Attacks stronger by as much, per level of rebuilt quarter, without exceeding a quarter. */
    private static final double DRAWN = 0.05, MOST_DRAWN = 0.25;
    /** Room for each resource as long as the warehouse is in ruins: the hold of the airship. */
    private static final int HOLD = 150, WELCOME_FOOD = 24;
    /** What each storekeeper adds to all the harvests. */
    private static final double CARRIED = 0.1;
    /** Harvests that fit in a quarter, per level; beyond that the work stops. */
    private static final int[] HEAP = {0, 160};
    private static final int COURIERS = 2;
    /** Reopened by the first three chiefs; then the Albatros repairs itself. */
    /** Quarters that each have their advancement; the whole town has its own. */
    private static final List<String> MARKED = List.of("lumber", "inn", "gardens", "warehouse");
    private static final List<String> FIRST_QUARTERS = List.of("lumber", "inn", "gardens");
    public static final String WAREHOUSE = "warehouse";
    private static final String CARE = "chapel";

    private record Wish(String item, int count, String reward, int paid) {
    }

    private static final List<Wish> WISHES = List.of(new Wish("rift_berries", 8, "crystal_shard", 3), new Wish("shard_wheat", 8, "rift_alloy_nugget", 5),
            new Wish("glow_mushroom", 4, "crystal_shard", 4), new Wish("airship_canvas", 4, "rift_alloy_nugget", 6), new Wish("shard_bread", 3, "rift_crystal", 1),
            new Wish("crystal_shard", 6, "rift_alloy_ingot", 1), new Wish("ember_crystal", 3, "rift_crystal", 1), new Wish("rift_log", 16, "shard_bread", 6));

    private Town() {
    }

    public static void register() {
        TownPlan.register();
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && RiftWorld.isRift(level) && !TownPlan.ids().isEmpty()) {
                tick(level);
            }
        });
        // a gardener does not trample their crops
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.FarmlandTrampleEvent event) -> {
            if (event.getEntity() instanceof Resident) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> TownView.close(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            Residents.clear();
            Captives.clear();
            HiddenRooms.clear();
            SkyCage.clear();
            Builder.clear();
            TownView.clear();
        });
    }

    // ------------------------------------------------------------------ read elsewhere

    /** People live there, and the town can already be attacked: never before the gardens open (the team, 29 December 2026). */
    public static boolean exposed(ServerLevel level, String quarter) {
        final TownData data = TownData.get(level);
        // earned as an end-game quest, the gardens come later: the first two districts are enough
        return data.isAwake() && data.level(quarter) > 0 && (data.open ? data.level("gardens") > 0 : data.level("lumber") > 0 && data.level("inn") > 0);
    }

    /** Turned off in the config: the village is a ruin for good, and nobody waits to be freed. What was rebuilt is only remembered. */
    static boolean isOn() {
        return DimensionConfig.TOWN_ENABLED.get();
    }

    /** False while the town sleeps: no people, no works, no services, no invasions. */
    public static boolean isAwake(ServerLevel level) {
        return TownData.get(level).isAwake();
    }

    /** Wakes the town up or puts it back to sleep. Whatever was rebuilt or stored is kept both ways. */
    static void open(ServerLevel level, boolean open) {
        final TownData data = TownData.get(level);
        data.open = open;
        data.setDirty();
        if (!open) {
            Residents.dismiss();
            TownView.closeAll(level);
        }
        TheRift.LOGGER.info("Town {}", open ? "opened" : "closed");
    }

    /** Raised again at least once; otherwise, or while the town sleeps, it is still only a ruin. */
    public static boolean isRebuilt(ServerLevel level, String quarter) {
        final TownData data = TownData.get(level);
        return data.isAwake() && data.level(quarter) > 0;
    }

    /** What holds up a construction here: the player who placed it must be able to remove it. */
    public static boolean isObstacle(BlockPos pos) {
        return Builder.isObstacle(pos);
    }

    /** Quarter the town can raise again, but still in ruins: its service does not exist (the team, 31 December 2026). The other quarters always provide theirs. */
    public static boolean isShut(ServerLevel level, String quarter) {
        return TownPlan.ids().contains(quarter) && !isRebuilt(level, quarter);
    }

    /** The town table, for whoever has never opened it yet; {@code null}: nothing new to do there. */
    @Nullable
    public static BlockPos invitation(ServerPlayer player) {
        final TownData data = TownData.get(player.serverLevel());
        return data.isAwake() && data.started && !data.read.containsKey(player.getUUID()) ? TownDesk.place(player.serverLevel()) : null;
    }

    /** Share of extra monsters: a rich town attracts. */
    public static double drawn(ServerLevel level) {
        return Math.min(MOST_DRAWN, DRAWN * Math.max(0, TownPlan.ids().stream().mapToInt(TownData.get(level)::level).sum() - 3));
    }

    public static void repelled(ServerLevel level, Quarter quarter, boolean hunt) {
        final TownData data = TownData.get(level);
        if (data.started) {
            cheer(data, VICTORY);
            data.write(hunt ? "hunt_over" : "repelled", "#quarter.therift." + quarter.id());
        }
    }

    public static void lost(ServerLevel level, Quarter quarter) {
        final TownData data = TownData.get(level);
        if (data.started) {
            cheer(data, DEFEAT);
            data.write("lost", "#quarter.therift." + quarter.id());
        }
    }

    public static void freed(ServerLevel level, Quarter quarter) {
        final TownData data = TownData.get(level);
        if (data.started) {
            cheer(data, FREED);
            data.write("freed", "#quarter.therift." + quarter.id());
        }
    }

    /** The blocks of this quarter as the town has rebuilt them. */
    public static void overlay(ServerLevel level, Quarter quarter, Map<BlockPos, BlockState> tiles) {
        Builder.overlay(level, TownData.get(level), quarter, tiles);
    }

    /** The island has just been updated ({@code /rift temple build}). */
    public static void again(ServerLevel level) {
        Builder.again(level, TownData.get(level));
    }

    /** Adventure started afresh: nobody left, and the ruin returns. */
    public static void reset(ServerLevel level) {
        Residents.dismiss();
        Captives.dismiss();
        Builder.clear();
        TownDesk.remove(level);
        TownData.get(level).forget();
        Stock.clear(level);
    }

    // ------------------------------------------------------------------ time

    private static void tick(ServerLevel level) {
        final TownData data = TownData.get(level);
        if (level.players().isEmpty()) {
            return;
        }
        if (!isOn() && level.getGameTime() % 20 == 5) {
            Residents.dismiss();
            Captives.dismiss();
            TownView.closeAll(level);
        }
        airship(level, data);
        Builder.tick(level, data);
        if (level.getGameTime() % 10 == 4) {
            Stock.tick(level, data);
        }
        if (data.isAwake()) {
            Residents.tick(level, data);
        }
        Captives.tick(level);
        HiddenRooms.tick(level);
        SkyCage.tick(level, data);
        if (level.getGameTime() % 100 == 3) {
            if (data.started && data.isAwake()) {
                TownDesk.keep(level);
            } else if (!data.started || !isOn()) {
                TownDesk.remove(level);
            }
        }
        if (level.getGameTime() % 20 != 3 || !QuarterServices.built(level)) {
            return;
        }
        if (!Temple.isForgeLit(level)) {
            // the forge never goes out in play: the temple has been reset (command or test hub), so the town is reborn with
            // it
            if (data.started || data.seconds > 0) {
                Invasion.reset(level);
            }
            return;
        }
        if (!data.isAwake()) {
            return;
        }
        data.seconds++;
        data.setDirty();
        if (data.seconds % 5 == 0) {
            milestones(level, data);
        }
        arrivals(level, data);
        if (!data.started) {
            return;
        }
        work(level, data);
        final long cycle = Math.floorDiv(RiftPulse.time(level), RiftPulse.PERIOD);
        if (data.cycle != cycle) {
            if (data.cycle != Long.MIN_VALUE) {
                supper(level, data);
            }
            data.cycle = cycle;
        }
        requests(level, data);
        TownView.refresh(level, data);
    }

    /**
     * The airship follows the town, asleep or not: in ruins, then repaired when the first three quarters are rebuilt. A world from before the redesign
     * remembered it as repaired, and the builder raised it again over a ruined town that slept (seen by the team, 1 January 2027).
     */
    static int tier(TownData data) {
        return FIRST_QUARTERS.stream().allMatch(id -> data.level(id) > 0) ? 1 : 0;
    }

    private static void airship(ServerLevel level, TownData data) {
        final TownData.Site ship = data.site(TownPlan.AIRSHIP);
        final int tier = Math.min(tier(data), TownPlan.top(TownPlan.AIRSHIP)), was = ship.level;
        if (tier == was) {
            return;
        }
        ship.level = tier;
        data.setDirty();
        if (tier > was && data.started && data.isAwake()) {
            data.write("airship_" + tier);
            tell(level, "town_airship_" + tier);
        }
    }

    /** Work of one second: production and construction. */
    private static void work(ServerLevel level, TownData data) {
        final double mood = pace(data) * carried(data, folk -> Residents.activity(level, data, folk) == Activity.WORK);
        for (TownData.Folk folk : data.folks) {
            final TownPlan.Level site = folk.job.quarter == null ? null : TownPlan.level(folk.job.quarter, data.level(folk.job.quarter));
            if (site == null || Residents.activity(level, data, folk) != Activity.WORK) {
                continue;
            }
            final double share = mood * gift(folk) * 20 / Activity.WORKED;
            heap(level, data, folk.job.quarter, folk.job == Job.LUMBER ? Resource.WOOD : folk.job == Job.GARDENS ? Resource.FOOD : null, share * site.yield());
            heap(level, data, folk.job.quarter, Resource.CANVAS, share * site.canvas() / Math.max(1, site.jobs()));
        }
        Courier.tick(level, data);
        final TownData.Yard yard = data.yard;
        if (yard == null || stopped(level, yard.quarter)) {
            return;
        }
        final double speed = speed(data, folk -> Residents.activity(level, data, folk) == Activity.WORK);
        final TownPlan.Level goal = TownPlan.level(yard.quarter, yard.level);
        yard.done += speed;
        if (goal == null || yard.done >= goal.work()) {
            finish(level, data, yard);
        }
    }

    /** Seconds of construction done in one second: it progresses a little by itself, and much faster with builders. */
    static double speed(TownData data, java.util.function.Predicate<TownData.Folk> working) {
        double speed = 1;
        for (TownData.Folk folk : data.folks) {
            if (folk.job == Job.BUILD && working.test(folk)) {
                speed += pace(data) * gift(folk) * 1.5;
            }
        }
        return speed;
    }

    /** What the reserve gains in a cycle, meals deducted. */
    static double[] income(TownData data) {
        final double[] out = new double[Resource.values().length];
        for (TownData.Folk folk : data.folks) {
            final TownPlan.Level site = folk.job.quarter == null ? null : TownPlan.level(folk.job.quarter, data.level(folk.job.quarter));
            if (site != null) {
                final double share = pace(data) * carried(data, f -> true) * gift(folk);
                out[(folk.job == Job.LUMBER ? Resource.WOOD : Resource.FOOD).ordinal()] += share * site.yield();
                out[Resource.CANVAS.ordinal()] += share * site.canvas() / Math.max(1, site.jobs());
            }
        }
        out[Resource.FOOD.ordinal()] -= data.folks.size();
        return out;
    }

    /** A quarter attacked or captured no longer progresses; nor does an obstructed spot. */
    static boolean stopped(ServerLevel level, String quarter) {
        final Quarter target = Invasion.target();
        return !Invasion.isFree(level, quarter) || target != null && target.id().equals(quarter) || Builder.obstacle(quarter) != null;
    }

    private static void finish(ServerLevel level, TownData data, TownData.Yard yard) {
        data.yard = null;
        data.site(yard.quarter).level = yard.level;
        {
            // the chief who was waiting for their quarter gets to work at once
            for (TownData.Folk folk : data.folks) {
                final Roster.Person person = Roster.get(folk.id);
                if (Roster.chief(folk.id) && folk.job == Job.BUILD && person != null && yard.quarter.equals(person.gift().quarter)) {
                    assign(data, folk.id, person.gift());
                }
            }
        }
        cheer(data, 5);
        data.write("rebuilt", "#quarter.therift." + yard.quarter);
        final Quarter quarter = Quarter.byId(yard.quarter);
        if (quarter != null) {
            tell(level, "town_rebuilt", quarter.displayName());
            level.playSound(null, quarter.heart(), SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 3, 0.8f);
        }
        data.nextArrival = Math.min(data.nextArrival, data.seconds + 20);
        TheRift.LOGGER.info("Ville : {} niveau {}", yard.quarter, yard.level);
    }

    /** Once per cycle: everyone eats a share, and morale follows. */
    private static void supper(ServerLevel level, TownData data) {
        final int mouths = data.folks.size(), food = Resource.FOOD.ordinal();
        data.shortage = data.reserve[food] < mouths;
        data.reserve[food] = Math.max(0, data.reserve[food] - mouths);
        if (data.shortage) {
            cheer(data, HUNGRY);
            data.write("hungry");
            tell(level, "town_hungry");
        } else if (data.level("inn") > 0 && data.folks.stream().anyMatch(f -> f.job == Job.INN)) {
            cheer(data, COOKED);
        }
        cheer(data, homeless(data) > 0 ? RESTLESS : BEDDED);
        if (data.morale > 60 && data.folks.size() > 3 && level.random.nextInt(3) == 0) {
            data.write("creature_laugh");
        }
    }

    /** Morale sets the speed of work: 0.7 to 1.3; starving, half as fast. */
    static double pace(TownData data) {
        return (0.7 + 0.6 * data.morale / 100) * (data.shortage ? 0.5 : 1);
    }

    private static double gift(TownData.Folk folk) {
        final Roster.Person person = Roster.get(folk.id);
        return person != null && person.gift() == folk.job ? GIFTED : 1;
    }

    /** The storekeepers bring in the harvests: nothing is lost on the way. */
    private static double carried(TownData data, java.util.function.Predicate<TownData.Folk> working) {
        return 1 + CARRIED * data.folks.stream().filter(f -> f.job == Job.WAREHOUSE && working.test(f)).mapToDouble(Town::gift).sum();
    }

    /** Room for each resource. */
    static int capacity(TownData data) {
        final TownPlan.Level level = TownPlan.level(WAREHOUSE, data.level(WAREHOUSE));
        return level == null ? HOLD : level.store();
    }

    static void add(TownData data, Resource resource, double amount) {
        // what already exceeded it is never thrown away
        final double had = data.reserve[resource.ordinal()];
        data.reserve[resource.ordinal()] = Math.max(had, Math.min(capacity(data), had + amount));
    }

    /** What is produced stays in its quarter, until a player or the courier brings it back. */
    private static void heap(ServerLevel level, TownData data, String quarter, @Nullable Resource resource, double amount) {
        if (resource == null || amount <= 0) {
            return;
        }
        final double[] pile = data.pile(quarter);
        final int most = heap(data, quarter);
        final double had = pile[resource.ordinal()];
        pile[resource.ordinal()] = Math.max(had, Math.min(most, had + amount));
        if (had < most && had + amount >= most) {
            data.write("heap_full", "#quarter.therift." + quarter);
            tell(level, "town_heap_full", Component.translatable("quarter.therift." + quarter));
        }
    }

    /** Room for each resource waiting in this quarter. */
    static int heap(TownData data, String quarter) {
        return HEAP[Math.min(HEAP.length - 1, data.level(quarter))];
    }

    /** A player takes what is waiting in a quarter, as much as their bag holds. */
    static void collect(ServerPlayer player, String quarter) {
        final ServerLevel level = player.serverLevel();
        if (!Invasion.isFree(level, quarter)) {
            NoticePayload.show(player, "quarter_taken", Component.translatable("quarter.therift." + quarter));
            return;
        }
        final TownData data = TownData.get(level);
        if (!data.isAwake()) {
            NoticePayload.show(player, "town_nobody");
            return;
        }
        final double[] pile = data.pile(quarter);
        int taken = 0;
        for (Resource resource : Resource.values()) {
            final double worth = resource.worth(new ItemStack(good(resource)));
            final int got = hand(player, resource, (int) Math.floor(pile[resource.ordinal()] / worth + 1e-6));
            pile[resource.ordinal()] = Math.max(0, pile[resource.ordinal()] - got * worth);
            taken += got;
        }
        data.setDirty();
        if (taken > 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 1, 0.8f);
        }
        NoticePayload.show(player, taken > 0 ? "town_carry" : "town_carry_none", taken);
    }

    private static void cheer(TownData data, double amount) {
        data.morale = Math.clamp(data.morale + amount, 0, 100);
        data.setDirty();
    }

    // ------------------------------------------------------------------ the people

    /** Beds of the town; Varga keeps theirs in the airship. */
    static List<TownPlan.Bed> beds(TownData data) {
        final List<TownPlan.Bed> out = new ArrayList<>();
        // the first to arrive have their cabin, or a bunk of the refuge
        final List<TownPlan.Bed> aboard = aboard(data);
        if (!aboard.isEmpty()) {
            out.addAll(aboard.subList(0, aboard.size() - 1));
        }
        for (String id : TownPlan.ids()) {
            final TownPlan.Level level = TownPlan.level(id, data.level(id));
            // those of the chapel stay free for the wounded
            if (level != null && !id.equals(CARE)) {
                out.addAll(level.beds());
            }
        }
        return out;
    }

    /** Beds of the airship: the bunks of the refuge, then the cabins; the last is Varga's. */
    private static List<TownPlan.Bed> aboard(TownData data) {
        final TownPlan.Hall hall = TownPlan.hall(data.site(TownPlan.AIRSHIP).shown);
        return hall == null ? TownPlan.refuge() : hall.beds();
    }

    /**
     * Their bed: at the care centre if they are wounded, in their quarter if there is one, otherwise the first one left, in order of arrival; {@code null}:
     * they sleep on the floor at the refuge.
     */
    @Nullable
    static TownPlan.Bed bed(TownData data, TownData.Folk who) {
        if (who.healed > data.seconds) {
            // the wounded are treated at the chapel (the team, 31 December 2026)
            final TownPlan.Level care = TownPlan.level(CARE, data.level(CARE));
            final int bed = (int) data.folks.stream().filter(f -> f.healed > data.seconds).takeWhile(f -> f != who).count();
            if (care != null && bed < care.beds().size()) {
                return care.beds().get(bed);
            }
        }
        if (who.id.equals(Roster.CAPTAIN)) {
            final List<TownPlan.Bed> aboard = aboard(data);
            return aboard.isEmpty() ? null : aboard.getLast();
        }
        final List<TownPlan.Bed> left = beds(data);
        final List<TownData.Folk> late = new ArrayList<>();
        for (TownData.Folk folk : data.folks) {
            final TownPlan.Level home = folk.job.quarter == null ? null : TownPlan.level(folk.job.quarter, data.level(folk.job.quarter));
            final TownPlan.Bed own = home == null ? null : home.beds().stream().filter(left::contains).findFirst().orElse(null);
            if (folk.id.equals(Roster.CAPTAIN)) {
                continue;
            }
            if (own == null) {
                late.add(folk);
            } else if (folk == who) {
                return own;
            } else {
                left.remove(own);
            }
        }
        final int rank = late.indexOf(who);
        return rank < 0 || rank >= left.size() ? null : left.get(rank);
    }

    private static int homeless(TownData data) {
        return Math.max(0, data.folks.size() - 1 - beds(data).size());
    }

    /** The advancements of the town, for whoever is in the village: also for a player arriving after the works. */
    private static void milestones(ServerLevel level, TownData data) {
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !Invasion.inVillage(player)) {
                continue;
            }
            if (data.started) {
                earned(player, "adventure/town_captives");
            }
            for (String id : MARKED) {
                if (data.level(id) > 0) {
                    earned(player, "adventure/town_" + id);
                }
            }
            if (data.level(TownPlan.AIRSHIP) > 0 && TownPlan.ids().stream().allMatch(id -> data.level(id) > 0)) {
                earned(player, "adventure/town_rebuilt");
            }
        }
    }

    private static void earned(ServerPlayer player, String id) {
        if (!Milestones.has(player, id)) {
            Milestones.award(player, id);
        }
    }

    private static void arrivals(ServerLevel level, TownData data) {
        if (!data.started) {
            // Varga waits for someone to be there to welcome them
            if (level.players().stream().anyMatch(p -> !p.isSpectator() && p.position().distanceToSqr(RiftWorld.VILLAGE.getCenter()) < 90 * 90)) {
                data.started = true;
                data.reserve[Resource.FOOD.ordinal()] = WELCOME_FOOD;
                data.nextArrival = data.seconds + FIRST;
                welcome(level, data, Roster.CAPTAIN, Job.NONE);
            }
            return;
        }
        if (data.seconds < data.nextArrival) {
            return;
        }
        if (!data.open) {
            earned(level, data);
            return;
        }
        if (data.folk(Roster.LUMBER) == null) {
            welcome(level, data, Roster.LUMBER, Job.LUMBER);
            if (data.level("lumber") == 0) {
                open(data, "lumber", 1);
            }
        } else if (data.level("lumber") > 0 && data.folk(Roster.INN) == null) {
            welcome(level, data, Roster.INN, Job.BUILD);
        } else if (data.level("inn") > 0 && data.folk(Roster.GARDENS) == null) {
            welcome(level, data, Roster.GARDENS, Job.BUILD);
        } else if (data.folk(Roster.INN) != null && data.folk(Roster.COURIER) == null) {
            // the first harvests, the player brought them back themselves
            welcome(level, data, Roster.COURIER, vacancy(data, Job.COURIER));
        } else if (data.level("inn") > 0 && data.folks.size() - 1 < beds(data).size() && data.reserve[Resource.FOOD.ordinal()] > data.folks.size()) {
            Roster.ALL.stream().filter(p -> data.folk(p.id()) == null).findFirst().ifPresent(p -> welcome(level, data, p.id(), vacancy(data, p.gift())));
        } else {
            return;
        }
        data.nextArrival = data.seconds + NEXT;
    }

    /** The end-game quest: whoever was set free comes home, then the sailors nobody had locked up, as long as there is a bed and food. */
    private static void earned(ServerLevel level, TownData data) {
        for (String id : Roster.CAPTIVES) {
            final Roster.Person person = Roster.get(id);
            if (data.freed.contains(id) && data.folk(id) == null && person != null) {
                welcome(level, data, id, vacancy(data, person.gift()));
                if (id.equals(Roster.LUMBER) && data.level("lumber") == 0 && data.yard == null) {
                    open(data, "lumber", 1);
                }
                data.nextArrival = data.seconds + FREED_NEXT;
                return;
            }
        }
        if (data.level("inn") > 0 && data.folks.size() - 1 < beds(data).size() && data.reserve[Resource.FOOD.ordinal()] > data.folks.size()) {
            Roster.ALL.stream().filter(p -> !Roster.CAPTIVES.contains(p.id()) && data.folk(p.id()) == null).findFirst().ifPresent(p -> {
                welcome(level, data, p.id(), vacancy(data, p.gift()));
                data.nextArrival = data.seconds + NEXT;
            });
        }
    }

    private static void welcome(ServerLevel level, TownData data, String id, Job job) {
        final TownData.Folk folk = new TownData.Folk(id);
        folk.job = job;
        data.folks.add(folk);
        Residents.arriving(id);
        data.write("arrived_" + (Roster.chief(id) || id.equals(Roster.COURIER) ? id : "sailor"), "#resident.therift." + id);
        tell(level, id.equals(Roster.CAPTAIN) ? "town_arrival_varga" : "town_arrival", Component.translatable("resident.therift." + id));
        TheRift.LOGGER.info("Ville : {} arrive ({} habitants)", id, data.folks.size());
    }

    /** Couriers the Albatros houses: one in the ruin, two once repaired. */
    public static int couriers(int tier) {
        return Math.min(COURIERS, tier + 1);
    }

    /** Places of this trade, taken or not. */
    static int jobs(TownData data, Job job) {
        if (job == Job.COURIER) {
            return couriers(data.level(TownPlan.AIRSHIP));
        }
        if (job.quarter == null) {
            return 99;
        }
        final TownPlan.Level level = TownPlan.level(job.quarter, data.level(job.quarter));
        return level == null ? 0 : level.jobs();
    }

    private static long busy(TownData data, Job job) {
        return data.folks.stream().filter(f -> f.job == job).count();
    }

    private static Job vacancy(TownData data, Job wished) {
        if (busy(data, wished) < jobs(data, wished)) {
            return wished;
        }
        for (Job job : List.of(Job.GARDENS, Job.LUMBER, Job.INN, Job.COURIER, Job.WAREHOUSE)) {
            if (busy(data, job) < jobs(data, job)) {
                return job;
            }
        }
        return Job.BUILD;
    }

    // ------------------------------------------------------------------ requests

    private static void requests(ServerLevel level, TownData data) {
        if (data.request != null) {
            if (data.seconds > data.request.until()) {
                data.request = null;
                data.nextRequest = data.seconds + ASKS / 2;
            }
            return;
        }
        if (data.nextRequest == 0) {
            data.nextRequest = data.seconds + ASKS;
        }
        if (data.seconds < data.nextRequest || data.folks.size() < 3) {
            return;
        }
        final TownData.Folk folk = data.folks.get(1 + level.random.nextInt(data.folks.size() - 1));
        final Wish wish = WISHES.get(level.random.nextInt(WISHES.size()));
        data.request = new TownData.Request(folk.id, wish.item, wish.count, wish.reward, wish.paid, data.seconds + PATIENCE);
        data.write("asks", "#resident.therift." + folk.id, String.valueOf(wish.count), "#" + item(wish.item).getDescriptionId());
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, id));
    }

    /** True: the player had what was needed, and is paid. */
    static boolean give(ServerPlayer player, TownData data, TownData.Folk folk) {
        final TownData.Request request = data.request;
        if (request == null || !request.folk().equals(folk.id)) {
            return false;
        }
        final Item wanted = item(request.item());
        if (player.getInventory().countItem(wanted) < request.count()) {
            return false;
        }
        player.getInventory().clearOrCountMatchingItems(s -> s.is(wanted), request.count(), player.inventoryMenu.getCraftSlots());
        final ItemStack paid = new ItemStack(item(request.reward()), request.paid());
        if (!player.getInventory().add(paid)) {
            player.drop(paid, false);
        }
        data.request = null;
        data.nextRequest = data.seconds + ASKS;
        cheer(data, KINDNESS);
        Milestones.award(player, "adventure/town_favor");
        return true;
    }

    // ------------------------------------------------------------------ players' decisions

    /** Everyone deposits; spending and distributing the work follow the reserve setting. */
    static boolean manages(ServerPlayer player, TownData data) {
        return data.everyone || player.hasPermissions(2) || data.trusted.contains(player.getGameProfile().getName());
    }

    /** Why this construction cannot start (key without {@code town.therift.why.}), or {@code null}. */
    @Nullable
    static String refusal(ServerLevel level, TownData data, String quarter) {
        final int next = data.level(quarter) + 1;
        final TownPlan.Level goal = TownPlan.level(quarter, next);
        if (goal == null) {
            return "top";
        }
        if (data.yard != null) {
            return data.yard.quarter.equals(quarter) ? "running" : "busy";
        }
        // the other quarters have no chief: Varga takes care of them
        final String chief = switch (quarter) {
            case "lumber" -> Roster.LUMBER;
            case "inn" -> Roster.INN;
            case "gardens" -> Roster.GARDENS;
            default -> null;
        };
        if (!data.open && data.folk(Roster.keeper(quarter)) == null) {
            return "held_" + Roster.keeper(quarter);
        }
        if (chief != null && data.folk(chief) == null) {
            return "chief_" + quarter;
        }
        if (chief == null && data.level("inn") == 0) {
            return "inn_first";
        }
        if (Arrays.stream(goal.cost()).max().orElse(0) > capacity(data)) {
            // the hold of the Albatros cannot contain that much
            return "warehouse_first";
        }
        if (stopped(level, quarter)) {
            return "attacked";
        }
        for (Resource r : Resource.values()) {
            if (data.reserve[r.ordinal()] < goal.cost()[r.ordinal()]) {
                return "missing";
            }
        }
        return null;
    }

    static boolean start(ServerLevel level, TownData data, String quarter) {
        if (refusal(level, data, quarter) != null) {
            return false;
        }
        final int next = data.level(quarter) + 1;
        final TownPlan.Level goal = TownPlan.level(quarter, next);
        for (Resource r : Resource.values()) {
            data.reserve[r.ordinal()] -= goal.cost()[r.ordinal()];
        }
        open(data, quarter, next);
        return true;
    }

    private static void open(TownData data, String quarter, int number) {
        data.yard = new TownData.Yard(quarter, number);
        data.write("works", "#quarter.therift." + quarter);
    }

    static void assign(TownData data, String id, Job job) {
        final TownData.Folk folk = data.folk(id);
        if (folk != null && !id.equals(Roster.CAPTAIN) && folk.job != job && busy(data, job) < jobs(data, job)) {
            folk.job = job;
            data.setDirty();
        }
    }

    /** Each in the place where they are best; first enough to eat, then wood, and the rest to the constructions. */
    static void share(TownData data) {
        final List<TownData.Folk> free = new ArrayList<>(data.folks);
        free.removeIf(f -> f.id.equals(Roster.CAPTAIN));
        free.forEach(f -> f.job = Job.NONE);
        for (boolean gifted : new boolean[]{true, false}) {
            for (Job job : List.of(Job.INN, Job.GARDENS, Job.LUMBER, Job.COURIER, Job.WAREHOUSE)) {
                for (TownData.Folk folk : List.copyOf(free)) {
                    // at least one builder as soon as a construction is waiting
                    if (busy(data, job) < jobs(data, job) && (Roster.get(folk.id).gift() == job) == gifted && (gifted || data.yard == null || free.size() > 1)) {
                        folk.job = job;
                        free.remove(folk);
                    }
                }
            }
        }
        free.forEach(f -> f.job = Job.BUILD);
        data.setDirty();
    }

    /** Pays into the reserve what these items are worth; returns the total. */
    static double deposit(TownData data, Resource resource, ItemStack stack) {
        final double worth = resource.worth(stack);
        if (worth <= 0) {
            return 0;
        }
        final int count = (int) Math.min(stack.getCount(), Math.ceil((capacity(data) - data.reserve[resource.ordinal()]) / worth));
        if (count <= 0) {
            return 0;
        }
        stack.shrink(count);
        add(data, resource, worth * count);
        data.setDirty();
        return worth * count;
    }

    /** What the warehouse gives back for each resource. */
    public static Item good(Resource resource) {
        return switch (resource) {
            case WOOD -> item("rift_log");
            case STONE -> item("cobbled_riftstone");
            case FOOD -> item("shard_bread");
            case METAL -> net.minecraft.world.item.Items.IRON_INGOT;
            case CANVAS -> item("airship_canvas");
        };
    }

    /** Takes items back from the warehouse, never more than the bag holds; returns their number. */
    static int withdraw(ServerPlayer player, TownData data, Resource resource, int count) {
        final double worth = resource.worth(new ItemStack(good(resource)));
        final int taken = hand(player, resource, (int) Math.min(Math.clamp(count, 0, 64), Math.floor(data.reserve[resource.ordinal()] / worth + 1e-6)));
        data.reserve[resource.ordinal()] = Math.max(0, data.reserve[resource.ordinal()] - taken * worth);
        data.setDirty();
        return taken;
    }

    /** Puts these items in the bag, as long as there is room; returns their number. */
    private static int hand(ServerPlayer player, Resource resource, int left) {
        final ItemStack one = new ItemStack(good(resource));
        int taken = 0;
        while (left > 0) {
            final ItemStack stack = one.copyWithCount(Math.min(left, one.getMaxStackSize()));
            final int asked = stack.getCount();
            player.getInventory().add(stack);
            final int got = asked - stack.getCount();
            taken += got;
            left -= got;
            if (got < asked) {
                break;
            }
        }
        return taken;
    }

    // ------------------------------------------------------------------ miscellaneous

    static void heal(TownData data, TownData.Folk folk) {
        folk.healed = data.seconds + HEALING;
        data.write("wounded", "#resident.therift." + folk.id);
    }

    static void tell(ServerLevel level, String key, Object... args) {
        level.players().forEach(p -> NoticePayload.show(p, key, args));
    }
}

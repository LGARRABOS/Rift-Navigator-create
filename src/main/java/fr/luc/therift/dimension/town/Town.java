package fr.luc.therift.dimension.town;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.RiftPulse;
import fr.luc.therift.dimension.invasion.Invasion;
import fr.luc.therift.dimension.progress.Milestones;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.temple.Temple;
import fr.luc.therift.dimension.village.Quarter;
import fr.luc.therift.dimension.village.QuarterServices;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * La ville vivante (demande de Luc, 29 decembre 2026) : la forge rallumee, l'equipage disperse revient, releve les quartiers un par un, y travaille et
 * les defend. Ici : le temps, les ressources, le moral, les chantiers, les arrivees et ce que les joueurs peuvent decider. Les corps des habitants :
 * {@link Residents} ; les blocs : {@link Builder} ; les niveaux : {@link TownPlan}.
 */
public final class Town {
    /** Secondes de ville : premiere arrivee apres Varga, puis entre deux ; entre deux demandes, et patience d'un demandeur ; convalescence. */
    private static final int FIRST = 60, NEXT = 300, ASKS = 600, PATIENCE = 1500, HEALING = 780;
    /** Moral : par cycle, puis a chaque evenement. */
    private static final double COOKED = 3, BEDDED = 2, HUNGRY = -8, RESTLESS = -3, VICTORY = 10, DEFEAT = -20, FREED = 15, KINDNESS = 2;
    private static final double GIFTED = 1.2;
    /** Attaques plus fortes d'autant, par niveau de quartier rebati, sans depasser le quart. */
    private static final double DRAWN = 0.05, MOST_DRAWN = 0.25;
    /** Place pour chaque ressource tant que l'entrepot est en ruine : la cale du dirigeable. */
    private static final int HOLD = 150, WELCOME_FOOD = 24;
    /** Ce que chaque magasinier fait gagner a toutes les recoltes. */
    private static final double CARRIED = 0.1;
    /** Recoltes qui tiennent dans un quartier, par niveau ; ensuite le travail s'arrete. */
    private static final int[] HEAP = {0, 160};
    private static final int COURIERS = 2;
    /** Rouverts par les trois premiers chefs ; ensuite l'Albatros se repare tout seul. */
    /** Quartiers qui ont chacun leur progres ; la ville entiere a le sien. */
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
        // un jardinier ne pietine pas ses cultures
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.FarmlandTrampleEvent event) -> {
            if (event.getEntity() instanceof Resident) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> TownView.close(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            Residents.clear();
            Builder.clear();
            TownView.clear();
        });
    }

    // ------------------------------------------------------------------ lu ailleurs

    /** Des gens y vivent, et la ville peut deja etre attaquee : jamais avant l'ouverture des jardins (Luc, 29 decembre 2026). */
    public static boolean exposed(ServerLevel level, String quarter) {
        final TownData data = TownData.get(level);
        return data.level("gardens") > 0 && data.level(quarter) > 0;
    }

    /** Releve au moins une fois ; sinon ce n'est encore qu'une ruine. */
    public static boolean isRebuilt(ServerLevel level, String quarter) {
        return TownData.get(level).level(quarter) > 0;
    }

    /** Quartier que la ville peut relever, mais encore en ruine : son service n'existe pas (Luc, 31 decembre 2026). Les autres quartiers rendent toujours le leur. */
    public static boolean isShut(ServerLevel level, String quarter) {
        return TownPlan.ids().contains(quarter) && !isRebuilt(level, quarter);
    }

    /** La table de la ville, pour qui ne l'a encore jamais ouverte ; {@code null} : rien a y faire de nouveau. */
    @Nullable
    public static BlockPos invitation(ServerPlayer player) {
        final TownData data = TownData.get(player.serverLevel());
        return data.started && !data.read.containsKey(player.getUUID()) ? TownDesk.place(player.serverLevel()) : null;
    }

    /** Part de monstres en plus : une ville riche attire. */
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

    /** Les blocs de ce quartier tels que la ville les a rebatis. */
    public static void overlay(ServerLevel level, Quarter quarter, Map<BlockPos, BlockState> tiles) {
        Builder.overlay(level, TownData.get(level), quarter, tiles);
    }

    /** L'ile vient d'etre mise a jour ({@code /rift temple build}). */
    public static void again(ServerLevel level) {
        Builder.again(level, TownData.get(level));
    }

    /** Aventure remise a neuf : plus personne, et la ruine revient. */
    public static void reset(ServerLevel level) {
        Residents.dismiss();
        Builder.clear();
        TownDesk.remove(level);
        TownData.get(level).forget();
        Stock.clear(level);
    }

    // ------------------------------------------------------------------ le temps

    private static void tick(ServerLevel level) {
        final TownData data = TownData.get(level);
        if (level.players().isEmpty()) {
            return;
        }
        Builder.tick(level, data);
        if (level.getGameTime() % 10 == 4) {
            Stock.tick(level, data);
        }
        Residents.tick(level, data);
        if (level.getGameTime() % 100 == 3) {
            if (data.started) {
                TownDesk.keep(level);
            } else {
                TownDesk.remove(level);
            }
        }
        if (level.getGameTime() % 20 != 3 || !QuarterServices.built(level)) {
            return;
        }
        if (!Temple.isForgeLit(level)) {
            // la forge ne s'eteint jamais en jeu : le temple a ete remis a neuf (commande ou hub de test), la ville renait donc avec elle
            if (data.started || data.seconds > 0) {
                Invasion.reset(level);
            }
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
        airship(level, data);
        TownView.refresh(level, data);
    }

    /** Le dirigeable suit la ville : en ruine, puis repare quand les trois premiers quartiers sont rebatis. */
    static int tier(TownData data) {
        return data.started && FIRST_QUARTERS.stream().allMatch(id -> data.level(id) > 0) ? 1 : 0;
    }

    private static void airship(ServerLevel level, TownData data) {
        final TownData.Site ship = data.site(TownPlan.AIRSHIP);
        final int tier = Math.min(tier(data), TownPlan.top(TownPlan.AIRSHIP)), was = ship.level;
        if (tier == was) {
            return;
        }
        ship.level = tier;
        data.setDirty();
        if (tier > was) {
            data.write("airship_" + tier);
            tell(level, "town_airship_" + tier);
        }
    }

    /** Travail d'une seconde : production et chantier. */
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

    /** Secondes de chantier faites en une seconde : il avance un peu tout seul, et bien plus vite avec des batisseurs. */
    static double speed(TownData data, java.util.function.Predicate<TownData.Folk> working) {
        double speed = 1;
        for (TownData.Folk folk : data.folks) {
            if (folk.job == Job.BUILD && working.test(folk)) {
                speed += pace(data) * gift(folk) * 1.5;
            }
        }
        return speed;
    }

    /** Ce que la reserve gagne en un cycle, repas deduits. */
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

    /** Un quartier attaque ou pris n'avance plus ; une place genee non plus. */
    static boolean stopped(ServerLevel level, String quarter) {
        final Quarter target = Invasion.target();
        return !Invasion.isFree(level, quarter) || target != null && target.id().equals(quarter) || Builder.obstacle(quarter) != null;
    }

    private static void finish(ServerLevel level, TownData data, TownData.Yard yard) {
        data.yard = null;
        data.site(yard.quarter).level = yard.level;
        {
            // le chef qui attendait son quartier s'y met tout de suite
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

    /** Une fois par cycle : chacun mange une part, et le moral suit. */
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

    /** Le moral fait la vitesse du travail : 0,7 a 1,3 ; affames, moitie moins. */
    static double pace(TownData data) {
        return (0.7 + 0.6 * data.morale / 100) * (data.shortage ? 0.5 : 1);
    }

    private static double gift(TownData.Folk folk) {
        final Roster.Person person = Roster.get(folk.id);
        return person != null && person.gift() == folk.job ? GIFTED : 1;
    }

    /** Les magasiniers rentrent les recoltes : rien ne se perd en route. */
    private static double carried(TownData data, java.util.function.Predicate<TownData.Folk> working) {
        return 1 + CARRIED * data.folks.stream().filter(f -> f.job == Job.WAREHOUSE && working.test(f)).mapToDouble(Town::gift).sum();
    }

    /** Place pour chaque ressource. */
    static int capacity(TownData data) {
        final TownPlan.Level level = TownPlan.level(WAREHOUSE, data.level(WAREHOUSE));
        return level == null ? HOLD : level.store();
    }

    static void add(TownData data, Resource resource, double amount) {
        // ce qui depassait deja n'est jamais jete
        final double had = data.reserve[resource.ordinal()];
        data.reserve[resource.ordinal()] = Math.max(had, Math.min(capacity(data), had + amount));
    }

    /** Ce qui est produit reste dans son quartier, jusqu'a ce qu'un joueur ou le coursier le rapporte. */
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

    /** Place pour chaque ressource qui attend dans ce quartier. */
    static int heap(TownData data, String quarter) {
        return HEAP[Math.min(HEAP.length - 1, data.level(quarter))];
    }

    /** Un joueur prend ce qui attend dans un quartier, autant que son sac en tient. */
    static void collect(ServerPlayer player, String quarter) {
        final ServerLevel level = player.serverLevel();
        if (!Invasion.isFree(level, quarter)) {
            NoticePayload.show(player, "quarter_taken", Component.translatable("quarter.therift." + quarter));
            return;
        }
        final TownData data = TownData.get(level);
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

    // ------------------------------------------------------------------ les gens

    /** Lits de la ville ; Varga garde le sien dans le dirigeable. */
    static List<TownPlan.Bed> beds(TownData data) {
        final List<TownPlan.Bed> out = new ArrayList<>();
        // les premiers arrives ont leur cabine, ou une couchette du refuge
        final List<TownPlan.Bed> aboard = aboard(data);
        if (!aboard.isEmpty()) {
            out.addAll(aboard.subList(0, aboard.size() - 1));
        }
        for (String id : TownPlan.ids()) {
            final TownPlan.Level level = TownPlan.level(id, data.level(id));
            // ceux de la chapelle restent libres pour les blesses
            if (level != null && !id.equals(CARE)) {
                out.addAll(level.beds());
            }
        }
        return out;
    }

    /** Lits du dirigeable : les couchettes du refuge, puis les cabines ; le dernier est celui de Varga. */
    private static List<TownPlan.Bed> aboard(TownData data) {
        final TownPlan.Hall hall = TownPlan.hall(data.site(TownPlan.AIRSHIP).shown);
        return hall == null ? TownPlan.refuge() : hall.beds();
    }

    /** Son lit : au centre de soins s'il est blesse, dans son quartier s'il y en a un, sinon le premier qui reste, dans l'ordre d'arrivee ; {@code null} : il dort par terre au refuge. */
    @Nullable
    static TownPlan.Bed bed(TownData data, TownData.Folk who) {
        if (who.healed > data.seconds) {
            // les blesses sont soignes a la chapelle (Luc, 31 decembre 2026)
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

    /** Les progres de la ville, a qui est au village : aussi a un joueur arrive apres les travaux. */
    private static void milestones(ServerLevel level, TownData data) {
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !Invasion.inVillage(player)) {
                continue;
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
            // Varga attend que quelqu'un soit la pour l'accueillir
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
        if (data.folk(Roster.LUMBER) == null) {
            welcome(level, data, Roster.LUMBER, Job.LUMBER);
            open(data, "lumber", 1);
        } else if (data.level("lumber") > 0 && data.folk(Roster.INN) == null) {
            welcome(level, data, Roster.INN, Job.BUILD);
        } else if (data.level("inn") > 0 && data.folk(Roster.GARDENS) == null) {
            welcome(level, data, Roster.GARDENS, Job.BUILD);
        } else if (data.folk(Roster.INN) != null && data.folk(Roster.COURIER) == null) {
            // les premieres recoltes, le joueur les a rapportees lui-meme
            welcome(level, data, Roster.COURIER, vacancy(data, Job.COURIER));
        } else if (data.level("inn") > 0 && data.folks.size() - 1 < beds(data).size() && data.reserve[Resource.FOOD.ordinal()] > data.folks.size()) {
            Roster.ALL.stream().filter(p -> data.folk(p.id()) == null).findFirst().ifPresent(p -> welcome(level, data, p.id(), vacancy(data, p.gift())));
        } else {
            return;
        }
        data.nextArrival = data.seconds + NEXT;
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

    /** Coursiers que l'Albatros loge : un dans la ruine, deux une fois repare. */
    public static int couriers(int tier) {
        return Math.min(COURIERS, tier + 1);
    }

    /** Places de ce metier, prises ou non. */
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

    // ------------------------------------------------------------------ demandes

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

    /** Vrai : le joueur avait de quoi, et il est paye. */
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

    // ------------------------------------------------------------------ decisions des joueurs

    /** Tout le monde depose ; depenser et repartir le travail suit le reglage de la reserve. */
    static boolean manages(ServerPlayer player, TownData data) {
        return data.everyone || player.hasPermissions(2) || data.trusted.contains(player.getGameProfile().getName());
    }

    /** Pourquoi ce chantier ne peut pas commencer (cle sans {@code town.therift.why.}), ou {@code null}. */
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
        // les autres quartiers n'ont pas de chef : Varga s'en charge
        final String chief = switch (quarter) {
            case "lumber" -> Roster.LUMBER;
            case "inn" -> Roster.INN;
            case "gardens" -> Roster.GARDENS;
            default -> null;
        };
        if (chief != null && data.folk(chief) == null) {
            return "chief_" + quarter;
        }
        if (chief == null && data.level("inn") == 0) {
            return "inn_first";
        }
        if (Arrays.stream(goal.cost()).max().orElse(0) > capacity(data)) {
            // la cale de l'Albatros ne peut pas en contenir autant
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

    /** Chacun a la place ou il est le meilleur ; d'abord de quoi manger, puis le bois, et le reste aux chantiers. */
    static void share(TownData data) {
        final List<TownData.Folk> free = new ArrayList<>(data.folks);
        free.removeIf(f -> f.id.equals(Roster.CAPTAIN));
        free.forEach(f -> f.job = Job.NONE);
        for (boolean gifted : new boolean[]{true, false}) {
            for (Job job : List.of(Job.INN, Job.GARDENS, Job.LUMBER, Job.COURIER, Job.WAREHOUSE)) {
                for (TownData.Folk folk : List.copyOf(free)) {
                    // un batisseur au moins des qu'un chantier attend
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

    /** Verse a la reserve ce que valent ces objets ; rend le total. */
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

    /** Ce que l'entrepot rend pour chaque ressource. */
    public static Item good(Resource resource) {
        return switch (resource) {
            case WOOD -> item("rift_log");
            case STONE -> item("cobbled_riftstone");
            case FOOD -> item("shard_bread");
            case METAL -> net.minecraft.world.item.Items.IRON_INGOT;
            case CANVAS -> item("airship_canvas");
        };
    }

    /** Reprend des objets a l'entrepot, jamais plus que le sac n'en prend ; rend leur nombre. */
    static int withdraw(ServerPlayer player, TownData data, Resource resource, int count) {
        final double worth = resource.worth(new ItemStack(good(resource)));
        final int taken = hand(player, resource, (int) Math.min(Math.clamp(count, 0, 64), Math.floor(data.reserve[resource.ordinal()] / worth + 1e-6)));
        data.reserve[resource.ordinal()] = Math.max(0, data.reserve[resource.ordinal()] - taken * worth);
        data.setDirty();
        return taken;
    }

    /** Met ces objets dans le sac, tant qu'il y a de la place ; rend leur nombre. */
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

    // ------------------------------------------------------------------ divers

    static void heal(TownData data, TownData.Folk folk) {
        folk.healed = data.seconds + HEALING;
        data.write("wounded", "#resident.therift." + folk.id);
    }

    static void tell(ServerLevel level, String key, Object... args) {
        level.players().forEach(p -> NoticePayload.show(p, key, args));
    }
}

package team.useless.therift.dimension.town;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import net.minecraft.core.BlockPos;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Everything the world remembers of the town. Time is counted in town seconds: it is paused when nobody is in The Rift. */
final class TownData extends SavedData {
    private static final String FILE = "therift_town";
    private static final int PAGES = 40;
    /** Version of the town drawings: what a world has rebuilt from older ones first becomes today's ruin again ({@link Builder}, {@code tools/village/anciens.js}). */
    static final int PLAN = 3;

    /** A resident. */
    static final class Folk {
        final String id;
        Job job = Job.NONE;
        /** Town second when they will have recovered from their wound. */
        long healed;
        /** Players to whom they have already introduced themselves. */
        final Set<UUID> met = new HashSet<>();
        /** Courier: quarter where they fetch the harvests, what they carry, and seconds of walking since they left. */
        @Nullable
        String from;
        final double[] load = new double[Resource.values().length];
        int walked;

        Folk(String id) {
            this.id = id;
        }
    }

    /**
     * A quarter: its level, and where its blocks stand in the world (the construction places them little by little, and only near a
     * player).
     */
    static final class Site {
        int level;
        /** Level whose blocks are all placed, and number of changes already made towards the next. */
        int shown, step;
        boolean scaffold;
        /** Rebuilt from older plans: its blocks first go back to today's ruin (Builder.correct). */
        boolean old;
        /**
         * Raised again without asking for anything after this return to ruin: a taken cell is left, nothing waits for
         * it.
         */
        boolean back;
    }

    /** @param paid resources already taken from the reserve */
    static final class Yard {
        final String quarter;
        final int level;
        double done;

        Yard(String quarter, int level) {
            this.quarter = quarter;
            this.level = level;
        }
    }

    /** @param args texts, or translation keys preceded by {@code #} */
    record Page(int number, long time, String key, List<String> args) {
    }

    record Request(String folk, String item, int count, String reward, int paid, long until) {
    }

    long seconds, cycle = Long.MIN_VALUE, nextArrival, nextRequest;
    final double[] reserve = new double[Resource.values().length];
    /** Harvests waiting in their quarter to be brought back. */
    final Map<String, double[]> piles = new HashMap<>();
    double morale = 50;
    boolean started, shortage;
    /** Turned on by an operator ({@code /rift town open}). Without it the town sleeps: everything is kept, nothing moves. */
    boolean open;
    /** Crew members the players set free ({@link Captives}). */
    final Set<String> freed = new LinkedHashSet<>();
    /** Middle of the floor of the sky cage once it hangs there ({@link SkyCage}); kept by {@link #forget}, the blocks stay. */
    @Nullable
    BlockPos cage;
    int plan = PLAN;
    final Map<String, Site> sites = new HashMap<>();
    final List<Folk> folks = new ArrayList<>();
    @Nullable
    Yard yard;
    @Nullable
    Request request;
    final List<Page> journal = new ArrayList<>();
    int pages;
    /** Last page read per player. */
    final Map<UUID, Integer> read = new HashMap<>();
    /** Reserve and constructions open to all, otherwise to this list and to operators. */
    boolean everyone = true;
    final Set<String> trusted = new LinkedHashSet<>();

    static TownData get(ServerLevel rift) {
        return rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(TownData::new, TownData::load, null), FILE);
    }

    /** The town is an end-game quest (the team, 1 January 2027): it sleeps until the captain is set free, or an operator opens it. */
    boolean isAwake() {
        return Town.isOn() && (open || freed.contains(Roster.CAPTAIN));
    }

    Site site(String id) {
        return sites.computeIfAbsent(id, key -> new Site());
    }

    int level(String id) {
        final Site site = sites.get(id);
        return site == null || !Town.isOn() ? 0 : site.level;
    }

    double[] pile(String id) {
        return piles.computeIfAbsent(id, key -> new double[Resource.values().length]);
    }

    @Nullable
    Folk folk(String id) {
        return folks.stream().filter(f -> f.id.equals(id)).findFirst().orElse(null);
    }

    void write(String key, String... args) {
        journal.add(new Page(++pages, seconds, key, List.of(args)));
        if (journal.size() > PAGES) {
            journal.removeFirst();
        }
        setDirty();
    }

    void forget() {
        seconds = nextArrival = nextRequest = 0;
        cycle = Long.MIN_VALUE;
        java.util.Arrays.fill(reserve, 0);
        piles.clear();
        morale = 50;
        started = shortage = false;
        sites.values().forEach(site -> site.level = 0);
        folks.clear();
        freed.clear();
        yard = null;
        request = null;
        journal.clear();
        pages = 0;
        read.clear();
        setDirty();
    }

    private static TownData load(CompoundTag tag, HolderLookup.Provider registries) {
        final TownData data = new TownData();
        data.seconds = tag.getLong("seconds");
        data.cycle = tag.getLong("cycle");
        data.nextArrival = tag.getLong("next_arrival");
        data.nextRequest = tag.getLong("next_request");
        data.morale = tag.getDouble("morale");
        data.started = tag.getBoolean("started");
        data.shortage = tag.getBoolean("shortage");
        data.open = tag.getBoolean("open");
        net.minecraft.nbt.NbtUtils.readBlockPos(tag, "cage").ifPresent(pos -> data.cage = pos);
        tag.getList("freed", Tag.TAG_STRING).forEach(id -> data.freed.add(id.getAsString()));
        amounts(tag.getCompound("reserve"), data.reserve);
        final CompoundTag piles = tag.getCompound("piles");
        piles.getAllKeys().forEach(id -> amounts(piles.getCompound(id), data.pile(id)));
        final CompoundTag sites = tag.getCompound("sites");
        for (String id : sites.getAllKeys()) {
            final CompoundTag one = sites.getCompound(id);
            final Site site = data.site(id);
            site.level = one.getInt("level");
            site.shown = one.getInt("shown");
            site.step = one.getInt("step");
            site.scaffold = one.getBoolean("scaffold");
            site.back = one.getBoolean("back");
            site.old = one.getBoolean("old") || tag.getInt("plan") < PLAN && (site.shown > 0 || site.step > 0 || site.scaffold);
        }
        for (Tag t : tag.getList("folks", Tag.TAG_COMPOUND)) {
            final CompoundTag one = (CompoundTag) t;
            final Folk folk = new Folk(one.getString("id"));
            if (Roster.get(folk.id) == null) {
                continue;
            }
            for (Job job : Job.values()) {
                folk.job = job.id().equals(one.getString("job")) ? job : folk.job;
            }
            folk.healed = one.getLong("healed");
            one.getList("met", Tag.TAG_STRING).forEach(id -> folk.met.add(UUID.fromString(id.getAsString())));
            folk.from = one.contains("from") ? one.getString("from") : null;
            amounts(one.getCompound("load"), folk.load);
            if (!tag.contains("piles") && folk.id.equals(Roster.COURIER)) {
                // arrived before their trade existed
                folk.job = Job.COURIER;
            }
            data.folks.add(folk);
        }
        if (tag.contains("yard")) {
            final CompoundTag one = tag.getCompound("yard");
            data.yard = new Yard(one.getString("quarter"), one.getInt("level"));
            data.yard.done = one.getDouble("done");
        }
        if (tag.contains("request")) {
            final CompoundTag one = tag.getCompound("request");
            data.request = new Request(one.getString("folk"), one.getString("item"), one.getInt("count"), one.getString("reward"), one.getInt("paid"), one.getLong("until"));
        }
        for (Tag t : tag.getList("journal", Tag.TAG_COMPOUND)) {
            final CompoundTag one = (CompoundTag) t;
            data.journal.add(new Page(one.getInt("number"), one.getLong("time"), one.getString("key"), one.getList("args", Tag.TAG_STRING).stream().map(Tag::getAsString).toList()));
        }
        data.plan = tag.getInt("plan");
        data.pages = tag.getInt("pages");
        if (data.plan < PLAN) {
            // before: two levels per quarter and three stages for the airship
            data.sites.values().forEach(site -> site.level = Math.min(1, site.level));
            if (data.yard != null && data.level(data.yard.quarter) > 0) {
                data.yard = null;
            }
            data.plan = PLAN;
        }
        final CompoundTag read = tag.getCompound("read");
        read.getAllKeys().forEach(id -> data.read.put(UUID.fromString(id), read.getInt(id)));
        data.everyone = !tag.contains("everyone") || tag.getBoolean("everyone");
        tag.getList("trusted", Tag.TAG_STRING).forEach(name -> data.trusted.add(name.getAsString()));
        return data;
    }

    private static void amounts(CompoundTag tag, double[] into) {
        for (Resource r : Resource.values()) {
            into[r.ordinal()] = tag.getDouble(r.id());
        }
    }

    private static CompoundTag amounts(double[] from) {
        final CompoundTag out = new CompoundTag();
        for (Resource r : Resource.values()) {
            out.putDouble(r.id(), from[r.ordinal()]);
        }
        return out;
    }

    private static ListTag strings(java.util.Collection<String> values) {
        final ListTag out = new ListTag();
        values.forEach(v -> out.add(StringTag.valueOf(v)));
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("seconds", seconds);
        tag.putLong("cycle", cycle);
        tag.putLong("next_arrival", nextArrival);
        tag.putLong("next_request", nextRequest);
        tag.putDouble("morale", morale);
        tag.putBoolean("started", started);
        tag.putBoolean("shortage", shortage);
        tag.putBoolean("open", open);
        tag.put("freed", strings(freed));
        if (cage != null) {
            tag.put("cage", net.minecraft.nbt.NbtUtils.writeBlockPos(cage));
        }
        tag.put("reserve", amounts(reserve));
        final CompoundTag heaps = new CompoundTag();
        piles.forEach((id, pile) -> heaps.put(id, amounts(pile)));
        tag.put("piles", heaps);
        final CompoundTag places = new CompoundTag();
        sites.forEach((id, site) -> {
            final CompoundTag one = new CompoundTag();
            one.putInt("level", site.level);
            one.putInt("shown", site.shown);
            one.putInt("step", site.step);
            one.putBoolean("scaffold", site.scaffold);
            one.putBoolean("old", site.old);
            one.putBoolean("back", site.back);
            places.put(id, one);
        });
        tag.put("sites", places);
        final ListTag people = new ListTag();
        for (Folk folk : folks) {
            final CompoundTag one = new CompoundTag();
            one.putString("id", folk.id);
            one.putString("job", folk.job.id());
            one.putLong("healed", folk.healed);
            one.put("met", strings(folk.met.stream().map(UUID::toString).toList()));
            one.put("load", amounts(folk.load));
            if (folk.from != null) {
                one.putString("from", folk.from);
            }
            people.add(one);
        }
        tag.put("folks", people);
        if (yard != null) {
            final CompoundTag one = new CompoundTag();
            one.putString("quarter", yard.quarter);
            one.putInt("level", yard.level);
            one.putDouble("done", yard.done);
            tag.put("yard", one);
        }
        if (request != null) {
            final CompoundTag one = new CompoundTag();
            one.putString("folk", request.folk);
            one.putString("item", request.item);
            one.putInt("count", request.count);
            one.putString("reward", request.reward);
            one.putInt("paid", request.paid);
            one.putLong("until", request.until);
            tag.put("request", one);
        }
        final ListTag book = new ListTag();
        for (Page page : journal) {
            final CompoundTag one = new CompoundTag();
            one.putInt("number", page.number);
            one.putLong("time", page.time);
            one.putString("key", page.key);
            one.put("args", strings(page.args));
            book.add(one);
        }
        tag.put("journal", book);
        tag.putInt("pages", pages);
        tag.putInt("plan", plan);
        final CompoundTag seen = new CompoundTag();
        read.forEach((id, page) -> seen.putInt(id.toString(), page));
        tag.put("read", seen);
        tag.putBoolean("everyone", everyone);
        tag.put("trusted", strings(trusted));
        return tag;
    }
}

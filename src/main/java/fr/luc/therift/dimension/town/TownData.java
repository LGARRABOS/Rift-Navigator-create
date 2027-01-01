package fr.luc.therift.dimension.town;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Tout ce que le monde retient de la ville. Le temps se compte en secondes de ville : elle est en pause quand personne n'est dans The Rift. */
final class TownData extends SavedData {
    private static final String FILE = "therift_town";
    private static final int PAGES = 40;
    /** Version des dessins de la ville : ce qu'un monde a rebati d'apres de plus anciens redevient d'abord la ruine d'aujourd'hui ({@link Builder}, {@code tools/village/anciens.js}). */
    static final int PLAN = 2;

    /** Un habitant. */
    static final class Folk {
        final String id;
        Job job = Job.NONE;
        /** Seconde de ville ou il sera remis de sa blessure. */
        long healed;
        /** Joueurs auxquels il s'est deja presente. */
        final Set<UUID> met = new HashSet<>();
        /** Coursier : quartier ou il va chercher les recoltes, ce qu'il porte, et secondes de marche depuis qu'il est parti. */
        @Nullable
        String from;
        final double[] load = new double[Resource.values().length];
        int walked;

        Folk(String id) {
            this.id = id;
        }
    }

    /** Un quartier : son niveau, et ou en sont ses blocs dans le monde (le chantier les pose peu a peu, et seulement pres d'un joueur). */
    static final class Site {
        int level;
        /** Niveau dont tous les blocs sont poses, et nombre de changements deja faits vers le suivant. */
        int shown, step;
        boolean scaffold;
        /** Rebati d'apres d'anciens plans : ses blocs repassent d'abord a la ruine d'aujourd'hui (Builder.correct). */
        boolean old;
        /** Remonte sans rien demander apres ce retour a la ruine : une case prise est laissee, rien ne l'attend. */
        boolean back;
    }

    /** @param paid ressources deja prises dans la reserve */
    static final class Yard {
        final String quarter;
        final int level;
        double done;

        Yard(String quarter, int level) {
            this.quarter = quarter;
            this.level = level;
        }
    }

    /** @param args textes, ou cles de traduction precedees de {@code #} */
    record Page(int number, long time, String key, List<String> args) {
    }

    record Request(String folk, String item, int count, String reward, int paid, long until) {
    }

    long seconds, cycle = Long.MIN_VALUE, nextArrival, nextRequest;
    final double[] reserve = new double[Resource.values().length];
    /** Recoltes qui attendent dans leur quartier qu'on les rapporte. */
    final Map<String, double[]> piles = new HashMap<>();
    double morale = 50;
    boolean started, shortage;
    int plan = PLAN;
    final Map<String, Site> sites = new HashMap<>();
    final List<Folk> folks = new ArrayList<>();
    @Nullable
    Yard yard;
    @Nullable
    Request request;
    final List<Page> journal = new ArrayList<>();
    int pages;
    /** Derniere page lue par joueur. */
    final Map<UUID, Integer> read = new HashMap<>();
    /** Reserve et chantiers ouverts a tous, sinon a cette liste et aux operateurs. */
    boolean everyone = true;
    final Set<String> trusted = new LinkedHashSet<>();

    static TownData get(ServerLevel rift) {
        return rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(TownData::new, TownData::load, null), FILE);
    }

    Site site(String id) {
        return sites.computeIfAbsent(id, key -> new Site());
    }

    int level(String id) {
        final Site site = sites.get(id);
        return site == null ? 0 : site.level;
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
                // arrive avant que son metier existe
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
            // avant : deux niveaux par quartier et trois paliers au dirigeable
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

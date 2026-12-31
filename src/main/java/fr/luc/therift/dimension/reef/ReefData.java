package fr.luc.therift.dimension.reef;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Avancement de chaque donjon des recifs ({@code therift_reef_dungeons}, dans le dossier de The Rift), par tronçon central. */
public final class ReefData extends SavedData {
    public static final class State {
        /** Grandes vannes fermees, salles d'apprentissage reussies, sceaux sonnes : un bit par aile. */
        public int valves, lessons, seals;
        /** Rideaux de la salle des canaux encore ouverts, roues lancees. */
        public int curtains = 7, wheels = 3;
        /** Hauteur de l'eau du lac, un bloc a la fois. */
        public int water = ReefDungeon.WATER[0];
        /** Ecluse des jardins : hauteur d'eau de chaque bassin, enigme reussie, blocs d'eau deja montes dans le conduit. */
        public final int[] basins = new int[3];
        /** Statues de la salle des canaux (case du damier). */
        public final int[] stones = ReefStones.FIRST.clone();
        /** Zone des roues ({@link ReefMill}) : roue sur chaque axe, roues gagnees, places des jarres, sens des ponts, eau des bassins, balance reussie. */
        public final int[] axles = new int[5], jugs = {0, 1, 2}, tubs = new int[2];
        public int gears, arms;
        public boolean scale;
        public boolean well;
        public int lift;
        /** Blocs dont chaque chute s'est deja retiree : une vanne fermee la referme peu a peu, pendant que le lac descend. */
        public final int[] fade = new int[5];
        /** Premier Ermite vaincu, dalle du temple ouverte, second Ermite vaincu. */
        public boolean defeated, slab, deepDefeated;
        /** La grille de la salle noyee est levee. */
        public boolean dive;
        /** Morceaux de cloche remontes au clocher (un bit par etage du temple) ; la cloche a sonne, la porte du fond s'ouvre. */
        public int temple;
        public boolean rung;
        /** Heure du monde a laquelle les coquillages du jardin de nacre se rouvrent. */
        public long shellsAt;
        /** Creatures du plan deja posees (positions locales), et derniere heure ou un joueur etait a cote. */
        public final Map<Long, Long> spawned = new HashMap<>();

        /** Le fond du lac est a sec. */
        public boolean drained() {
            return valves == 15 && (defeated || water <= ReefDungeon.FLOOR);
        }

        /** La porte du fond : le lac vide, et la cloche du temple sonnee. */
        public boolean open() {
            return drained() && (rung || defeated);
        }
    }

    private final Map<Long, State> dungeons = new HashMap<>();

    public static ReefData get(ServerLevel rift) {
        return rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(ReefData::new, ReefData::load, null), "therift_reef_dungeons");
    }

    public State of(ReefSite site) {
        return dungeons.computeIfAbsent(site.chunk().toLong(), k -> new State());
    }

    void reset(ReefSite site) {
        dungeons.remove(site.chunk().toLong());
        setDirty();
    }

    private static ReefData load(CompoundTag tag, HolderLookup.Provider registries) {
        final ReefData data = new ReefData();
        for (String key : tag.getAllKeys()) {
            final CompoundTag one = tag.getCompound(key);
            final State s = new State();
            s.valves = one.getInt("valves");
            s.lessons = one.getInt("lessons");
            s.seals = one.getInt("seals");
            s.curtains = one.getInt("curtains");
            s.wheels = one.getInt("wheels");
            s.water = one.getInt("water");
            s.well = one.getBoolean("well");
            s.lift = one.getInt("lift");
            if (s.wheels != 7) {
                s.wheels = 3;
            }
            if (one.contains("stones")) {
                read(one, "stones", s.stones);
                read(one, "axles", s.axles);
                read(one, "jugs", s.jugs);
                read(one, "tubs", s.tubs);
                s.gears = one.getInt("gears");
                s.arms = one.getInt("arms");
                s.scale = one.getBoolean("scale");
            } else if (s.curtains != 0) {
                s.curtains = 7; // enigme d'avant les statues, commencee
            }
            final int[] basins = one.getIntArray("basins");
            System.arraycopy(basins, 0, s.basins, 0, Math.min(basins.length, 3));
            final int[] fade = one.getIntArray("fade");
            System.arraycopy(fade, 0, s.fade, 0, Math.min(fade.length, s.fade.length));
            s.defeated = one.getBoolean("defeated");
            s.dive = one.getBoolean("dive");
            s.temple = one.getInt("temple");
            s.rung = one.getBoolean("rung");
            s.slab = one.getBoolean("slab");
            s.deepDefeated = one.getBoolean("deep_defeated");
            s.shellsAt = one.getLong("shells_at");
            final long[] spawned = one.getLongArray("spawned"), seen = one.getLongArray("spawned_seen");
            for (int i = 0; i < spawned.length; i++) {
                s.spawned.put(spawned[i], i < seen.length ? seen[i] : 0L);
            }
            data.dungeons.put(Long.parseLong(key), s);
        }
        return data;
    }

    private static void read(CompoundTag tag, String name, int[] into) {
        final int[] all = tag.getIntArray(name);
        System.arraycopy(all, 0, into, 0, Math.min(all.length, into.length));
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        dungeons.forEach((key, s) -> {
            final CompoundTag one = new CompoundTag();
            one.putInt("valves", s.valves);
            one.putInt("lessons", s.lessons);
            one.putInt("seals", s.seals);
            one.putInt("curtains", s.curtains);
            one.putInt("wheels", s.wheels);
            one.putInt("water", s.water);
            one.putBoolean("well", s.well);
            one.putInt("lift", s.lift);
            one.putIntArray("basins", s.basins.clone());
            one.putIntArray("stones", s.stones.clone());
            one.putIntArray("axles", s.axles.clone());
            one.putIntArray("jugs", s.jugs.clone());
            one.putIntArray("tubs", s.tubs.clone());
            one.putInt("gears", s.gears);
            one.putInt("arms", s.arms);
            one.putBoolean("scale", s.scale);
            one.putIntArray("fade", s.fade.clone());
            one.putBoolean("defeated", s.defeated);
            one.putBoolean("dive", s.dive);
            one.putInt("temple", s.temple);
            one.putBoolean("rung", s.rung);
            one.putBoolean("slab", s.slab);
            one.putBoolean("deep_defeated", s.deepDefeated);
            one.putLong("shells_at", s.shellsAt);
            one.putLongArray("spawned", s.spawned.keySet().stream().mapToLong(Long::longValue).toArray());
            one.putLongArray("spawned_seen", s.spawned.values().stream().mapToLong(Long::longValue).toArray());
            tag.put(Long.toString(key), one);
        });
        return tag;
    }
}

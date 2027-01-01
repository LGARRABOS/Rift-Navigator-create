package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.dungeon.Renewal;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Progress of each reef dungeon ({@code therift_reef_dungeons}, in The Rift's folder), by central chunk. */
public final class ReefData extends SavedData {
    public static final class State {
        /** Great valves closed, lesson rooms passed, seals rung: one bit per wing. */
        public int valves, lessons, seals;
        /** Curtains of the canal room still open, wheels started. */
        public int curtains = 7, wheels = 3;
        /** Height of the lake's water, one block at a time. */
        public int water = ReefDungeon.WATER[0];
        /**
         * Lock of the gardens: water height of each basin, puzzle solved, blocks of water already risen in the conduit.
         */
        public final int[] basins = new int[3];
        /** Statues of the canal room (cell of the checkerboard). */
        public final int[] stones = ReefStones.FIRST.clone();
        /** Wheel zone ({@link ReefMill}): pedestals with a jar, jars brought back, direction of the bridges. */
        public int jars, taken, arms = ReefMill.FIRST;
        public boolean well;
        public int lift;
        /**
         * Blocks by which each waterfall has already receded: a closed valve shuts it little by little, while the lake
         * goes down.
         */
        public final int[] fade = new int[5];
        /** First Hermit beaten, temple slab open, second Hermit beaten. */
        public boolean defeated, slab, deepDefeated;
        /** Trap rooms already beaten ({@link ReefTraps}). */
        public int traps;
        /** The grate of the drowned room is raised. */
        public boolean dive;
        /** Temple of the lake ({@link ReefTemple}): floors whose gears are linked, cogwheels placed on each, kills since the last one dropped. */
        public int floors, luck;
        public final int[] cogs = new int[4];
        /** Highest layer of water in the arena, empty only once the great wheel has turned; -1, not filled yet. */
        public int arena = -1;
        /** World time at which the shells of the pearl garden open again. */
        public long shellsAt;
        /** Creatures of the plan already placed (local positions), and last time a player was nearby. */
        public final Map<Long, Long> spawned = new HashMap<>();

        public Renewal renewal = new Renewal();

        /** The bottom of the lake is dry. */
        public boolean drained() {
            return valves == 15 && (defeated || water <= ReefDungeon.FLOOR);
        }

        /** The back door: the lake empty, the four floors linked and the arena drained. */
        public boolean open() {
            return drained() && (floors == 15 && arena == 0 || defeated);
        }
    }

    private final Map<Long, State> dungeons = new HashMap<>();

    public static ReefData get(ServerLevel rift) {
        return rift.getDataStorage().computeIfAbsent(new SavedData.Factory<>(ReefData::new, ReefData::load, null), "therift_reef_dungeons");
    }

    public State of(ReefSite site) {
        return dungeons.computeIfAbsent(site.chunk().toLong(), k -> new State());
    }

    /** Central chunks of the dungeons that have some progress. */
    public java.util.List<net.minecraft.world.level.ChunkPos> known() {
        return dungeons.keySet().stream().map(net.minecraft.world.level.ChunkPos::new).toList();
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
            } else if (s.curtains != 0) {
                s.curtains = 7; // puzzle from before the statues, started
            }
            if (one.contains("mill_arms")) {
                s.jars = one.getInt("mill_jars");
                s.taken = one.getInt("mill_taken");
                s.arms = one.getInt("mill_arms");
            }
            final int[] basins = one.getIntArray("basins");
            System.arraycopy(basins, 0, s.basins, 0, Math.min(basins.length, 3));
            final int[] fade = one.getIntArray("fade");
            System.arraycopy(fade, 0, s.fade, 0, Math.min(fade.length, s.fade.length));
            s.defeated = one.getBoolean("defeated");
            s.traps = one.getInt("traps");
            s.dive = one.getBoolean("dive");
            if (one.contains("floors")) {
                s.floors = one.getInt("floors");
                s.luck = one.getInt("luck");
                s.arena = one.getInt("arena");
                read(one, "cogs", s.cogs);
            } else {
                // before the gears, the lake alone opened the wings: those already visited stay open
                final int done = one.getBoolean("rung") || s.defeated ? 4 : Math.max(0, Integer.bitCount(s.valves) - 1);
                for (int t = 0; t < done; t++) {
                    ReefTemple.complete(s, t);
                }
                s.arena = done == 4 ? 0 : -1;
            }
            s.slab = one.getBoolean("slab");
            s.deepDefeated = one.getBoolean("deep_defeated");
            s.shellsAt = one.getLong("shells_at");
            s.renewal = Renewal.load(one.getCompound("renewal"));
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
            one.putInt("mill_jars", s.jars);
            one.putInt("mill_taken", s.taken);
            one.putInt("mill_arms", s.arms);
            one.putIntArray("fade", s.fade.clone());
            one.putBoolean("defeated", s.defeated);
            one.putInt("traps", s.traps);
            one.putBoolean("dive", s.dive);
            one.putInt("floors", s.floors);
            one.putInt("luck", s.luck);
            one.putInt("arena", s.arena);
            one.putIntArray("cogs", s.cogs.clone());
            one.putBoolean("slab", s.slab);
            one.putBoolean("deep_defeated", s.deepDefeated);
            one.putLong("shells_at", s.shellsAt);
            one.put("renewal", s.renewal.save());
            one.putLongArray("spawned", s.spawned.keySet().stream().mapToLong(Long::longValue).toArray());
            one.putLongArray("spawned_seen", s.spawned.values().stream().mapToLong(Long::longValue).toArray());
            tag.put(Long.toString(key), one);
        });
        return tag;
    }
}

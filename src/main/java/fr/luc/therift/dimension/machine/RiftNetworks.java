package fr.luc.therift.dimension.machine;

import fr.luc.therift.dimension.content.RiftConduitBlock;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Reseaux de conduits d'un monde. Un reseau (conduits relies et points d'energie qui les touchent) est garde en memoire et
 * recalcule seulement quand un conduit, un point ou un tronçon voisin change. Le parcours ne lit que des tronçons deja
 * charges et visite chaque conduit une fois : ni chargement, ni boucle sans fin.
 * <p>
 * A chaque tick : les sources puis les reserves servent les machines a parts egales, puis le surplus des sources remplit les
 * reserves ; le tout dans la limite du conduit le plus faible.
 */
public final class RiftNetworks {
    private static final Map<Level, RiftNetworks> LEVELS = new WeakHashMap<>();

    /** Un reseau : {@code rate} en mUC par tick. */
    public static final class Network {
        final long[] conduits;
        final List<EnergyNode> nodes;
        final LongOpenHashSet chunks;
        final int rate;
        private int turn;
        private int moved;

        private Network(long[] conduits, List<EnergyNode> nodes, LongOpenHashSet chunks, int rate) {
            this.conduits = conduits;
            this.nodes = nodes;
            this.chunks = chunks;
            this.rate = rate;
        }

        public int size() {
            return conduits.length;
        }

        public int nodes() {
            return nodes.size();
        }

        public int rate() {
            return rate;
        }

        /** mUC transportes au dernier tick. */
        public int moved() {
            return moved;
        }

        private void tick() {
            turn++;
            moved = 0;
            final List<EnergyNode> sources = new ArrayList<>(), stores = new ArrayList<>(), users = new ArrayList<>();
            for (EnergyNode node : nodes) {
                if (node.isStore()) {
                    stores.add(node);
                } else {
                    if (node.supply() > 0) {
                        sources.add(node);
                    }
                    if (node.demand() > 0) {
                        users.add(node);
                    }
                }
            }
            int budget = rate;
            if (!users.isEmpty()) {
                budget -= move(sources, users, budget);
                budget -= move(stores, users, budget);
            }
            if (!sources.isEmpty() && !stores.isEmpty()) {
                budget -= move(sources, stores, budget);
            }
            moved = rate - budget;
        }

        private int move(List<EnergyNode> from, List<EnergyNode> to, int limit) {
            if (from.isEmpty() || to.isEmpty() || limit <= 0) {
                return 0;
            }
            final int[] have = amounts(from, EnergyNode::supply);
            final int[] want = amounts(to, EnergyNode::demand);
            final int total = (int) Math.min(limit, Math.min(sum(have), sum(want)));
            if (total <= 0) {
                return 0;
            }
            final int[] taken = share(have, total, turn);
            final int[] given = share(want, total, turn);
            for (int i = 0; i < taken.length; i++) {
                if (taken[i] > 0) {
                    from.get(i).take(taken[i]);
                }
            }
            for (int i = 0; i < given.length; i++) {
                if (given[i] > 0) {
                    to.get(i).give(given[i]);
                }
            }
            return total;
        }

        private static int[] amounts(List<EnergyNode> nodes, ToIntFunction<EnergyNode> amount) {
            final int[] a = new int[nodes.size()];
            for (int i = 0; i < a.length; i++) {
                a[i] = Math.max(0, amount.applyAsInt(nodes.get(i)));
            }
            return a;
        }

        private static long sum(int[] a) {
            long s = 0;
            for (int v : a) {
                s += v;
            }
            return s;
        }
    }

    /**
     * Partage {@code total} a parts egales, sans depasser {@code max[i]} ; ce qu'un point ne peut pas prendre revient aux
     * autres. Le reste d'une division va a un point different a chaque tick. La somme vaut toujours exactement
     * {@code total} si les {@code max} le permettent.
     */
    static int[] share(int[] max, int total, int turn) {
        final int n = max.length;
        final int[] out = new int[n];
        int left = total;
        while (left > 0) {
            int open = 0;
            for (int i = 0; i < n; i++) {
                if (out[i] < max[i]) {
                    open++;
                }
            }
            if (open == 0) {
                break;
            }
            final int part = Math.max(1, left / open);
            for (int k = 0; k < n && left > 0; k++) {
                final int i = Math.floorMod(k + turn, n);
                final int add = Math.min(left, Math.min(part, max[i] - out[i]));
                out[i] += add;
                left -= add;
            }
        }
        return out;
    }

    // --- cache -------------------------------------------------------------------------------------------------------

    private final Long2ObjectOpenHashMap<Network> owners = new Long2ObjectOpenHashMap<>();
    private final Set<Network> networks = new LinkedHashSet<>();
    private final LongLinkedOpenHashSet pending = new LongLinkedOpenHashSet();
    private final LongLinkedOpenHashSet loadedChunks = new LongLinkedOpenHashSet();
    private long lastNanos;

    private RiftNetworks() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                final RiftNetworks networks = LEVELS.get(level);
                if (networks != null) {
                    networks.tick(level);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Load event) -> {
            if (event.getLevel() instanceof ServerLevel level && LEVELS.containsKey(level)) {
                LEVELS.get(level).loadedChunks.add(event.getChunk().getPos().toLong());
            }
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Unload event) -> {
            if (event.getLevel() instanceof ServerLevel level && LEVELS.containsKey(level)) {
                LEVELS.get(level).dissolveChunk(event.getChunk().getPos().toLong());
            }
        });
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel() instanceof Level level) {
                LEVELS.remove(level);
            }
        });
    }

    /** Un conduit ou un point d'energie vient d'arriver, de partir ou de changer en {@code pos}. */
    public static void changed(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel)) {
            return;
        }
        final RiftNetworks networks = LEVELS.computeIfAbsent(level, l -> new RiftNetworks());
        networks.seed(pos.asLong());
        for (Direction direction : Direction.values()) {
            networks.seed(pos.relative(direction).asLong());
        }
    }

    public static Collection<Network> of(ServerLevel level) {
        final RiftNetworks networks = LEVELS.get(level);
        return networks == null ? List.of() : networks.networks;
    }

    /** Duree du dernier tick des reseaux de ce monde, en nanosecondes. */
    public static long lastNanos(ServerLevel level) {
        final RiftNetworks networks = LEVELS.get(level);
        return networks == null ? 0 : networks.lastNanos;
    }

    private void seed(long pos) {
        final Network network = owners.get(pos);
        if (network != null) {
            dissolve(network);
        }
        pending.add(pos);
    }

    private void dissolve(Network network) {
        if (networks.remove(network)) {
            for (long pos : network.conduits) {
                owners.remove(pos);
                pending.add(pos);
            }
        }
    }

    private void dissolveChunk(long chunk) {
        for (Network network : networks.toArray(Network[]::new)) {
            if (network.chunks.contains(chunk)) {
                dissolve(network);
            }
        }
    }

    private void tick(ServerLevel level) {
        final long start = System.nanoTime();
        if (!loadedChunks.isEmpty()) {
            final LongIterator it = loadedChunks.iterator();
            while (it.hasNext()) {
                final long chunk = it.nextLong();
                if (level.getChunkSource().getChunkNow(ChunkPos.getX(chunk), ChunkPos.getZ(chunk)) != null) {
                    dissolveChunk(chunk);
                    it.remove();
                } else if (!level.getChunkSource().hasChunk(ChunkPos.getX(chunk), ChunkPos.getZ(chunk))) {
                    it.remove();
                }
            }
        }
        while (!pending.isEmpty()) {
            final long pos = pending.removeFirstLong();
            if (!owners.containsKey(pos)) {
                build(level, pos);
            }
        }
        if (level.tickRateManager().runsNormally()) {
            networks.forEach(Network::tick);
        }
        lastNanos = System.nanoTime() - start;
    }

    private void build(ServerLevel level, long start) {
        final View view = new View(level);
        if (!(view.state(start) instanceof BlockState first) || !(first.getBlock() instanceof RiftConduitBlock)) {
            return;
        }
        final LongLinkedOpenHashSet conduits = new LongLinkedOpenHashSet();
        final LongOpenHashSet nodeSeen = new LongOpenHashSet();
        final LongOpenHashSet chunks = new LongOpenHashSet();
        final List<EnergyNode> nodes = new ArrayList<>();
        final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        int rate = Integer.MAX_VALUE;
        conduits.add(start);
        queue.enqueue(start);
        while (!queue.isEmpty()) {
            final long pos = queue.dequeueLong();
            rate = Math.min(rate, ((RiftConduitBlock) view.state(pos).getBlock()).rate());
            chunks.add(ChunkPos.asLong(BlockPos.getX(pos) >> 4, BlockPos.getZ(pos) >> 4));
            for (Direction direction : Direction.values()) {
                final long next = BlockPos.offset(pos, direction);
                if (conduits.contains(next) || nodeSeen.contains(next)) {
                    continue;
                }
                final BlockState state = view.state(next);
                if (state == null) {
                    // tronçon pas charge : le reseau s'arrete ici, et sera refait quand il arrivera
                    chunks.add(ChunkPos.asLong(BlockPos.getX(next) >> 4, BlockPos.getZ(next) >> 4));
                } else if (state.getBlock() instanceof RiftConduitBlock) {
                    conduits.add(next);
                    queue.enqueue(next);
                } else if (state.hasBlockEntity() && nodeSeen.add(next)
                        && view.chunk.getBlockEntity(BlockPos.of(next)) instanceof EnergyNode node) {
                    nodes.add(node);
                }
            }
        }
        final Network network = new Network(conduits.toLongArray(), nodes, chunks, rate);
        networks.add(network);
        for (long pos : network.conduits) {
            owners.put(pos, network);
            pending.remove(pos);
        }
    }

    /** Lecture de blocs dans les tronçons charges seulement. */
    private static final class View {
        private final ServerLevel level;
        private LevelChunk chunk;
        private int x = Integer.MAX_VALUE;
        private int z = Integer.MAX_VALUE;

        View(ServerLevel level) {
            this.level = level;
        }

        BlockState state(long pos) {
            final int cx = BlockPos.getX(pos) >> 4, cz = BlockPos.getZ(pos) >> 4;
            if (cx != x || cz != z) {
                chunk = level.getChunkSource().getChunkNow(cx, cz);
                x = cx;
                z = cz;
            }
            return chunk == null ? null : chunk.getBlockState(BlockPos.of(pos));
        }
    }
}

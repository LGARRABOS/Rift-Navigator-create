package team.useless.therift.dimension.temple;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.world.RiftWorld;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.fml.ModList;

/**
 * Plan of the hidden temple, written by {@code tools/make_island.js} ({@code data/therift/temple}); all positions are already those of the
 * world. The crash island is always in the same place: no seed needed.
 */
final class TempleLayout {
    /** Thickness of protected rock around the rooms. */
    private static final int WALL = 3;

    /** Door removed when it opens; {@code bridge}: bridge, placed when it is powered. */
    record Gate(boolean bridge, boolean alongX, Map<BlockPos, BlockState> cells, BlockPos first, BlockPos middle, int half) {
        static Gate of(boolean bridge, boolean alongX, Map<BlockPos, BlockState> cells) {
            final List<BlockPos> all = List.copyOf(cells.keySet());
            int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, top = Integer.MIN_VALUE;
            for (BlockPos p : all) {
                final int u = alongX ? p.getX() : p.getZ();
                lo = Math.min(lo, u);
                hi = Math.max(hi, u);
                top = Math.max(top, p.getY());
            }
            final BlockPos first = all.getFirst();
            final int mid = (lo + hi) / 2;
            // height of the door's sun: the single block in the middle
            int y = (first.getY() + top) / 2;
            for (BlockPos p : all) {
                final String id = BuiltInRegistries.BLOCK.getKey(cells.get(p).getBlock()).getPath();
                if ((alongX ? p.getX() : p.getZ()) == mid && (id.equals("temple_carved_brass") || id.equals("ember_channel"))) {
                    y = p.getY();
                }
            }
            return new Gate(bridge, alongX, cells, first, alongX ? new BlockPos(mid, y, first.getZ()) : new BlockPos(first.getX(), y, mid), (hi - lo) / 2);
        }

        /** Place along the door. */
        int along(BlockPos p) {
            return alongX ? p.getX() : p.getZ();
        }

        BlockPos at(BlockPos p, int shift) {
            return alongX ? p.offset(shift, 0, 0) : p.offset(0, 0, shift);
        }
    }

    /** Statue on its base. */
    record Watcher(String room, BlockPos pos, float yaw) {
    }

    /** Head that breathes fire: {@code x0..z1} zone reached, pillars as rectangles of blocks. */
    record Breath(String name, BlockPos mouth, int x0, int z0, int x1, int z1, int floor, int height, List<int[]> pillars) {
    }

    /** Draught between two walls, along z. */
    record Draft(int x, int z0, int z1, int floor) {
    }

    /** Glass lantern under the island: centre and radius. */
    record Shell(BlockPos center, int radius) {
        /** Glass, frame and rock around: the heart can never be reached from outside. */
        boolean has(BlockPos p) {
            final double x = p.getX() - center.getX(), z = p.getZ() - center.getZ(), flat = Math.hypot(x, z);
            final int y = p.getY() - center.getY();
            return y < 0 ? Math.hypot(flat, y) <= radius + 4 : y <= 46 && flat <= radius + 6;
        }
    }

    record Light(BlockPos pos, int rank) {
    }

    /** One bit per cell of a box. */
    record Mask(int x0, int y0, int z0, int w, int h, int d, byte[] bits) {
        boolean has(int x, int y, int z) {
            final int a = x - x0, b = y - y0, c = z - z0;
            if (a < 0 || b < 0 || c < 0 || a >= w || b >= h || c >= d) {
                return false;
            }
            final int i = (b * d + c) * w + a;
            return (bits[i >> 3] >> (i & 7) & 1) != 0;
        }

        boolean has(BlockPos p) {
            return has(p.getX(), p.getY(), p.getZ());
        }
    }

    private static TempleLayout instance;

    final Map<String, Gate> gates = new LinkedHashMap<>();
    final List<BlockPos> bowls, hearth, shaft, summit, eyes, forgeLights, relays, cloudFires, breathFires;
    /** Ember rings on the floor of the second room of the watchers. */
    final List<List<BlockPos>> seals = new ArrayList<>();
    /** In front of each brazier, one ember on the ground per fire to earn in its wing. */
    final List<List<BlockPos>> witnesses = new ArrayList<>();
    /** Bridges of the dome, and clouds that replace them during the fight. */
    final Map<BlockPos, BlockState> bridges;
    /** Clouds back to the island of the heart: to the north, and the same opposite, to the south. */
    final List<BlockPos> steps, stepsSouth;
    /** Ledge under the south door, north balcony. */
    final BlockPos ledge, balcony;
    /**
     * Great door closed; its keystone tells whether the island already has it. Foot of the chimney, arrival one turn
     * below the summit.
     */
    final Map<BlockPos, BlockState> door = new LinkedHashMap<>();
    final BlockPos keystone, foot, landing;
    final List<List<BlockPos>> channels = new ArrayList<>();
    final List<Watcher> watchers = new ArrayList<>();
    final List<Breath> breaths = new ArrayList<>();
    final List<Draft> drafts = new ArrayList<>();
    final List<Light> road = new ArrayList<>();
    final Shell shell;
    /** Torch stands; always-lit fire of the cloud room, and that room. */
    final List<BlockPos> stands;
    /** Always-lit fires of the other rooms, near a stand. */
    final List<BlockPos> sources;
    final BlockPos cloudSource;
    /** Chests: one per wing, then the secret islet and the cave behind the cascade. */
    final List<BlockPos> chests;
    /** Brazier of the secret islet. */
    final BlockPos islet;
    final net.minecraft.world.phys.AABB clouds;
    final BlockPos source, plinth, belvedere, entrance, nave, forge, chimney;
    /** Empty cells of the rooms; the same with their walls. */
    final Mask rooms, walls;

    static synchronized TempleLayout get() {
        if (instance == null) {
            instance = new TempleLayout();
        }
        return instance;
    }

    private static InputStream open(String file) throws IOException {
        return Files.newInputStream(ModList.get().getModFileById(TheRift.MOD_ID).getFile().findResource("data", TheRift.MOD_ID, "temple", file));
    }

    static byte[] unzip(String file) {
        try (InputStream in = new GZIPInputStream(open(file))) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static BlockPos pos(JsonArray p) {
        return RiftWorld.ISLAND_ORIGIN.offset(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt());
    }

    private static List<BlockPos> list(JsonArray from) {
        final List<BlockPos> out = new ArrayList<>();
        from.forEach(p -> out.add(pos(p.getAsJsonArray())));
        return List.copyOf(out);
    }

    /** Cells followed by their block, for example {@code temple_brass_trim[axis=y]}. */
    private static Map<BlockPos, BlockState> states(JsonArray from) {
        final Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        from.forEach(c -> {
            final JsonArray a = c.getAsJsonArray();
            try {
                out.put(pos(a), BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), TheRift.MOD_ID + ":" + a.get(3).getAsString(), false).blockState());
            } catch (CommandSyntaxException e) {
                throw new IllegalStateException(e);
            }
        });
        return out;
    }

    static Block oldGrate() {
        return BuiltInRegistries.BLOCK.get(TheRift.id("brass_grate"));
    }

    private TempleLayout() {
        final JsonObject o;
        try (InputStreamReader in = new InputStreamReader(open("layout.json"), StandardCharsets.UTF_8)) {
            o = JsonParser.parseReader(in).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        final int ox = RiftWorld.ISLAND_ORIGIN.getX(), oy = RiftWorld.ISLAND_ORIGIN.getY(), oz = RiftWorld.ISLAND_ORIGIN.getZ();
        o.getAsJsonObject("portes").entrySet().forEach(e -> {
            final JsonObject g = e.getValue().getAsJsonObject();
            gates.put(e.getKey(), Gate.of(g.get("pont").getAsBoolean(), g.get("axe").getAsString().equals("x"), states(g.getAsJsonArray("c"))));
        });
        o.getAsJsonArray("temoins").forEach(t -> witnesses.add(list(t.getAsJsonArray())));
        bridges = states(o.getAsJsonArray("ponts"));
        steps = list(o.getAsJsonArray("marches"));
        final BlockPos heart = pos(o.getAsJsonArray("socle"));
        stepsSouth = steps.stream().map(p -> new BlockPos(p.getX(), p.getY(), 2 * heart.getZ() - p.getZ())).toList();
        ledge = pos(o.getAsJsonArray("corniche"));
        balcony = pos(o.getAsJsonArray("balcon"));
        bowls = list(o.getAsJsonArray("vasques"));
        hearth = list(o.getAsJsonArray("foyer"));
        shaft = list(o.getAsJsonArray("fut"));
        summit = list(o.getAsJsonArray("sommet"));
        eyes = list(o.getAsJsonArray("yeux"));
        forgeLights = list(o.getAsJsonArray("forgeFeux"));
        o.getAsJsonArray("feux").forEach(f -> channels.add(list(f.getAsJsonArray())));
        o.getAsJsonArray("veilleurs").forEach(v -> {
            final JsonObject w = v.getAsJsonObject();
            watchers.add(new Watcher(w.get("salle").getAsString(), pos(w.getAsJsonArray("p")), w.get("yaw").getAsFloat()));
        });
        o.getAsJsonArray("souffles").forEach(v -> {
            final JsonObject s = v.getAsJsonObject();
            final JsonArray b = s.getAsJsonArray("b");
            final List<int[]> pillars = new ArrayList<>();
            s.getAsJsonArray("piliers").forEach(p -> {
                final JsonArray r = p.getAsJsonArray();
                pillars.add(new int[]{r.get(0).getAsInt() + ox, r.get(1).getAsInt() + oz, r.get(2).getAsInt() + ox, r.get(3).getAsInt() + oz});
            });
            breaths.add(new Breath(s.get("nom").getAsString(), pos(s.getAsJsonArray("bouche")), b.get(0).getAsInt() + ox, b.get(1).getAsInt() + oz,
                    b.get(2).getAsInt() + ox, b.get(3).getAsInt() + oz, s.get("y").getAsInt() + oy, s.get("h").getAsInt(), pillars));
        });
        relays = list(o.getAsJsonArray("relais"));
        cloudFires = list(o.getAsJsonArray("feuxNuages"));
        breathFires = list(o.getAsJsonArray("braises"));
        o.getAsJsonArray("sceaux").forEach(s -> seals.add(list(s.getAsJsonArray())));
        o.getAsJsonArray("grandePorte").forEach(c -> {
            final JsonArray a = c.getAsJsonArray();
            BlockState state = BuiltInRegistries.BLOCK.get(TheRift.id(a.get(3).getAsString())).defaultBlockState();
            if (!a.get(4).getAsString().isEmpty()) {
                state = state.setValue(BlockStateProperties.AXIS, Direction.Axis.byName(a.get(4).getAsString()));
            }
            door.put(pos(a), state);
        });
        keystone = pos(o.getAsJsonArray("clef"));
        foot = pos(o.getAsJsonArray("pied"));
        landing = pos(o.getAsJsonArray("montee"));
        source = pos(o.getAsJsonArray("source"));
        stands = list(o.getAsJsonArray("flambeaux"));
        sources = list(o.getAsJsonArray("sources"));
        cloudSource = pos(o.getAsJsonArray("sourceNuages"));
        clouds = net.minecraft.world.phys.AABB.encapsulatingFullBlocks(cloudSource.offset(4, 14, 13), cloudSource.offset(-48, -24, -13));
        final JsonArray winds = o.getAsJsonArray("courants");
        for (int i = 0; i + 1 < winds.size(); i += 2) {
            final BlockPos a = pos(winds.get(i).getAsJsonArray()), c = pos(winds.get(i + 1).getAsJsonArray());
            drafts.add(new Draft(a.getX(), a.getZ(), c.getZ(), a.getY() - 2));
        }
        final JsonObject glass = o.getAsJsonObject("coque");
        shell = new Shell(pos(glass.getAsJsonArray("c")), glass.get("r").getAsInt());
        o.getAsJsonArray("voie").forEach(v -> road.add(new Light(pos(v.getAsJsonArray()), v.getAsJsonArray().get(3).getAsInt())));
        plinth = pos(o.getAsJsonArray("socle"));
        chests = list(o.getAsJsonArray("coffres"));
        islet = pos(o.getAsJsonArray("ilot"));
        belvedere = pos(o.getAsJsonArray("belvedere"));
        entrance = pos(o.getAsJsonArray("entree"));
        nave = pos(o.getAsJsonArray("nef"));
        forge = pos(o.getAsJsonArray("forge"));
        chimney = pos(o.getAsJsonArray("cheminee"));
        final JsonArray b = o.getAsJsonArray("box");
        final int x0 = b.get(0).getAsInt(), y0 = b.get(1).getAsInt(), z0 = b.get(2).getAsInt();
        rooms = new Mask(x0 + ox, y0 + oy, z0 + oz, b.get(3).getAsInt() - x0 + 1, b.get(4).getAsInt() - y0 + 1, b.get(5).getAsInt() - z0 + 1, unzip("interior.bits.gz"));
        walls = grow(rooms);
    }

    /** Cube of side 2 {@link #WALL} + 1 around each cell, one axis after the other. */
    private static Mask grow(Mask in) {
        final int w = in.w + 2 * WALL, h = in.h + 2 * WALL, d = in.d + 2 * WALL;
        boolean[] at = new boolean[w * h * d];
        for (int y = 0; y < in.h; y++) {
            for (int z = 0; z < in.d; z++) {
                for (int x = 0; x < in.w; x++) {
                    at[((y + WALL) * d + z + WALL) * w + x + WALL] = in.has(in.x0 + x, in.y0 + y, in.z0 + z);
                }
            }
        }
        for (int step : new int[]{1, w, w * d}) {
            final boolean[] next = new boolean[at.length];
            for (int i = 0; i < at.length; i++) {
                if (at[i]) {
                    for (int k = -WALL; k <= WALL; k++) {
                        final int j = i + k * step;
                        if (j >= 0 && j < next.length) {
                            next[j] = true;
                        }
                    }
                }
            }
            at = next;
        }
        final byte[] bits = new byte[(at.length + 7) / 8];
        for (int i = 0; i < at.length; i++) {
            if (at[i]) {
                bits[i >> 3] |= (byte) (1 << (i & 7));
            }
        }
        return new Mask(in.x0 - WALL, in.y0 - WALL, in.z0 - WALL, w, h, d, bits);
    }
}

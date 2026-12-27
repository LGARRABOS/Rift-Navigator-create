package fr.luc.therift.dimension.temple;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.RiftWorld;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;

/**
 * Plan du temple cache, ecrit par {@code tools/make_island.js} ({@code data/therift/temple}) ; toutes les positions sont deja celles du monde.
 * L'ile de crash est toujours au meme endroit : pas besoin de graine.
 */
final class TempleLayout {
    /** Epaisseur de roche protegee autour des salles. */
    private static final int WALL = 3;

    /** Porte retiree quand elle s'ouvre ; {@code bridge} : pont, pose quand il est alimente. */
    record Gate(Block block, boolean bridge, List<BlockPos> cells) {
    }

    /** Statue sur son socle. */
    record Watcher(String room, BlockPos pos, float yaw) {
    }

    /** Tete qui souffle le feu : {@code x0..z1} zone atteinte, piliers en rectangles de blocs. */
    record Breath(String name, BlockPos mouth, int x0, int z0, int x1, int z1, int floor, int height, List<int[]> pillars) {
    }

    /** Panneau de conduits a tourner : {@code along} vers les sorties, {@code in} rangee d'arrivee, {@code outs} rangees de sortie. */
    record Panel(String name, BlockPos origin, Direction along, int width, int height, int in, int[] outs, List<BlockPos> source, List<List<BlockPos>> lines,
                 Direction back) {
        BlockPos cell(int c) {
            return origin.relative(along, c % width).above(c / width);
        }
    }

    record Light(BlockPos pos, int rank) {
    }

    /** Un bit par case d'une boite. */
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
    final List<BlockPos> bowls, hearth, shaft, summit, eyes, forgeLights;
    final List<List<BlockPos>> channels = new ArrayList<>();
    final List<Watcher> watchers = new ArrayList<>();
    final List<Breath> breaths = new ArrayList<>();
    final List<Panel> panels = new ArrayList<>();
    final List<Light> road = new ArrayList<>();
    final BlockPos plinth, belvedere, entrance, nave, forge, chimney;
    /** Cases vides des salles ; les memes avec leurs murs. */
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
            gates.put(e.getKey(), new Gate(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(g.get("bloc").getAsString())), g.get("pont").getAsBoolean(),
                    list(g.getAsJsonArray("c"))));
        });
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
        o.getAsJsonArray("tuyaux").forEach(v -> {
            final JsonObject t = v.getAsJsonObject();
            final JsonArray outs = t.getAsJsonArray("sorties");
            final int[] rows = new int[outs.size()];
            for (int i = 0; i < rows.length; i++) {
                rows[i] = outs.get(i).getAsInt();
            }
            final List<List<BlockPos>> lines = new ArrayList<>();
            t.getAsJsonArray("lignes").forEach(l -> lines.add(list(l.getAsJsonArray())));
            final Direction along = Direction.byName(t.get("a").getAsString());
            // le fond du panneau : au nord pour le petit, a l'est pour le grand
            panels.add(new Panel(t.get("nom").getAsString(), pos(t.getAsJsonArray("o")), along, t.get("w").getAsInt(), t.get("h").getAsInt(),
                    t.get("entree").getAsInt(), rows, list(t.getAsJsonArray("source")), lines, along.getAxis() == Direction.Axis.X ? Direction.NORTH : Direction.EAST));
        });
        o.getAsJsonArray("voie").forEach(v -> road.add(new Light(pos(v.getAsJsonArray()), v.getAsJsonArray().get(3).getAsInt())));
        plinth = pos(o.getAsJsonArray("socle"));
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

    /** Cube de cote 2 {@link #WALL} + 1 autour de chaque case, un axe apres l'autre. */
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

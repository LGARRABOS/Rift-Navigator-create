package team.useless.therift.dimension.town;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import javax.annotation.Nullable;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * What each quarter becomes, level by level: costs, effects, places of the residents and blocks to change. Everything comes
 * from {@code data/therift/village/town.json} and {@code village/levels}, written by {@code tools/village/niveaux.js}.
 */
public final class TownPlan {
    /** @param gesture gesture of the resident at this place, name of a clip of the model */
    public record Spot(BlockPos pos, Direction facing, String gesture) {
    }

    /** @param side cell from which one lies down and gets up */
    public record Bed(BlockPos pos, BlockPos side) {
    }

    /**
     * A quarter has only two states, ruin (0) and repaired (1): the team's decision, 31 December 2026.
     * @param cost wood, stone, food, metal, canvas
     * @param work seconds of construction for a single builder
     * @param yield resource of the quarter per worker and per cycle; {@code canvas}: canvas in addition; {@code store}: room for each resource
     */
    public record Level(int[] cost, int work, int jobs, int yield, int canvas, int store, List<Bed> beds, List<Spot> posts, List<Spot> eat, List<Spot> stroll, List<Spot> build) {
    }

    /** A block of the construction, from one level to the next. */
    record Change(BlockPos pos, BlockState from, BlockState to) {
    }

    /** @param scaffold scaffolding, raised at the start of the construction and removed at the end */
    record Works(List<Change> changes, List<Change> scaffold) {
    }

    /** The airship repairs itself as the town progresses: it is not a quarter, it has no cost or construction. */
    public static final String AIRSHIP = "airship";

    /** @param desk town table; {@code council}: places of the chiefs, in order of arrival; {@code beds}: theirs, then Varga's */
    public record Hall(Spot desk, Spot captain, List<Spot> council, List<Bed> beds) {
    }

    private static volatile Map<String, List<Level>> sites = Map.of();
    private static volatile List<Hall> halls = List.of();
    private static volatile List<Bed> refuge = List.of();
    /** Where a quarter piles up what it produces. @param front from where it is taken */
    public record Pile(BoundingBox box, Spot front) {
    }

    private static volatile List<BoundingBox> stock = List.of();
    private static volatile Map<String, Pile> piles = Map.of();
    private static final Map<String, Works> WORKS = new LinkedHashMap<>();

    private TownPlan() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> load(event.getServer()));
    }

    /** Quarters of the town, in order of opening. */
    public static List<String> ids() {
        return List.copyOf(sites.keySet());
    }

    public static int top(String id) {
        return id.equals(AIRSHIP) ? halls.size() : sites.getOrDefault(id, List.of()).size();
    }

    /** {@code null} at level 0, in ruins. */
    @Nullable
    public static Level level(String id, int number) {
        final List<Level> all = sites.get(id);
        return all == null || number < 1 || number > all.size() ? null : all.get(number - 1);
    }

    /** The airship at this stage; {@code null}: still in ruins. */
    @Nullable
    static Hall hall(int number) {
        return number < 1 || number > halls.size() ? null : halls.get(number - 1);
    }

    /** Bunks of the refuge, as long as the airship is in ruins; the last is Varga's. */
    static List<Bed> refuge() {
        return refuge;
    }

    /** Cells of the warehouse, one per resource, in the order of {@link Resource}. */
    static List<BoundingBox> stock() {
        return stock;
    }

    /** Quarters that produce, and the place of their harvests. */
    static Map<String, Pile> piles() {
        return piles;
    }

    /** The same places, on the client: read from the jar, the server does not send them. */
    public static Map<String, BoundingBox> shownPiles() {
        return Shown.PILES;
    }

    private static final class Shown {
        private static final Map<String, BoundingBox> PILES = new LinkedHashMap<>();

        static {
            try (Reader in = new java.io.InputStreamReader(TownPlan.class.getResourceAsStream("/data/therift/village/town.json"), java.nio.charset.StandardCharsets.UTF_8)) {
                for (JsonElement entry : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("quarters")) {
                    final JsonArray box = entry.getAsJsonObject().getAsJsonArray("pile");
                    if (box != null) {
                        PILES.put(entry.getAsJsonObject().get("id").getAsString(), BoundingBox.fromCorners(pos(box, 0), pos(box, 3)));
                    }
                }
            } catch (IOException | RuntimeException e) {
                TheRift.LOGGER.error("Places des recoltes illisibles", e);
            }
        }
    }

    static synchronized Works works(ResourceManager manager, String id, int number) {
        return WORKS.computeIfAbsent(id + "_" + number, key -> {
            try (DataInputStream in = new DataInputStream(new GZIPInputStream(manager.open(TheRift.id("village/levels/" + key + ".bin.gz"))))) {
                final BlockState[] palette = new BlockState[in.readInt()];
                for (int i = 0; i < palette.length; i++) {
                    palette[i] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), in.readUTF(), false).blockState();
                }
                final List<Change> changes = new ArrayList<>(), scaffold = new ArrayList<>();
                for (int n = in.readInt(); n > 0; n--) {
                    changes.add(new Change(pos(in), state(palette, in.readShort()), state(palette, in.readShort())));
                }
                for (int n = in.readInt(); n > 0; n--) {
                    scaffold.add(new Change(pos(in), Blocks.AIR.defaultBlockState(), state(palette, in.readShort())));
                }
                return new Works(List.copyOf(changes), List.copyOf(scaffold));
            } catch (IOException | CommandSyntaxException e) {
                TheRift.LOGGER.error("Chantier {} illisible : rien ne change a cette place", key, e);
                return new Works(List.of(), List.of());
            }
        });
    }

    private static BlockState state(BlockState[] palette, int index) {
        return index < 0 ? Blocks.AIR.defaultBlockState() : palette[index];
    }

    private static BlockPos pos(DataInputStream in) throws IOException {
        return RiftWorld.ISLAND_ORIGIN.offset(in.readShort(), in.readShort(), in.readShort());
    }

    private static void load(MinecraftServer server) {
        final Map<String, List<Level>> out = new LinkedHashMap<>();
        final List<Hall> ship = new ArrayList<>();
        final List<Bed> bunks = new ArrayList<>();
        final List<BoundingBox> bays = new ArrayList<>();
        final Map<String, Pile> heaps = new LinkedHashMap<>();
        synchronized (TownPlan.class) {
            WORKS.clear();
        }
        try (Reader in = server.getResourceManager().openAsReader(TheRift.id("village/town.json"))) {
            final JsonObject all = JsonParser.parseReader(in).getAsJsonObject();
            for (JsonElement entry : all.getAsJsonArray("airship")) {
                final JsonObject hall = entry.getAsJsonObject();
                ship.add(new Hall(spot(hall.getAsJsonArray("desk")), spot(hall.getAsJsonArray("captain")), spots(hall, "council"), beds(hall)));
            }
            bunks.addAll(beds(all.getAsJsonArray("refuge")));
            for (JsonElement entry : all.getAsJsonArray("quarters")) {
                final JsonObject quarter = entry.getAsJsonObject();
                final List<Level> levels = new ArrayList<>();
                quarter.getAsJsonArray("levels").forEach(level -> levels.add(read(level.getAsJsonObject())));
                out.put(quarter.get("id").getAsString(), List.copyOf(levels));
                if (quarter.has("pile")) {
                    final JsonArray box = quarter.getAsJsonArray("pile");
                    heaps.put(quarter.get("id").getAsString(), new Pile(BoundingBox.fromCorners(pos(box, 0), pos(box, 3)), spot(quarter.getAsJsonArray("front"))));
                }
                if (quarter.has("stock")) {
                    quarter.getAsJsonArray("stock").forEach(e -> bays.add(BoundingBox.fromCorners(pos(e.getAsJsonArray(), 0), pos(e.getAsJsonArray(), 3))));
                }
            }
        } catch (IOException | RuntimeException e) {
            TheRift.LOGGER.error("Ville illisible : elle restera en ruine", e);
            out.clear();
            ship.clear();
            bunks.clear();
            bays.clear();
            heaps.clear();
        }
        halls = List.copyOf(ship);
        refuge = List.copyOf(bunks);
        stock = List.copyOf(bays);
        piles = Map.copyOf(heaps);
        sites = java.util.Collections.unmodifiableMap(out);
    }

    private static Level read(JsonObject o) {
        final JsonArray price = o.getAsJsonArray("cost");
        final int[] cost = new int[Resource.values().length];
        for (int i = 0; i < cost.length; i++) {
            cost[i] = price.get(i).getAsInt();
        }
        final JsonObject places = o.getAsJsonObject("places");
        return new Level(cost, o.get("work").getAsInt(), o.get("jobs").getAsInt(), number(o, "yield"), number(o, "canvas"), number(o, "store"), beds(places),
                spots(places, "work"), spots(places, "eat"), spots(places, "stroll"), spots(places, "build"));
    }

    private static int number(JsonObject o, String key) {
        return o.has(key) ? o.get(key).getAsInt() : 0;
    }

    private static List<Spot> spots(JsonObject places, String key) {
        final List<Spot> out = new ArrayList<>();
        places.getAsJsonArray(key).forEach(e -> out.add(spot(e.getAsJsonArray())));
        return List.copyOf(out);
    }

    private static Spot spot(JsonArray a) {
        final Direction facing = Direction.byName(a.get(3).getAsString());
        return new Spot(pos(a, 0), facing == null ? Direction.SOUTH : facing, a.size() > 4 ? a.get(4).getAsString() : "idle");
    }

    private static List<Bed> beds(JsonObject places) {
        return beds(places.getAsJsonArray("beds"));
    }

    private static List<Bed> beds(JsonArray all) {
        final List<Bed> out = new ArrayList<>();
        all.forEach(e -> out.add(new Bed(pos(e.getAsJsonArray(), 0), pos(e.getAsJsonArray(), 3))));
        return List.copyOf(out);
    }

    private static BlockPos pos(JsonArray a, int from) {
        return RiftWorld.ISLAND_ORIGIN.offset(a.get(from).getAsInt(), a.get(from + 1).getAsInt(), a.get(from + 2).getAsInt());
    }
}

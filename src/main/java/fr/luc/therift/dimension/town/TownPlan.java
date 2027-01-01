package fr.luc.therift.dimension.town;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * Ce que chaque quartier devient, niveau par niveau : couts, effets, places des habitants et blocs a changer. Tout vient de
 * {@code data/therift/village/town.json} et {@code village/levels}, ecrits par {@code tools/village/niveaux.js}.
 */
public final class TownPlan {
    /** @param gesture geste de l'habitant a cette place, nom d'un clip du modele */
    public record Spot(BlockPos pos, Direction facing, String gesture) {
    }

    /** @param side case d'ou l'on se couche et ou l'on se leve */
    public record Bed(BlockPos pos, BlockPos side) {
    }

    /**
     * Un quartier n'a que deux etats, la ruine (0) et repare (1) : decision de Luc, 31 decembre 2026.
     *
     * @param cost bois, pierre, vivres, metal, toile
     * @param work secondes de chantier pour un seul batisseur
     * @param yield ressource du quartier par ouvrier et par cycle ; {@code canvas} : toile en plus ; {@code store} : place pour chaque ressource
     */
    public record Level(int[] cost, int work, int jobs, int yield, int canvas, int store, List<Bed> beds, List<Spot> posts, List<Spot> eat, List<Spot> stroll, List<Spot> build) {
    }

    /** Un bloc du chantier, d'un niveau au suivant. */
    record Change(BlockPos pos, BlockState from, BlockState to) {
    }

    /** @param scaffold echafaudages, dresses au debut du chantier et retires a la fin */
    record Works(List<Change> changes, List<Change> scaffold) {
    }

    /** Le dirigeable se repare tout seul quand la ville avance : ce n'est pas un quartier, il n'a ni cout ni chantier. */
    public static final String AIRSHIP = "airship";

    /** @param desk table de la ville ; {@code council} : places des chefs, dans l'ordre d'arrivee ; {@code beds} : les leurs, puis celle de Varga */
    public record Hall(Spot desk, Spot captain, List<Spot> council, List<Bed> beds) {
    }

    private static volatile Map<String, List<Level>> sites = Map.of();
    private static volatile List<Hall> halls = List.of();
    private static volatile List<Bed> refuge = List.of();
    /** Ou un quartier entasse ce qu'il produit. @param front d'ou on le prend */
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

    /** Quartiers de la ville, dans l'ordre d'ouverture. */
    public static List<String> ids() {
        return List.copyOf(sites.keySet());
    }

    public static int top(String id) {
        return id.equals(AIRSHIP) ? halls.size() : sites.getOrDefault(id, List.of()).size();
    }

    /** {@code null} au niveau 0, en ruine. */
    @Nullable
    public static Level level(String id, int number) {
        final List<Level> all = sites.get(id);
        return all == null || number < 1 || number > all.size() ? null : all.get(number - 1);
    }

    /** Le dirigeable a ce palier ; {@code null} : encore en ruine. */
    @Nullable
    static Hall hall(int number) {
        return number < 1 || number > halls.size() ? null : halls.get(number - 1);
    }

    /** Couchettes du refuge, tant que le dirigeable est en ruine ; la derniere est celle de Varga. */
    static List<Bed> refuge() {
        return refuge;
    }

    /** Cases de l'entrepot, une par ressource, dans l'ordre de {@link Resource}. */
    static List<BoundingBox> stock() {
        return stock;
    }

    /** Quartiers qui produisent, et la place de leurs recoltes. */
    static Map<String, Pile> piles() {
        return piles;
    }

    /** Les memes places, chez le client : lues dans le jar, le serveur ne les envoie pas. */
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

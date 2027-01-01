package team.useless.therift.dimension.client.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import team.useless.therift.TheRift;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;

/**
 * Content of the advancement screen: {@code assets/therift/journey.json}, written by {@code tools/make_advancements.py}. The server only
 * sends a player the advancements close to those they have; the map shows them all, so the client keeps its own list.
 */
final class Journey {
    /** Dotted line: its points, one every few pixels. {@code from} is required for {@code to}. */
    record Trail(Node from, Node to, List<Vec2> dots) {
    }

    /**
     * Place on the map: its island, its plaque, the road leading there from the previous place, and its page. {@code close}: width of the island
     * on its page.
     */
    record Place(String id, String image, int x, int y, int w, Vec2 plate, int close, List<Vec2> road, Tab page) {
        boolean rift() {
            return image.equals("rift");
        }
    }

    /** Theme of a tab without a map: a banner carrying its name and sorting its advancements. */
    record Band(String id, int y, int w, int h) {
    }

    static final class Node {
        final ResourceLocation id;
        final ItemStack icon;
        final char kind;
        final boolean secret, main;
        final String group, band;
        final int x, y;
        /** Rank in the icon atlas, and in the lighting order. */
        int rank;

        Node(JsonObject o) {
            id = TheRift.id(o.get("id").getAsString());
            icon = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(o.get("icon").getAsString())));
            kind = o.get("kind").getAsString().charAt(0);
            secret = o.has("secret");
            main = o.has("main");
            group = o.get("group").getAsString();
            band = o.get("band").getAsString();
            x = o.get("x").getAsInt();
            y = o.get("y").getAsInt();
        }

        private String key() {
            return "advancements." + id.getNamespace() + "." + id.getPath().replace('/', '.');
        }

        Component title() {
            return Component.translatable(key() + ".title");
        }

        Component text() {
            return Component.translatable(key() + ".description");
        }
    }

    /** Tab, or page of a place. */
    static final class Tab {
        final String id;
        final List<Node> nodes = new ArrayList<>();
        final List<Place> places = new ArrayList<>();
        final List<Band> bands = new ArrayList<>();
        final List<Trail> trails = new ArrayList<>();

        Tab(String id) {
            this.id = id;
        }

        boolean map() {
            return !places.isEmpty();
        }

        List<Node> group(String group) {
            return nodes.stream().filter(n -> n.group.equals(group)).toList();
        }
    }

    final List<Tab> tabs = new ArrayList<>();
    int count;

    private Journey(JsonObject root) {
        for (JsonElement t : root.getAsJsonArray("tabs")) {
            final JsonObject o = t.getAsJsonObject();
            final Tab tab = new Tab(o.get("id").getAsString());
            final Map<String, Node> byId = new HashMap<>();
            for (JsonElement n : o.getAsJsonArray("nodes")) {
                final Node node = new Node(n.getAsJsonObject());
                node.rank = count++;
                tab.nodes.add(node);
                byId.put(node.id.getPath(), node);
            }
            for (JsonElement n : o.getAsJsonArray("nodes")) {
                final JsonObject q = n.getAsJsonObject();
                if (q.has("from")) {
                    final Node node = byId.get(q.get("id").getAsString());
                    q.getAsJsonArray("from").forEach(f -> tab.trails.add(trail(byId.get(f.getAsString()), node)));
                }
            }
            if (o.has("places")) {
                Vec2 before = null;
                for (JsonElement p : o.getAsJsonArray("places")) {
                    final JsonObject q = p.getAsJsonObject();
                    final Tab page = new Tab(q.get("id").getAsString());
                    page.nodes.addAll(tab.group(page.id));
                    tab.trails.stream().filter(l -> l.to.group.equals(page.id)).forEach(page.trails::add);
                    bands(o, page);
                    final Vec2 plate = point(q.getAsJsonArray("plate"));
                    final List<Vec2> road = new ArrayList<>();
                    if (before != null) {
                        road.add(before);
                        q.getAsJsonArray("road").forEach(v -> road.add(point(v.getAsJsonArray())));
                        road.add(plate);
                    }
                    tab.places.add(new Place(page.id, q.get("image").getAsString(), q.get("x").getAsInt(), q.get("y").getAsInt(), q.get("w").getAsInt(),
                            plate, q.get("close").getAsInt(), road.isEmpty() ? road : dots(road, 15), page));
                    before = plate;
                }
            } else {
                bands(o, tab);
            }
            tabs.add(tab);
        }
    }

    private static void bands(JsonObject tab, Tab page) {
        for (JsonElement b : tab.getAsJsonArray("bands")) {
            final JsonObject q = b.getAsJsonObject();
            if (q.get("page").getAsString().equals(page.id)) {
                page.bands.add(new Band(q.get("id").getAsString(), q.get("y").getAsInt(), q.get("w").getAsInt(), q.get("h").getAsInt()));
            }
        }
    }

    private static Trail trail(Node from, Node to) {
        final List<Vec2> points = new ArrayList<>();
        points.add(new Vec2(from.x, from.y));
        if (from.y != to.y) {
            // the line leaves and arrives flat
            final float dx = to.x - from.x, dy = to.y - from.y;
            points.add(new Vec2(from.x + dx * 0.3f, from.y + dy * 0.1f));
            points.add(new Vec2(from.x + dx * 0.7f, from.y + dy * 0.9f));
        }
        points.add(new Vec2(to.x, to.y));
        return new Trail(from, to, dots(points, 15));
    }

    private static Vec2 point(JsonArray a) {
        return new Vec2(a.get(0).getAsFloat(), a.get(1).getAsFloat());
    }

    static Journey load() throws IOException {
        try (Reader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(TheRift.id("journey.json")).openAsReader()) {
            return new Journey(JsonParser.parseReader(reader).getAsJsonObject());
        }
    }

    /** Curve passing through all these points, then one point every {@code step} pixels. */
    private static List<Vec2> dots(List<Vec2> points, float step) {
        final List<Vec2> curve = new ArrayList<>(), out = new ArrayList<>();
        final int n = points.size();
        for (int i = 0; i + 1 < n; i++) {
            final Vec2 b = points.get(i), c = points.get(i + 1);
            final Vec2 a = i > 0 ? points.get(i - 1) : b.scale(2).add(c.negated()), d = i + 2 < n ? points.get(i + 2) : c.scale(2).add(b.negated());
            for (int k = 0; k < 60; k++) {
                final float t = k / 60f;
                curve.add(new Vec2(bend(a.x, b.x, c.x, d.x, t), bend(a.y, b.y, c.y, d.y, t)));
            }
        }
        curve.add(points.getLast());
        float left = step;
        Vec2 last = curve.getFirst();
        for (Vec2 p : curve) {
            float gap = (float) Math.sqrt(p.distanceToSqr(last));
            while (gap >= left) {
                last = last.add(p.add(last.negated()).scale(left / gap));
                out.add(last);
                gap = (float) Math.sqrt(p.distanceToSqr(last));
                left = step;
            }
            left -= gap;
            last = p;
        }
        return out;
    }

    private static float bend(float a, float b, float c, float d, float t) {
        return 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    static boolean done(AdvancementProgress progress) {
        return progress != null && progress.isDone();
    }
}

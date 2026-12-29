package fr.luc.therift.dimension.client.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.luc.therift.TheRift;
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
 * Contenu de l'ecran des succes : {@code assets/therift/journey.json}, ecrit par {@code tools/make_advancements.py}. Le serveur n'envoie a un
 * joueur que les succes proches de ceux qu'il a ; la carte, elle, les montre tous, donc le client garde sa propre liste.
 */
final class Journey {
    /** Ligne pointillee : ses points, un tous les quelques pixels. {@code main} : chemin a suivre. */
    record Trail(Node to, boolean main, List<Vec2> dots) {
    }

    record Place(String id, String image, int x, int y, int w, int nameX, int nameY) {
    }

    static final class Node {
        final ResourceLocation id;
        final ItemStack icon;
        final char kind;
        final boolean secret, main;
        final String group;
        final int x, y;
        /** Rang dans l'atlas des icones, et dans l'ordre d'allumage. */
        int rank;

        Node(JsonObject o) {
            id = TheRift.id(o.get("id").getAsString());
            icon = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(o.get("icon").getAsString())));
            kind = o.get("kind").getAsString().charAt(0);
            secret = o.has("secret");
            main = o.has("main");
            group = o.get("group").getAsString();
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

        /** Dessine en grand : le chemin a suivre, les objectifs et les defis. */
        boolean big() {
            return main || kind != 't' || !id.getPath().startsWith("adventure/");
        }
    }

    static final class Tab {
        final String id;
        final List<Node> nodes = new ArrayList<>();
        final List<Place> places = new ArrayList<>();
        final List<Trail> trails = new ArrayList<>();

        Tab(String id) {
            this.id = id;
        }

        boolean map() {
            return !places.isEmpty();
        }

        Place place(String id) {
            return places.stream().filter(p -> p.id.equals(id)).findFirst().orElse(null);
        }

        List<Node> group(String group) {
            return nodes.stream().filter(n -> n.group.equals(group)).toList();
        }
    }

    final List<Tab> tabs = new ArrayList<>();
    final Vec2 rift;
    int count;

    private Journey(JsonObject root) {
        rift = point(root.getAsJsonArray("rift"));
        for (JsonElement t : root.getAsJsonArray("tabs")) {
            final JsonObject o = t.getAsJsonObject();
            final Tab tab = new Tab(o.get("id").getAsString());
            if (o.has("places")) {
                for (JsonElement p : o.getAsJsonArray("places")) {
                    final JsonObject q = p.getAsJsonObject();
                    tab.places.add(new Place(q.get("id").getAsString(), q.get("image").getAsString(), q.get("x").getAsInt(), q.get("y").getAsInt(),
                            q.get("w").getAsInt(), q.get("name_x").getAsInt(), q.get("name_y").getAsInt()));
                }
            }
            final Map<String, Node> byId = new HashMap<>();
            for (JsonElement n : o.getAsJsonArray("nodes")) {
                final Node node = new Node(n.getAsJsonObject());
                node.rank = count++;
                tab.nodes.add(node);
                byId.put(node.id.getPath(), node);
            }
            for (JsonElement n : o.getAsJsonArray("nodes")) {
                final JsonObject q = n.getAsJsonObject();
                final Node node = byId.get(q.get("id").getAsString());
                final Node from = q.has("from") ? byId.get(q.get("from").getAsString()) : null;
                final List<Vec2> points = new ArrayList<>();
                if (from != null) {
                    points.add(new Vec2(from.x, from.y));
                }
                if (q.has("via")) {
                    q.getAsJsonArray("via").forEach(v -> points.add(point(v.getAsJsonArray())));
                } else if (from != null && !tab.map() && from.y != node.y && from.x == tab.nodes.getFirst().x) {
                    // eventail depuis le premier succes : la ligne sort a plat, puis monte ou descend
                    final float dy = node.y - from.y;
                    points.add(new Vec2(from.x + 80, from.y + dy * 0.13f));
                    points.add(new Vec2(node.x - 88, from.y + dy * 0.8f));
                }
                points.add(new Vec2(node.x, node.y));
                if (points.size() > 1) {
                    final boolean main = node.main || !tab.map();
                    tab.trails.add(new Trail(node, main, dots(points, main ? 15 : 12)));
                }
            }
            tabs.add(tab);
        }
    }

    private static Vec2 point(JsonArray a) {
        return new Vec2(a.get(0).getAsFloat(), a.get(1).getAsFloat());
    }

    static Journey load() throws IOException {
        try (Reader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(TheRift.id("journey.json")).openAsReader()) {
            return new Journey(JsonParser.parseReader(reader).getAsJsonObject());
        }
    }

    /** Courbe qui passe par tous ces points, puis un point tous les {@code step} pixels. */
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

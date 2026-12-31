package fr.luc.therift.dimension.village;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/**
 * Un quartier du village, autour du dirigeable (Luc, 29 decembre 2026 : le dirigeable lui-meme n'est jamais pris). La liste vient de
 * {@code data/therift/village/quarters.json}, ecrit avec l'ile en coordonnees des tuiles : en ajouter un ne demande aucun code.
 *
 * @param mask     une ligne par z, un caractere par x, {@code #} dans le quartier ; vide = toute la boite
 * @param heart    case vide ou la greffe est plantee
 * @param useful   cases du service du quartier
 * @param arrivals places degagees ou s'ouvrent les failles
 * @param gates    cases des bornes, aux entrees
 * @param stronghold batiment ou s'installe celui qui prend le quartier ; {@code null} : aucun
 */
public record Quarter(String id, String service, BoundingBox box, List<String> mask, BlockPos heart, List<BlockPos> useful, List<BlockPos> arrivals,
                      List<BlockPos> gates, @Nullable Stronghold stronghold) {
    private static final String FILE = "village/quarters.json";
    private static volatile List<Quarter> all = List.of();
    private static volatile List<BlockPos> formerGates = List.of();
    @Nullable
    private static volatile Proof proof;

    /** Bloc de la ville a une place ou une ile d'avant a autre chose : dit si ce monde a la ville. */
    public record Proof(BlockPos pos, Block block) {
    }

    /**
     * @param graft case libre, dedans
     * @param door  case libre devant l'entree, dehors
     */
    public record Stronghold(BoundingBox box, BlockPos graft, BlockPos door) {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> load(event.getServer()));
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            if (event.getPlayer() == null) {
                load(event.getPlayerList().getServer());
            }
        });
    }

    public static List<Quarter> all() {
        return all;
    }

    /** Places des bornes d'un ancien trace, a retirer des mondes deja explores. */
    static List<BlockPos> formerGates() {
        return formerGates;
    }

    /** {@code null} : rien a verifier. */
    @Nullable
    public static Proof proof() {
        return proof;
    }

    @Nullable
    public static Quarter byId(String id) {
        return all.stream().filter(q -> q.id.equals(id)).findFirst().orElse(null);
    }

    public boolean contains(BlockPos pos) {
        if (!box.isInside(pos)) {
            return false;
        }
        final int row = pos.getZ() - box.minZ(), column = pos.getX() - box.minX();
        return mask.isEmpty() || row < mask.size() && column < mask.get(row).length() && mask.get(row).charAt(column) == '#';
    }

    /** Couleur du quartier : bornes, bandeau, limite et carte. */
    public int color() {
        return switch (id) {
            case "market" -> 0xF2B84B;
            case "gardens" -> 0x7ED957;
            case "watch" -> 0x5AA9FF;
            case "observatory" -> 0xB49BFF;
            case "port" -> 0x3FD0C4;
            case "artisans" -> 0xFF8A4C;
            case "chapel" -> 0xFF9BD0;
            case "quarry" -> 0xB8C4CC;
            case "inn" -> 0xF0675C;
            case "lumber" -> 0xC49A6C;
            case "warehouse" -> 0xD8C58E;
            default -> 0xBFEFFF;
        };
    }

    public AABB area() {
        return AABB.of(box);
    }

    public Component displayName() {
        return Component.translatable("quarter.therift." + id);
    }

    private static void load(MinecraftServer server) {
        final List<Quarter> list = new ArrayList<>();
        List<BlockPos> former = List.of();
        Proof seen = null;
        if (server.getResourceManager().getResource(TheRift.id(FILE)).isPresent()) {
            try (Reader in = server.getResourceManager().openAsReader(TheRift.id(FILE))) {
                final JsonObject root = JsonParser.parseReader(in).getAsJsonObject();
                if (root.has("proof")) {
                    final JsonObject o = root.getAsJsonObject("proof");
                    seen = new Proof(pos(o.getAsJsonArray("pos"), 0), BuiltInRegistries.BLOCK.get(ResourceLocation.parse(o.get("block").getAsString())));
                }
                former = places(root, "former_gates");
                for (JsonElement entry : root.getAsJsonArray("quarters")) {
                    list.add(read(entry.getAsJsonObject()));
                }
            } catch (IOException | RuntimeException e) {
                TheRift.LOGGER.error("Quartiers du village illisibles : pas d'invasion", e);
                list.clear();
            }
        }
        proof = seen;
        formerGates = former;
        all = List.copyOf(list);
    }

    private static Quarter read(JsonObject o) {
        final JsonArray b = o.getAsJsonArray("box");
        final BlockPos low = pos(b, 0), high = pos(b, 3);
        final List<String> mask = new ArrayList<>();
        if (o.has("mask")) {
            o.getAsJsonArray("mask").forEach(line -> mask.add(line.getAsString()));
        }
        return new Quarter(o.get("id").getAsString(), o.has("service") ? o.get("service").getAsString() : "none", BoundingBox.fromCorners(low, high),
                List.copyOf(mask), pos(o.getAsJsonArray("heart"), 0), places(o, "useful"), places(o, "arrivals"), places(o, "gates"), stronghold(o));
    }

    @Nullable
    private static Stronghold stronghold(JsonObject o) {
        if (!o.has("stronghold")) {
            return null;
        }
        final JsonObject s = o.getAsJsonObject("stronghold");
        final JsonArray b = s.getAsJsonArray("box");
        return new Stronghold(BoundingBox.fromCorners(pos(b, 0), pos(b, 3)), pos(s.getAsJsonArray("graft"), 0), pos(s.getAsJsonArray("door"), 0));
    }

    private static List<BlockPos> places(JsonObject o, String key) {
        final List<BlockPos> out = new ArrayList<>();
        if (o.has(key)) {
            o.getAsJsonArray(key).forEach(e -> out.add(pos(e.getAsJsonArray(), 0)));
        }
        return List.copyOf(out);
    }

    /** Coordonnees de l'ile vers celles du monde. */
    private static BlockPos pos(JsonArray a, int from) {
        return RiftWorld.ISLAND_ORIGIN.offset(a.get(from).getAsInt(), a.get(from + 1).getAsInt(), a.get(from + 2).getAsInt());
    }
}

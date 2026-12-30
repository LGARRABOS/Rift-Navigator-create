package fr.luc.therift.dimension.crystal;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plan du donjon des cristaux garde en memoire ({@link CrystalDungeon#plan}) : la montagne entiere, creusee et meublee, centree sur 0 0, entree au sud.
 * Rien n'est pose par la generation du monde pour l'instant (decision de Luc, 29 decembre 2026) : seul l'atelier s'en sert.
 */
public final class CrystalPlan {
    public static final int MIN_X = -158, MIN_Z = -158, MIN_Y = 16, SIZE_X = 317, SIZE_Z = 317, SIZE_Y = 204;
    /** Case que le plan ne touche pas, et case creusee. */
    static final short NOTHING = 0, AIR = 1;
    private static final List<String> NAMES = new ArrayList<>(List.of("", "minecraft:air"));
    private static final Map<String, Short> CODES = new HashMap<>();

    private final short[] cells = new short[SIZE_X * SIZE_Y * SIZE_Z];
    private BlockState[] states = new BlockState[0];
    /** Coffre vers table de butin : aucune pour l'instant, les coffres sont poses vides. */
    public final Map<BlockPos, String> chests = new LinkedHashMap<>();
    /** Points de visite, dans l'ordre du parcours. */
    public final List<Stop> stops = new ArrayList<>();
    /** Passages qui se fermeront quand les enigmes seront faites : nom vers centre du passage, au sol. */
    public final Map<String, BlockPos> gates = new LinkedHashMap<>();
    /** Places reservees aux mecaniques, aux creatures et aux boss : nom vers case au sol. */
    public final Map<String, BlockPos> places = new LinkedHashMap<>();

    /** {@code yaw} : direction du regard, comme pour un joueur (0 = sud, 90 = ouest). */
    public record Stop(String id, String fr, String en, BlockPos pos, float yaw) {
    }

    /** Bloc du mod, ou bloc complet s'il contient deux points ; les proprietes suivent entre crochets. */
    static synchronized short code(String name) {
        final Short known = CODES.get(name);
        if (known != null) {
            return known;
        }
        NAMES.add(name.contains(":") ? name : "therift:" + name);
        CODES.put(name, (short) (NAMES.size() - 1));
        return (short) (NAMES.size() - 1);
    }

    static synchronized String name(short code) {
        return NAMES.get(code);
    }

    static synchronized int codes() {
        return NAMES.size();
    }

    static boolean isInside(int x, int y, int z) {
        return x >= MIN_X && y >= MIN_Y && z >= MIN_Z && x < MIN_X + SIZE_X && y < MIN_Y + SIZE_Y && z < MIN_Z + SIZE_Z;
    }

    static int index(int x, int y, int z) {
        return ((y - MIN_Y) * SIZE_Z + z - MIN_Z) * SIZE_X + x - MIN_X;
    }

    short get(int x, int y, int z) {
        return isInside(x, y, z) ? cells[index(x, y, z)] : NOTHING;
    }

    void set(int x, int y, int z, short code) {
        if (isInside(x, y, z)) {
            cells[index(x, y, z)] = code;
        }
    }

    short[] cells() {
        return cells;
    }

    /** Bloc de cette case, ou {@code null} si le plan n'y met rien ; une salle creusee rend de l'air. */
    @Nullable
    public BlockState state(int x, int y, int z) {
        final short code = get(x, y, z);
        if (code == NOTHING) {
            return null;
        }
        if (code >= states.length) {
            states = resolve();
        }
        return states[code];
    }

    private static BlockState[] resolve() {
        final BlockState[] all = new BlockState[codes()];
        for (short i = 1; i < all.length; i++) {
            try {
                all[i] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), name(i), false).blockState();
            } catch (CommandSyntaxException e) {
                throw new IllegalStateException("Bloc inconnu dans le plan des cristaux : " + name(i), e);
            }
        }
        return all;
    }
}

package team.useless.therift.dimension.crystal;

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
 * Plan of the crystal dungeon kept in memory ({@link CrystalDungeon#plan}): the whole mountain, dug and furnished, centred on 0 0, entrance to the
 * south. World generation places nothing for now (the team's decision, 29 December 2026): only the workshop uses it.
 */
public final class CrystalPlan {
    public static final int MIN_X = -158, MIN_Z = -158, MIN_Y = 16, SIZE_X = 317, SIZE_Z = 317, SIZE_Y = 204;
    /** Cell the plan does not touch, and dug cell. */
    static final short NOTHING = 0, AIR = 1;
    private static final List<String> NAMES = new ArrayList<>(List.of("", "minecraft:air"));
    private static final Map<String, Short> CODES = new HashMap<>();

    private final short[] cells = new short[SIZE_X * SIZE_Y * SIZE_Z];
    private BlockState[] states = new BlockState[0];
    /** Chest to loot table: none for now, the chests are placed empty. */
    public final Map<BlockPos, String> chests = new LinkedHashMap<>();
    /** Visiting points, in the order of the route. */
    public final List<Stop> stops = new ArrayList<>();
    /** Passages that will close once the puzzles are made: name to centre of the passage, at floor level. */
    public final Map<String, BlockPos> gates = new LinkedHashMap<>();
    /** Places reserved for mechanics, creatures and bosses: name to floor cell. */
    public final Map<String, BlockPos> places = new LinkedHashMap<>();

    /** {@code yaw}: direction of the look, as for a player (0 = south, 90 = west). */
    public record Stop(String id, String fr, String en, BlockPos pos, float yaw) {
    }

    /** Block of the mod, or full block name if it contains a colon; the properties follow in brackets. */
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

    /** Block of this cell, or {@code null} if the plan puts nothing there; a dug room returns air. */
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

package team.useless.therift.dimension.abyss;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import team.useless.therift.TheRift;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The abyss dungeon, drawn: one final block state per cell, no rotation. The middle of the well is at 0 0; heights from 0 to 179. */
public final class AbyssPlan extends AbyssCells {
    /** Visiting point: {@code pos} = the visitor's feet, {@code yaw} = look. */
    public record Stop(String id, String fr, String en, BlockPos pos, float yaw) {
    }

    public final Map<BlockPos, ResourceLocation> chests = new LinkedHashMap<>();
    public final List<Stop> stops = new ArrayList<>();
    /** Who is held in each cell of the prison ({@code id} of a resident of the town), where they stand and which way they look. */
    public final List<Stop> captives = new ArrayList<>();
    private final BlockState[] states;

    AbyssPlan(long seed) {
        new AbyssDraw(this, seed).run();
        states = new BlockState[paletteSize()];
        for (int i = AIR; i < states.length; i++) {
            try {
                states[i] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), name(i), false).blockState();
            } catch (CommandSyntaxException e) {
                throw new IllegalStateException("Bloc du donjon de l'abime inconnu : " + name(i), e);
            }
        }
        chestCells.forEach((key, table) -> {
            final int[] p = unkey(key);
            chests.put(new BlockPos(p[0], p[1], p[2]), TheRift.id("chests/abyss_dungeon/" + table.substring("abyss_".length())));
        });
        spots.forEach(s -> stops.add(new Stop(s.id(), s.fr(), s.en(), new BlockPos(s.x(), s.y(), s.z()), s.yaw())));
        held.forEach(s -> captives.add(new Stop(s.id(), s.fr(), s.en(), new BlockPos(s.x(), s.y(), s.z()), s.yaw())));
    }

    /**
     * Lightens the plan: rock more than {@code shell} blocks away from any void is no longer placed ({@code null}). Nothing changes to the
     * eye; a hollow remains behind the walls. Returns the number of blocks left. Call it before placing, off the server thread.
     */
    public int hollow(int shell) {
        final short[] cells = raw();
        final byte[] near = new byte[cells.length];
        final int layer = SIZE_X * SIZE_Z;
        for (int i = 0; i < cells.length; i++) {
            near[i] = (byte) (kind(cells[i]) == 1 ? 0 : shell + 1);
        }
        for (int level = shell; level > 0; level--) {
            for (int i = 0; i < cells.length; i++) {
                if (near[i] != level + 1) {
                    continue;
                }
                final int x = i % SIZE_X;
                final int z = i / SIZE_X % SIZE_Z;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            final int j = i + dy * layer + dz * SIZE_X + dx;
                            if (x + dx >= 0 && x + dx < SIZE_X && z + dz >= 0 && z + dz < SIZE_Z && j >= 0 && j < cells.length && near[j] < level) {
                                near[j] = (byte) level;
                            }
                        }
                    }
                }
            }
        }
        int left = 0;
        for (int i = 0; i < cells.length; i++) {
            if (near[i] == 0) {
                cells[i] = NONE;
            }
            left += cells[i] > AIR ? 1 : 0;
        }
        return left;
    }

    /** Final state of the cell, or {@code null} if the dungeon does not touch it. */
    @Nullable
    public BlockState state(int x, int y, int z) {
        return states[cell(x, y, z)];
    }
}

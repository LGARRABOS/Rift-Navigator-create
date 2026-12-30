package fr.luc.therift.dimension.abyss;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.luc.therift.TheRift;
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

/** Donjon de l'abime dessine : un etat de bloc definitif par case, sans rotation. Le milieu du puits est en 0 0 ; hauteurs de 0 a 179. */
public final class AbyssPlan extends AbyssCells {
    /** Point de visite : {@code pos} = pieds du visiteur, {@code yaw} = regard. */
    public record Stop(String id, String fr, String en, BlockPos pos, float yaw) {
    }

    public final Map<BlockPos, ResourceLocation> chests = new LinkedHashMap<>();
    public final List<Stop> stops = new ArrayList<>();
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
    }

    /**
     * Allege le plan : la roche a plus de {@code shell} blocs de tout vide n'est plus posee ({@code null}). Rien ne change a l'oeil ; il reste
     * un creux derriere les murs. Renvoie le nombre de blocs restants. A appeler avant la pose, hors du fil du serveur.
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

    /** Etat definitif de la case, ou {@code null} si le donjon n'y touche pas. */
    @Nullable
    public BlockState state(int x, int y, int z) {
        return states[cell(x, y, z)];
    }
}

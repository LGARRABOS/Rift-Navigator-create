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

    /** Etat definitif de la case, ou {@code null} si le donjon n'y touche pas. */
    @Nullable
    public BlockState state(int x, int y, int z) {
        return states[cell(x, y, z)];
    }
}

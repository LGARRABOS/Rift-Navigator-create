package fr.luc.riftnavigator.command;

import com.mojang.brigadier.context.CommandContext;
import fr.luc.riftnavigator.RiftNavigator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * {@code /rift blocks} (debug) : pose tous les blocs du mod devant le joueur, une rangee par famille, un bloc sur deux,
 * avec le nom de la famille en texte flottant au debut de chaque rangee (demande de Luc du 20 decembre 2026).
 * Les blocs sont lus dans le registre : un nouveau bloc apparait tout seul dans sa famille.
 */
final class BlockGallery {
    private static final String TAG = "rift_gallery";
    private static final int SPACING = 2;
    private static final int ROW_GAP = 3;
    private static final Set<String> TERRAIN = Set.of("abyss_stone", "rift_dirt", "rift_grass_block", "rift_water");
    private static final Set<String> CRYSTAL = Set.of("rift_crystal_block", "rift_glass", "rift_glass_pane", "rift_lamp",
            "rift_lantern");

    private BlockGallery() {
    }

    /** Famille d'un bloc, d'apres son identifiant. L'ordre des familles est celui de la premiere rencontree. */
    private static final Set<String> FLORA = Set.of("rift_farmland", "rift_short_grass", "tall_rift_grass",
            "glow_mushroom", "rift_berry_bush", "mist_bulb_plant", "shard_wheat", "shadow_roots", "lantern_berries");
    private static final java.util.regex.Pattern WOOD = java.util.regex.Pattern.compile(
            "(rift|petrified|crystal|mist|dusk)_(log|wood|planks|slab|stairs|fence|fence_gate|door|trapdoor|leaves|sapling)");

    private static String family(String path) {
        java.util.regex.Matcher wood = WOOD.matcher(path);
        if (wood.matches()) {
            return switch (wood.group(1)) {
                case "rift" -> "Rift Wood";
                case "mist" -> "Mist Wood";
                case "dusk" -> "Dusk Wood";
                default -> "Petrified Forest";
            };
        }
        if (FLORA.contains(path)) {
            return "Flora and Crops";
        }
        if (path.endsWith("_ore") || path.endsWith("crystal_cluster")) {
            return "Crystals and Ores";
        }
        if (TERRAIN.contains(path)) {
            return "Rift Terrain";
        }
        if (path.contains("riftstone")) {
            return "Riftstone";
        }
        if (path.startsWith("brass_") || path.equals("engraved_brass")) {
            return "Brass";
        }
        if (CRYSTAL.contains(path)) {
            return "Crystal and Light";
        }
        if (path.contains("anchor") || path.contains("connector")) {
            return "Anchors and Connectors";
        }
        return "Machines";
    }

    static int run(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        Map<String, List<Block>> families = new LinkedHashMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (id.getNamespace().equals(RiftNavigator.MOD_ID)) {
                families.computeIfAbsent(family(id.getPath()), k -> new ArrayList<>()).add(block);
            }
        }
        Direction forward = source.getEntity() != null ? source.getEntity().getDirection() : Direction.NORTH;
        Direction right = forward.getClockWise();
        BlockPos origin = BlockPos.containing(source.getPosition()).relative(forward, ROW_GAP);
        int longest = families.values().stream().mapToInt(List::size).max().orElse(0);

        // Place nette : air sur toute la zone, sur 3 blocs de haut.
        for (int r = -1; r < families.size() * ROW_GAP; r++) {
            for (int i = -2; i < longest * SPACING + 1; i++) {
                for (int dy = 0; dy < 3; dy++) {
                    level.setBlock(origin.relative(forward, r).relative(right, i).above(dy), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        command(source, "kill @e[type=minecraft:text_display,tag=" + TAG + "]");

        int row = 0;
        int count = 0;
        for (Map.Entry<String, List<Block>> entry : families.entrySet()) {
            BlockPos start = origin.relative(forward, row * ROW_GAP);
            Vec3 label = Vec3.atBottomCenterOf(start.relative(right, -2)).add(0, 0.6, 0);
            command(source, String.format(java.util.Locale.ROOT,
                    "summon minecraft:text_display %.2f %.2f %.2f {Tags:[\"%s\"],billboard:\"center\","
                            + "text:'{\"text\":\"%s (%d)\",\"color\":\"light_purple\"}'}",
                    label.x, label.y, label.z, TAG, entry.getKey(), entry.getValue().size()));
            int i = 0;
            for (Block block : entry.getValue()) {
                BlockPos pos = start.relative(right, i * SPACING);
                if (block.defaultBlockState().getFluidState().isSource()) {
                    // un fluide dans un petit bassin de verre, sinon il coule sur toute la galerie
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        level.setBlock(pos.relative(d), Blocks.GLASS.defaultBlockState(), 2);
                    }
                }
                BlockState state = facing(block.defaultBlockState(), forward.getOpposite());
                if (state.hasProperty(BlockStateProperties.PERSISTENT)) {
                    state = state.setValue(BlockStateProperties.PERSISTENT, true); // feuilles loin des buches
                }
                if (block instanceof net.minecraft.world.level.block.CropBlock) {
                    // cultures : terre labouree dessous, au dernier stade
                    level.setBlock(pos.below(), fr.luc.riftnavigator.content.FloraContent.RIFT_FARMLAND.get()
                            .defaultBlockState(), 2);
                    state = ((net.minecraft.world.level.block.CropBlock) block).getStateForAge(
                            ((net.minecraft.world.level.block.CropBlock) block).getMaxAge());
                } else if (block instanceof net.minecraft.world.level.block.BushBlock) {
                    // pousses, herbes, buissons : sol de The Rift dessous
                    level.setBlock(pos.below(), fr.luc.riftnavigator.content.TerrainContent.RIFT_DIRT.get()
                            .defaultBlockState(), 2);
                    if (state.hasProperty(BlockStateProperties.AGE_3)) {
                        state = state.setValue(BlockStateProperties.AGE_3, 3); // buisson mur
                    }
                }
                if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
                    level.setBlock(pos.above(), state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,
                            net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
                }
                level.setBlock(pos, state, 3);
                i++;
                count++;
            }
            row++;
        }
        int total = count;
        int rows = row;
        source.sendSuccess(() -> Component.literal(total + " blocks placed in " + rows + " rows"), true);
        return total;
    }

    /** Tourne le bloc vers le joueur quand il a une orientation. */
    private static BlockState facing(BlockState state, Direction towardPlayer) {
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, towardPlayer);
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.setValue(BlockStateProperties.FACING, towardPlayer);
        }
        return state;
    }

    private static void command(CommandSourceStack source, String command) {
        source.getServer().getCommands().performPrefixedCommand(source.withSuppressedOutput().withPermission(4), command);
    }
}

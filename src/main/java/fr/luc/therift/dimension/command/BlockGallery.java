package fr.luc.therift.dimension.command;

import com.mojang.brigadier.context.CommandContext;
import fr.luc.therift.TheRift;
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
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * {@code /rift blocks} (debug) : pose tous les blocs du mod devant le joueur, une rangee par famille, un bloc sur deux,
 * avec le nom de la famille en texte flottant au debut de chaque rangee (demande de Luc du 20 decembre 2026).
 * Les blocs sont lus dans le registre : un nouveau bloc apparait tout seul dans sa famille. Relancer la commande
 * retire d'abord l'ancienne galerie ; {@code /rift blocks clear} la retire seulement (demande de Luc, meme jour).
 */
final class BlockGallery {
    private static final String TAG = "rift_gallery";
    private static final String BOX_TAG = "rift_gallery_box";
    private static final int SPACING = 2;
    private static final int ROW_GAP = 3;
    private static final Set<String> TERRAIN = Set.of("abyss_stone", "rift_dirt", "rift_grass_block", "rift_water");
    private static final Set<String> CRYSTAL = Set.of("rift_crystal_block", "rift_glass", "rift_glass_pane", "rift_lamp",
            "rift_lantern");

    private BlockGallery() {
    }

    /** Famille d'un bloc, d'apres son identifiant. L'ordre des familles est celui de la premiere rencontree. */
    private static final Set<String> MECHANICS = Set.of("rift_cloud", "floating_crystal", "pulse_mushroom_block",
            "pulse_mushroom_stem", "drift_core");
    private static final Set<String> RIFT_CREATE = Set.of("rift_condenser", "rift_battery", "rift_crusher",
            "rift_press", "rift_mixer", "rift_drill", "rift_workshop", "rift_protector", "rotation_to_rift_converter",
            "rift_to_rotation_converter", "the_rift_anchor");
    private static final Set<String> FLORA = Set.of("rift_farmland", "rift_short_grass", "tall_rift_grass",
            "glow_mushroom", "rift_berry_bush", "mist_bulb_plant", "shard_wheat", "shadow_roots", "lantern_berries");
    private static final java.util.regex.Pattern WOOD = java.util.regex.Pattern.compile(
            "(rift|petrified|crystal|mist|dusk)_(log|wood|planks|slab|stairs|fence|fence_gate|door|trapdoor|leaves|sapling)");

    private static String family(String path) {
        String biome = fr.luc.therift.dimension.content.BiomeContent.FAMILY.get(path);
        if (biome != null) {
            return biome;
        }
        java.util.regex.Matcher wood = WOOD.matcher(path);
        if (wood.matches()) {
            return switch (wood.group(1)) {
                case "rift" -> "Rift Wood";
                case "mist" -> "Mist Wood";
                case "dusk" -> "Dusk Wood";
                default -> "Petrified Forest";
            };
        }
        if (RIFT_CREATE.contains(path) || path.startsWith("rift_conduit")) {
            return "Rift Create";
        }
        if (path.equals("waking_stone") || path.equals("wayfarer_stone")) {
            return "Rift Travel";
        }
        if (path.startsWith("rift_gate")) {
            return "Rift Gate";
        }
        if (path.startsWith("forest_coil") || path.startsWith("forest_workshop") || path.startsWith("forest_lever") || path.startsWith("forest_reactivation") || path.equals("forest_scrap_antenna")) {
            return "Forest Workshop";
        }
        if (fr.luc.therift.dimension.content.AbyssDungeonContent.NAMES.contains(path)) {
            return "Abyss Dungeon";
        }
        if (fr.luc.therift.dimension.content.ReefDungeonContent.MECHANISMS.contains(path)) {
            return "Reef Mechanisms";
        }
        if (fr.luc.therift.dimension.content.CrystalDungeonContent.NAMES.contains(path)) {
            return "Crystal Dungeon Pieces";
        }
        if (path.contains("canvas") || path.startsWith("castaway")) {
            return "Airship Wreck";
        }
        if (path.contains("dungeon_")) {
            return path.contains("reef") ? "Reef Dungeon" : path.contains("forest") ? "Forest Dungeon" : path.contains("crystal") ? "Crystal Dungeon"
                    : path.contains("abyss") ? "Abyss Dungeon" : "Dungeon Mechanisms";
        }
        if (path.equals("dungeon_mechanism") || path.equals("creature_generator")) {
            return "Dungeon Mechanisms";
        }
        if (MECHANICS.contains(path)) {
            return "Rift Mechanics";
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
            if (id.getNamespace().equals(TheRift.MOD_ID)) {
                families.computeIfAbsent(family(id.getPath()), k -> new ArrayList<>()).add(block);
            }
        }
        Direction forward = source.getEntity() != null ? source.getEntity().getDirection() : Direction.NORTH;
        Direction right = forward.getClockWise();
        BlockPos origin = BlockPos.containing(source.getPosition()).relative(forward, ROW_GAP);
        int longest = families.values().stream().mapToInt(List::size).max().orElse(0);
        clearAll(level); // l'ancienne galerie, ou qu'elle soit (si elle est chargee)
        BoundingBox box = BoundingBox.fromCorners(origin.relative(forward, -1).relative(right, -2),
                origin.relative(forward, families.size() * ROW_GAP - 1).relative(right, longest * SPACING).above(2));
        String boxTag = String.format(java.util.Locale.ROOT, "%s_%d_%d_%d_%d_%d_%d", BOX_TAG, box.minX(), box.minY(),
                box.minZ(), box.maxX(), box.maxY(), box.maxZ());

        // Place nette : air sur toute la zone, sur 3 blocs de haut.
        for (int r = -1; r < families.size() * ROW_GAP; r++) {
            for (int i = -2; i < longest * SPACING + 1; i++) {
                for (int dy = 0; dy < 3; dy++) {
                    level.setBlock(origin.relative(forward, r).relative(right, i).above(dy), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        int row = 0;
        int count = 0;
        for (Map.Entry<String, List<Block>> entry : families.entrySet()) {
            BlockPos start = origin.relative(forward, row * ROW_GAP);
            Vec3 label = Vec3.atBottomCenterOf(start.relative(right, -2)).add(0, 0.6, 0);
            command(source, String.format(java.util.Locale.ROOT,
                    "summon minecraft:text_display %.2f %.2f %.2f {Tags:[\"%s\",\"%s\"],billboard:\"center\","
                            + "text:'{\"text\":\"%s (%d)\",\"color\":\"light_purple\"}'}",
                    label.x, label.y, label.z, TAG, boxTag, entry.getKey(), entry.getValue().size()));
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
                    level.setBlock(pos.below(), fr.luc.therift.dimension.content.FloraContent.RIFT_FARMLAND.get()
                            .defaultBlockState(), 2);
                    state = ((net.minecraft.world.level.block.CropBlock) block).getStateForAge(
                            ((net.minecraft.world.level.block.CropBlock) block).getMaxAge());
                } else if (block instanceof net.minecraft.world.level.block.BushBlock) {
                    // pousses, herbes, buissons : sol de The Rift dessous
                    level.setBlock(pos.below(), fr.luc.therift.dimension.content.TerrainContent.RIFT_DIRT.get()
                            .defaultBlockState(), 2);
                    if (state.hasProperty(BlockStateProperties.AGE_3)) {
                        state = state.setValue(BlockStateProperties.AGE_3, 3); // buisson mur
                    }
                }
                if (block instanceof net.minecraft.world.level.block.VineBlock
                        || block instanceof net.minecraft.world.level.block.MultifaceBlock) {
                    // lierre, lichen : une face posee, sinon le bloc est vide
                    state = state.setValue(BlockStateProperties.NORTH, true);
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

    /** {@code /rift blocks clear} : retire la galerie (blocs, sol pose dessous, objets lâchés, noms des rangées). */
    static int clear(CommandContext<CommandSourceStack> ctx) {
        int removed = clearAll(ctx.getSource().getLevel());
        ctx.getSource().sendSuccess(() -> Component.literal(removed > 0 ? "Gallery removed (" + removed + " blocks)"
                : "No gallery found (it must be loaded in this dimension)"), true);
        return removed;
    }

    /**
     * Retire toutes les galeries chargees de ce monde. La zone de chaque galerie est gardee dans un tag de ses noms de
     * rangee ({@code rift_gallery_box_x1_y1_z1_x2_y2_z2}). Le sol remplace sous les plantes (terre, terre labouree) reprend
     * le bloc d'un voisin non touche.
     */
    private static int clearAll(ServerLevel level) {
        List<Display.TextDisplay> labels = new ArrayList<>();
        level.getEntities(EntityTypeTest.forClass(Display.TextDisplay.class), e -> e.getTags().contains(TAG), labels);
        Set<BoundingBox> boxes = new java.util.HashSet<>();
        for (Display.TextDisplay label : labels) {
            for (String tag : label.getTags()) {
                if (tag.startsWith(BOX_TAG + "_")) {
                    String[] v = tag.substring(BOX_TAG.length() + 1).split("_");
                    if (v.length == 6) {
                        try {
                            boxes.add(new BoundingBox(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2]),
                                    Integer.parseInt(v[3]), Integer.parseInt(v[4]), Integer.parseInt(v[5])));
                        } catch (NumberFormatException ignored) {
                            // tag abime : on ne retire que le nom
                        }
                    }
                }
            }
            label.discard();
        }
        int removed = 0;
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (BoundingBox box : boxes) {
            // sol sous la galerie : terre et terre labouree posees par /rift blocks
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    BlockPos ground = new BlockPos(x, box.minY() - 1, z);
                    if (isGallerySoil(level.getBlockState(ground))) {
                        for (Direction d : Direction.Plane.HORIZONTAL) {
                            BlockState neighbor = level.getBlockState(ground.relative(d));
                            if (!isGallerySoil(neighbor) && neighbor.isSolid()) {
                                level.setBlock(ground, neighbor, flags);
                                break;
                            }
                        }
                    }
                }
            }
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                if (!level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags);
                    removed++;
                }
            }
            AABB area = AABB.of(box).inflate(1);
            level.getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
        }
        return removed;
    }

    private static boolean isGallerySoil(BlockState state) {
        return state.is(fr.luc.therift.dimension.content.TerrainContent.RIFT_DIRT.get())
                || state.is(fr.luc.therift.dimension.content.FloraContent.RIFT_FARMLAND.get());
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

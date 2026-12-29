package fr.luc.therift.dimension.respawn;

import fr.luc.therift.TheRift;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * Matieres du terrain vu de pres sur la carte des eveils, un pixel par bloc ({@link WakingDetail}). Code d'une colonne : 0 pas relevee, {@link #VOID},
 * rang de la matiere + {@link #FIRST}, ou {@link #COLOR} et la couleur de carte d'un bloc qui n'est pas du mod. Les codes sont sauvegardes : une nouvelle
 * matiere s'ajoute a la fin de {@link #ALL}, jamais au milieu. Memes tons que {@code MATTER} dans {@code tools/make_waking_chart.js}.
 */
public record WakingMatter(Kind kind, Pattern names, int[] day, int[] night) {
    public static final int VOID = 1, FIRST = 2, COLOR = 0x40;

    public enum Kind { PLAIN, WATER, TREE, GRASS, BUILT }

    private static WakingMatter of(Kind kind, String names, int d0, int d1, int d2, int n0, int n1, int n2) {
        return new WakingMatter(kind, Pattern.compile(names), new int[]{d0, d1, d2}, new int[]{n0, n1, n2});
    }

    /** Base, ombre et lumiere, de jour puis de nuit. La premiere dont le nom convient ; a defaut, la pierre. */
    public static final List<WakingMatter> ALL = List.of(
            of(Kind.PLAIN, "^$", 0xA99CAE, 0x7E7088, 0xCCC0C8, 0x7E74A4, 0x544A7A, 0xB0A6D0), // pierre
            of(Kind.WATER, "water$|kelp", 0x8A78C8, 0x6E5CB0, 0xB9AEE6, 0x7A4CF0, 0x5A34C4, 0xC9A4FF),
            of(Kind.TREE, "crystal_leaves", 0xA9CBD4, 0x7DA2B4, 0xDDF0EE, 0x86B8D8, 0x4E7CAE, 0xD4F2FF),
            of(Kind.TREE, "rift_leaves", 0x9A70C8, 0x714C9E, 0xC29CE4, 0x8A58D0, 0x5A349A, 0xC090FF),
            of(Kind.TREE, "dusk_leaves", 0xC27CC0, 0x945496, 0xE4AADC, 0xB45AC8, 0x783690, 0xEE9CF4),
            of(Kind.TREE, "mist_leaves", 0x5FA9AE, 0x40828C, 0x92D0CC, 0x3E9CB4, 0x246C8A, 0x86DCE4),
            of(Kind.TREE, "bleached_coral", 0xDAD2CC, 0xAFA3A6, 0xF4EEE6, 0xB8B0CC, 0x7C7298, 0xE8E2F4),
            of(Kind.TREE, "amber_coral|sponge", 0xE59332, 0xB56A28, 0xF8C070, 0xE88C38, 0x9C5230, 0xFFC478),
            of(Kind.TREE, "turquoise_coral", 0x3FA3AE, 0x2A7A8A, 0x7CD0D0, 0x2EA4C0, 0x1C6C90, 0x7CE4F0),
            of(Kind.TREE, "rose_coral|anemone", 0xD96A92, 0xA84870, 0xF09CB8, 0xD85A9C, 0x943C7C, 0xFF9CCC),
            of(Kind.TREE, "crimson|tendrils|red_bulb", 0xB83A58, 0x842840, 0xE8708A, 0xC03060, 0x7A1C48, 0xF87098),
            of(Kind.TREE, "pulse_mushroom_block", 0x8C7CC8, 0x655698, 0xB8ACE8, 0x8468E0, 0x5440A0, 0xC0ACFF),
            of(Kind.GRASS, "golden_moss|golden_grass", 0xDCAE4E, 0xB98634, 0xF0CF7C, 0xC9892F, 0x8F5A2C, 0xFFC75E),
            of(Kind.GRASS, "abyss_moss|black_fern", 0x5D4A78, 0x463660, 0x7D679A, 0x4A2F80, 0x331F5E, 0x7A55C0),
            of(Kind.PLAIN, "flower$|berries$|berry_bush|glow_mushroom|bulb", 0xE0B45A, 0xB98634, 0xF4D98C, 0xE8A848, 0xA86C34, 0xFFD98A),
            of(Kind.PLAIN, "wheat|shadow_roots$|farmland", 0xD2B878, 0xA88C54, 0xEAD8A0, 0xB89A62, 0x7E6448, 0xE6CC90),
            of(Kind.GRASS, "grass|moss_carpet|ivy|moss_block|hanging_roots", 0x6AA88F, 0x4A8878, 0x8EC2A2, 0x3A8A9E, 0x255F7A, 0x5CC2C8),
            of(Kind.BUILT, "worn_airship_canvas", 0xC4AE98, 0x8E7568, 0xE2D2BA, 0xA592B8, 0x695884, 0xD2C4DC),
            of(Kind.BUILT, "canvas", 0xDCCBB0, 0xA38C7A, 0xF6EBD4, 0xC4B4D4, 0x7E6C9C, 0xF0E6F6),
            of(Kind.BUILT, "brass|ember|reef_bronze|reef_sluice|reef_grille|reef_valve|reef_wheel|reef_gong", 0xC08E48, 0x865C34, 0xE8C480, 0xC48838, 0x7A4C34, 0xF4CC7C),
            of(Kind.PLAIN, "reef_sand|shell_gravel|giant_shell", 0xEAD6AE, 0xC8AC84, 0xF8ECCF, 0xC4A080, 0x8C6C68, 0xF0D4AC),
            of(Kind.PLAIN, "rift_ash|ash_", 0xC9C1C4, 0xA1979F, 0xE4DEDC, 0x9A94B6, 0x6A648C, 0xC8C2E0),
            of(Kind.PLAIN, "crystal_sand", 0xE6C0E0, 0xC394C4, 0xF6DFF0, 0xB478C8, 0x7E4C9C, 0xE4B0F4),
            of(Kind.PLAIN, "magenta_crystal", 0xD86CD0, 0xA4489E, 0xF4AAEC, 0xE060E0, 0x9438A4, 0xFFB0FF),
            of(Kind.PLAIN, "cyan_crystal", 0x6CC0DC, 0x4690B4, 0xACE4F4, 0x4CB8E8, 0x2C7AB4, 0xA8F0FF),
            of(Kind.PLAIN, "pink_banded|mauve_banded|geode|^banded", 0xCFA0C4, 0xA27698, 0xE8C6DE, 0x9C64B4, 0x6A4288, 0xCC98E0),
            of(Kind.TREE, "petrified_|bone_log|dead_rift", 0xC6BDAE, 0x8E8480, 0xE6DFD0, 0xACA4C4, 0x6C6488, 0xDAD4EC),
            of(Kind.PLAIN, "rift_cloud", 0xE9DFF2, 0xC8BCDC, 0xFBF6FC, 0xBCA8F0, 0x8C74CC, 0xE4D8FF),
            of(Kind.BUILT, "reef_", 0xD9C3A0, 0xA48A70, 0xF2E3C4, 0xB8A0B0, 0x786484, 0xE6D2D4),
            of(Kind.BUILT, "forest_|rift_slate", 0x837A92, 0x5A5270, 0xACA4B6, 0x6A648E, 0x423C66, 0x9C96C2),
            of(Kind.BUILT, "glass|crystal|lamp|lantern", 0x9C8CD8, 0x7464B0, 0xCFC4F4, 0x8A6CF4, 0x5C40BC, 0xCDB8FF),
            of(Kind.BUILT, "dusk_", 0xA8604E, 0x743C3C, 0xCC8A68, 0xA0506A, 0x642C50, 0xD88890),
            of(Kind.BUILT, "mist_|bone_", 0xD0BFA4, 0x988672, 0xEADFC6, 0xB4A8C0, 0x74688C, 0xDDD4E4),
            of(Kind.BUILT, "planks|log$|wood$|rift_stairs|rift_slab|rift_fence|trapdoor|trunk|crates|timber", 0x8C5A86, 0x603A60, 0xB484AA, 0x8A4E9C, 0x542C6A, 0xBC82CC),
            of(Kind.BUILT, "temple|white_banded", 0xDCD2BC, 0xA49684, 0xF6F0DE, 0xBCB2CC, 0x786E94, 0xE8E2F2),
            of(Kind.PLAIN, "dirt$|gravel", 0x7C9590, 0x5C7478, 0x9AAEA2, 0x4C7296, 0x344E74, 0x70A0B8),
            of(Kind.PLAIN, "abyss", 0x77647E, 0x54445E, 0x94829A, 0x54407E, 0x382858, 0x7660A4));

    private static final Pattern UNSEEN = Pattern.compile("^(light|barrier|structure_void|structure_block)$");
    private static final Map<Block, Byte> CODES = new ConcurrentHashMap<>();

    /** {@link #VOID} pour ce qui ne se voit pas : on regarde le bloc d'en dessous. */
    static byte code(BlockState state) {
        return CODES.computeIfAbsent(state.getBlock(), block -> {
            final ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (block.defaultBlockState().isAir() || UNSEEN.matcher(id.getPath()).matches()) {
                return (byte) VOID;
            }
            if (id.getNamespace().equals(TheRift.MOD_ID)) {
                return (byte) named(id.getPath());
            }
            final int color = block instanceof LiquidBlock && block.defaultBlockState().getFluidState().is(FluidTags.WATER) ? MapColor.WATER.id : block.defaultMapColor().id;
            return (byte) (color == 0 ? named(id.getPath()) : COLOR | color & 0x3F);
        });
    }

    /** Code de la matiere d'un bloc du mod, d'apres son nom. */
    public static int named(String name) {
        for (int i = 1; i < ALL.size(); i++) {
            if (ALL.get(i).names.matcher(name).find()) {
                return FIRST + i;
            }
        }
        return FIRST;
    }

    public static Kind kind(int code) {
        return code >= COLOR ? (code & 0x3F) == MapColor.WATER.id ? Kind.WATER : (code & 0x3F) == MapColor.PLANT.id ? Kind.TREE : Kind.PLAIN
                : ALL.get(Math.clamp(code - FIRST, 0, ALL.size() - 1)).kind;
    }
}

package fr.luc.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.luc.therift.TheRift;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Ruines propres a chaque biome de The Rift (demande de Luc du 22 decembre 2026 : « divers ruines pour rendre davantage
 * vivants et uniques les biomes »), en plus des ruines communes de {@link RuinFeature}. Le type est dans la
 * configuration ({@code type}, voir make_rift_world.py) :
 * <ul>
 *     <li>iles ordinaires : {@code airship_wreck} (coque de dirigeable echouee), {@code camp} (campement abandonne),
 *     {@code standing_stones} (cercle de pierres levees) ;</li>
 *     <li>recifs : {@code aqueduct} (aqueduc brise qui deverse de l'eau de faille), {@code terrace_shrine} (sanctuaire en
 *     terrasses, bassin et fleurs-lanternes), {@code buried_statue} (tete de statue enfouie, mousse et lierre) ;</li>
 *     <li>foret petrifiee : {@code watchtower} (tour de guet effondree), {@code ossuary} (ossuaire d'os et de cendre),
 *     {@code fallen_avenue} (allee de piliers tombes), {@code graves} (tombes d'ardoise) ;</li>
 *     <li>champs de cristaux : {@code obelisk} (obelisque incruste de cristal), {@code observatory} (anneau
 *     d'observatoire brise), {@code buried_stair} (escalier de temple ensable, dunes seulement), {@code geode_altar}
 *     (autel sous une demi-geode) ;</li>
 *     <li>abime : {@code broken_bridge} (pont brise au-dessus du vide, au bord d'une ile), {@code oozing_altar} (autel
 *     suintant aux bulbes rouges), {@code cages} (cages de fer), {@code palisade} (restes de palissade).</li>
 * </ul>
 * Comme {@link RuinFeature} : refusee en pente, au-dessus de l'eau ou au bord du vide (sauf le pont, qui le cherche) ;
 * chaque bloc pose au sol a sa fondation jusqu'au vrai sol, rien ne flotte ; tout tient a 12 blocs de l'origine (zone
 * qu'un element peut modifier). Coffre avec la table de butin {@code loot} sur une partie des ruines.
 */
public final class BiomeRuinFeature extends Feature<BiomeRuinFeature.Config> {
    public record Config(String type, Optional<ResourceLocation> loot) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("type").forGetter(Config::type),
                ResourceLocation.CODEC.optionalFieldOf("loot").forGetter(Config::loot)
        ).apply(instance, Config::new));
    }

    /** Fondation : profondeur maximale jusqu'au sol. */
    private static final int MAX_FOUNDATION = 8;
    /** Debug : journal de chaque ruine posee (propriete systeme {@code therift.logRuins}). */
    private static final boolean LOG_RUINS = Boolean.getBoolean("therift.logRuins");

    public BiomeRuinFeature(Codec<Config> codec) {
        super(codec);
    }

    // --- Blocs ---

    private static BlockState b(String id) {
        final ResourceLocation key = id.contains(":") ? ResourceLocation.parse(id) : TheRift.id(id);
        return BuiltInRegistries.BLOCK.get(key).defaultBlockState();
    }

    private static BlockState axis(String id, Direction.Axis axis) {
        final BlockState s = b(id);
        return s.hasProperty(RotatedPillarBlock.AXIS) ? s.setValue(RotatedPillarBlock.AXIS, axis) : s;
    }

    private static BlockState slab(String id) {
        return b(id).setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    }

    private static BlockState stairs(String id, Direction facing) {
        return b(id).setValue(StairBlock.FACING, facing);
    }

    private static BlockState pick(RandomSource random, String... ids) {
        return b(ids[random.nextInt(ids.length)]);
    }

    // --- Chantier : blocs poses, fondations, decor ---

    private static final class Build {
        final WorldGenLevel level;
        final RandomSource random;
        final Config config;
        final BlockPos origin;
        /** Hauteur du sol de la ruine (premier bloc au-dessus du sol moyen). */
        final int y;
        final List<BlockPos> placed = new ArrayList<>();

        Build(WorldGenLevel level, RandomSource random, Config config, BlockPos origin, int y) {
            this.level = level;
            this.random = random;
            this.config = config;
            this.origin = origin;
            this.y = y;
        }

        BlockPos at(int dx, int dy, int dz) {
            return new BlockPos(origin.getX() + dx, y + dy, origin.getZ() + dz);
        }

        /** Pose un bloc s'il remplace de l'air ou une plante. */
        void put(BlockPos pos, BlockState state) {
            if (level.getBlockState(pos).canBeReplaced()) {
                level.setBlock(pos, state, 2);
                placed.add(pos.immutable());
            }
        }

        /** Pose un bloc, meme dans le sol (piece enfouie). */
        void force(BlockPos pos, BlockState state) {
            if (!level.getBlockState(pos).is(BlockTags.FEATURES_CANNOT_REPLACE)) {
                level.setBlock(pos, state, 2);
                placed.add(pos.immutable());
            }
        }

        /** Remplit sous {@code pos} jusqu'au sol. */
        void foundation(BlockPos pos, BlockState state) {
            final BlockPos.MutableBlockPos p = pos.mutable().move(Direction.DOWN);
            for (int i = 0; i < MAX_FOUNDATION && level.getBlockState(p).canBeReplaced(); i++) {
                level.setBlock(p, state, 2);
                placed.add(p.immutable());
                p.move(Direction.DOWN);
            }
        }

        /** Vrai si le sol est a {@value #MAX_FOUNDATION} blocs au plus sous {@code pos} (sinon le bloc flotterait). */
        boolean reaches(BlockPos pos) {
            final BlockPos.MutableBlockPos p = pos.mutable().move(Direction.DOWN);
            for (int i = 0; i < MAX_FOUNDATION; i++, p.move(Direction.DOWN)) {
                if (!level.getBlockState(p).canBeReplaced()) {
                    return true;
                }
            }
            return false;
        }

        /** Bloc pose au sol : fondation puis le bloc ; rien si le sol est trop loin (bord du vide). */
        void ground(BlockPos pos, BlockState state, BlockState under) {
            if (!reaches(pos)) {
                return;
            }
            foundation(pos, under);
            put(pos, state);
        }

        /** Colonne de {@code h} blocs posee au sol en (dx, dz), a partir de la hauteur dy ; rien au-dessus du vide. */
        void column(int dx, int dy, int dz, int h, BlockState state) {
            final BlockPos base = at(dx, dy, dz);
            if (!reaches(base)) {
                return;
            }
            foundation(base, state);
            for (int i = 0; i < h; i++) {
                put(base.above(i), state);
            }
        }

        void chest(BlockPos pos, Direction facing, String fallback) {
            final ResourceLocation table = config.loot().orElse(TheRift.id(fallback));
            level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), 2);
            if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container) {
                container.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, table), random.nextLong());
            }
            placed.add(pos);
        }

        /** Decor sur le dessus des blocs poses (mousse, cendre, grappes), une chance sur {@code 1 / chance}. */
        void decorate(float chance, BlockState... states) {
            for (BlockPos pos : List.copyOf(placed)) {
                if (random.nextFloat() >= chance) {
                    continue;
                }
                final BlockPos above = pos.above();
                final BlockState state = states[random.nextInt(states.length)];
                if (level.isEmptyBlock(above) && level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP)
                        && state.canSurvive(level, above)) {
                    level.setBlock(above, state, 2);
                }
            }
        }

        /** Lierre sur les faces laterales libres des blocs poses. */
        void ivy(float chance) {
            for (BlockPos pos : List.copyOf(placed)) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (random.nextFloat() >= chance) {
                        continue;
                    }
                    final BlockPos out = pos.relative(side);
                    if (!level.isEmptyBlock(out) || !level.getBlockState(pos).isFaceSturdy(level, pos, side)) {
                        continue;
                    }
                    final BlockState vine = b("rift_ivy").setValue(VineBlock.getPropertyForFace(side.getOpposite()), true);
                    // rideau de 1 a 3 blocs vers le bas
                    final int len = 1 + random.nextInt(3);
                    for (int i = 0; i < len && level.isEmptyBlock(out.below(i)); i++) {
                        if (i > 0 && !level.getBlockState(pos.below(i)).isFaceSturdy(level, pos.below(i), side)) {
                            break;
                        }
                        level.setBlock(out.below(i), vine, 2);
                    }
                }
            }
        }

        /** Barreaux, grilles, barrieres : forme recalculee d'apres les voisins une fois tout pose. */
        void connect(List<BlockPos> positions) {
            for (BlockPos pos : positions) {
                final BlockState state = level.getBlockState(pos);
                level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), 2);
            }
        }
    }

    // --- Sol ---

    /** Dernier bloc de vrai sol sous (x, z), pres de {@code nearY} ; MIN_VALUE si vide, eau ou arbre. */
    private static int groundY(WorldGenLevel level, int x, int z, int nearY) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, nearY + 8, z);
        for (int i = 0; i < 22; i++, pos.move(Direction.DOWN)) {
            final BlockState state = level.getBlockState(pos);
            if (!level.getFluidState(pos).isEmpty()) {
                return Integer.MIN_VALUE;
            }
            if (state.canBeReplaced()) {
                continue;
            }
            if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)) {
                return Integer.MIN_VALUE;
            }
            return pos.getY();
        }
        return Integer.MIN_VALUE;
    }

    /**
     * Hauteur de la ruine pour une emprise rectangulaire (demi-cotes rx, rz) : sol present partout et ecart d'au plus
     * {@code slope} blocs, sinon MIN_VALUE. Hauteur = milieu entre le plus bas et le plus haut, + 1.
     */
    private static int footprint(WorldGenLevel level, BlockPos origin, int rx, int rz, int slope) {
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                final int g = groundY(level, origin.getX() + dx, origin.getZ() + dz, origin.getY());
                if (g == Integer.MIN_VALUE) {
                    return Integer.MIN_VALUE;
                }
                lo = Math.min(lo, g);
                hi = Math.max(hi, g);
            }
        }
        return hi - lo > slope ? Integer.MIN_VALUE : (lo + hi) / 2 + 1;
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        return build(context.level(), context.random(), context.origin(), context.config());
    }

    /** Demi-cote de l'emprise controlee d'un type (le reste ne se pose que la ou le sol est assez pres). */
    static int reach(String type) {
        return switch (type) {
            case "graves", "cages", "camp", "oozing_altar", "buried_statue", "geode_altar", "ossuary" -> 5;
            case "broken_bridge", "obelisk" -> 3;
            default -> 7;
        };
    }

    /** Pente acceptee sous l'emprise d'un type. */
    static int slope(String type) {
        return switch (type) {
            case "buried_stair" -> 6;
            case "camp", "standing_stones", "observatory", "palisade", "obelisk" -> 4;
            default -> 3;
        };
    }

    /** Construit la ruine en {@code origin} (element ou piece de structure {@link RuinStructure}). */
    public static boolean build(WorldGenLevel level, RandomSource random, BlockPos origin, Config config) {
        return build(level, random, origin, config, 0);
    }

    /** Idem, avec {@code extraSlope} blocs de pente toleres en plus (structures : dernier recours avant d'abandonner). */
    public static boolean build(WorldGenLevel level, RandomSource random, BlockPos origin, Config config, int extraSlope) {
        final int y = footprint(level, origin, reach(config.type()), reach(config.type()),
                slope(config.type()) + extraSlope);
        if (y == Integer.MIN_VALUE) {
            return false;
        }
        final Build build = new Build(level, random, config, origin, y);
        final boolean ok = switch (config.type()) {
            case "airship_wreck" -> airshipWreck(build);
            case "camp" -> camp(build);
            case "standing_stones" -> standingStones(build);
            case "aqueduct" -> aqueduct(build);
            case "terrace_shrine" -> terraceShrine(build);
            case "buried_statue" -> buriedStatue(build);
            case "watchtower" -> watchtower(build);
            case "ossuary" -> ossuary(build);
            case "fallen_avenue" -> fallenAvenue(build);
            case "graves" -> graves(build);
            case "obelisk" -> obelisk(build);
            case "observatory" -> observatory(build);
            case "buried_stair" -> buriedStair(build);
            case "geode_altar" -> geodeAltar(build);
            case "broken_bridge" -> brokenBridge(build);
            case "oozing_altar" -> oozingAltar(build);
            case "cages" -> cages(build);
            case "palisade" -> palisade(build);
            default -> false;
        };
        if (ok && LOG_RUINS) {
            TheRift.LOGGER.info("Ruine {} en {} {} {}", config.type(), origin.getX(), y, origin.getZ());
        }
        return ok;
    }

    // --- Iles ordinaires ---

    /** Coque de dirigeable echouee, a moitie enfoncee : membrures, bordage creve, mat couche, toile au sol, coffre. */
    private static boolean airshipWreck(Build b) {
        final Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(b.random);
        final Direction side = along.getClockWise();
        final int half = 4 + b.random.nextInt(3);
        final double radius = 3.2;
        final BlockState rib = axis("rift_log", along.getAxis());
        for (int s = -half; s <= half; s++) {
            final boolean ribRow = (s + half) % 2 == 0;
            // coque inclinee : un cote s'enfonce plus que l'autre
            for (int i = 0; i <= 24; i++) {
                final double a = Math.PI * i / 24;
                final int t = (int) Math.round(-Math.cos(a) * radius);
                final int up = (int) Math.round(Math.sin(a) * radius) - 2;
                final BlockPos pos = b.at(0, up, 0).relative(along, s).relative(side, t);
                if (ribRow) {
                    // membrure : brisee au-dessus d'un certain angle, du cote haut seulement (elle part toujours du sol)
                    if (a > Math.PI * 0.55 && s % 3 == 0) {
                        continue;
                    }
                    if (up < 0) b.force(pos, rib); else b.put(pos, rib);
                } else if (a < Math.PI * 0.42 || (a < Math.PI * 0.6 && b.random.nextFloat() < 0.5f)) {
                    // bordage du flanc bas, creve par endroits
                    if (b.random.nextFloat() < 0.18f) continue;
                    final BlockState plank = b.random.nextFloat() < 0.25f ? b("dusk_planks") : b("rift_planks");
                    if (up < 0) b.force(pos, plank); else b.put(pos, plank);
                }
            }
        }
        // mat couche au sol, de travers, et toile dechiree
        final Direction mast = b.random.nextBoolean() ? side : side.getOpposite();
        final BlockPos foot = b.at(0, 0, 0).relative(along, b.random.nextInt(3) - 1).relative(mast, 4);
        final int len = 5 + b.random.nextInt(3);
        for (int k = 0; k < len; k++) {
            final BlockPos p = foot.relative(mast, k / 2).relative(along, k - len / 2);
            b.ground(p, axis("rift_log", along.getAxis()), b("rift_planks"));
            if (b.random.nextFloat() < 0.7f) {
                final BlockPos cloth = p.relative(mast);
                b.ground(cloth, b.random.nextBoolean() ? b("minecraft:white_wool") : b("minecraft:light_gray_wool"),
                        b("rift_dirt"));
            }
        }
        b.chest(b.at(0, -1, 0).relative(along, b.random.nextInt(3) - 1), along, "chests/crash_island/warehouse_parts");
        b.decorate(0.08f, b("rift_moss_carpet"));
        return true;
    }

    /** Campement abandonne : feu eteint, rondins, tonneaux, tente effondree sur un piquet, coffre parfois. */
    private static boolean camp(Build b) {
        b.put(b.at(0, 0, 0), b("minecraft:campfire").setValue(CampfireBlock.LIT, false));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (b.random.nextFloat() < 0.7f) {
                final BlockPos seat = b.at(0, 0, 0).relative(d, 2);
                b.ground(seat, axis("rift_log", d.getClockWise().getAxis()), b("rift_dirt"));
                b.ground(seat.relative(d.getClockWise()), axis("rift_log", d.getClockWise().getAxis()), b("rift_dirt"));
            }
        }
        final Direction tent = Direction.Plane.HORIZONTAL.getRandomDirection(b.random);
        final BlockPos centre = b.at(0, 0, 0).relative(tent, 4);
        final BlockState cloth = b.random.nextBoolean() ? b("minecraft:brown_wool") : b("minecraft:light_gray_wool");
        // toile tombee au sol (3 x 4), tenue en l'air par un seul piquet encore debout
        for (int a = -1; a <= 1; a++) {
            for (int c = -2; c <= 1; c++) {
                if (b.random.nextFloat() < 0.15f) continue;
                b.ground(centre.relative(tent.getClockWise(), a).relative(tent, c), cloth, b("rift_dirt"));
            }
        }
        final BlockPos pole = centre.relative(tent, 2);
        b.ground(pole, b("rift_fence"), b("rift_dirt"));
        b.put(pole.above(), b("rift_fence"));
        b.put(pole.above(2), cloth);
        final Direction barrels = tent.getOpposite();
        for (int k = 0; k < 2 + b.random.nextInt(2); k++) {
            b.ground(b.at(0, 0, 0).relative(barrels, 3).relative(barrels.getClockWise(), k - 1), b("minecraft:barrel"),
                    b("rift_dirt"));
        }
        if (b.random.nextBoolean()) {
            b.chest(b.at(0, 0, 0).relative(barrels, 4), tent, "chests/crash_island/house");
        }
        b.connect(List.of(pole, pole.above()));
        return true;
    }

    /** Cercle de pierres levees, une tombee, un trilithe, pierre plate et lanterne au centre. */
    private static boolean standingStones(Build b) {
        final int count = 7 + b.random.nextInt(4);
        final double radius = 5 + b.random.nextInt(2);
        final double phase = b.random.nextDouble() * Math.PI * 2;
        final int fallen = b.random.nextInt(count);
        for (int i = 0; i < count; i++) {
            final double a = phase + i * Math.PI * 2 / count;
            final int dx = (int) Math.round(Math.cos(a) * radius), dz = (int) Math.round(Math.sin(a) * radius);
            final BlockState stone = pick(b.random, "riftstone", "mossy_riftstone", "mossy_riftstone", "cobbled_riftstone");
            if (i == fallen) {
                final Direction out = Direction.getNearest(Math.cos(a), 0, Math.sin(a));
                for (int k = 0; k < 3; k++) {
                    b.ground(b.at(dx, 0, dz).relative(out, k), stone, stone);
                }
                continue;
            }
            b.column(dx, 0, dz, 2 + b.random.nextInt(3), stone);
        }
        // trilithe : deux pierres de 3 et un linteau pose sur les deux
        final Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(b.random);
        final BlockPos t = b.at(0, 0, 0).relative(d, 3);
        final BlockState stone = b("riftstone");
        b.column(t.relative(d.getClockWise()).getX() - b.origin.getX(), 0, t.relative(d.getClockWise()).getZ() - b.origin.getZ(), 3, stone);
        b.column(t.relative(d.getCounterClockWise()).getX() - b.origin.getX(), 0,
                t.relative(d.getCounterClockWise()).getZ() - b.origin.getZ(), 3, stone);
        for (int k = -1; k <= 1; k++) {
            b.put(t.relative(d.getClockWise(), k).above(3), b("mossy_riftstone"));
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                b.foundation(b.at(dx, 0, dz), b("riftstone"));
                b.force(b.at(dx, -1, dz), b("polished_riftstone"));
            }
        }
        b.put(b.at(0, 0, 0), b("chiseled_riftstone"));
        b.put(b.at(0, 1, 0), b("rift_lantern"));
        b.decorate(0.12f, b("rift_moss_carpet"));
        return true;
    }

    // --- Recifs ---

    /** Aqueduc brise : piles en arches, canal sur le dessus, rompu a un bout ; l'eau de faille tombe en cascade. */
    private static boolean aqueduct(Build b) {
        final Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(b.random);
        final Direction side = along.getClockWise();
        final int half = 6 + b.random.nextInt(2);
        final int top = 6 + b.random.nextInt(3);
        final BlockState brick = b("riftstone_bricks");
        final BlockState mossy = b("mossy_riftstone");
        // le canal s'arrete au-dessus d'une pile du cote rompu : il porte toujours sur une pile
        final int broken = b.random.nextBoolean() ? 1 : -1;
        final int end = half - 2;
        for (int s = -half; s <= half; s++) {
            final boolean pier = Math.floorMod(s + half, 4) == 0;
            if (s * broken > end) {
                // morceaux tombes sous la rupture
                if (pier || b.random.nextFloat() < 0.5f) {
                    b.ground(b.at(0, 0, 0).relative(along, s).relative(side, b.random.nextInt(3) - 1), mossy, brick);
                }
                continue;
            }
            for (int t = -1; t <= 1; t++) {
                final BlockPos col = b.at(0, 0, 0).relative(along, s).relative(side, t);
                if (pier) {
                    b.foundation(col, brick);
                    for (int h = 0; h < top; h++) {
                        b.put(col.above(h), b.random.nextFloat() < 0.3f ? mossy : brick);
                    }
                } else {
                    // voute : deux blocs sous le canal pres des piles
                    final int toPier = Math.min(Math.floorMod(s + half, 4), 4 - Math.floorMod(s + half, 4));
                    if (toPier == 1) {
                        b.put(col.above(top - 1), brick);
                    }
                }
                // canal : fond et rebords
                b.put(col.above(top), brick);
                if (t != 0) {
                    b.put(col.above(top + 1), b.random.nextFloat() < 0.25f ? mossy : brick);
                }
            }
        }
        // eau de faille dans le canal, qui deborde par la rupture
        final BlockPos water = b.at(0, top + 1, 0).relative(along, end * broken);
        b.level.setBlock(water, b("rift_water"), 2);
        b.level.scheduleTick(water, b.level.getFluidState(water).getType(), 1);
        b.ivy(0.06f);
        return true;
    }

    /** Sanctuaire en trois terrasses, bassin d'eau de faille au sommet, jardinieres de fleurs-lanternes dorees. */
    private static boolean terraceShrine(Build b) {
        final BlockState stone = b("polished_riftstone");
        final BlockState brick = b("riftstone_bricks");
        for (int level = 0; level < 3; level++) {
            final int r = 6 - 2 * level;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    final BlockPos pos = b.at(dx, level, dz);
                    if (level == 0) {
                        b.foundation(pos, brick);
                    }
                    final boolean edge = Math.max(Math.abs(dx), Math.abs(dz)) == r;
                    // breches dans la terrasse du milieu seulement (celle du haut tient le bassin)
                    if (edge && b.random.nextFloat() < 0.12f && level == 1) {
                        continue;
                    }
                    b.put(pos, edge ? brick : stone);
                }
            }
            // jardinieres aux coins : mousse doree et fleur-lanterne
            if (level < 2) {
                for (int cx = -1; cx <= 1; cx += 2) {
                    for (int cz = -1; cz <= 1; cz += 2) {
                        final BlockPos planter = b.at(cx * (r - 1), level + 1, cz * (r - 1));
                        b.put(planter, b("golden_moss_block"));
                        b.put(planter.above(), b("golden_lantern_flower"));
                    }
                }
            }
        }
        // bassin : creux de 3 x 3 au sommet, rempli d'eau de faille, lanternes autour
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                b.level.setBlock(b.at(dx, 2, dz), b("rift_water"), 2);
            }
        }
        for (int cx = -2; cx <= 2; cx += 4) {
            for (int cz = -2; cz <= 2; cz += 4) {
                b.put(b.at(cx, 3, cz), b("rift_lantern"));
            }
        }
        b.decorate(0.1f, b("golden_moss_carpet"));
        return true;
    }

    /** Tete de statue geante enfouie jusqu'au menton, yeux de lampe, mousse et lierre ; doigts qui sortent du sol. */
    private static boolean buriedStatue(Build b) {
        final Direction face = Direction.Plane.HORIZONTAL.getRandomDirection(b.random);
        final Direction side = face.getClockWise();
        for (int w = -2; w <= 2; w++) {
            for (int d = -2; d <= 2; d++) {
                for (int h = -2; h <= 4; h++) {
                    // tete arrondie : coins coupes en haut
                    if (h == 4 && (Math.abs(w) == 2 || Math.abs(d) == 2)) continue;
                    if (Math.abs(w) == 2 && Math.abs(d) == 2 && h >= 3) continue;
                    final BlockPos pos = b.at(0, h, 0).relative(side, w).relative(face, d);
                    final BlockState stone = b.random.nextFloat() < 0.45f ? b("mossy_riftstone") : b("riftstone");
                    if (h < 0) b.force(pos, stone); else b.put(pos, stone);
                }
            }
        }
        // visage : yeux en lampes, nez, bouche dans le sol
        for (int w = -1; w <= 1; w += 2) {
            b.level.setBlock(b.at(0, 2, 0).relative(side, w).relative(face, 2), b("rift_lamp"), 2);
        }
        b.level.setBlock(b.at(0, 1, 0).relative(face, 3), b("chiseled_riftstone"), 2);
        b.placed.add(b.at(0, 1, 0).relative(face, 3));
        // main : quatre doigts et la paume
        final BlockPos hand = b.at(0, 0, 0).relative(face, 4).relative(side, b.random.nextBoolean() ? 3 : -3);
        for (int f = 0; f < 4; f++) {
            final BlockPos finger = hand.relative(side, f - 1);
            b.foundation(finger, b("riftstone"));
            for (int h = 0; h < 1 + b.random.nextInt(3); h++) {
                b.put(finger.above(h), b("mossy_riftstone"));
            }
        }
        b.ivy(0.25f);
        b.decorate(0.3f, b("golden_moss_carpet"), b("rift_moss_carpet"));
        return true;
    }

    // --- Foret petrifiee ---

    /** Tour de guet effondree : bois petrifie aux angles, ardoise, sommet en dents de scie ; un pan tombe au sol. */
    private static boolean watchtower(Build b) {
        final Direction fall = Direction.Plane.HORIZONTAL.getRandomDirection(b.random);
        final int top = 7 + b.random.nextInt(5);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                final boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                final boolean wall = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (!wall) {
                    b.foundation(b.at(dx, 0, dz), b("rift_slate"));
                    b.force(b.at(dx, -1, dz), b("polished_rift_slate"));
                    continue;
                }
                // plus bas du cote ou la tour est tombee
                final double lean = (dx * fall.getStepX() + dz * fall.getStepZ()) / 2.0;
                int h = (int) Math.round(top * (0.65 - 0.35 * lean)) - b.random.nextInt(3);
                if (corner) h += 2;
                final BlockState state = corner ? axis("petrified_log", Direction.Axis.Y)
                        : b.random.nextFloat() < 0.3f ? b("cobbled_rift_slate") : b("rift_slate_bricks");
                b.column(dx, 0, dz, Math.max(1, h), state);
            }
        }
        // porte en face de la chute
        final Direction door = fall.getOpposite();
        for (int h = 0; h < 2; h++) {
            b.level.setBlock(b.at(0, h, 0).relative(door, 2), Blocks.AIR.defaultBlockState(), 2);
        }
        // haut de la tour couche au sol
        for (int k = 3; k < 3 + 4 + b.random.nextInt(3); k++) {
            for (int t = -1; t <= 1; t++) {
                if (b.random.nextFloat() < 0.35f) continue;
                final BlockPos pos = b.at(0, 0, 0).relative(fall, k).relative(fall.getClockWise(), t);
                b.ground(pos, t == 0 ? axis("petrified_log", fall.getAxis()) : b("rift_slate_bricks"), b("rift_slate"));
            }
        }
        if (b.random.nextFloat() < 0.6f) {
            b.chest(b.at(1, 0, 1), door, "chests/ruin");
        }
        b.decorate(0.35f, b("rift_ash_layer"));
        return true;
    }

    /** Ossuaire : salle d'os sans toit, piliers de bois d'os, tas d'os, cendre, coffre. */
    private static boolean ossuary(Build b) {
        final Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(b.random);
        final Direction side = along.getClockWise();
        for (int s = -3; s <= 3; s++) {
            for (int t = -2; t <= 2; t++) {
                final BlockPos base = b.at(0, 0, 0).relative(along, s).relative(side, t);
                final boolean corner = Math.abs(s) == 3 && Math.abs(t) == 2;
                final boolean wall = Math.abs(s) == 3 || Math.abs(t) == 2;
                // sol de cendre, un peu enfonce
                b.foundation(base.below(), b("rift_ash"));
                b.force(base.below(), b("rift_ash"));
                if (corner) {
                    b.column(base.getX() - b.origin.getX(), 0, base.getZ() - b.origin.getZ(), 4 + b.random.nextInt(2),
                            axis("bone_log", Direction.Axis.Y));
                } else if (wall && !(s == -3 && t == 0)) {
                    final int h = 1 + b.random.nextInt(3);
                    for (int y = 0; y < h; y++) b.put(base.above(y), b("bone_planks"));
                } else if (!wall && b.random.nextFloat() < 0.25f) {
                    b.put(base, axis("minecraft:bone_block", b.random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Y));
                }
            }
        }
        b.chest(b.at(0, 0, 0).relative(along, 2), along.getOpposite(), "chests/ruin");
        b.put(b.at(0, 0, 0).relative(along, 2).relative(side, 1), b("minecraft:skeleton_skull"));
        b.decorate(0.4f, b("rift_ash_layer"));
        return true;
    }

    /** Allee de piliers : deux rangees, la plupart brises, quelques-uns couches ; dallage sous la cendre. */
    private static boolean fallenAvenue(Build b) {
        final Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(b.random);
        final Direction side = along.getClockWise();
        for (int s = -6; s <= 6; s++) {
            for (int t = -1; t <= 1; t++) {
                if (b.random.nextFloat() < 0.3f) continue;
                final BlockPos pos = b.at(0, -1, 0).relative(along, s).relative(side, t);
                b.foundation(pos, b("rift_slate"));
                b.force(pos, b("forest_dungeon_paving"));
            }
        }
        for (int s = -6; s <= 6; s += 3) {
            for (int t = -3; t <= 3; t += 6) {
                final BlockPos base = b.at(0, 0, 0).relative(along, s).relative(side, t);
                if (b.random.nextFloat() < 0.3f) {
                    // pilier tombe en travers de l'allee ou vers l'exterieur
                    final Direction dir = t < 0 ? side.getOpposite() : side;
                    final Direction to = b.random.nextBoolean() ? dir : dir.getOpposite();
                    b.ground(base, axis("forest_dungeon_pillar", Direction.Axis.Y), b("rift_slate"));
                    for (int k = 1; k <= 3; k++) {
                        b.ground(base.relative(to, k), axis("forest_dungeon_pillar", to.getAxis()), b("rift_slate"));
                    }
                } else {
                    b.column(base.getX() - b.origin.getX(), 0, base.getZ() - b.origin.getZ(), 2 + b.random.nextInt(5),
                            axis("forest_dungeon_pillar", Direction.Axis.Y));
                }
            }
        }
        b.decorate(0.45f, b("rift_ash_layer"));
        return true;
    }

    /** Tombes d'ardoise en rangees : stele, dalle, parfois une lanterne ; une stele plus grande au bout. */
    private static boolean graves(Build b) {
        final Direction face = Direction.Plane.HORIZONTAL.getRandomDirection(b.random);
        final Direction side = face.getClockWise();
        for (int row = -1; row <= 1; row++) {
            for (int col = -2; col <= 2; col += 2) {
                if (b.random.nextFloat() < 0.25f) continue;
                final BlockPos stele = b.at(0, 0, 0).relative(face, row * 3).relative(side, col);
                b.ground(stele, b.random.nextBoolean() ? b("polished_rift_slate") : b("rift_slate_bricks"), b("rift_slate"));
                if (b.random.nextFloat() < 0.4f) {
                    b.put(stele.above(), slab("polished_rift_slate_slab"));
                }
                for (int k = 1; k <= 2; k++) {
                    b.ground(stele.relative(face, k), slab("rift_slate_brick_slab"), b("rift_slate"));
                }
            }
        }
        final BlockPos big = b.at(0, 0, 0).relative(face, -5);
        b.column(big.getX() - b.origin.getX(), 0, big.getZ() - b.origin.getZ(), 3, b("rift_slate_bricks"));
        b.put(big.above(3), b("forest_dungeon_lamp"));
        b.decorate(0.3f, b("rift_ash_layer"));
        return true;
    }

    // --- Champs de cristaux ---

    /** Obelisque de briques de donjon incrustees de cristal, sur un socle ; parfois brise, la pointe au sol. */
    private static boolean obelisk(Build b) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                final boolean inner = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                b.foundation(b.at(dx, 0, dz), b("crystal_sandstone"));
                b.put(b.at(dx, 0, dz), inner ? b("chiseled_crystal_dungeon_bricks") : b("crystal_dungeon_tiles"));
                if (inner) b.put(b.at(dx, 1, dz), b("crystal_dungeon_bricks"));
            }
        }
        final int h = 8 + b.random.nextInt(7);
        final boolean broken = b.random.nextFloat() < 0.4f;
        final int standing = broken ? h / 2 + b.random.nextInt(2) : h;
        for (int y = 2; y < 2 + standing; y++) {
            final BlockState s = y % 3 == 0 ? b("inlaid_crystal_dungeon_bricks") : b("crystal_dungeon_bricks");
            b.put(b.at(0, y, 0), s);
        }
        if (!broken) {
            b.put(b.at(0, 2 + h, 0), b("cyan_crystal_block"));
            b.put(b.at(0, 3 + h, 0), b("cyan_crystal_cluster").setValue(BlockStateProperties.FACING, Direction.UP));
        } else {
            final Direction fall = Direction.Plane.HORIZONTAL.getRandomDirection(b.random);
            for (int k = 2; k < 2 + (h - standing); k++) {
                final BlockPos pos = b.at(0, 0, 0).relative(fall, k);
                b.ground(pos, k == 1 + (h - standing) ? b("cyan_crystal_block") : b("inlaid_crystal_dungeon_bricks"),
                        b("crystal_sandstone"));
            }
        }
        b.decorate(0.25f, b("cyan_crystal_cluster").setValue(BlockStateProperties.FACING, Direction.UP),
                b("magenta_crystal_cluster").setValue(BlockStateProperties.FACING, Direction.UP));
        return true;
    }

    /** Observatoire : dalle ronde, anneau de laiton vertical brise au sommet (deux arcs tenus au sol), lampe au centre. */
    private static boolean observatory(Build b) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                final double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 6.4 || b.random.nextFloat() < 0.2f) continue;
                b.foundation(b.at(dx, 0, dz), b("crystal_sandstone"));
                b.force(b.at(dx, -1, dz), d > 5.5 ? b("crystal_dungeon_bricks") : b("crystal_dungeon_tiles"));
                if (d > 5.5 && b.random.nextFloat() < 0.4f) b.put(b.at(dx, 0, dz), b("crystal_dungeon_bricks"));
            }
        }
        // anneau vertical de rayon 5 dans un plan tourne au hasard ; il manque un arc au sommet
        final double turn = b.random.nextDouble() * Math.PI;
        final double gap = 0.18 + b.random.nextDouble() * 0.15;
        for (int i = 0; i <= 80; i++) {
            final double a = Math.PI * 2 * i / 80;
            final double up = 5 - 5 * Math.cos(a);
            if (Math.abs(Math.sin(a / 2)) > 1 - gap) continue;
            final double h = 5 * Math.sin(a);
            final BlockPos pos = b.at((int) Math.round(h * Math.cos(turn)), (int) Math.round(up),
                    (int) Math.round(h * Math.sin(turn)));
            b.put(pos, b.random.nextFloat() < 0.8f ? b("engraved_brass") : b("brass_hull_plating"));
        }
        // lampe sur un socle, a cote de l'anneau (qui pose son point bas au centre)
        final BlockPos lamp = b.at((int) Math.round(-3 * Math.sin(turn)), 0, (int) Math.round(3 * Math.cos(turn)));
        b.put(lamp, b("brass_crystal_pillar"));
        b.put(lamp.above(), b("crystal_dungeon_lamp"));
        return true;
    }

    /** Escalier de temple a moitie ensable (dunes seulement) : volee large, murets, porte au sommet. */
    private static boolean buriedStair(Build b) {
        if (GiantTerrain.dunes(b.origin.getX(), b.origin.getZ()) < 0.5) {
            return false;
        }
        final Direction up = Direction.Plane.HORIZONTAL.getRandomDirection(b.random);
        final Direction side = up.getClockWise();
        final int steps = 7;
        for (int s = 0; s < steps; s++) {
            for (int t = -3; t <= 3; t++) {
                final BlockPos base = b.at(0, s - 3, 0).relative(up, s - 3).relative(side, t);
                if (Math.abs(t) == 3) {
                    // murets lateraux
                    b.foundation(base, b("crystal_sandstone"));
                    b.force(base, b("crystal_dungeon_bricks"));
                    b.put(base.above(), b("crystal_dungeon_bricks"));
                    continue;
                }
                b.foundation(base, b("crystal_sandstone"));
                b.force(base, stairs("crystal_dungeon_brick_stairs", up));
                // sable pousse sur les marches basses
                if (s < 3 && b.random.nextFloat() < 0.6f) b.force(base, b("crystal_sand"));
            }
        }
        // palier et porte en haut
        final BlockPos landing = b.at(0, steps - 4, 0).relative(up, steps - 3);
        for (int t = -2; t <= 2; t++) {
            b.foundation(landing.relative(side, t), b("crystal_sandstone"));
            b.force(landing.relative(side, t), b("crystal_dungeon_tiles"));
        }
        for (int t = -2; t <= 2; t += 4) {
            for (int h = 1; h <= 4; h++) b.put(landing.relative(side, t).above(h), axis("crystal_dungeon_pillar", Direction.Axis.Y));
        }
        for (int t = -2; t <= 2; t++) b.put(landing.relative(side, t).above(5), b("inlaid_crystal_dungeon_bricks"));
        b.chest(landing.above(), up.getOpposite(), "chests/ruin");
        return true;
    }

    /** Demi-geode ouverte d'un cote : coquille, cristal dedans, autel au cristal bourgeonnant entoure de grappes. */
    private static boolean geodeAltar(Build b) {
        final Direction open = Direction.Plane.HORIZONTAL.getRandomDirection(b.random);
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int dy = 0; dy <= 5; dy++) {
                    final double d = Math.sqrt(dx * dx + dy * dy * 1.2 + dz * dz);
                    if (d > 5.2) continue;
                    // ouverture : quart de la coupole du cote ouvert
                    if (dx * open.getStepX() + dz * open.getStepZ() > 1.5 && dy >= 1) continue;
                    final BlockPos pos = b.at(dx, dy, dz);
                    if (dy == 0) {
                        b.foundation(pos.below(), b("crystal_sandstone"));
                        b.force(pos.below(), d > 4.2 ? b("geode_shell") : b("crystal_dungeon_tiles"));
                    }
                    if (d > 4.2) b.put(pos, b("geode_shell"));
                    else if (d > 3.4 && dy > 0) b.put(pos, b.random.nextFloat() < 0.8f ? b("cyan_crystal_block") : b("magenta_crystal_block"));
                }
            }
        }
        b.put(b.at(0, 0, 0), b("chiseled_crystal_dungeon_bricks"));
        b.put(b.at(0, 1, 0), b("budding_magenta_crystal"));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            b.put(b.at(0, 0, 0).relative(d), b("magenta_crystal_cluster").setValue(BlockStateProperties.FACING, Direction.UP));
        }
        return true;
    }

    // --- Abime ---

    /** Pont brise au bord de l'ile : piles sur la terre, tablier de bois du crepuscule qui s'arrete au-dessus du vide. */
    private static boolean brokenBridge(Build b) {
        // bord le plus proche : premiere colonne sans sol (vide) dans une direction
        Direction out = null;
        int edge = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int k = 3; k <= 12; k++) {
                final BlockPos p = b.at(0, 0, 0).relative(d, k);
                if (groundY(b.level, p.getX(), p.getZ(), b.y) == Integer.MIN_VALUE
                        && b.level.isEmptyBlock(p.below(24))) {
                    if (out == null || k < edge) {
                        out = d;
                        edge = k;
                    }
                    break;
                }
            }
        }
        if (out == null) {
            return false;
        }
        final Direction side = out.getClockWise();
        final int length = edge + 3 + b.random.nextInt(4);
        for (int s = -3; s <= length; s++) {
            for (int t = -1; t <= 1; t++) {
                final BlockPos deck = b.at(0, 1, 0).relative(out, s).relative(side, t);
                // bout dechiquete
                if (s > length - 2 && b.random.nextFloat() < 0.5f) continue;
                if (s <= edge - 1 && (s % 3 == 0 || s == -3)) {
                    // pile sur la terre
                    b.foundation(deck, b("abyss_dungeon_bricks"));
                }
                b.put(deck, s % 4 == 0 ? b("bone_planks") : b("dusk_planks"));
            }
            for (int t = -1; t <= 1; t += 2) {
                if (b.random.nextFloat() < 0.6f && s < length - 1) {
                    b.put(b.at(0, 2, 0).relative(out, s).relative(side, t), b("dusk_fence"));
                }
            }
        }
        final List<BlockPos> fences = new ArrayList<>();
        for (BlockPos pos : b.placed) {
            if (b.level.getBlockState(pos).is(BlockTags.FENCES)) fences.add(pos);
        }
        b.connect(fences);
        // une pile de briques de chaque cote de l'entree
        for (int t = -2; t <= 2; t += 4) {
            final BlockPos post = b.at(0, 0, 0).relative(out, -3).relative(side, t);
            b.column(post.getX() - b.origin.getX(), 0, post.getZ() - b.origin.getZ(), 3, b("abyss_dungeon_pillar"));
            b.put(post.above(3), b("abyss_dungeon_lamp"));
        }
        return true;
    }

    /** Autel suintant : estrade, piliers aux briques suintantes et lampes, bulbes rouges dans des bacs de mousse. */
    private static boolean oozingAltar(Build b) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                final BlockPos pos = b.at(dx, 0, dz);
                b.foundation(pos, b("abyss_stone"));
                b.put(pos, Math.max(Math.abs(dx), Math.abs(dz)) == 3 ? b("abyss_dungeon_paving") : b("abyss_dungeon_bricks"));
            }
        }
        for (int cx = -3; cx <= 3; cx += 6) {
            for (int cz = -3; cz <= 3; cz += 6) {
                final int h = 2 + b.random.nextInt(3);
                for (int y = 1; y <= h; y++) b.put(b.at(cx, y, cz), b("oozing_abyss_dungeon_bricks"));
                if (b.random.nextBoolean()) b.put(b.at(cx, h + 1, cz), b("abyss_dungeon_lamp"));
            }
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            final BlockPos planter = b.at(0, 1, 0).relative(d, 2);
            b.put(planter, b("abyss_moss"));
            b.put(planter.above(), b("red_bulb"));
        }
        b.put(b.at(0, 1, 0), b("chiseled_abyss_dungeon_bricks"));
        b.put(b.at(0, 2, 0), b("crimson_pulse_mushroom_block"));
        if (b.random.nextBoolean()) b.chest(b.at(1, 1, -1), Direction.Plane.HORIZONTAL.getRandomDirection(b.random), "chests/ruin");
        b.decorate(0.15f, b("abyss_moss_carpet"));
        return true;
    }

    /** Cages de fer : deux a quatre, portes arrachees, une renversee ; un crane dans l'une d'elles. */
    private static boolean cages(Build b) {
        final List<BlockPos> bars = new ArrayList<>();
        final int count = 2 + b.random.nextInt(3);
        for (int c = 0; c < count; c++) {
            final double a = Math.PI * 2 * c / count + b.random.nextDouble();
            final BlockPos centre = b.at((int) Math.round(Math.cos(a) * 3), 0, (int) Math.round(Math.sin(a) * 3));
            final boolean toppled = c == 0 && b.random.nextBoolean();
            final int h = toppled ? 2 : 3;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    final BlockPos floor = centre.offset(dx, -1, dz);
                    b.foundation(floor, b("abyss_stone"));
                    b.force(floor, b("abyss_dungeon_bricks"));
                    final boolean edge = dx != 0 || dz != 0;
                    for (int y = 0; y < h && edge; y++) {
                        if (b.random.nextFloat() < 0.2f) continue;
                        final BlockPos p = centre.offset(dx, y, dz);
                        b.put(p, b("minecraft:iron_bars"));
                        bars.add(p);
                    }
                    if (!toppled) b.put(centre.offset(dx, h, dz), slab("abyss_dungeon_brick_slab"));
                }
            }
            if (c == 1) b.put(centre, b("minecraft:skeleton_skull"));
        }
        // barreaux sans appui (la grille a perdu ses voisins) : retires, rien ne pend
        for (BlockPos p : List.copyOf(bars)) {
            if (b.level.getBlockState(p.below()).canBeReplaced()) {
                b.level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                bars.remove(p);
            }
        }
        b.connect(bars);
        b.decorate(0.12f, b("abyss_moss_carpet"));
        return true;
    }

    /** Restes de palissade : pieux de bois du crepuscule en arc, hauteurs inegales, breche, feu eteint au milieu. */
    private static boolean palisade(Build b) {
        final double radius = 6;
        final double gapAt = b.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 48; i++) {
            final double a = Math.PI * 2 * i / 48;
            final double diff = Math.abs(Math.atan2(Math.sin(a - gapAt), Math.cos(a - gapAt)));
            if (diff < 0.5 || b.random.nextFloat() < 0.2f) continue;
            final int dx = (int) Math.round(Math.cos(a) * radius), dz = (int) Math.round(Math.sin(a) * radius);
            final BlockState log = b.random.nextFloat() < 0.25f ? axis("bone_log", Direction.Axis.Y) : axis("dusk_log", Direction.Axis.Y);
            b.column(dx, 0, dz, 1 + b.random.nextInt(4), log);
        }
        b.put(b.at(0, 0, 0), b("minecraft:campfire").setValue(CampfireBlock.LIT, false));
        // pieux tombes vers l'interieur
        for (int k = 0; k < 3; k++) {
            final double a = b.random.nextDouble() * Math.PI * 2;
            final Direction in = Direction.getNearest(-Math.cos(a), 0, -Math.sin(a));
            final BlockPos start = b.at((int) Math.round(Math.cos(a) * 4.5), 0, (int) Math.round(Math.sin(a) * 4.5));
            for (int s = 0; s < 3; s++) {
                b.ground(start.relative(in.getClockWise(), s - 1), axis("dusk_log", in.getClockWise().getAxis()), b("abyss_stone"));
            }
        }
        b.decorate(0.1f, b("abyss_moss_carpet"));
        return true;
    }

}

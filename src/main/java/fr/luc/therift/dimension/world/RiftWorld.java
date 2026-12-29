package fr.luc.therift.dimension.world;

import com.mojang.serialization.MapCodec;
import fr.luc.therift.TheRift;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Dimension The Rift ({@code therift:rift}, jalon 6a). Les donnees (type de dimension, bruits, biomes, elements) sont
 * generees par {@code tools/make_rift_world.py} ; ici, les trois briques Java du generateur et les constantes de
 * l'ile de crash.
 * <ul>
 *     <li>{@link CrashIslandMask} ({@code therift:crash_island_mask}) : la densite des iles flottantes est coupee
 *     dans la zone de l'ile de crash (et adoucie autour) ;</li>
 *     <li>{@link GiantIslandDensity} ({@code therift:giant_islands}) : tres grandes iles des biomes a donjons
 *     ({@link GiantIslands}) ;</li>
 *     <li>{@link RiftBiomeSource} ({@code therift:rift}) : biome {@code therift:crash_island} dans cette zone, biome de
 *     chaque tres grande ile sur elle, recifs flottants ailleurs ;</li>
 *     <li>{@link CrashIslandFeature} ({@code therift:crash_island}) : pose la tranche de l'ile de chaque tronçon a sa
 *     generation (pas de gel du serveur, contrairement a {@code /rift island place}).</li>
 * </ul>
 */
public final class RiftWorld {
    /** Ce troncon est vraiment en memoire. {@code isLoaded} dit deja oui quand il est seulement demande : lire un bloc le ferait attendre. */
    public static boolean here(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    /**
     * Ce troncon et ses huit voisins sont en memoire. A demander avant de poser un bloc sans joueur a cote : Sable lit les blocs autour de
     * chaque bloc change, donc un voisin absent serait genere pendant que le serveur attend (gel de 15 s au temple, 29 decembre 2026).
     */
    public static boolean settled(ServerLevel level, int chunkX, int chunkZ) {
        for (int x = chunkX - 1; x <= chunkX + 1; x++) {
            for (int z = chunkZ - 1; z <= chunkZ + 1; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, TheRift.id("rift"));
    /** Iles ordinaires : sol de l'ile de crash (herbe de faille). */
    public static final ResourceKey<Biome> ISLES = biome("rift_isles");
    public static final ResourceKey<Biome> REEFS = biome("rift_reefs");
    public static final ResourceKey<Biome> PETRIFIED_FOREST = biome("petrified_forest");
    public static final ResourceKey<Biome> CRYSTAL_FIELDS = biome("crystal_fields");
    public static final ResourceKey<Biome> ABYSS = biome("abyss");
    public static final ResourceKey<Biome> CRASH_ISLAND = biome("crash_island");

    /**
     * Coin nord-ouest du bas de l'ile de crash (multiple de 16 en x et z : chaque tronçon tombe dans une seule tuile).
     * Le centre de l'aire d'atterrissage (x local 400, z local 384) tombe en x = 0, z = 0.
     */
    public static final BlockPos ISLAND_ORIGIN = new BlockPos(-400, 16, -384);
    /** Taille de l'ile (13 x 12 tuiles de 64 colonnes, 176 de haut), voir {@code tools/make_island.js}. */
    public static final int ISLAND_SX = 832, ISLAND_SY = 176, ISLAND_SZ = 768;
    /** Centre de l'aire d'atterrissage (y : fond de l'aire, BASE = 96 dans le script, + 2). */
    public static final BlockPos LANDING = ISLAND_ORIGIN.offset(400, 98, 384);
    /** Colonie des naufrages, a 288 blocs a l'est de l'aire (repere precis : marqueur therift:village_spawn). */
    public static final BlockPos VILLAGE = LANDING.offset(288, 8, 0);
    /** Milieu de la montagne et du parvis du temple cache. */
    public static final BlockPos TEMPLE = new BlockPos(-204, 128, -199);

    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, TheRift.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, TheRift.MOD_ID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, TheRift.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>> MODIFIERS =
            DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, TheRift.MOD_ID);
    /** Rien ne deborde dans un donjon, voir {@link fr.luc.therift.dimension.dungeon.OutsideDungeon}. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.placement.PlacementModifierType<?>,
            net.minecraft.world.level.levelgen.placement.PlacementModifierType<fr.luc.therift.dimension.dungeon.OutsideDungeon>> OUTSIDE_DUNGEON =
            MODIFIERS.register("outside_dungeon", () -> () -> fr.luc.therift.dimension.dungeon.OutsideDungeon.CODEC);
    private static final DeferredRegister<net.minecraft.world.level.levelgen.structure.StructureType<?>> STRUCTURES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, TheRift.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, TheRift.MOD_ID);
    /** Ruines en structures (pour /locate structure), voir {@link RuinStructure}. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.StructureType<?>,
            net.minecraft.world.level.levelgen.structure.StructureType<RuinStructure>> RUIN_STRUCTURE =
            STRUCTURES.register("ruin", () -> () -> RuinStructure.CODEC);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType,
            net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> RUIN_PIECE =
            PIECES.register("ruin", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType.ContextlessType)
                    RuinStructure.Piece::new);

    /** Donjons (etape 6f), voir {@link fr.luc.therift.dimension.dungeon.DungeonStructure}. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.StructureType<?>,
            net.minecraft.world.level.levelgen.structure.StructureType<fr.luc.therift.dimension.dungeon.DungeonStructure>> DUNGEON_STRUCTURE =
            STRUCTURES.register("forest_dungeon", () -> () -> fr.luc.therift.dimension.dungeon.DungeonStructure.CODEC);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType,
            net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> DUNGEON_PIECE =
            PIECES.register("forest_dungeon", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType.ContextlessType)
                    fr.luc.therift.dimension.dungeon.DungeonStructure.Piece::new);
    /** Donjon des recifs, voir {@link fr.luc.therift.dimension.reef.ReefStructure}. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.StructureType<?>,
            net.minecraft.world.level.levelgen.structure.StructureType<fr.luc.therift.dimension.reef.ReefStructure>> REEF_DUNGEON =
            STRUCTURES.register("reef_dungeon", () -> () -> fr.luc.therift.dimension.reef.ReefStructure.CODEC);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType,
            net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> REEF_DUNGEON_PIECE =
            PIECES.register("reef_dungeon", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType.ContextlessType)
                    fr.luc.therift.dimension.reef.ReefStructure.Piece::new);
    /** Epaves et port des recifs, voir {@link ReefRuinStructure}. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.StructureType<?>,
            net.minecraft.world.level.levelgen.structure.StructureType<ReefRuinStructure>> REEF_RUIN_STRUCTURE =
            STRUCTURES.register("reef_ruin", () -> () -> ReefRuinStructure.CODEC);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType,
            net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> REEF_RUIN_PIECE =
            PIECES.register("reef_ruin", () -> (net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType.ContextlessType)
                    ReefRuinStructure.Piece::new);
    private static final DeferredRegister<net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, TheRift.MOD_ID);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<?>,
            net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<fr.luc.therift.dimension.dungeon.GiantIslandPlacement>>
            GIANT_ISLAND_PLACEMENT = PLACEMENTS.register("giant_island",
            () -> () -> fr.luc.therift.dimension.dungeon.GiantIslandPlacement.CODEC);

    static {
        DENSITY.register("dungeon_rock", () -> fr.luc.therift.dimension.dungeon.DungeonRock.MAP_CODEC);
        DENSITY.register("crash_island_mask", () -> CrashIslandMask.MAP_CODEC);
        DENSITY.register("giant_islands", () -> GiantIslandDensity.MAP_CODEC);
        DENSITY.register("giant_terrain", () -> GiantTerrain.MAP_CODEC);
        DENSITY.register("world_character", () -> WorldCharacter.MAP_CODEC);
        BIOME_SOURCES.register("rift", () -> RiftBiomeSource.CODEC);
    }

    public static final DeferredHolder<Feature<?>, CrashIslandFeature> CRASH_ISLAND_FEATURE =
            FEATURES.register("crash_island", () -> new CrashIslandFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CrystalSpireFeature> CRYSTAL_SPIRE_FEATURE =
            FEATURES.register("crystal_spire", () -> new CrystalSpireFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, MicroIslandFeature> MICRO_ISLAND_FEATURE =
            FEATURES.register("micro_island", () -> new MicroIslandFeature(MicroIslandFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, FallenTrunkFeature> FALLEN_TRUNK_FEATURE =
            FEATURES.register("fallen_trunk", () -> new FallenTrunkFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, AshDunesFeature> ASH_DUNES_FEATURE =
            FEATURES.register("ash_dunes", () -> new AshDunesFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, ChasmRimFeature> CHASM_RIM_FEATURE =
            FEATURES.register("chasm_rim", () -> new ChasmRimFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, TerracedPoolsFeature> TERRACED_POOLS_FEATURE =
            FEATURES.register("terraced_pools", () -> new TerracedPoolsFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, StoneArchFeature> STONE_ARCH_FEATURE =
            FEATURES.register("stone_arch", () -> new StoneArchFeature(StoneArchFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, ReefDecorFeature> REEF_DECOR_FEATURE =
            FEATURES.register("reef_decor", () -> new ReefDecorFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, RuinFeature> RUIN_FEATURE =
            FEATURES.register("ruin", () -> new RuinFeature(RuinFeature.Config.CODEC));
    public static final DeferredHolder<Feature<?>, BiomeRuinFeature> BIOME_RUIN_FEATURE =
            FEATURES.register("biome_ruin", () -> new BiomeRuinFeature(BiomeRuinFeature.Config.CODEC));
    /** Nuages de faille, toujours loin de tout relief, voir {@link RiftCloudFeature}. */
    public static final DeferredHolder<Feature<?>, RiftCloudFeature> RIFT_CLOUD_FEATURE =
            FEATURES.register("rift_cloud", () -> new RiftCloudFeature(RiftCloudFeature.Config.CODEC));
    /** Filons de minerai poses contre l'air (grottes, falaises, dessous des iles), voir {@link ExposedOreFeature}. */
    public static final DeferredHolder<Feature<?>, ExposedOreFeature> EXPOSED_ORE_FEATURE =
            FEATURES.register("exposed_ore", () -> new ExposedOreFeature(
                    net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration.CODEC));

    private RiftWorld() {
    }

    private static ResourceKey<Biome> biome(String name) {
        return ResourceKey.create(Registries.BIOME, TheRift.id(name));
    }

    public static void register(IEventBus modBus) {
        DENSITY.register(modBus);
        BIOME_SOURCES.register(modBus);
        FEATURES.register(modBus);
        MODIFIERS.register(modBus);
        STRUCTURES.register(modBus);
        PIECES.register(modBus);
        PLACEMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(RiftGravity::onJoin);
        NeoForge.EVENT_BUS.addListener(RiftWorldData::onServerTick);
        NeoForge.EVENT_BUS.addListener(fr.luc.therift.dimension.command.RiftMap::onServerTick);
        NeoForge.EVENT_BUS.addListener(fr.luc.therift.dimension.command.DungeonCommands::onServerTick);
        NeoForge.EVENT_BUS.addListener(fr.luc.therift.dimension.command.ReefCommands::onServerTick);
        NeoForge.EVENT_BUS.addListener(fr.luc.therift.dimension.temple.TempleCommands::onServerTick);
    }

    public static boolean isRift(Level level) {
        return level.dimension() == LEVEL;
    }

    /** Colonne (x, z) dans l'emprise de l'ile de crash, agrandie de {@code margin} blocs ? */
    /** Marge de la zone degagee au-dela de l'ellipse qui contient l'ile (au plus juste sur les cotes). */
    public static final double CRASH_CLEAR_PAD = 20.0;

    /**
     * Distance (en blocs) entre (x, z) et le bord de la zone degagee autour de l'ile de crash : negative dedans. Le bord
     * suit l'ellipse inscrite dans l'emprise (demi-axes 416 et 384), ramenee a 0,9 a 1,02 fois sa taille (ondulation)
     * et elargie de {@link #CRASH_CLEAR_PAD}, pour que les iles ordinaires s'arretent a distance irreguliere de l'ile,
     * pas sur un carre.
     */
    public static double crashClearance(int x, int z) {
        final double cx = ISLAND_ORIGIN.getX() + ISLAND_SX / 2.0, cz = ISLAND_ORIGIN.getZ() + ISLAND_SZ / 2.0;
        final double dx = x - cx, dz = z - cz;
        final double dist = Math.sqrt(dx * dx + dz * dz);
        final double a = Math.atan2(dz, dx);
        final double c = Math.cos(a) / (ISLAND_SX / 2.0), s = Math.sin(a) / (ISLAND_SZ / 2.0);
        final double ellipse = 1.0 / Math.sqrt(c * c + s * s);
        final double wobble = 0.5 + 0.2 * Math.sin(3 * a + 1.3) + 0.15 * Math.sin(5 * a + 4.1)
                + 0.1 * Math.sin(8 * a + 2.2) + 0.05 * Math.sin(13 * a + 0.7);
        // 0,9 + 0,12 x ondulation : au plus juste, 18 blocs entre la terre de l'ile et le bord (tuiles mesurees)
        final double edge = dist - (ellipse * (0.9 + 0.12 * wobble) + CRASH_CLEAR_PAD);
        // l'ilot secret du temple depasse au nord-ouest : sans cela, le troncon de son bord nord n'etait jamais pose
        return Math.min(edge, Math.hypot(x - ISLAND_ORIGIN.getX() - 62, z - ISLAND_ORIGIN.getZ() - 149) - 28);
    }

    public static boolean inIsland(int x, int z, int margin) {
        return x >= ISLAND_ORIGIN.getX() - margin && x < ISLAND_ORIGIN.getX() + ISLAND_SX + margin
                && z >= ISLAND_ORIGIN.getZ() - margin && z < ISLAND_ORIGIN.getZ() + ISLAND_SZ + margin;
    }
}

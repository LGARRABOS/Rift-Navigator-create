package fr.luc.therift.dimension.world;

import com.mojang.serialization.MapCodec;
import fr.luc.therift.TheRift;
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
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, TheRift.id("rift"));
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

    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, TheRift.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, TheRift.MOD_ID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, TheRift.MOD_ID);

    static {
        DENSITY.register("crash_island_mask", () -> CrashIslandMask.MAP_CODEC);
        DENSITY.register("giant_islands", () -> GiantIslandDensity.MAP_CODEC);
        BIOME_SOURCES.register("rift", () -> RiftBiomeSource.CODEC);
    }

    public static final DeferredHolder<Feature<?>, CrashIslandFeature> CRASH_ISLAND_FEATURE =
            FEATURES.register("crash_island", () -> new CrashIslandFeature(NoneFeatureConfiguration.CODEC));

    private RiftWorld() {
    }

    private static ResourceKey<Biome> biome(String name) {
        return ResourceKey.create(Registries.BIOME, TheRift.id(name));
    }

    public static void register(IEventBus modBus) {
        DENSITY.register(modBus);
        BIOME_SOURCES.register(modBus);
        FEATURES.register(modBus);
        NeoForge.EVENT_BUS.addListener(RiftGravity::onJoin);
        NeoForge.EVENT_BUS.addListener(RiftWorldData::onServerTick);
        NeoForge.EVENT_BUS.addListener(fr.luc.therift.dimension.command.RiftMap::onServerTick);
    }

    public static boolean isRift(Level level) {
        return level.dimension() == LEVEL;
    }

    /** Colonne (x, z) dans l'emprise de l'ile de crash, agrandie de {@code margin} blocs ? */
    public static boolean inIsland(int x, int z, int margin) {
        return x >= ISLAND_ORIGIN.getX() - margin && x < ISLAND_ORIGIN.getX() + ISLAND_SX + margin
                && z >= ISLAND_ORIGIN.getZ() - margin && z < ISLAND_ORIGIN.getZ() + ISLAND_SZ + margin;
    }
}

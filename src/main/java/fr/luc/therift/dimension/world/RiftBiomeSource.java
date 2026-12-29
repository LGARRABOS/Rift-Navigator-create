package fr.luc.therift.dimension.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.luc.therift.dimension.reef.ReefSite;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.stream.Stream;

/**
 * Source de biomes de The Rift ({@code therift:rift}) : le biome de l'ile de crash dans son emprise (seul biome qui
 * pose l'ile, sans arbre ni plante de la generation), le biome de chaque tres grande ile ({@link GiantIslands} :
 * recifs, foret petrifiee, champs de cristaux, abime) sur elle et un peu au-dela de sa cote, et le biome des iles
 * ordinaires (sol de l'ile de crash) partout ailleurs.
 */
public final class RiftBiomeSource extends BiomeSource {
    public static final MapCodec<RiftBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Biome.CODEC.fieldOf("default_biome").forGetter(source -> source.normal),
            Biome.CODEC.fieldOf("island_biome").forGetter(source -> source.island),
            Biome.CODEC.fieldOf("forest_biome").forGetter(source -> source.forest),
            Biome.CODEC.fieldOf("crystal_biome").forGetter(source -> source.crystal),
            Biome.CODEC.fieldOf("abyss_biome").forGetter(source -> source.abyss),
            Biome.CODEC.fieldOf("reefs_biome").forGetter(source -> source.reefs)
    ).apply(instance, RiftBiomeSource::new));


    private final Holder<Biome> normal, island, forest, crystal, abyss, reefs;

    public RiftBiomeSource(Holder<Biome> normal, Holder<Biome> island, Holder<Biome> forest, Holder<Biome> crystal,
                           Holder<Biome> abyss, Holder<Biome> reefs) {
        this.normal = normal;
        this.island = island;
        this.forest = forest;
        this.crystal = crystal;
        this.abyss = abyss;
        this.reefs = reefs;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(normal, island, forest, crystal, abyss, reefs).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        final int bx = QuartPos.toBlock(x), bz = QuartPos.toBlock(z);
        // biome de l'ile de crash dans son rectangle, mais pas dans les coins hors de la zone degagee ronde
        if (RiftWorld.inIsland(bx, bz, 0) && RiftWorld.crashClearance(bx, bz) < 0) {
            return island;
        }
        final GiantIslands.Island giant = GiantIslands.nearest(bx, bz);
        if (giant != null && giant.value(bx, bz) > GiantIslands.BORDER) {
            return switch (giant.kind()) {
                case FOREST -> forest;
                case CRYSTAL -> crystal;
                case ABYSS -> abyss;
                case REEFS -> reefs;
            };
        }
        // l'arene des recifs pend au-dessus du vide, a cheval sur la cote : une eau de deux couleurs (Luc, 29 decembre 2026)
        return ReefSite.at(bx, bz) != null ? reefs : normal;
    }
}

package fr.luc.therift.dimension.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.stream.Stream;

/**
 * Source de biomes de The Rift ({@code therift:rift}) : le biome de l'ile de crash dans son emprise (seul biome qui
 * pose l'ile, sans arbre ni plante de la generation), la source {@code biomes} (multi-bruit) partout ailleurs.
 */
public final class RiftBiomeSource extends BiomeSource {
    public static final MapCodec<RiftBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biomes").forGetter(source -> source.biomes),
            Biome.CODEC.fieldOf("island_biome").forGetter(source -> source.island)
    ).apply(instance, RiftBiomeSource::new));

    private final BiomeSource biomes;
    private final Holder<Biome> island;

    public RiftBiomeSource(BiomeSource biomes, Holder<Biome> island) {
        this.biomes = biomes;
        this.island = island;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(biomes.possibleBiomes().stream(), Stream.of(island)).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        if (RiftWorld.inIsland(QuartPos.toBlock(x), QuartPos.toBlock(z), 0)) {
            return island;
        }
        return biomes.getNoiseBiome(x, y, z, sampler);
    }
}

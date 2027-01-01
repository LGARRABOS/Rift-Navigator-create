package team.useless.therift.mixin;

import team.useless.therift.dimension.world.ReefSea;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reef seas, right after the caves. NeoForge has no event at that moment, and a biome feature would come too late: an
 * already decorated neighbouring chunk would have placed arches and plants on ground that changes afterwards.
 */
@Mixin(NoiseBasedChunkGenerator.class)
abstract class CarversMixin {
    @Inject(method = "applyCarvers", at = @At("TAIL"))
    private void therift$reefSeas(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures,
                                  ChunkAccess chunk, GenerationStep.Carving step, CallbackInfo ci) {
        if (step == GenerationStep.Carving.AIR && region.getLevel().dimension() == RiftWorld.LEVEL) {
            ReefSea.fill(chunk);
        }
    }
}

package fr.luc.therift.mixin;

import fr.luc.therift.dimension.world.ReefSea;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * Mers des recifs, juste apres les grottes. NeoForge n'a pas d'evenement a ce moment, et un element de biome viendrait trop
 * tard : un tronçon voisin deja decore aurait pose arches et plantes sur un sol qui change ensuite.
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

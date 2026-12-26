package fr.luc.therift.mixin;

import fr.luc.therift.dimension.rift.RiftVoice;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BaseSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Generateurs de creatures, ceux de Minecraft et les notres, arretes pendant que l'oeil parle a un joueur seul. */
@Mixin(BaseSpawner.class)
abstract class BaseSpawnerMixin {
    @Shadow
    private int requiredPlayerRange;

    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private void therift$quietDuringVoice(ServerLevel level, BlockPos pos, CallbackInfo info) {
        if (RiftVoice.stopsSpawner(level, pos, requiredPlayerRange)) {
            info.cancel();
        }
    }
}

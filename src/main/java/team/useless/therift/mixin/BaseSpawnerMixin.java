package team.useless.therift.mixin;

import team.useless.therift.dimension.rift.RiftVoice;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BaseSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Creature spawners, Minecraft's and ours, stopped while the eye is speaking to a lone player. */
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

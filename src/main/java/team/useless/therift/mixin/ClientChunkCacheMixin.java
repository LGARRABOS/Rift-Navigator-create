package team.useless.therift.mixin;

import team.useless.therift.dimension.client.SceneCamera;
import net.minecraft.client.multiplayer.ClientChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records the centre of the chunks sent by the server: a cutscene showing a distant place draws around it. */
@Mixin(ClientChunkCache.class)
abstract class ClientChunkCacheMixin {
    @Inject(method = "updateViewCenter", at = @At("TAIL"), require = 0)
    private void therift$center(int x, int z, CallbackInfo info) {
        SceneCamera.center(x, z);
    }
}

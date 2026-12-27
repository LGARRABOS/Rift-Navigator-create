package fr.luc.therift.mixin;

import fr.luc.therift.dimension.client.SceneCamera;
import net.minecraft.client.multiplayer.ClientChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Note le centre des troncons envoyes par le serveur : une cinematique qui montre un lieu eloigne dessine autour de lui. */
@Mixin(ClientChunkCache.class)
abstract class ClientChunkCacheMixin {
    @Inject(method = "updateViewCenter", at = @At("TAIL"), require = 0)
    private void therift$center(int x, int z, CallbackInfo info) {
        SceneCamera.center(x, z);
    }
}

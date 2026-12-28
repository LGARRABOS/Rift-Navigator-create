package fr.luc.therift.mixin;

import fr.luc.therift.dimension.rift.RiftVoice;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pendant une cinematique, le client peut ne plus avoir les troncons du joueur ({@code rift/SceneView}) : son joueur ne bouge plus et n'envoie
 * plus sa position. Fige en plein saut, il serait expulse pour vol.
 */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerMixin {
    @Shadow
    public ServerPlayer player;
    @Shadow
    private boolean clientIsFloating;
    @Shadow
    private int aboveGroundTickCount;

    @Inject(method = "tick", at = @At("HEAD"))
    private void therift$scene(CallbackInfo info) {
        if (RiftVoice.frozen(player)) {
            clientIsFloating = false;
            aboveGroundTickCount = 0;
        }
    }
}

package team.useless.therift.mixin;

import team.useless.therift.dimension.rift.RiftVoice;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * During a cutscene, the client may no longer have the player's chunks ({@code rift/SceneView}): its player no longer moves and no longer
 * sends its position. Frozen in mid-jump, they would be kicked for flying.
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

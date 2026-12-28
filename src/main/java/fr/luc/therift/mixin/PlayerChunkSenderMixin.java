package fr.luc.therift.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import fr.luc.therift.dimension.rift.SceneView;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Pendant une cinematique, envoie d'abord les troncons les plus proches de la camera, pas du joueur ({@link SceneView}). */
@Mixin(PlayerChunkSender.class)
abstract class PlayerChunkSenderMixin {
    @ModifyExpressionValue(method = "sendNextChunks", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;chunkPosition()Lnet/minecraft/world/level/ChunkPos;"))
    private ChunkPos therift$scene(ChunkPos own, ServerPlayer player) {
        return SceneView.center(player, own);
    }
}

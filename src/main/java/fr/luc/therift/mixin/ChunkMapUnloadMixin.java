package fr.luc.therift.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Queue;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Serveur fige a l'arret apres « Saving worlds », ou pendant « save-all flush » (defaut de Minecraft, pile relevee le 28 decembre 2026). Un
 * troncon encore retenu par une generation se remet dans la file des dechargements des qu'on l'en sort. A l'arret, cette file se vide sans
 * limite de temps : elle ne finit donc jamais, et la generation qui doit le liberer attend ce meme fil. Un passage ne traite plus que ce qui
 * etait dans la file a son debut.
 */
@Mixin(ChunkMap.class)
abstract class ChunkMapUnloadMixin {
    @Shadow
    @Final
    private Queue<Runnable> unloadQueue;

    /** Dechargements encore permis dans ce passage ; negatif : pas encore compte. */
    @Unique
    private int therift$left;

    @Inject(method = "processUnloads", at = @At("HEAD"))
    private void therift$begin(BooleanSupplier hasMoreTime, CallbackInfo info) {
        therift$left = -1;
    }

    @WrapOperation(method = "processUnloads", at = @At(value = "INVOKE", target = "Ljava/util/Queue;poll()Ljava/lang/Object;"))
    private Object therift$once(Queue<Runnable> queue, Operation<Object> poll) {
        if (therift$left < 0) therift$left = unloadQueue.size();
        return therift$left-- > 0 ? poll.call(queue) : null;
    }
}

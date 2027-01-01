package team.useless.therift.mixin;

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
 * Server frozen on shutdown after "Saving worlds", or during "save-all flush" (a Minecraft defect, stack captured on 28 December 2026). A
 * chunk still held by a generation puts itself back in the unload queue as soon as it is taken out. On shutdown, this queue is emptied
 * without a time limit: so it never ends, and the generation that must release it waits for this very thread. A pass now handles only what
 * was in the queue at its start.
 */
@Mixin(ChunkMap.class)
abstract class ChunkMapUnloadMixin {
    @Shadow
    @Final
    private Queue<Runnable> unloadQueue;

    /** Unloads still allowed in this pass; negative: not counted yet. */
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

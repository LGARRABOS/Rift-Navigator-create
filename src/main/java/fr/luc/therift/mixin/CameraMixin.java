package fr.luc.therift.mixin;

import fr.luc.therift.dimension.client.SceneCamera;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pendant une cinematique, la camera est ailleurs que dans les yeux du joueur, et le joueur devient visible. Aucun evenement ne permet de la deplacer. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setPosition(Vec3 pos);

    @Shadow(remap = false)
    protected abstract void setRotation(float yaw, float pitch, float roll);

    @Inject(method = "setup", at = @At("TAIL"))
    private void therift$scene(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo info) {
        final SceneCamera.View view = SceneCamera.view(partialTick);
        if (view != null) {
            this.detached = true;
            setRotation(view.yaw(), view.pitch(), 0);
            setPosition(view.at());
        }
    }
}

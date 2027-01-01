package team.useless.therift.mixin;

import team.useless.therift.dimension.client.SceneCamera;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** During a cutscene, the camera is elsewhere than in the player's eyes, and the player becomes visible. No event allows moving it. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setPosition(Vec3 pos);

    @Shadow(remap = false)
    protected abstract void setRotation(float yaw, float pitch, float roll);

    @Shadow
    @Final
    private Quaternionf rotation;
    @Shadow
    @Final
    private Vector3f forwards, up, left;
    @Shadow
    private float xRot, yRot;

    @Inject(method = "setup", at = @At("TAIL"))
    private void therift$scene(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo info) {
        final SceneCamera.View view = SceneCamera.view(partialTick);
        if (view != null) {
            // starting from the player's eyes, the camera would be in their head: they are drawn only once it has left
            // it
            this.detached = entity.getEyePosition(partialTick).distanceToSqr(view.at()) > 1;
            setRotation(view.yaw(), view.pitch(), 0);
            // a player seated in a ship: Sable has just tilted the view with the ship, the scene looks elsewhere
            xRot = view.pitch();
            yRot = view.yaw();
            rotation.rotationYXZ((float) Math.PI - view.yaw() * Mth.DEG_TO_RAD, -view.pitch() * Mth.DEG_TO_RAD, 0);
            forwards.set(0, 0, -1).rotate(rotation);
            up.set(0, 1, 0).rotate(rotation);
            left.set(-1, 0, 0).rotate(rotation);
            setPosition(view.at());
        }
    }
}

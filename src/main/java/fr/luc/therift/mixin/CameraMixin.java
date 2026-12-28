package fr.luc.therift.mixin;

import fr.luc.therift.dimension.client.SceneCamera;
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

/** Pendant une cinematique, la camera est ailleurs que dans les yeux du joueur, et le joueur devient visible. Aucun evenement ne permet de la deplacer. */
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
            // partie des yeux du joueur, la camera serait dans sa tete : on ne le dessine qu'une fois qu'elle en est sortie
            this.detached = entity.getEyePosition(partialTick).distanceToSqr(view.at()) > 1;
            setRotation(view.yaw(), view.pitch(), 0);
            // un joueur assis dans un vaisseau : Sable vient d'incliner la vue avec le vaisseau, la scene regarde ailleurs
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

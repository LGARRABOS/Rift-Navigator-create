package team.useless.therift.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import team.useless.therift.dimension.client.SceneCamera;
import team.useless.therift.dimension.client.SectionWatch;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * During a cutscene showing a distant place, also draws its chunks ({@code rift/SceneView}). Optional: a rendering mod that replaces this
 * method already follows the camera. Priority 1500: Sodium replaces the method with 1000, at equal priority the game does not start.
 */
@Mixin(value = LevelRenderer.class, priority = 1500)
abstract class LevelRendererMixin implements SectionWatch {
    @Shadow
    @Final
    private ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;

    /**
     * A section already drawn that changes (the water of a dropping lake) does not count as late: the old one stays on
     * screen.
     */
    @Override
    public boolean therift$drawn(Vec3 from, double range) {
        for (SectionRenderDispatcher.RenderSection section : this.visibleSections) {
            if (section.getCompiled() == SectionRenderDispatcher.CompiledSection.UNCOMPILED
                    && Math.hypot(section.getOrigin().getX() + 8 - from.x, section.getOrigin().getZ() + 8 - from.z) <= range) {
                return false;
            }
        }
        return true;
    }

    @Shadow
    @Final
    private SectionOcclusionGraph sectionOcclusionGraph;

    @ModifyExpressionValue(method = "setupRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getX()D"), require = 0)
    private double therift$x(double own) {
        return SceneCamera.middleX(own);
    }

    @ModifyExpressionValue(method = "setupRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getZ()D"), require = 0)
    private double therift$z(double own) {
        return SceneCamera.middleZ(own);
    }

    /**
     * Minecraft recomputes what is visible only if the camera moves: on returning to the player, it was already there when the chunks followed,
     * and their terrain stayed empty until they walked.
     */
    @Inject(method = "setupRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ViewArea;repositionCamera(DD)V", shift = At.Shift.AFTER), require = 0)
    private void therift$moved(Camera camera, Frustum frustum, boolean captured, boolean spectator, CallbackInfo info) {
        this.sectionOcclusionGraph.invalidate();
    }
}

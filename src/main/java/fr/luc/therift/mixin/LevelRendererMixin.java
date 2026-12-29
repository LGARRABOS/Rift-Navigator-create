package fr.luc.therift.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import fr.luc.therift.dimension.client.SceneCamera;
import fr.luc.therift.dimension.client.SectionWatch;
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
 * Pendant une cinematique qui montre un lieu eloigne, dessine aussi ses troncons ({@code rift/SceneView}). Facultatif : un mod de rendu qui
 * remplace cette methode suit deja la camera. Priorite 1500 : Sodium remplace la methode avec 1000, a egalite le jeu ne demarre pas.
 */
@Mixin(value = LevelRenderer.class, priority = 1500)
abstract class LevelRendererMixin implements SectionWatch {
    @Shadow
    @Final
    private ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;

    /** Un bout deja dessine qui change (l'eau d'un lac qui baisse) ne compte pas comme en retard : l'ancien reste a l'ecran. */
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
     * Minecraft ne recalcule ce qui se voit que si la camera bouge : au retour au joueur, elle y etait deja quand les troncons ont suivi, et son
     * terrain restait vide jusqu'a ce qu'il marche.
     */
    @Inject(method = "setupRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ViewArea;repositionCamera(DD)V", shift = At.Shift.AFTER), require = 0)
    private void therift$moved(Camera camera, Frustum frustum, boolean captured, boolean spectator, CallbackInfo info) {
        this.sectionOcclusionGraph.invalidate();
    }
}

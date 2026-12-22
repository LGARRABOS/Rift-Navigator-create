package fr.luc.therift.navigation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.luc.therift.dimension.client.RiftMesh;
import fr.luc.therift.navigation.rift.RiftEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** Rendu des failles des vaisseaux : dessin commun ({@link RiftMesh}), qui repasse dans la lueur de Veil. */
public class RiftRenderer extends EntityRenderer<RiftEntity> {

    public RiftRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(RiftEntity entity, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(entity.getBoundingBoxForCulling());
    }

    @Override
    public void render(RiftEntity rift, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        RiftMesh.render(rift, partialTick, pose, buffers, RiftRenderTypes.GLOW, RiftRenderTypes.BLOOM);
        super.render(rift, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(RiftEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}

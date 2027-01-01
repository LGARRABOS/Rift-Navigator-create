package team.useless.therift.navigation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import team.useless.therift.dimension.client.RiftMesh;
import team.useless.therift.navigation.rift.RiftEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** Rendering of ships' rifts: common drawing ({@link RiftMesh}), drawn again in Veil's glow. */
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
        RiftMesh.render(rift, partialTick, pose, buffers, RiftRenderTypes.BLOOM);
        super.render(rift, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(RiftEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}

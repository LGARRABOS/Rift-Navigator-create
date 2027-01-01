package team.useless.therift.navigation.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import team.useless.therift.navigation.content.CellChargerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the cell placed in the slot on top of the charger, flat, turning gently while charging (like items placed on a
 * Create depot).
 */
public class CellChargerRenderer implements BlockEntityRenderer<CellChargerBlockEntity> {

    public CellChargerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CellChargerBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        final ItemStack cell = be.inventory().getStackInSlot(CellChargerBlockEntity.CELL_SLOT);
        if (cell.isEmpty() || be.getLevel() == null) {
            return;
        }
        pose.pushPose();
        // Centre of the slot (model thread): (8 ; 12.25 ; 8) in pixels.
        pose.translate(0.5, 12.25 / 16.0 + 0.02, 0.5);
        if (be.getSpeed() != 0 && !be.isCellFull()) {
            final float time = be.getLevel().getGameTime() + partialTick;
            pose.mulPose(Axis.YP.rotationDegrees(time * 2f % 360f));
        }
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(0.5f, 0.5f, 0.5f);
        Minecraft.getInstance().getItemRenderer().renderStatic(cell, ItemDisplayContext.FIXED, light, overlay, pose,
                buffers, be.getLevel(), (int) be.getBlockPos().asLong());
        pose.popPose();
    }
}

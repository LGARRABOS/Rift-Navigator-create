package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.InvasionContent;
import team.useless.therift.dimension.entity.MossCrab;
import team.useless.therift.dimension.invasion.Attacker;
import team.useless.therift.dimension.invasion.GraftBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** The graft on a carrier's back: this is the one to stop, it must be visible from afar. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class InvasionClient {
    private InvasionClient() {
    }

    @SubscribeEvent
    public static void onRender(RenderLivingEvent.Post<?, ?> event) {
        final LivingEntity mob = event.getEntity();
        if (!mob.getItemBySlot(EquipmentSlot.HEAD).is(InvasionContent.GRAFT_ITEM.get())) {
            return;
        }
        final BlockState graft = InvasionContent.GRAFT.get().defaultBlockState().setValue(GraftBlock.KIND, mob instanceof MossCrab ? Attacker.REEF : Attacker.FOREST);
        final float partial = event.getPartialTick(), age = mob.tickCount + partial;
        final PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, mob.getBbHeight() * 0.92 + Mth.sin(age * 0.25f) * 0.03, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, mob.yBodyRotO, mob.yBodyRot)));
        pose.scale(0.85f, 0.85f, 0.85f);
        pose.translate(-0.5, 0, -0.5);
        // it glows: visible in the middle of the dark phase
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(graft, pose, event.getMultiBufferSource(), 0xF000F0, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        pose.popPose();
    }
}

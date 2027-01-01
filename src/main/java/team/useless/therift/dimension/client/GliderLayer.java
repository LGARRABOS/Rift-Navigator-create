package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.travel.RiftGlider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/** Worn glider: folded against the back, or open above the head with raised arms. */
public final class GliderLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ModelResourceLocation MODEL = ModelResourceLocation.standalone(TheRift.id("block/rift_glider_worn"));
    private static final float PX = 1 / 16f;

    private GliderLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    /** Flying with the worn glider; when held, the item in the hand is what gets drawn. */
    private static boolean open(LivingEntity entity) {
        return RiftGlider.gliding(entity) && !RiftGlider.isHeld(entity) && !RiftGlider.worn(entity).isEmpty();
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbAmount,
                       float partial, float age, float yaw, float pitch) {
        if (entity.isInvisible() || RiftGlider.worn(entity).isEmpty()) {
            return;
        }
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        // from entity model coordinates (y down) to block coordinates; the front stays towards -z
        pose.scale(-1, -1, 1);
        if (open(entity)) {
            // the bar (y 0.5, z 8 in the model) in the raised hands
            pose.translate(-8 * PX, 8.5f * PX, -8 * PX);
        } else {
            // folded: wings tucked in, flat against the back, nose up
            pose.translate(0, -7 * PX, 5.8f * PX);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(0.3f, 0.12f, 0.6f);
            pose.translate(-8 * PX, -23 * PX, -3 * PX);
        }
        final Minecraft minecraft = Minecraft.getInstance();
        minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)), null,
                minecraft.getModelManager().getModel(MODEL), 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
    public static final class Events {
        @SubscribeEvent
        public static void models(ModelEvent.RegisterAdditional event) {
            event.register(MODEL);
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.AddLayers event) {
            event.getSkins().forEach(skin -> add(event.getSkin(skin)));
            add(event.getRenderer(EntityType.ARMOR_STAND));
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static void add(Object renderer) {
            if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel) {
                living.addLayer(new GliderLayer(living));
            }
        }

        /** The raised arms: the pose is chosen by the held item, so it must be given when the glider is worn. */
        @SubscribeEvent(priority = EventPriority.LOW)
        public static void arms(RenderLivingEvent.Pre<?, ?> event) {
            if (event.getRenderer().getModel() instanceof HumanoidModel<?> model && open(event.getEntity())) {
                model.rightArmPose = model.leftArmPose = GliderPose.GLIDING.getValue();
            }
        }
    }
}

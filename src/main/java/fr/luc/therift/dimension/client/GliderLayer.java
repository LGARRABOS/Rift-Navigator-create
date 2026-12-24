package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.travel.RiftGlider;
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

/** Planeur porte : plie contre le dos, ou ouvert au-dessus de la tete avec les bras leves. */
public final class GliderLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ModelResourceLocation MODEL = ModelResourceLocation.standalone(TheRift.id("block/rift_glider_worn"));
    private static final float PX = 1 / 16f;

    private GliderLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    /** Vole avec le planeur porte ; tenu en main, c'est l'objet dans la main qui se dessine. */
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
        // repere du modele d'entite (y vers le bas) vers celui des blocs ; l'avant reste vers -z
        pose.scale(-1, -1, 1);
        if (open(entity)) {
            // la barre (y 0,5, z 8 dans le modele) dans les mains levees
            pose.translate(-8 * PX, 8.5f * PX, -8 * PX);
        } else {
            // plie : ailes resserrees, a plat contre le dos, nez en l'air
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

        /** Les bras leves : la pose est choisie par l'objet tenu, il faut la donner quand le planeur est porte. */
        @SubscribeEvent(priority = EventPriority.LOW)
        public static void arms(RenderLivingEvent.Pre<?, ?> event) {
            if (event.getRenderer().getModel() instanceof HumanoidModel<?> model && open(event.getEntity())) {
                model.rightArmPose = model.leftArmPose = GliderPose.GLIDING.getValue();
            }
        }
    }
}

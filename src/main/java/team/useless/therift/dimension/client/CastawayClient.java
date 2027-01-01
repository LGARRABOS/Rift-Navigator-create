package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.CastawayContent;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Castaway outfit, worn: separate model (goggles, scarf, shoulder pad, satchel), read from {@link CastawayModels}. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class CastawayClient {
    private static final ModelLayerLocation OUTER = new ModelLayerLocation(TheRift.id("castaway"), "outer_armor"),
            INNER = new ModelLayerLocation(TheRift.id("castaway"), "inner_armor");
    private static HumanoidModel<LivingEntity> outer, inner;

    private CastawayClient() {
    }

    @SubscribeEvent
    public static void definitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(OUTER, CastawayModels::outer);
        event.registerLayerDefinition(INNER, CastawayModels::inner);
    }

    /** Also after F3+T: the models are rebuilt. */
    @SubscribeEvent
    public static void bake(EntityRenderersEvent.AddLayers event) {
        outer = new HumanoidModel<>(event.getEntityModels().bakeLayer(OUTER));
        inner = new HumanoidModel<>(event.getEntityModels().bakeLayer(INNER));
    }

    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                final HumanoidModel<?> model = slot == EquipmentSlot.LEGS ? inner : outer;
                return model == null ? original : model;
            }
        }, CastawayContent.CAP.get(), CastawayContent.JACKET.get(), CastawayContent.TROUSERS.get(), CastawayContent.BOOTS.get());
    }
}

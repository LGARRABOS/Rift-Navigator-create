package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.content.RiftBowItem;
import team.useless.therift.dimension.entity.CrystalArrow;
import team.useless.therift.dimension.entity.RiftCreatures;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Bows, shields and crystal arrow: drawn string, raised shield, aiming zoom, arrow in flight. */
public final class RangedClient {
    private RangedClient() {
    }

    @EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                for (var bow : ItemContent.BOWS) {
                    ItemProperties.register(bow.get(), ResourceLocation.withDefaultNamespace("pull"), (stack, level, holder, seed) ->
                            holder == null || holder.getUseItem() != stack ? 0
                                    : bow.get().pull(stack.getUseDuration(holder) - holder.getUseItemRemainingTicks()));
                    ItemProperties.register(bow.get(), ResourceLocation.withDefaultNamespace("pulling"), (stack, level, holder, seed) ->
                            holder != null && holder.isUsingItem() && holder.getUseItem() == stack ? 1 : 0);
                }
                for (var shield : ItemContent.SHIELDS) {
                    ItemProperties.register(shield.get(), ResourceLocation.withDefaultNamespace("blocking"), (stack, level, holder, seed) ->
                            holder != null && holder.isUsingItem() && holder.getUseItem() == stack ? 1 : 0);
                }
            });
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(RiftCreatures.CRYSTAL_ARROW.get(), Arrow::new);
        }
    }

    @EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
    public static final class Aim {
        private Aim() {
        }

        /** Minecraft only narrows the view for its own bow. */
        @SubscribeEvent
        public static void zoom(ComputeFovModifierEvent event) {
            final var player = event.getPlayer();
            if (player.isUsingItem() && player.getUseItem().getItem() instanceof RiftBowItem bow) {
                final float pull = bow.pull(player.getTicksUsingItem());
                event.setNewFovModifier(event.getNewFovModifier() * (1 - pull * pull * 0.15f));
            }
        }
    }

    private static final class Arrow extends ArrowRenderer<CrystalArrow> {
        private static final ResourceLocation TEXTURE = TheRift.id("textures/entity/projectiles/crystal_arrow.png");

        private Arrow(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(CrystalArrow arrow) {
            return TEXTURE;
        }

        @Override
        protected int getBlockLightLevel(CrystalArrow arrow, BlockPos pos) {
            return 15;
        }
    }
}

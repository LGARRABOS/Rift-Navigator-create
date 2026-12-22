package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.rift.NaturalRiftEntity;
import fr.luc.therift.dimension.rift.RiftTravel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Rendu des failles naturelles et de detresse : dessin commun ({@link RiftMesh}), sans Veil. */
public class NaturalRiftRenderer extends EntityRenderer<NaturalRiftEntity> {

    @EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(RiftTravel.NATURAL_RIFT.get(), NaturalRiftRenderer::new);
        }
    }

    /** Couleur unie, sans texture ni eclairage, visible des deux cotes. */
    private static final class Types extends RenderType {
        static final RenderType GLOW = type("therift_natural_glow", TRANSLUCENT_TRANSPARENCY);
        /** Meme geometrie en addition : lueur simple, a la place de celle de Veil. */
        static final RenderType BLOOM = type("therift_natural_bloom", LIGHTNING_TRANSPARENCY);

        private Types(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort,
                      Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }

        private static RenderType type(String name, TransparencyStateShard transparency) {
            return create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, true,
                    CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(transparency)
                            .setCullState(NO_CULL).setLightmapState(NO_LIGHTMAP).setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false));
        }
    }

    public NaturalRiftRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(NaturalRiftEntity rift, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        RiftMesh.render(rift, partialTick, pose, buffers, Types.GLOW, Types.BLOOM);
        super.render(rift, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(NaturalRiftEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}

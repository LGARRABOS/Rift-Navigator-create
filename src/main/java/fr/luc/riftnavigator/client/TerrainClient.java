package fr.luc.riftnavigator.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import fr.luc.riftnavigator.RiftNavigator;
import fr.luc.riftnavigator.content.TerrainContent;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

/** Client du terrain de The Rift : textures, couche translucide et brouillard violet de l'eau de faille. */
@EventBusSubscriber(modid = RiftNavigator.MOD_ID, value = Dist.CLIENT)
public final class TerrainClient {
    private static final ResourceLocation STILL = id("block/rift_water_still");
    private static final ResourceLocation FLOW = id("block/rift_water_flow");
    private static final ResourceLocation OVERLAY = id("block/rift_water_overlay");

    private TerrainClient() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RiftNavigator.MOD_ID, path);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(TerrainContent.RIFT_WATER.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(TerrainContent.FLOWING_RIFT_WATER.get(), RenderType.translucent());
        });
    }

    @SubscribeEvent
    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public @NotNull ResourceLocation getStillTexture() {
                return STILL;
            }

            @Override
            public @NotNull ResourceLocation getFlowingTexture() {
                return FLOW;
            }

            @Override
            public ResourceLocation getOverlayTexture() {
                return OVERLAY;
            }

            @Override
            public int getTintColor() {
                return 0xFFFFFFFF;
            }

            @Override
            public @NotNull Vector3f modifyFogColor(@NotNull Camera camera, float partialTick, @NotNull ClientLevel level,
                                                    int renderDistance, float darkenWorldAmount,
                                                    @NotNull Vector3f fluidFogColor) {
                return new Vector3f(0.36f, 0.19f, 0.65f);
            }

            @Override
            public void modifyFogRender(@NotNull Camera camera, @NotNull FogRenderer.FogMode mode, float renderDistance,
                                        float partialTick, float nearDistance, float farDistance,
                                        @NotNull FogShape shape) {
                RenderSystem.setShaderFogStart(-4f);
                RenderSystem.setShaderFogEnd(24f);
            }
        }, TerrainContent.RIFT_WATER_TYPE.get());
    }
}

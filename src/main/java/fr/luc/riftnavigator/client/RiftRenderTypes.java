package fr.luc.riftnavigator.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import foundry.veil.api.client.render.VeilRenderSystem;
import net.minecraft.client.renderer.RenderType;

/**
 * Types de rendu des failles et des eclairs : couleur unie, sans texture ni eclairage (ils brillent dans le noir),
 * visibles des deux cotes. Le second type ecrit aussi dans le tampon de lueur de Veil (bloom).
 */
public final class RiftRenderTypes extends RenderType {

    /** Faille et eclair, translucides. */
    public static final RenderType GLOW = create("riftnavigator_glow", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 4096, false, true, CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLightmapState(NO_LIGHTMAP)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    /** Meme geometrie, en addition, dans le tampon de lueur de Veil. */
    public static final RenderType BLOOM = create("riftnavigator_bloom", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 4096, false, true, CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLightmapState(NO_LIGHTMAP)
                    .setWriteMaskState(COLOR_WRITE)
                    .setOutputState(VeilRenderSystem.BLOOM_SHARD)
                    .createCompositeState(false));

    private RiftRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                            boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
    }
}

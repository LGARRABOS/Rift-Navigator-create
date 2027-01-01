package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import team.useless.therift.TheRift;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Layers of a rift's drawing ({@link RiftMesh}), from back to front. Each has its own type, requested once per rift: the order
 * stays right even if a shader mod groups the buffers. Minecraft shaders only.
 */
final class RiftLayers extends RenderType {

    /**
     * Scenery seen in the rift: sky, distant islands, near islands. {@code span}: extent of the last two images, in rift
     * heights; a ground filling the bottom of the image needs more margin, otherwise it repeats at the top.
     */
    record View(RenderType backShards, RenderType sky, RenderType far, RenderType near, RenderType frontShards, float span) {
        private static View of(String world, float span) {
            return new View(image("back_shards_" + world, world + "_sky", TRANSLUCENT_TRANSPARENCY),
                    image("sky_" + world, world + "_sky", TRANSLUCENT_TRANSPARENCY),
                    image("far_" + world, world + "_far", TRANSLUCENT_TRANSPARENCY),
                    image("near_" + world, world + "_near", TRANSLUCENT_TRANSPARENCY),
                    image("front_shards_" + world, world + "_sky", TRANSLUCENT_TRANSPARENCY), span);
        }
    }

    static final View RIFT = View.of("rift", 2);
    static final View NETHER = View.of("nether", 2);
    static final View END = View.of("end", 2);
    static final View OVERWORLD = View.of("overworld", 3);

    /** Shards and shreds behind the plane of the rift, then cracked pane and halo. */
    static final RenderType BACK = color("back", COLOR_WRITE);
    static final RenderType GLASS = color("glass", COLOR_WRITE);
    static final RenderType VEIL = image("veil", "veil", LIGHTNING_TRANSPARENCY);
    /** Thickness and glowing edge of the tear. */
    static final RenderType EDGE = color("edge", COLOR_WRITE);
    /** Depth only: what is drawn afterwards behind the rift (clouds, water, particles) does not go over it. */
    static final RenderType DEPTH = color("depth", DEPTH_WRITE);
    static final RenderType FRONT = color("front", COLOR_WRITE);
    static final RenderType FRONT_EDGES = color("front_edges", COLOR_WRITE);

    private RiftLayers(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort,
                       Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    private static RenderType color(String name, RenderStateShard.WriteMaskStateShard mask) {
        return create("therift_rift_" + name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 8192, false, false,
                CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL).setLightmapState(NO_LIGHTMAP).setWriteMaskState(mask).createCompositeState(false));
    }

    private static RenderType image(String name, String texture, RenderStateShard.TransparencyStateShard transparency) {
        final ResourceLocation id = TheRift.id("textures/misc/rift/" + texture + ".png");
        return create("therift_rift_" + name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 8192, false, false,
                CompositeState.builder().setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader))
                        .setTextureState(new RenderStateShard.TextureStateShard(id, false, false))
                        .setTransparencyState(transparency).setCullState(NO_CULL).setLightmapState(NO_LIGHTMAP)
                        .setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }
}

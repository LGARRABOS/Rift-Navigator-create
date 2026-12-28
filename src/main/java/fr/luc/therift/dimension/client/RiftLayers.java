package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Couches du dessin d'une faille ({@link RiftMesh}), de l'arriere vers l'avant. Chacune a son propre type, demande une
 * seule fois par faille : l'ordre reste le bon meme si un mod de shaders regroupe les tampons. Shaders de Minecraft seulement.
 */
final class RiftLayers extends RenderType {

    /**
     * Decor vu dans la faille : ciel, iles lointaines, iles proches. {@code span} : etendue des deux dernieres images, en
     * hauteurs de faille ; un sol qui remplit le bas de l'image demande plus de marge, sinon il se repete en haut.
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

    /** Eclats et lambeaux derriere le plan de la faille, puis vitre fissuree et halo. */
    static final RenderType BACK = color("back", COLOR_WRITE);
    static final RenderType GLASS = color("glass", COLOR_WRITE);
    static final RenderType VEIL = image("veil", "veil", LIGHTNING_TRANSPARENCY);
    /** Tranche et bord lumineux de la dechirure. */
    static final RenderType EDGE = color("edge", COLOR_WRITE);
    /** Profondeur seule : ce qui est dessine ensuite derriere la faille (nuages, eau, particules) ne passe pas dessus. */
    static final RenderType DEPTH = color("depth", DEPTH_WRITE);
    static final RenderType FRONT = color("front", COLOR_WRITE);
    static final RenderType FRONT_EDGES = color("front_edges", COLOR_WRITE);
    /** Lueur des bords, en addition, pour une faille dessinee dans l'interface. */
    static final RenderType GLOW = create("therift_rift_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, false,
            CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setCullState(NO_CULL).setLightmapState(NO_LIGHTMAP).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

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

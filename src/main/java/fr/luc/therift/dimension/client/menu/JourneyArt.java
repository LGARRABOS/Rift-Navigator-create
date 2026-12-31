package fr.luc.therift.dimension.client.menu;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import fr.luc.therift.TheRift;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import org.joml.Matrix4f;

/**
 * Images des ecrans plein cadre (succes, carte des eveils, ville : nom avec son dossier). Les grandes sont lues en arriere-plan, avec des versions reduites (mipmaps) pour rester nettes a toute taille,
 * et leur couleur est deja multipliee par leur opacite : pas de bord sombre. Les icones sont les vrais objets du jeu, dessines une fois dans
 * une image, en couleur et en gris violet.
 */
final class JourneyArt implements AutoCloseable {
    static final ResourceLocation SKY = RiftBackdrop.texture("sky"), RAYS = RiftBackdrop.texture("rays");
    static final ResourceLocation GLOW = texture("glow"), SHADOW = texture("shadow"), VIGNETTE = texture("vignette"), FRAMES = texture("frames");
    /** Atlas des icones : cases de 20 unites, dont 16 pour l'objet. */
    private static final int COLUMNS = 8, CELL = 20;

    /** Texture faite de plusieurs tailles d'une meme image. */
    private static final class Mips extends AbstractTexture {
        final int width, height;

        Mips(NativeImage[] levels) {
            width = levels[0].getWidth();
            height = levels[0].getHeight();
            TextureUtil.prepareImage(getId(), levels.length - 1, width, height);
            for (int i = 0; i < levels.length; i++) {
                levels[i].upload(i, 0, 0, 0, 0, levels[i].getWidth(), levels[i].getHeight(), true, true, true, true);
            }
        }

        @Override
        public void load(ResourceManager manager) {
        }
    }

    private static final class Slot {
        CompletableFuture<NativeImage[]> loading;
        Mips texture;
        long since;
    }

    private final Map<String, Slot> images = new HashMap<>();
    private Mips icons, grey;
    private int iconSize, rows;

    static ResourceLocation texture(String name) {
        return TheRift.id("textures/gui/" + (name.contains("/") ? name : "journey/" + name) + ".png");
    }

    // ------------------------------------------------------------------ grandes images

    /** Image de {@code w} pixels de large, centree ; rien tant qu'elle n'est pas lue. {@code dim} : lieu pas encore atteint. */
    void image(Matrix4f m, String name, boolean dim, float cx, float cy, float w, float degrees, float alpha) {
        final Slot slot = images.computeIfAbsent(name + dim, key -> {
            final Slot s = new Slot();
            s.loading = CompletableFuture.supplyAsync(() -> read(name, dim), Util.ioPool());
            return s;
        });
        if (slot.loading != null && slot.loading.isDone()) {
            final NativeImage[] levels = slot.loading.join();
            slot.loading = null;
            if (levels != null) {
                slot.texture = new Mips(levels);
                slot.since = Util.getMillis();
            }
        }
        if (slot.texture != null) {
            final float a = alpha * Math.min(1, (Util.getMillis() - slot.since) / 250f), h = w * slot.texture.height / slot.texture.width;
            RenderSystem.setShaderTexture(0, slot.texture.getId());
            premultiplied();
            quad(m, cx - w / 2, cy - h / 2, w, h, 0, 0, 1, 1, degrees, a, a, a, a);
            RenderSystem.defaultBlendFunc();
        }
    }

    private static NativeImage[] read(String name, boolean dim) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture(name))) {
            final NativeImage image = NativeImage.read(in);
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    final int c = image.getPixelRGBA(x, y);
                    final float a = (c >>> 24) / 255f;
                    image.setPixelRGBA(x, y, dim ? tint(c, a, 0.75f, 0.72f, 0.6f, 1, 0.68f, 0) : tint(c, a, 0, 0, 0, 0, 1, 0));
                }
            }
            return shrink(image);
        } catch (IOException e) {
            TheRift.LOGGER.warn("Image de l'ecran des succes illisible : {}", name, e);
            return null;
        }
    }

    /** Multiplie par l'opacite et tire vers un gris teinte. Couleurs dans l'ordre de NativeImage : rouge en bas. */
    private static int tint(int c, float a, float k, float red, float green, float blue, float light, float add) {
        final float r = c & 255, g = c >> 8 & 255, b = c >> 16 & 255, mean = (r + g + b) / 3 * k + add;
        return c & 0xFF000000 | channel((r * (1 - k) + mean * red) * a * light) | channel((g * (1 - k) + mean * green) * a * light) << 8
                | channel((b * (1 - k) + mean * blue) * a * light) << 16;
    }

    private static int channel(float v) {
        return Mth.clamp(Math.round(v), 0, 255);
    }

    /** L'image et ses moities successives. */
    private static NativeImage[] shrink(NativeImage image) {
        final int count = Math.max(1, Mth.log2(Math.min(image.getWidth(), image.getHeight())) - 3);
        final NativeImage[] levels = new NativeImage[count];
        levels[0] = image;
        for (int i = 1; i < count; i++) {
            final NativeImage big = levels[i - 1];
            final int w = Math.max(1, image.getWidth() >> i), h = Math.max(1, image.getHeight() >> i);
            final NativeImage small = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    final int p = big.getPixelRGBA(x * 2, y * 2), q = big.getPixelRGBA(x * 2 + 1, y * 2), r = big.getPixelRGBA(x * 2, y * 2 + 1),
                            s = big.getPixelRGBA(x * 2 + 1, y * 2 + 1);
                    int out = 0;
                    for (int c = 0; c < 32; c += 8) {
                        out |= ((p >>> c & 255) + (q >>> c & 255) + (r >>> c & 255) + (s >>> c & 255) + 2 >> 2) << c;
                    }
                    small.setPixelRGBA(x, y, out);
                }
            }
            levels[i] = small;
        }
        return levels;
    }

    // ------------------------------------------------------------------ icones

    /** Dessine les icones a cette taille, si ce n'est pas deja fait. A appeler pendant le dessin de l'ecran, avant tout le reste. */
    void bake(GuiGraphics g, List<ItemStack> items, int size) {
        if (icons != null && iconSize == size) {
            return;
        }
        closeIcons();
        iconSize = size;
        rows = (items.size() + COLUMNS - 1) / COLUMNS;
        g.flush();
        final int unit = Math.max(1, size / 16), w = COLUMNS * CELL * unit, h = rows * CELL * unit;
        final TextureTarget target = new TextureTarget(w, h, true, Minecraft.ON_OSX);
        target.setClearColor(0, 0, 0, 0);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, COLUMNS * CELL, rows * CELL, 0, 1000, ClientHooks.getGuiFarPlane()),
                VertexSorting.ORTHOGRAPHIC_Z);
        g.pose().pushPose();
        g.pose().setIdentity();
        for (int rank = 0; rank < items.size(); rank++) {
            g.renderFakeItem(items.get(rank), rank % COLUMNS * CELL + 2, rank / COLUMNS * CELL + 2);
        }
        g.flush();
        g.pose().popPose();
        RenderSystem.restoreProjectionMatrix();
        final NativeImage color = new NativeImage(w, h, false), dull = new NativeImage(w, h, false);
        RenderSystem.bindTexture(target.getColorTextureId());
        color.downloadTexture(0, false);
        color.flipY();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                final int c = color.getPixelRGBA(x, y);
                // deja multipliee par l'opacite : le melange de Minecraft l'a fait en dessinant
                dull.setPixelRGBA(x, y, tint(c, 1, 1, 0.51f, 0.43f, 0.69f, 1, 57 * (c >>> 24) / 255f));
            }
        }
        target.destroyBuffers();
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        icons = new Mips(shrink(color));
        grey = new Mips(shrink(dull));
    }

    /** {@code rank} : place dans la liste donnee a {@link #bake}. */
    void icon(Matrix4f m, int rank, boolean dull, float cx, float cy, float size) {
        final float u = (rank % COLUMNS * CELL + 2f) / (COLUMNS * CELL), v = (rank / COLUMNS * CELL + 2f) / (rows * CELL);
        RenderSystem.setShaderTexture(0, (dull ? grey : icons).getId());
        premultiplied();
        quad(m, cx - size / 2, cy - size / 2, size, size, u, v, u + 16f / (COLUMNS * CELL), v + 16f / (rows * CELL), 0, 1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
    }

    // ------------------------------------------------------------------ dessin

    private static void premultiplied() {
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
    }

    /** Lueur ronde de cette couleur, ajoutee. */
    static void glow(Matrix4f m, float cx, float cy, float radius, int rgb, float power) {
        RenderSystem.setShaderTexture(0, GLOW);
        // moins forte la ou c'est deja clair
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ONE);
        quad(m, cx - radius, cy - radius, radius * 2, radius * 2, 0, 0, 1, 1, 0, (rgb >> 16 & 255) / 255f * power, (rgb >> 8 & 255) / 255f * power,
                (rgb & 255) / 255f * power, 1);
        RenderSystem.defaultBlendFunc();
    }

    /** Plusieurs lueurs de meme couleur : milieu, rayon, force. */
    static void glows(Matrix4f m, List<float[]> spots, int rgb) {
        if (spots.isEmpty()) {
            return;
        }
        RenderSystem.setShaderTexture(0, GLOW);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ONE);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (float[] p : spots) {
            final float r = (rgb >> 16 & 255) / 255f * p[3], g = (rgb >> 8 & 255) / 255f * p[3], b = (rgb & 255) / 255f * p[3];
            buffer.addVertex(m, p[0] - p[2], p[1] - p[2], 0).setUv(0, 0).setColor(r, g, b, 1);
            buffer.addVertex(m, p[0] - p[2], p[1] + p[2], 0).setUv(0, 1).setColor(r, g, b, 1);
            buffer.addVertex(m, p[0] + p[2], p[1] + p[2], 0).setUv(1, 1).setColor(r, g, b, 1);
            buffer.addVertex(m, p[0] + p[2], p[1] - p[2], 0).setUv(1, 0).setColor(r, g, b, 1);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.defaultBlendFunc();
    }

    /** Assombrit : l'image multiplie ce qui est derriere. */
    static void shade(Matrix4f m, ResourceLocation id, float x, float y, float w, float h) {
        RenderSystem.setShaderTexture(0, id);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
        quad(m, x, y, w, h, 0, 0, 1, 1, 0, 1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
    }

    static void quad(Matrix4f m, float x, float y, float w, float h, float u0, float v0, float u1, float v1, float degrees, float r, float g,
                     float b, float a) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        final float cos = Mth.cos(degrees * Mth.DEG_TO_RAD), sin = Mth.sin(degrees * Mth.DEG_TO_RAD), cx = x + w / 2, cy = y + h / 2;
        for (int i = 0; i < 4; i++) {
            final boolean right = i > 1, low = i == 1 || i == 2;
            final float px = right ? w / 2 : -w / 2, py = low ? h / 2 : -h / 2;
            buffer.addVertex(m, cx + px * cos - py * sin, cy + px * sin + py * cos, 0).setUv(right ? u1 : u0, low ? v1 : v0).setColor(r, g, b, a);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private void closeIcons() {
        if (icons != null) {
            icons.releaseId();
            grey.releaseId();
            icons = grey = null;
        }
    }

    @Override
    public void close() {
        closeIcons();
        for (Slot slot : images.values()) {
            if (slot.texture != null) {
                slot.texture.releaseId();
            } else if (slot.loading != null) {
                slot.loading.thenAccept(levels -> {
                    if (levels != null) {
                        for (NativeImage level : levels) {
                            level.close();
                        }
                    }
                });
            }
        }
        images.clear();
    }
}

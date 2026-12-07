package fr.luc.riftnavigator.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.luc.riftnavigator.RiftNavigator;
import fr.luc.riftnavigator.network.AnchorScanPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Affichage du scan d'emplacement d'ancre pendant 10 secondes : contour fantome du portail d'arrivee
 * (vert si tout va bien, rouge sinon), ligne de l'ancre jusqu'au portail, et voyants en haut a gauche de l'ecran.
 */
@EventBusSubscriber(modid = RiftNavigator.MOD_ID, value = Dist.CLIENT)
public final class AnchorScanClient {

    private static final int DURATION_TICKS = 200;
    private static final int GREEN = 0xFF55FF55;
    private static final int RED = 0xFFFF5555;
    private static final int ORANGE = 0xFFFFAA00;

    @Nullable
    private static AnchorScanPayload scan;
    private static long expiresAt;

    private AnchorScanClient() {
    }

    public static void show(AnchorScanPayload payload) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        scan = payload;
        expiresAt = mc.level.getGameTime() + DURATION_TICKS;
    }

    @Nullable
    private static AnchorScanPayload active() {
        final Minecraft mc = Minecraft.getInstance();
        if (scan == null || mc.level == null || mc.level.getGameTime() > expiresAt) {
            scan = null;
        }
        return scan;
    }

    // --- Contour fantome ---

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        final AnchorScanPayload s = active();
        if (s == null) {
            return;
        }
        final Vec3 cam = event.getCamera().getPosition();
        final PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        final MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        final var lines = buffers.getBuffer(RenderType.lines());

        final double cx = s.pos().getX() + 0.5;
        final double cz = s.pos().getZ() + 0.5;
        final double cy = s.arrivalY() + 0.5;
        final double half = s.width() / 2.0;
        final double halfDepth = s.depth() / 2.0;
        final boolean ok = s.allOk();
        final float r = ok ? 0.33f : 1.0f;
        final float g = ok ? 1.0f : 0.33f;
        final float b = ok ? 0.33f : 0.33f;
        // Volume controle, plan d'ouverture et bloc de l'ancre.
        LevelRenderer.renderLineBox(pose, lines, new AABB(cx - half, cy - halfDepth, cz - half,
                cx + half, cy + halfDepth, cz + half), r, g, b, 0.6f);
        LevelRenderer.renderLineBox(pose, lines, new AABB(cx - half, cy, cz - half, cx + half, cy + 0.05, cz + half),
                0.82f, 0.49f, 1.0f, 1.0f);
        LevelRenderer.renderLineBox(pose, lines, new AABB(s.pos()), 0.82f, 0.49f, 1.0f, 1.0f);
        // Colonne de l'ancre au portail.
        LevelRenderer.renderLineBox(pose, lines, new AABB(cx - 0.05, s.pos().getY() + 1, cz - 0.05,
                cx + 0.05, cy, cz + 0.05), 0.82f, 0.49f, 1.0f, 1.0f);
        if (s.space() == AnchorScanPayload.SPACE_BLOCKED) {
            LevelRenderer.renderLineBox(pose, lines, new AABB(s.obstacle()).inflate(0.02), 1.0f, 0.2f, 0.2f, 1.0f);
        }
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }

    // --- Voyants ---

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(RiftNavigator.MOD_ID, "anchor_scan"),
                AnchorScanClient::renderHud);
    }

    private static void renderHud(GuiGraphics graphics, DeltaTracker delta) {
        final AnchorScanPayload s = active();
        final Minecraft mc = Minecraft.getInstance();
        if (s == null || mc.options.hideGui || mc.level == null) {
            return;
        }
        final List<Component> texts = new ArrayList<>();
        final List<Integer> colors = new ArrayList<>();
        final long seconds = Math.max(0, (expiresAt - mc.level.getGameTime()) / 20);
        texts.add(Component.translatable("gui.riftnavigator.scan.title", s.tier(), s.arrivalY(), seconds));
        colors.add(0xFFD27CFF);

        final Component space = switch (s.space()) {
            case AnchorScanPayload.SPACE_FREE -> Component.translatable("gui.riftnavigator.scan.space_ok",
                    s.width(), s.width(), s.depth());
            case AnchorScanPayload.SPACE_BLOCKED -> Component.translatable("gui.riftnavigator.scan.space_blocked",
                    s.obstacle().getX(), s.obstacle().getY(), s.obstacle().getZ());
            default -> Component.translatable("gui.riftnavigator.scan.space_unknown");
        };
        texts.add(line(s.spaceOk(), space));
        colors.add(s.spaceOk() ? GREEN : s.space() == AnchorScanPayload.SPACE_UNKNOWN ? ORANGE : RED);

        texts.add(line(s.limitsOk(), s.limitsOk()
                ? Component.translatable("gui.riftnavigator.scan.limits_ok")
                : Component.translatable("gui.riftnavigator.scan.limits_bad", Component.translatable(s.limits()))));
        colors.add(s.limitsOk() ? GREEN : RED);

        texts.add(line(s.neighborsOk(), s.neighborsOk()
                ? Component.translatable("gui.riftnavigator.scan.neighbors_ok", s.spacing())
                : Component.translatable("gui.riftnavigator.scan.neighbors_bad", s.neighbor(), s.neighborDist(),
                s.spacing())));
        colors.add(s.neighborsOk() ? GREEN : RED);

        texts.add(line(s.loaded(), Component.translatable(s.loaded()
                ? "gui.riftnavigator.scan.chunks_ok" : "gui.riftnavigator.scan.chunks_bad")));
        colors.add(s.loaded() ? GREEN : ORANGE);

        final Font font = mc.font;
        int width = 0;
        for (Component t : texts) {
            width = Math.max(width, font.width(t));
        }
        final int x = 6;
        final int y = 6;
        graphics.fill(x - 3, y - 3, x + width + 3, y + texts.size() * 11 + 1, 0xA0141118);
        for (int i = 0; i < texts.size(); i++) {
            graphics.drawString(font, texts.get(i), x, y + i * 11, colors.get(i), true);
        }
    }

    private static Component line(boolean ok, Component text) {
        return Component.literal(ok ? "✔ " : "✖ ").append(text);
    }
}

package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.client.Districts.District;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.invasion.District.State;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * What is seen of a quarter in the world: a curtain of light on its boundary (a few seconds when you cross it, all the time during an attack), a
 * column of light on what you must reach, and the heavy air of a captured quarter.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class DistrictLights {
    /** Ticks during which the boundary stays visible after crossing it. */
    private static final int CROSSED = 100;
    private static final double NEAR = 48, FAR = 110;
    @Nullable
    private static District here;
    @Nullable
    private static District crossed;
    private static int crossedAt = -10_000, ticks;

    private DistrictLights() {
    }

    @Nullable
    static District here() {
        return here;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        ticks++;
        if (mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        final District at = Districts.at(mc.player.getX(), mc.player.getZ()), now = at == null || at.isSilent() ? null : at;
        if (now != here) {
            crossed = now == null ? here : now;
            crossedAt = ticks;
            here = now;
        }
        if (here != null && here.state().isTaken() && here.status().attacker() != null) {
            haunt(mc.level, mc.player.position(), here);
        }
    }

    /** The air of a captured quarter: glows rising from the ground, and the stronghold you can hear. */
    private static void haunt(ClientLevel level, Vec3 eye, District one) {
        for (int i = 0; i < 3; i++) {
            final double x = eye.x + (level.random.nextDouble() - 0.5) * 36, z = eye.z + (level.random.nextDouble() - 0.5) * 36;
            if (one.inside(x, z)) {
                level.addParticle(one.status().attacker().spark(), x, eye.y + level.random.nextDouble() * 9 - 1, z, 0.01, 0.03, 0.01);
            }
        }
        LoopSounds.keep(one, SoundContent.RIFT_AMBIENT.get(), SoundSource.HOSTILE, Vec3.atCenterOf(one.status().focus()), 1.8f, 0.6f);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || Districts.all().isEmpty() || SceneHold.active()) {
            return;
        }
        final Minecraft mc = Minecraft.getInstance();
        final Vec3 eye = event.getCamera().getPosition();
        final float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false), time = ticks + partial;
        final MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        final VertexConsumer out = buffers.getBuffer(Glow.TYPE);
        final Matrix4f pose = event.getPoseStack().last().pose();
        for (District one : Districts.all()) {
            final State state = one.state();
            final float passing = one == crossed ? Mth.clamp((CROSSED - time + crossedAt) / 40f, 0, 1) * Mth.clamp((time - crossedAt) / 6f, 0, 1) : 0;
            if (state.isFight()) {
                final float beat = 0.5f + 0.5f * Mth.sin(time * (state == State.CAPTURING ? 0.35f : 0.14f));
                curtain(pose, out, mc.level, eye, one, one.stateColor(), 0.3f + 0.2f * beat, 3.4, FAR, time);
                beam(pose, out, eye, one.status().focus(), one.stateColor(), state == State.CAPTURING ? 0.55f + 0.4f * beat : 0.5f, state == State.CAPTURING ? 1.6 + beat * 0.8 : 1.4, 0);
            } else {
                if (passing > 0) {
                    curtain(pose, out, mc.level, eye, one, one.stateColor(), 0.42f * passing, 2.2, NEAR, time);
                }
                if (state == State.ALERT) {
                    beam(pose, out, eye, one.heart, one.stateColor(), 0.18f + 0.12f * Mth.sin(time * 0.1f), 0.9, 0);
                } else if (state.isTaken()) {
                    beam(pose, out, eye, one.status().focus(), one.stateColor(), state == State.EXPOSED ? 0.5f + 0.2f * Mth.sin(time * 0.3f) : 0.3f, 1.3, 12);
                }
            }
        }
        buffers.endBatch(Glow.TYPE);
    }

    private static void curtain(Matrix4f pose, VertexConsumer out, ClientLevel level, Vec3 eye, District one, int color, float strength, double high, double reach, float time) {
        for (Districts.Edge edge : one.edges) {
            final double dx = edge.x + 0.5 - eye.x, dz = edge.z + 0.5 - eye.z, far = dx * dx + dz * dz;
            if (far > reach * reach) {
                continue;
            }
            if (Double.isNaN(edge.floor)) {
                edge.floor = floor(level, edge.x, edge.z, one.heart.getY());
                if (Double.isNaN(edge.floor)) {
                    continue;
                }
            }
            final float a = strength * (float) Mth.clamp((reach - Math.sqrt(far)) / 16, 0, 1) * (0.8f + 0.2f * Mth.sin((edge.x + edge.z) * 0.7f + time * 0.09f));
            // the face of the cell turned outwards
            final int ox = edge.out.getStepX(), oz = edge.out.getStepZ();
            final double mx = edge.x + 0.5 + ox * 0.5 - eye.x, mz = edge.z + 0.5 + oz * 0.5 - eye.z, y = edge.floor + 0.02 - eye.y;
            final double x0 = mx - oz * 0.5, z0 = mz - ox * 0.5, x1 = mx + oz * 0.5, z1 = mz + ox * 0.5;
            quad(pose, out, x0, z0, x1, z1, y, y + high, color, a, 0);
            quad(pose, out, x0, z0, x1, z1, y, y + 0.14, color, Math.min(1, a * 1.8f), Math.min(1, a * 1.4f));
        }
    }

    /** Top of the ground at this column, at the foot of walls rather than on roofs. */
    private static double floor(ClientLevel level, int x, int z, int around) {
        final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return Double.NaN;
        }
        for (int d = 0; d <= 24; d++) {
            final int y = around + (d % 2 == 0 ? d / 2 : -(d + 1) / 2);
            if (level.getBlockState(at.set(x, y, z)).getCollisionShape(level, at).isEmpty() && level.getBlockState(at.set(x, y + 1, z)).getCollisionShape(level, at).isEmpty()) {
                final var under = level.getBlockState(at.set(x, y - 1, z)).getCollisionShape(level, at);
                if (!under.isEmpty()) {
                    return y - 1 + under.max(net.minecraft.core.Direction.Axis.Y);
                }
            }
        }
        // nowhere to set foot: on the edge of the void, or inside a wall
        return around;
    }

    /** Column always facing the viewer: a light core in a halo. */
    private static void beam(Matrix4f pose, VertexConsumer out, Vec3 eye, BlockPos foot, int color, float strength, double wide, double lift) {
        final double x = foot.getX() + 0.5 - eye.x, z = foot.getZ() + 0.5 - eye.z, y = foot.getY() + lift - eye.y, far = Math.max(0.5, Math.sqrt(x * x + z * z));
        // from very close, it must not block the view; from very far, it stays visible
        final float a = strength * (float) Mth.clamp((far - 3) / 10, 0, 1);
        final double w = wide * Mth.clamp(far / 60, 1, 3), sx = -z / far, sz = x / far;
        for (int layer = 0; layer < 2; layer++) {
            final double half = layer == 0 ? w : w * 0.28;
            final int tint = layer == 0 ? color : 0xFFFFFF;
            final float b = layer == 0 ? a * 0.6f : a * 0.7f;
            for (int side = -1; side <= 1; side += 2) {
                column(pose, out, x, z, x + sx * half * side, z + sz * half * side, y, y + 24, tint, b, b);
                column(pose, out, x, z, x + sx * half * side, z + sz * half * side, y + 24, y + 110, tint, b, 0);
            }
        }
    }

    /** From the middle, solid, to the edge, transparent. */
    private static void column(Matrix4f pose, VertexConsumer out, double x0, double z0, double x1, double z1, double y0, double y1, int color, float low, float high) {
        point(pose, out, x0, y0, z0, color, low);
        point(pose, out, x1, y0, z1, color, 0);
        point(pose, out, x1, y1, z1, color, 0);
        point(pose, out, x0, y1, z0, color, high);
    }

    static void quad(Matrix4f pose, VertexConsumer out, double x0, double z0, double x1, double z1, double y0, double y1, int color, float low, float high) {
        point(pose, out, x0, y0, z0, color, low);
        point(pose, out, x1, y0, z1, color, low);
        point(pose, out, x1, y1, z1, color, high);
        point(pose, out, x0, y1, z0, color, high);
    }

    private static void point(Matrix4f pose, VertexConsumer out, double x, double y, double z, int color, float alpha) {
        out.addVertex(pose, (float) x, (float) y, (float) z).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (Mth.clamp(alpha, 0, 1) * 255));
    }

    static final class Glow extends RenderType {
        static final RenderType TYPE = create("therift_district", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 65536, false, false, CompositeState.builder()
                .setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private Glow(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }
}

package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.client.Districts.District;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.QuarterContent;
import team.useless.therift.dimension.town.TownContent;
import team.useless.therift.dimension.town.TownPlan;
import team.useless.therift.dimension.village.QuarterServices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.List;

/**
 * What highlights each quarter's service: its emblem floating above, a glow rising from the base, a small effect of its own; up close, its name,
 * what it is for and whether it is ready. Off when the quarter is captured.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class ServiceSigns {
    private static final double SEEN = 72, LIVELY = 28, READ = 9;
    private static final int EDGE = 0x100B16, PALE = 0xE8F4F2, READY = 0x9BF08C, IDLE = 0xB9B2C6;

    private ServiceSigns() {
    }

    /**
     * Where to show the service: its block, or the heart of the quarter when the whole quarter is the service (crops,
     * veins).
     */
    private static List<BlockPos> spots(District one) {
        return whole(one) ? List.of(one.heart) : one.useful;
    }

    private static boolean whole(District one) {
        return QuarterContent.block(one.service) == null;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        for (District one : Districts.all()) {
            if (one.isSilent() || one.state().isTaken() || !one.status().ready()) {
                continue;
            }
            for (BlockPos pos : spots(one)) {
                if (pos.closerToCenterThan(mc.player.position(), LIVELY) && mc.level.random.nextInt(5) == 0) {
                    effect(mc.level, one, pos);
                }
            }
        }
    }

    /** A small effect specific to each. */
    private static void effect(ClientLevel level, District one, BlockPos pos) {
        final double a = level.random.nextDouble() * Mth.TWO_PI, r = 0.5 + level.random.nextDouble() * 0.5, x = pos.getX() + 0.5 + Math.cos(a) * r, z = pos.getZ() + 0.5 + Math.sin(a) * r, y = pos.getY();
        switch (one.service) {
            case QuarterServices.SALVAGE -> level.addParticle(ParticleTypes.SPLASH, x, y + 0.9, z, 0, 0.1, 0);
            case QuarterServices.REPAIR -> level.addParticle(ParticleTypes.CRIT, pos.getX() + 0.5, y + 1.15, pos.getZ() + 0.5, Math.cos(a) * 0.25, 0.25, Math.sin(a) * 0.25);
            case QuarterServices.GROWTH -> level.addParticle(ParticleTypes.HAPPY_VILLAGER, x + Math.cos(a) * 3, y + level.random.nextDouble() * 1.5, z + Math.sin(a) * 3, 0, 0, 0);
            case QuarterServices.FORECAST -> level.addParticle(ParticleTypes.END_ROD, x, y + 1.2, z, 0, 0.03, 0);
            case QuarterServices.ORE -> level.addParticle(ParticleContent.CRYSTAL_SHARD.get(), x, y + 0.3, z, 0, 0.12, 0);
            case QuarterServices.MEAL -> level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, y + 1.1, pos.getZ() + 0.5, 0, 0.03, 0);
            default -> level.addParticle(dust(one.color), x, y + 0.2 + level.random.nextDouble() * 1.4, z, 0, 0.02, 0);
        }
    }

    private static ParticleOptions dust(int color) {
        return new DustParticleOptions(Vec3.fromRGB24(color).toVector3f(), 0.8f);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || Districts.all().isEmpty() || SceneHold.active()) {
            return;
        }
        final Minecraft mc = Minecraft.getInstance();
        final Vec3 eye = event.getCamera().getPosition();
        final MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        final PoseStack pose = event.getPoseStack();
        final float time = mc.level.getGameTime() % 24000 + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (District one : Districts.all()) {
            if (one.isSilent()) {
                continue;
            }
            for (BlockPos pos : spots(one)) {
                final Vec3 at = Vec3.atBottomCenterOf(pos).subtract(eye);
                final double far = at.length();
                final Block block = QuarterContent.block(one.service);
                if (far > SEEN || block != null && !mc.level.getBlockState(pos).is(block)) {
                    continue;
                }
                sign(mc, pose, buffers, event, one, at, (float) Mth.clamp((SEEN - far) / 12, 0, 1), far, time);
            }
        }
        TownPlan.shownPiles().forEach((id, box) -> pile(mc, pose, buffers, event, eye, time, id, box));
    }

    /** Harvests waiting in a quarter: the emblem above the pile, and up close what to do with it. */
    private static void pile(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers, RenderLevelStageEvent event, Vec3 eye, float time, String quarter, BoundingBox box) {
        final District one = Districts.all().stream().filter(d -> d.id.equals(quarter)).findFirst().orElse(null);
        final Vec3 at = new Vec3((box.minX() + box.maxX() + 1) / 2.0, box.minY(), (box.minZ() + box.maxZ() + 1) / 2.0).subtract(eye);
        final double far = at.length();
        if (one == null || one.isSilent() || one.state().isTaken() || far > SEEN || BlockPos.betweenClosedStream(box).noneMatch(p -> mc.level.getBlockState(p).is(TownContent.STOCK.get()))) {
            return;
        }
        pose.pushPose();
        final float size = (float) (0.8 * Mth.clamp(far / 16, 1, 2.2)), h = size / 2;
        pose.translate(at.x, at.y + 2.5 + h + Mth.sin(time * 0.07f) * 0.06, at.z);
        pose.mulPose(event.getCamera().rotation());
        emblem(pose, buffers, one, h, (int) (Mth.clamp((SEEN - far) / 12, 0, 1) * 255) << 24 | one.color);
        if (far < READ) {
            final float near = (float) Mth.clamp((READ - far) / 2, 0, 1);
            pose.translate(0, h + 0.4, 0);
            pose.scale(0.021f, -0.021f, 0.021f);
            line(mc.font, pose, buffers, Component.translatable("town.therift.screen.pile"), 0, PALE, near);
            line(mc.font, pose, buffers, Component.translatable("town.therift.screen.pile_take"), 11, READY, near);
            buffers.endBatch();
        }
        pose.popPose();
    }

    private static void emblem(PoseStack pose, MultiBufferSource.BufferSource buffers, District one, float h, int argb) {
        final RenderType type = RenderType.entityTranslucentEmissive(one.emblem());
        final VertexConsumer out = buffers.getBuffer(type);
        corner(pose, out, -h, -h, 0, 1, argb);
        corner(pose, out, h, -h, 1, 1, argb);
        corner(pose, out, h, h, 1, 0, argb);
        corner(pose, out, -h, h, 0, 0, argb);
        buffers.endBatch(type);
    }

    private static void sign(Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers, RenderLevelStageEvent event, District one, Vec3 at, float alpha, double far, float time) {
        final boolean off = one.state().isTaken(), ready = one.status().ready();
        final int color = off ? 0x6E6678 : ready ? one.color : DistrictHud.mix(one.color, 0x6E6678, 0.55f);
        if (!off && !whole(one)) {
            final VertexConsumer glow = buffers.getBuffer(DistrictLights.Glow.TYPE);
            final double r = 0.72, y = at.y + 0.08, high = y + (ready ? 1.5 : 0.6);
            final float a = alpha * (0.3f + 0.08f * Mth.sin(time * 0.08f));
            for (int side = 0; side < 4; side++) {
                final int sx = side == 0 || side == 3 ? -1 : 1, sz = side < 2 ? -1 : 1, nx = side < 2 ? 1 : -1, nz = side == 0 || side == 3 ? -1 : 1;
                DistrictLights.quad(pose.last().pose(), glow, at.x + sx * r, at.z + sz * r, at.x + nx * r, at.z + nz * r, y, high, one.color, a, 0);
            }
            buffers.endBatch(DistrictLights.Glow.TYPE);
        }
        pose.pushPose();
        // from afar, the emblem grows a little to stay readable
        final float size = (float) (0.9 * Mth.clamp(far / 16, 1, 2.2));
        pose.translate(at.x, at.y + (whole(one) ? 2.6 : 2.15) + size / 2 + Mth.sin(time * 0.07f) * 0.06, at.z);
        pose.mulPose(event.getCamera().rotation());
        final float h = size / 2;
        emblem(pose, buffers, one, h, (int) (alpha * 255) << 24 | color);
        if (far < READ) {
            final float near = (float) Mth.clamp((READ - far) / 2, 0, 1);
            pose.translate(0, h + 0.62, 0);
            pose.scale(0.021f, -0.021f, 0.021f);
            final Block block = QuarterContent.block(one.service);
            line(mc.font, pose, buffers, block == null ? one.name() : block.getName(), 0, PALE, near);
            line(mc.font, pose, buffers, Component.translatable("quarter.therift." + one.id + ".about"), 11, DistrictHud.mix(one.color, 0xFFFFFF, 0.5f), near);
            line(mc.font, pose, buffers, state(one, off, ready), 22, off ? one.stateColor() : ready ? READY : IDLE, near);
            buffers.endBatch();
        }
        pose.popPose();
    }

    private static Component state(District one, boolean off, boolean ready) {
        final boolean always = whole(one) || one.service.equals(QuarterServices.LOOKOUT) || one.service.equals(QuarterServices.HEALING);
        return off ? Component.translatable("district.therift.off") : ready ? Component.translatable(always ? "district.therift.always" : "district.therift.ready")
                : one.status().minutes() > 0 ? Component.translatable("district.therift.wait", one.status().minutes()) : Component.translatable("district.therift.empty");
    }

    private static void line(Font font, PoseStack pose, MultiBufferSource buffers, Component text, int y, int color, float alpha) {
        final int a = (int) (alpha * 255);
        if (a > 8) {
            final Component styled = DistrictHud.title(text);
            font.drawInBatch8xOutline(styled.getVisualOrderText(), -font.width(styled) / 2f, y, a << 24 | color, a << 24 | EDGE, pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
        }
    }

    private static void corner(PoseStack pose, VertexConsumer out, float x, float y, float u, float v, int argb) {
        out.addVertex(pose.last(), x, y, 0).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }
}

package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.world.RiftWeather;
import team.useless.therift.dimension.world.RiftWorld;
import team.useless.therift.dimension.content.RiftPulse;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Rift storm on the client (fog and sky are in {@link RiftFog} and {@link RiftSky}): dust and purple sparks carried by the
 * wind around the player, gust of wind (a Minecraft sound until there is one of our own). Underground, the storm is not
 * felt: {@link #felt} follows the sky light at the camera. Also announces the start and end of the dark phase (action bar
 * and low sound).
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftStormClient {
    private static Boolean lastLit;
    /** Share of the storm reaching the camera: 1 in the open, 0 where sky light no longer arrives. */
    private static float open = 1f, openBefore = 1f;
    /**
     * 1 under the roof of a dungeon, even a glass one: the light gets through, not the storm (the team, 29 December 2026).
     */
    private static float roof, roofBefore;

    private RiftStormClient() {
    }

    /** Share of the storm kept during a cinematic: at full strength, its fog hid all the scenery being shown. */
    private static final float IN_SCENE = 0.1f;

    /**
     * Strength of the storm where the camera is: none in the reef dungeon, open courtyards included (the team, 1 January 2027: one saw nothing of the
     * puzzles any more).
     */
    static float storm(Level level, float partialTick) {
        return RiftWeather.storm(level, partialTick) * (1f - sheltered(partialTick));
    }

    private static float sheltered(float partialTick) {
        return PulseCalm.amount(partialTick) * ReefLight.reefs(partialTick);
    }

    /**
     * 1 in the open air of the reef dungeon, 0 in its rooms, its tunnels and under its glass roofs. The dark phase is seen in the open air and not in the
     * rooms (the team, 2 January 2027). Two seconds from one to the other.
     */
    private static float outdoors, outdoorsBefore;
    /** What the last ticks say, and since when they say the opposite of {@link #outdoors}. */
    private static boolean outside;
    private static int doubt;
    private static Level outdoorsIn;

    private static boolean covered(Level level, net.minecraft.core.BlockPos eyes, int dx, int dz) {
        return level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, eyes.getX() + dx, eyes.getZ() + dz) > eyes.getY() + 1;
    }

    /** An arch, a kiosk, the edge of a roof: covered, but most of what surrounds it is not. A hall, even a glass one, is covered all around. */
    private static boolean porch(Level level, net.minecraft.core.BlockPos eyes) {
        int open = 0;
        for (int i = 0; i < 16; i++) {
            final float turn = Mth.TWO_PI * i / 16, far = i % 2 == 0 ? 5 : 10;
            if (!covered(level, eyes, Math.round(Mth.cos(turn) * far), Math.round(Mth.sin(turn) * far))) {
                open++;
            }
        }
        return open >= 8;
    }

    private static void lookUp(Minecraft mc, net.minecraft.core.BlockPos eyes, int sky) {
        // under water, nothing changes: one stays where one dived
        final boolean now = !mc.level.getFluidState(eyes).isEmpty() ? outside : !covered(mc.level, eyes, 0, 0) || sky > 10 && porch(mc.level, eyes);
        if (outdoorsIn != mc.level) {
            outdoorsIn = mc.level;
            outside = now;
            outdoors = outdoorsBefore = now ? 1f : 0f;
        }
        doubt = now == outside ? 0 : doubt + 1;
        if (doubt > 10) {
            outside = now;
            doubt = 0;
        }
        outdoorsBefore = outdoors;
        outdoors = Mth.approach(outdoors, outside ? 1f : 0f, 0.025f);
    }

    /** Share of the dungeon's calm that stays at the camera: everything in a room, nothing in the open air of the reef dungeon. */
    static float calm(float partialTick) {
        return PulseCalm.amount(partialTick) * (1f - ReefLight.reefs(partialTick) * Mth.lerp(partialTick, outdoorsBefore, outdoors));
    }

    /** Storm in the open air of the reef dungeon: shown as a dark phase, without its fog, which hid the puzzles. */
    static float muted(Level level, float partialTick) {
        return RiftWeather.storm(level, partialTick) * sheltered(partialTick) * Mth.lerp(partialTick, outdoorsBefore, outdoors);
    }

    /** What is added to this dark phase: a slow throb of the light, two beats like a heart (the team, 1 January 2027). */
    static float throb(Level level, float partialTick) {
        final float storm = muted(level, partialTick);
        if (storm <= 0f || SceneCamera.shows()) {
            return 0f;
        }
        final float t = (level.getGameTime() % 1200 + partialTick) % 60f;
        return storm * (beat(t, 8) + 0.6f * beat(t, 22));
    }

    private static float beat(float t, float at) {
        final float d = (t - at) / (t < at ? 4f : 9f);
        return (float) Math.exp(-d * d);
    }

    /** Strength of the storm as felt at the camera (0 in a tunnel). */
    static float felt(Level level, float partialTick) {
        return storm(level, partialTick) * openSky(partialTick) * (1f - Mth.lerp(partialTick, roofBefore, roof)) * (SceneCamera.shows() ? IN_SCENE : 1f);
    }

    /** 1 in the open, 0 in a tunnel. */
    static float openSky(float partialTick) {
        return Mth.lerp(partialTick, openBefore, open);
    }

    /** Crack in the sky above a lightning bolt: duration in ticks, and size of a {@link BrokenSky} unit in the sky. */
    private static final float CRACK_TICKS = 14, CRACK_SIZE = 0.42f;
    private static final java.util.List<Crack> CRACKS = new java.util.ArrayList<>();

    private record Crack(Vec3 at, long born, float turn) {
    }

    /** Each rift bolt splits the sky for a brief moment, on its side. */
    @SubscribeEvent
    public static void onBolt(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof net.minecraft.world.entity.LightningBolt bolt
                && event.getLevel().dimension() == RiftWorld.LEVEL) {
            CRACKS.add(new Crack(bolt.position(), event.getLevel().getGameTime(), event.getLevel().random.nextFloat() * Mth.TWO_PI));
        }
    }

    /** Called by {@link RiftSky}: in the sky, so behind the terrain. */
    static void cracks(org.joml.Matrix4f m, Vec3 cam, Level level, float partial) {
        CRACKS.removeIf(crack -> Math.abs(level.getGameTime() - crack.born) > CRACK_TICKS);
        final float seen = openSky(partial) * (1f - sheltered(partial) * (1f - Mth.lerp(partial, outdoorsBefore, outdoors)));
        if (CRACKS.isEmpty() || seen <= 0.01f) {
            return;
        }
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        final com.mojang.blaze3d.vertex.BufferBuilder buffer = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(
                com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        for (Crack crack : CRACKS) {
            final double x = crack.at.x - cam.x, z = crack.at.z - cam.z, flat = Math.max(1, Math.sqrt(x * x + z * z));
            // low enough to be seen when looking straight ahead, with the bolt passing through it
            final double rise = 0.42 + 0.2 * Mth.sin(crack.turn);
            final org.joml.Vector3f dir = new Vec3(x / flat, rise, z / flat).normalize().toVector3f();
            final org.joml.Vector3f side = new org.joml.Vector3f(dir).cross(0, 1, 0).normalize(), top = new org.joml.Vector3f(side).cross(dir).normalize();
            crack(buffer, m, dir.mul(92), side, top, level.getGameTime() - crack.born + partial, crack.turn, seen);
        }
        final com.mojang.blaze3d.vertex.MeshData mesh = buffer.build();
        if (mesh != null) {
            com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh);
        }
    }

    /** The crack at this age (ticks): it bursts out in two ticks, shines with the bolt, then fades; no piece falls. */
    static void crack(com.mojang.blaze3d.vertex.BufferBuilder buffer, org.joml.Matrix4f m, org.joml.Vector3f center, org.joml.Vector3f side,
                      org.joml.Vector3f top, float age, float turn, float seen) {
        final float cos = Mth.cos(turn) * CRACK_SIZE, sin = Mth.sin(turn) * CRACK_SIZE;
        final BrokenSky glass = new BrokenSky((x, y, rgb, alpha) -> GazeClient.point(buffer, m, center, side, top, x * cos - y * sin, x * sin + y * cos,
                rgb, alpha), 0, age, 1.25f * GazeClient.smooth(age / 2.5f) + 0.3f * GazeClient.smooth((age - 4) / 2));
        glass.strength = 0.75f * seen * (1 - GazeClient.smooth((age - 4) / (CRACK_TICKS - 4)));
        glass.behind();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || mc.level.dimension() != RiftWorld.LEVEL) {
            lastLit = null;
            return;
        }
        // discreet announcement of the phase change, with a low sound
        final boolean lit = RiftPulse.lit(mc.level);
        if (lastLit != null && lastLit != lit && calm(0f) < 0.5f) {
            mc.player.displayClientMessage(Component.translatable(lit ? "message.therift.dark_ends" : "message.therift.dark_begins"), true);
            mc.player.playSound(lit ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, 0.6f, 0.5f);
        }
        lastLit = lit;
        WellWind.tick(mc);
        CarriedEmber.tick(mc);
        // one second to go from the open to underground, and back
        final int sky = mc.level.getBrightness(LightLayer.SKY, mc.gameRenderer.getMainCamera().getBlockPosition());
        openBefore = open;
        open = Mth.approach(open, Mth.clamp(sky / 8f, 0f, 1f), 0.05f);
        final net.minecraft.core.BlockPos eyes = mc.gameRenderer.getMainCamera().getBlockPosition();
        final boolean covered = PulseCalm.isInside()
                && mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, eyes.getX(), eyes.getZ()) > eyes.getY() + 1;
        lookUp(mc, eyes, sky);
        roofBefore = roof;
        roof = Mth.approach(roof, covered ? 1f : 0f, 0.05f);
        final float storm = felt(mc.level, 0f);
        final float throb = throb(mc.level, 0f);
        if (throb > 0.5f) {
            final RandomSource random = mc.level.getRandom();
            final Vec3 eye = mc.player.getEyePosition();
            for (int i = 0; i < 3; i++) {
                mc.level.addParticle(ParticleTypes.REVERSE_PORTAL, eye.x + (random.nextDouble() - 0.5) * 36, eye.y + random.nextDouble() * 14, eye.z + (random.nextDouble() - 0.5) * 36,
                        0.2, 0, 0.05);
            }
        }
        if (storm <= 0f) {
            return;
        }
        final Vec3 eye = mc.player.getEyePosition();
        final RandomSource random = mc.level.getRandom();
        final int count = Math.round(14 * storm);
        for (int i = 0; i < count; i++) {
            final double x = eye.x + (random.nextDouble() - 0.5) * 32, y = eye.y + (random.nextDouble() - 0.4) * 16;
            final double z = eye.z + (random.nextDouble() - 0.5) * 32;
            // wind: common drift to the east, vertical gusts
            final double vx = 0.25 + random.nextDouble() * 0.2, vy = (random.nextDouble() - 0.5) * 0.08, vz = 0.06;
            mc.level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.WHITE_ASH, x, y, z, vx, vy, vz);
        }
        LoopSounds.keep("rift_storm_wind", SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, null, 0.35f * storm, 0.55f);
    }
}

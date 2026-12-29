package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.RiftWeather;
import fr.luc.therift.dimension.world.RiftWorld;
import fr.luc.therift.dimension.content.RiftPulse;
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
 * Tempete de faille cote client (le brouillard et le ciel sont dans {@link RiftFog} et {@link RiftSky}) : poussiere et
 * etincelles violettes portees par le vent autour du joueur, souffle du vent (son de Minecraft en attendant un son propre).
 * Sous terre, la tempete ne se sent pas : {@link #felt} suit la lumiere du ciel a l'endroit de la camera.
 * Annonce aussi le debut et la fin de la phase sombre (barre d'action et son grave).
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class RiftStormClient {
    private static Boolean lastLit;
    /** Part de la tempete qui atteint la camera : 1 a l'air libre, 0 la ou la lumiere du ciel n'arrive plus. */
    private static float open = 1f, openBefore = 1f;
    /** 1 sous le toit d'un donjon, meme une verriere : la lumiere passe, pas la tempete (Luc, 29 decembre 2026). */
    private static float roof, roofBefore;

    private RiftStormClient() {
    }

    /** Part de la tempete gardee pendant une cinematique : a pleine force, son brouillard cachait tout le paysage montre. */
    private static final float IN_SCENE = 0.1f;

    /** Force de la tempete telle qu'on la ressent a l'endroit de la camera (0 dans un souterrain). */
    static float felt(Level level, float partialTick) {
        return RiftWeather.storm(level, partialTick) * openSky(partialTick) * (1f - Mth.lerp(partialTick, roofBefore, roof)) * (SceneCamera.shows() ? IN_SCENE : 1f);
    }

    /** 1 a l'air libre, 0 dans un souterrain. */
    static float openSky(float partialTick) {
        return Mth.lerp(partialTick, openBefore, open);
    }

    /** Fissure du ciel au-dessus d'un eclair : duree en ticks, et taille d'une unite de {@link BrokenSky} dans le ciel. */
    private static final float CRACK_TICKS = 14, CRACK_SIZE = 0.42f;
    private static final java.util.List<Crack> CRACKS = new java.util.ArrayList<>();

    private record Crack(Vec3 at, long born, float turn) {
    }

    /** Chaque eclair de faille fend le ciel un court instant, de son cote. */
    @SubscribeEvent
    public static void onBolt(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof net.minecraft.world.entity.LightningBolt bolt
                && event.getLevel().dimension() == RiftWorld.LEVEL) {
            CRACKS.add(new Crack(bolt.position(), event.getLevel().getGameTime(), event.getLevel().random.nextFloat() * Mth.TWO_PI));
        }
    }

    /** Appele par {@link RiftSky} : dans le ciel, donc derriere le terrain. */
    static void cracks(org.joml.Matrix4f m, Vec3 cam, Level level, float partial) {
        CRACKS.removeIf(crack -> Math.abs(level.getGameTime() - crack.born) > CRACK_TICKS);
        final float seen = openSky(partial);
        if (CRACKS.isEmpty() || seen <= 0.01f) {
            return;
        }
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        final com.mojang.blaze3d.vertex.BufferBuilder buffer = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(
                com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        for (Crack crack : CRACKS) {
            final double x = crack.at.x - cam.x, z = crack.at.z - cam.z, flat = Math.max(1, Math.sqrt(x * x + z * z));
            // assez bas pour etre vu en regardant devant soi, l'eclair passant au travers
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

    /** La fissure a cet age (ticks) : elle jaillit en deux ticks, brille avec l'eclair, puis s'efface ; aucun morceau ne tombe. */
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
        // annonce discrete du changement de phase, avec un son grave
        final boolean lit = RiftPulse.lit(mc.level);
        if (lastLit != null && lastLit != lit && !PulseCalm.isInside()) {
            mc.player.displayClientMessage(Component.translatable(lit ? "message.therift.dark_ends" : "message.therift.dark_begins"), true);
            mc.player.playSound(lit ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, 0.6f, 0.5f);
        }
        lastLit = lit;
        WellWind.tick(mc);
        CarriedEmber.tick(mc);
        // une seconde pour passer de l'air libre au souterrain, et l'inverse
        final int sky = mc.level.getBrightness(LightLayer.SKY, mc.gameRenderer.getMainCamera().getBlockPosition());
        openBefore = open;
        open = Mth.approach(open, Mth.clamp(sky / 8f, 0f, 1f), 0.05f);
        final net.minecraft.core.BlockPos eyes = mc.gameRenderer.getMainCamera().getBlockPosition();
        final boolean covered = PulseCalm.isInside()
                && mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, eyes.getX(), eyes.getZ()) > eyes.getY() + 1;
        roofBefore = roof;
        roof = Mth.approach(roof, covered ? 1f : 0f, 0.05f);
        final float storm = felt(mc.level, 0f);
        if (storm <= 0f) {
            return;
        }
        final Vec3 eye = mc.player.getEyePosition();
        final RandomSource random = mc.level.getRandom();
        final int count = Math.round(14 * storm);
        for (int i = 0; i < count; i++) {
            final double x = eye.x + (random.nextDouble() - 0.5) * 32, y = eye.y + (random.nextDouble() - 0.4) * 16;
            final double z = eye.z + (random.nextDouble() - 0.5) * 32;
            // vent : derive commune vers l'est, rafales verticales
            final double vx = 0.25 + random.nextDouble() * 0.2, vy = (random.nextDouble() - 0.5) * 0.08, vz = 0.06;
            mc.level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.WHITE_ASH, x, y, z, vx, vy, vz);
        }
        LoopSounds.keep("rift_storm_wind", SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, null, 0.35f * storm, 0.55f);
    }
}

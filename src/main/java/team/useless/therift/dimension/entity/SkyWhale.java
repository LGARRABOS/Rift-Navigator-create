package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.dimension.world.RiftWorld;
import team.useless.therift.dimension.world.RiftWorldData;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Sky whale: rare, enormous and harmless. At most one per zone of {@link #ZONE} blocks, a zone it does not leave ({@link
 * RiftWorldData#whales}, kept up to date even when it is unloaded). It passes through everything without pushing, hurting
 * or breaking anything, and goes over the relief.
 */
public class SkyWhale extends SkyCreature {
    public static final int ZONE = 512;
    private static final int MARGIN = 48;
    private static final int CHECK = 100;
    /** Zone freed after five minutes without news of its whale. */
    private static final int PATIENCE = 6000;
    /** Not two whales in sight in the same place. */
    private static final double APART = 192;
    /** Time of the next visit, per player. */
    private static final Map<UUID, Long> NEXT = new HashMap<>();

    /** A newcomer joins, a little faster, the player who brought it; a minute and a half at most. */
    private static final int VISIT = 1800;
    @Nullable
    private UUID visited;

    public SkyWhale(EntityType<? extends SkyWhale> type, Level level) {
        super(type, level, 0.7f, 0.03);
        noPhysics = true;
        setPersistenceRequired();
    }

    static long zone(double x, double z) {
        return ChunkPos.asLong(Math.floorDiv(Mth.floor(x), ZONE), Math.floorDiv(Mth.floor(z), ZONE));
    }

    static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !RiftWorld.isRift(level) || level.getGameTime() % CHECK != 0
                || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        final double minutes = DimensionConfig.WHALE_MINUTES.get();
        if (minutes <= 0) {
            return;
        }
        final long now = level.getGameTime();
        final double average = minutes * 1200;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            final Long due = NEXT.get(player.getUUID());
            // first time, or time from another world
            if (due == null || due - now > average * 1.5 || now - due > 24000) {
                NEXT.put(player.getUUID(), now + (long) (average * (0.6 + 0.6 * level.random.nextDouble())));
            } else if (now >= due && attempt(level, player)) {
                NEXT.put(player.getUUID(), now + (long) (average * (0.5 + level.random.nextDouble())));
            }
        }
    }

    /**
     * Brings in a whale from as far as the simulation distance allows: in front of or beside the player if that is far
     * enough, otherwise behind, so that it is not seen popping up. It then passes near the player.
     */
    public static boolean attempt(ServerLevel level, ServerPlayer player) {
        final Vec3 near = player.position();
        final RiftWorldData data = RiftWorldData.get(level);
        if (!level.getEntities(RiftCreatures.SKY_WHALE.get(), AABB.ofSize(near, APART * 2, 512, APART * 2), Entity::isAlive).isEmpty()) {
            return false;
        }
        final double far = Mth.clamp(level.getServer().getPlayerList().getSimulationDistance() * 16 - 24, 40, 144);
        for (int i = 0; i < 12; i++) {
            final double distance = far * (1 - i * 0.04);
            final double side = (level.random.nextDouble() - 0.5) * (distance >= 100 ? 200 : 120);
            final double angle = (player.getYRot() + (distance >= 100 ? 90 : 270) + side) * Mth.DEG_TO_RAD;
            final double x = near.x + Math.cos(angle) * distance, z = near.z + Math.sin(angle) * distance;
            if (!level.isPositionEntityTicking(BlockPos.containing(x, near.y, z)) || data.whaleIn(zone(x, z), level.getGameTime(), PATIENCE)) {
                continue;
            }
            final SkyWhale whale = RiftCreatures.SKY_WHALE.get().create(level);
            if (whale == null) {
                return false;
            }
            whale.moveTo(x, whale.altitude(x, z, x, z), z, (float) (angle * Mth.RAD_TO_DEG) + 90f, 0f);
            whale.visited = player.getUUID();
            return level.addFreshEntity(whale);
        }
        return false;
    }

    private double altitude(double fromX, double fromZ, double toX, double toZ) {
        int top = level().getMinBuildHeight();
        for (int i = 0; i <= 10; i++) {
            final int x = Mth.floor(Mth.lerp(i / 10.0, fromX, toX)), z = Mth.floor(Mth.lerp(i / 10.0, fromZ, toZ));
            if (level().hasChunk(x >> 4, z >> 4)) {
                top = Math.max(top, level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z));
            }
        }
        return Mth.clamp(Math.max(top + 14.0, 130 + random.nextDouble() * 40), 60, level().getMaxBuildHeight() - 20);
    }

    @Override
    protected Vec3 nextTarget() {
        final Vec3 home = home();
        final double x0 = Math.floor(home.x / ZONE) * ZONE, z0 = Math.floor(home.z / ZONE) * ZONE;
        for (int i = 0; i < 10; i++) {
            final double angle = (getYRot() + 90 + (random.nextDouble() - 0.5) * (40 + 32 * i)) * Mth.DEG_TO_RAD;
            final double x = getX() + Math.cos(angle) * 80, z = getZ() + Math.sin(angle) * 80;
            if (x > x0 + MARGIN && x < x0 + ZONE - MARGIN && z > z0 + MARGIN && z < z0 + ZONE - MARGIN
                    && active(x, z)) {
                return new Vec3(x, altitude(getX(), getZ(), x, z), z);
            }
        }
        // at the edge of what the game simulates: turn back towards the player, without leaving its zone; otherwise it
        // would stay frozen there
        final Player player = level().getNearestPlayer(this, 256);
        if (player == null) {
            return null;
        }
        final double x = Mth.clamp(player.getX(), x0 + MARGIN, x0 + ZONE - MARGIN);
        final double z = Mth.clamp(player.getZ(), z0 + MARGIN, z0 + ZONE - MARGIN);
        return active(x, z) ? new Vec3(x, altitude(getX(), getZ(), x, z), z) : null;
    }

    private boolean active(double x, double z) {
        return level() instanceof ServerLevel level && level.isPositionEntityTicking(BlockPos.containing(x, getY(), z));
    }

    @Override
    protected int restTicks() {
        return 1;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (visited == null || tickCount % 20 != 0) {
            return;
        }
        final Player player = level().getPlayerByUUID(visited);
        if (player == null || tickCount > VISIT || player.position().subtract(position()).horizontalDistanceSqr() < 24 * 24) {
            visited = null;
            return;
        }
        moveControl.setWantedPosition(player.getX(), altitude(getX(), getZ(), player.getX(), player.getZ()), player.getZ(), 2.0);
    }

    @Override
    public void tick() {
        noPhysics = true;
        super.tick();
        if (level() instanceof ServerLevel level && RiftWorld.isRift(level) && tickCount % 100 == 1) {
            final Vec3 home = home();
            if (!RiftWorldData.get(level).whaleSeen(zone(home.x, home.z), getUUID(), level.getGameTime())
                    && level.getNearestPlayer(this, 160) == null) {
                discard(); // another one took the zone while it was unloaded
            }
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (reason.shouldDestroy() && level() instanceof ServerLevel level && RiftWorld.isRift(level)) {
            final Vec3 home = home();
            RiftWorldData.get(level).whaleGone(zone(home.x, home.z), getUUID());
        }
        super.remove(reason);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    protected void pushEntities() {
    }

    /** Head, tail and fins stick out of the collision box: without this it disappears at the edge of the screen. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4);
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundContent.SKY_WHALE.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.SKY_WHALE.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.SKY_WHALE.death().get();
    }

    @Override
    protected float getSoundVolume() {
        return 5f;
    }

    @Override
    public float getVoicePitch() {
        return 0.5f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }
}

package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.world.RiftWorld;
import fr.luc.therift.dimension.world.RiftWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Baleine des nues : rare, enorme et inoffensive. Une au plus par zone de {@link #ZONE} blocs, zone qu'elle ne quitte pas
 * ({@link RiftWorldData#whales}, tenu a jour aussi quand elle est dechargee). Elle traverse tout sans rien pousser, blesser
 * ni casser, et passe au-dessus du relief.
 */
public class SkyWhale extends SkyCreature {
    public static final int ZONE = 512;
    private static final int MARGIN = 48;
    private static final int CHECK = 600;
    /** Une chance sur ce nombre par joueur et par controle : vingt minutes en moyenne. */
    private static final int RARITY = 40;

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
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && level.random.nextInt(RARITY) == 0) {
                attempt(level, player.position());
            }
        }
    }

    /** Fait venir une baleine a une centaine de blocs, si sa zone n'en a pas deja une. */
    public static boolean attempt(ServerLevel level, Vec3 near) {
        final double angle = level.random.nextDouble() * Math.PI * 2;
        final double x = near.x + Math.cos(angle) * 96, z = near.z + Math.sin(angle) * 96;
        final BlockPos at = BlockPos.containing(x, near.y, z);
        if (!level.isPositionEntityTicking(at) || RiftWorldData.get(level).whales().containsKey(zone(x, z))) {
            return false;
        }
        final SkyWhale whale = RiftCreatures.SKY_WHALE.get().create(level);
        if (whale == null) {
            return false;
        }
        whale.moveTo(x, whale.altitude(x, z, x, z), z, level.random.nextFloat() * 360f, 0f);
        return level.addFreshEntity(whale);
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
                    && level().hasChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4)) {
                return new Vec3(x, altitude(getX(), getZ(), x, z), z);
            }
        }
        return new Vec3(x0 + ZONE / 2.0, altitude(getX(), getZ(), x0 + ZONE / 2.0, z0 + ZONE / 2.0), z0 + ZONE / 2.0);
    }

    @Override
    protected int restTicks() {
        return 1;
    }

    @Override
    public void tick() {
        noPhysics = true;
        super.tick();
        if (level() instanceof ServerLevel level && RiftWorld.isRift(level) && tickCount % 100 == 1) {
            final Vec3 home = home();
            final var whales = RiftWorldData.get(level).whales();
            final var known = whales.putIfAbsent(zone(home.x, home.z), getUUID());
            if (known == null) {
                RiftWorldData.get(level).setDirty();
            }
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (reason.shouldDestroy() && level() instanceof ServerLevel level && RiftWorld.isRift(level)) {
            final Vec3 home = home();
            if (RiftWorldData.get(level).whales().remove(zone(home.x, home.z), getUUID())) {
                RiftWorldData.get(level).setDirty();
            }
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

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CONDUIT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ELDER_GUARDIAN_HURT_LAND;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ELDER_GUARDIAN_DEATH_LAND;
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

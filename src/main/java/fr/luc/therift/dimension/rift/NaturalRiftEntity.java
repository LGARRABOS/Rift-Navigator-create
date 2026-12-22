package fr.luc.therift.dimension.rift;

import fr.luc.therift.dimension.client.LoopSounds;
import fr.luc.therift.dimension.content.SoundContent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Faille verticale qui mene a pied dans The Rift ({@link RiftTravel#enter}) : faille naturelle, qui attire les joueurs
 * proches, ou faille de detresse ouverte par la balise (sans attraction). Elle se forme en 4 s, ne touche ni les blocs ni
 * les autres entites, et n'est pas sauvegardee : une faille ouverte disparait au redemarrage.
 */
public class NaturalRiftEntity extends Entity implements RiftView {
    public static final float WIDTH = 2.5f;
    public static final float HEIGHT = 4.0f;
    /** Formation (et duree minimale avant de pouvoir y entrer), puis fermeture, en ticks. */
    public static final int FORMING_TICKS = 80;
    public static final int CLOSING_TICKS = 20;
    private static final int COLOR = 0xB44CFF;
    /** Attraction par tick au bord du rayon et au centre : au centre, seul un joueur qui court s'echappe. */
    private static final double PULL_EDGE = 0.012;
    private static final double PULL_CENTER = 0.095;

    private static final EntityDataAccessor<Boolean> CLOSING =
            SynchedEntityData.defineId(NaturalRiftEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PULL_RADIUS =
            SynchedEntityData.defineId(NaturalRiftEntity.class, EntityDataSerializers.INT);

    /** Heure du monde de la fermeture (compte meme quand le monde ne tourne plus faute de joueur). */
    private long closesAt = Long.MAX_VALUE;
    /** Tick local (serveur ou client) du debut de la fermeture, -1 avant. */
    private int closedAt = -1;

    public NaturalRiftEntity(EntityType<? extends NaturalRiftEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** @param floor milieu du bas de la faille ; elle regarde dans la direction {@code yaw} */
    public static NaturalRiftEntity open(ServerLevel level, Vec3 floor, float yaw, int lifetimeTicks, int pullRadius) {
        final NaturalRiftEntity rift = new NaturalRiftEntity(RiftTravel.NATURAL_RIFT.get(), level);
        rift.setPos(floor.x, floor.y + HEIGHT / 2, floor.z);
        rift.setYRot(yaw);
        rift.closesAt = level.getGameTime() + lifetimeTicks;
        rift.entityData.set(PULL_RADIUS, pullRadius);
        level.addFreshEntity(rift);
        level.playSound(null, rift.getX(), rift.getY(), rift.getZ(), SoundContent.RIFT_WARNING.get(), SoundSource.AMBIENT, 4.0f, 0.8f);
        level.playSound(null, rift.getX(), rift.getY(), rift.getZ(), SoundContent.RIFT_OPEN.get(), SoundSource.AMBIENT, 4.0f, 1.1f);
        return rift;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CLOSING, false);
        builder.define(PULL_RADIUS, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (entityData.get(CLOSING) && closedAt < 0) {
            closedAt = tickCount;
        }
        if (level().isClientSide) {
            RiftEffects.clientTick(this);
            if (closedAt < 0) {
                LoopSounds.keep(this, SoundContent.RIFT_AMBIENT.get(), SoundSource.AMBIENT, position(), 1.6f, 1.15f);
                pullLocalPlayer();
            }
            return;
        }
        if (closedAt >= 0) {
            if (tickCount - closedAt >= CLOSING_TICKS) {
                discard();
            }
            return;
        }
        if (level().getGameTime() >= closesAt) {
            close();
            return;
        }
        final ServerLevel level = (ServerLevel) level();
        if (tickCount % 100 == 20 && level.hasNearbyAlivePlayer(getX(), getY(), getZ(), 32)) {
            RiftTravel.preloadLanding(level.getServer());
        }
        for (Player player : level.players().toArray(Player[]::new)) {
            if (!(player instanceof ServerPlayer traveller) || !player.isAlive() || player.isSpectator()
                    || !player.getBoundingBox().intersects(box().inflate(0.5))) {
                continue;
            }
            if (RiftTravel.justTravelled(traveller)) {
                RiftTravel.keepAway(traveller);
            } else if (tickCount >= FORMING_TICKS && touches(player)) {
                RiftTravel.enter(traveller);
            }
        }
    }

    /** Le joueur touche-t-il le plan de la faille, dans son ouverture ? */
    private boolean touches(Player player) {
        final Vec3 n = normal();
        final Vec3 d = player.getBoundingBox().getCenter().subtract(position());
        final double across = d.dot(RiftShape.axes(n)[0]);
        return Math.abs(d.dot(n)) < 0.55 && Math.abs(across) < WIDTH / 2 && Math.abs(d.y) < HEIGHT / 2 + 0.5;
    }

    /**
     * Attraction, calculee par le client du joueur (c'est lui qui decide de son mouvement) : faible au bord, forte au
     * centre, reduite en l'air et dans l'eau ou le frottement est faible. Rien en creatif, spectateur ou sur une monture.
     */
    private void pullLocalPlayer() {
        final int radius = entityData.get(PULL_RADIUS);
        if (radius <= 0 || tickCount < FORMING_TICKS) {
            return;
        }
        for (Player player : level().players()) {
            if (!player.isLocalPlayer() || player.isCreative() || player.isSpectator() || player.isPassenger()) {
                continue;
            }
            final Vec3 to = position().subtract(player.getX(), getY(), player.getZ());
            final double distance = to.length();
            if (distance > radius || distance < 0.05 || Math.abs(player.getY() - getY()) > radius) {
                continue;
            }
            final double near = 1.0 - distance / radius;
            double pull = PULL_EDGE + (PULL_CENTER - PULL_EDGE) * near * near;
            pull *= player.isInWater() ? 0.4 : player.onGround() ? 1.0 : 0.2;
            player.setDeltaMovement(player.getDeltaMovement().add(to.scale(pull / distance)));
        }
    }

    public void close() {
        if (closedAt < 0) {
            closedAt = tickCount;
            entityData.set(CLOSING, true);
            level().playSound(null, getX(), getY(), getZ(), SoundContent.RIFT_CLOSE.get(), SoundSource.AMBIENT, 2.0f, 1.1f);
        }
    }

    public boolean isOpen() {
        return isAlive() && closedAt < 0;
    }

    private AABB box() {
        final Vec3 side = RiftShape.axes(normal())[0].scale(WIDTH / 2);
        final double ex = Math.abs(side.x) + 0.3, ez = Math.abs(side.z) + 0.3;
        return new AABB(getX() - ex, getY() - HEIGHT / 2, getZ() - ez, getX() + ex, getY() + HEIGHT / 2, getZ() + ez);
    }

    // --- forme -----------------------------------------------------------------------------------------------------

    @Override
    public float riftWidth() {
        return WIDTH;
    }

    @Override
    public float riftHeight() {
        return HEIGHT;
    }

    @Override
    public int color() {
        return COLOR;
    }

    @Override
    public Vec3 normal() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    @Override
    public float openness(float partialTick) {
        final float age = tickCount + partialTick;
        final float open = Math.min(1f, age / FORMING_TICKS);
        return closedAt < 0 ? open : Math.min(open, Math.max(0f, 1f - (age - closedAt) / CLOSING_TICKS));
    }

    @Override
    public float pixelSize() {
        return 0.16f;
    }

    @Override
    public float streakSpan() {
        return 10f;
    }

    // --- entite sans corps, jamais sauvegardee ------------------------------------------------------------------------

    @Override
    public AABB getBoundingBoxForCulling() {
        return box().inflate(12.0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 192.0 * 192.0;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}

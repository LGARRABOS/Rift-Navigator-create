package fr.luc.therift.navigation.rift;

import fr.luc.therift.dimension.rift.RiftView;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import fr.luc.therift.navigation.jump.JumpService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Faille : une dechirure lumineuse plane, de face selon {@link #normal()}.
 * <ul>
 *     <li>Faille de depart : ouverte devant l'emetteur a la fin de la charge. Le vaisseau doit la traverser
 *     avant qu'elle se referme ; des qu'il touche son plan, il saute (voir {@link RiftCrossing}).</li>
 *     <li>Faille d'arrivee : ouverte au-dessus de l'ancre, le vaisseau en ressort ; elle se referme seule.</li>
 * </ul>
 * Purement visuelle cote client (pas de collision). Non sauvegardee : une faille ouverte disparait au redemarrage.
 */
public class RiftEntity extends Entity implements RiftView {

    /** Duree de l'animation de fermeture (et d'ouverture d'une faille d'arrivee), en ticks. */
    public static final int ANIM_TICKS = 20;
    /**
     * Duree de la formation d'une faille de depart : fissure qui s'allonge au bout du rayon, contour qui s'ecarte,
     * puis interieur qui se remplit. Elle ne peut etre traversee qu'une fois formee.
     */
    public static final int FORMING_TICKS = 80;
    /** Duree de vie d'une faille d'arrivee, fermeture comprise. */
    public static final int ARRIVAL_TICKS = 80;

    private static final EntityDataAccessor<Float> WIDTH = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> NORMAL = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.VECTOR3);
    /** Tick de debut de fermeture, ou -1 tant qu'elle est ouverte. */
    private static final EntityDataAccessor<Integer> CLOSING_AT = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.INT);
    /** Fissure d'annonce (alerte d'arrivee) : avancement de la charge, ou -1 pour une vraie faille. */
    private static final EntityDataAccessor<Float> PREVIEW = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.FLOAT);
    /** Duree de l'ouverture, en ticks. */
    private static final EntityDataAccessor<Integer> OPEN_ANIM = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.INT);

    /**
     * Derive (failles du sous-espace) : point vise et vitesse en blocs par tick. Le client et le serveur deplacent la
     * faille de la meme facon, le mouvement reste fluide malgre les mises a jour espacees.
     */
    private static final EntityDataAccessor<Vector3f> DRIFT_TO = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DRIFT_SPEED = SynchedEntityData.defineId(RiftEntity.class, EntityDataSerializers.FLOAT);

    /** Failles de depart ouvertes, par vaisseau (cote serveur). */
    private static final Map<UUID, RiftEntity> DEPARTURES = new HashMap<>();

    private boolean departure;
    @Nullable
    private UUID shipId;
    @Nullable
    private UUID anchorId;
    private int openTicks = ARRIVAL_TICKS - ANIM_TICKS;
    private boolean crossed;
    /** Cote serveur : dernier rafraichissement d'une fissure d'annonce. */
    private int lastPreview;
    /** Cote client : avancement affiche de la fissure d'annonce, lisse. */
    private float shownPreview;

    public RiftEntity(EntityType<? extends RiftEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** Prepare une faille (a ajouter ensuite au monde). */
    public void setup(Vec3 center, Vec3 normal, float width, float height, int color) {
        setPos(center);
        final Vec3 n = normal.normalize();
        entityData.set(NORMAL, new Vector3f((float) n.x, (float) n.y, (float) n.z));
        entityData.set(WIDTH, width);
        entityData.set(HEIGHT, height);
        entityData.set(COLOR, color);
    }

    /** Fissure d'annonce de l'alerte d'arrivee ; se referme seule sans nouvelle depuis 2,5 s. */
    public void setPreview(float progress) {
        entityData.set(PREVIEW, Math.max(0f, Math.min(1f, progress)));
        lastPreview = tickCount;
    }

    public boolean isPreview() {
        return entityData.get(PREVIEW) >= 0;
    }

    private int hold;

    public void setDeparture(UUID shipId, UUID anchorId, int openTicks) {
        this.departure = true;
        this.shipId = shipId;
        this.anchorId = anchorId;
        this.openTicks = openTicks;
        entityData.set(OPEN_ANIM, FORMING_TICKS);
    }

    /** Duree d'ouverture avant la fermeture (ticks), pour une faille qui n'est pas de depart. */
    public void setLifetime(int ticks) {
        this.openTicks = ticks;
    }

    /** Fait glisser la faille vers {@code target} a {@code speed} blocs par tick ; elle s'y arrete. */
    public void drift(Vec3 target, double speed) {
        entityData.set(DRIFT_TO, new Vector3f((float) target.x, (float) target.y, (float) target.z));
        entityData.set(DRIFT_SPEED, (float) speed);
    }

    private void applyDrift() {
        final float speed = entityData.get(DRIFT_SPEED);
        if (speed <= 0f) {
            return;
        }
        final Vector3f to = entityData.get(DRIFT_TO);
        final Vec3 delta = new Vec3(to.x - getX(), to.y - getY(), to.z - getZ());
        final double length = delta.length();
        if (length < 1.0e-3) {
            return;
        }
        final Vec3 step = length <= speed ? delta : delta.scale(speed / length);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
    }

    /** La faille de depart ouverte pour ce vaisseau, ou null. */
    @Nullable
    public static RiftEntity departureOf(UUID shipId) {
        final RiftEntity rift = DEPARTURES.get(shipId);
        if (rift != null && rift.isRemoved()) {
            DEPARTURES.remove(shipId);
            return null;
        }
        return rift;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WIDTH, 8f);
        builder.define(HEIGHT, 12f);
        builder.define(COLOR, 0xB44CFF);
        builder.define(NORMAL, new Vector3f(0, 0, 1));
        builder.define(CLOSING_AT, -1);
        builder.define(OPEN_ANIM, ANIM_TICKS);
        builder.define(PREVIEW, -1f);
        builder.define(DRIFT_TO, new Vector3f());
        builder.define(DRIFT_SPEED, 0f);
    }

    public float riftWidth() {
        return entityData.get(WIDTH);
    }

    public float riftHeight() {
        return entityData.get(HEIGHT);
    }

    public int color() {
        return entityData.get(COLOR);
    }

    public Vec3 normal() {
        final Vector3f n = entityData.get(NORMAL);
        return new Vec3(n.x, n.y, n.z);
    }

    public boolean isDeparture() {
        return departure;
    }

    @Nullable
    public UUID shipId() {
        return shipId;
    }

    @Nullable
    public UUID anchorId() {
        return anchorId;
    }

    /** Ouverture visible, de 0 (fermee) a 1 (grande ouverte). */
    public float openness(float partialTick) {
        final float age = tickCount + partialTick;
        final int closingAt = entityData.get(CLOSING_AT);
        float open = isPreview()
                ? CRACK_END * (0.15f + 0.85f * shownPreview) * Math.min(1f, age / ANIM_TICKS)
                : Math.min(1f, age / entityData.get(OPEN_ANIM));
        if (closingAt >= 0) {
            open = Math.min(open, Math.max(0f, 1f - (age - closingAt) / ANIM_TICKS));
        }
        return open;
    }

    @Override
    public float closing(float partialTick) {
        final int closingAt = entityData.get(CLOSING_AT);
        return isPreview() || closingAt < entityData.get(OPEN_ANIM) ? 0f
                : Math.max(0f, Math.min(1f, (tickCount + partialTick - closingAt) / ANIM_TICKS));
    }

    /**
     * Vrai quand la faille peut etre traversee : a mi-formation, quand son contour s'est ecarte (et tant qu'elle ne
     * se referme pas). Un vaisseau qui la traverse avant ne saute pas : il doit faire demi-tour.
     */
    public boolean isCrossable() {
        return tickCount >= crossableAt() && !isClosing();
    }

    /** Cinematique : pas traversable avant ce tick, et ouverte d'autant plus longtemps. */
    void holdUntil(int tick) {
        openTicks += Math.max(0, tick - crossableAt());
        hold = tick;
    }

    /** Le vaisseau est deja dans la faille formee : ne plus le faire attendre, il la depasserait. */
    void release() {
        if (hold > tickCount && tickCount >= entityData.get(OPEN_ANIM) / 2) {
            hold = tickCount;
        }
    }

    /** Tick a partir duquel la faille peut etre traversee. */
    public int crossableAt() {
        return Math.max(entityData.get(OPEN_ANIM) / 2, hold);
    }

    public boolean isClosing() {
        return entityData.get(CLOSING_AT) >= 0;
    }

    public void close() {
        if (!isClosing()) {
            entityData.set(CLOSING_AT, tickCount);
            if (!level().isClientSide) {
                level().playSound(null, getX(), getY(), getZ(),
                        fr.luc.therift.navigation.content.RiftSounds.RIFT_CLOSE.get(),
                        net.minecraft.sounds.SoundSource.BLOCKS, isPreview() ? 1.5f : 3.0f, 1.0f);
            }
        }
        if (shipId != null && DEPARTURES.get(shipId) == this) {
            DEPARTURES.remove(shipId);
        }
    }

    /** Marque la faille comme traversee : le saut est en cours, elle ne declenche plus rien. */
    public boolean markCrossed() {
        if (crossed) {
            return false;
        }
        crossed = true;
        return true;
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide && departure && shipId != null) {
            final RiftEntity previous = DEPARTURES.put(shipId, this);
            if (previous != null && previous != this) {
                previous.close();
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        applyDrift();
        if (level().isClientSide) {
            if (isPreview()) {
                shownPreview += (entityData.get(PREVIEW) - shownPreview) * 0.08f;
            }
            if (!isPreview() && !isClosing()) {
                // La faille ouverte gronde : on ne s'en approche pas par erreur. Portee : 16 x volume blocs.
                fr.luc.therift.navigation.client.ClientHooks.loop(this,
                        fr.luc.therift.navigation.content.RiftSounds.RIFT_AMBIENT.get(), position(), 3.0f, 1.0f);
            }
            return;
        }
        final int closingAt = entityData.get(CLOSING_AT);
        if (closingAt >= 0) {
            if (tickCount - closingAt >= ANIM_TICKS) {
                discard();
            }
            return;
        }
        if (isPreview()) {
            if (tickCount - lastPreview > 50) {
                close();
            }
            return;
        }
        if (tickCount >= openTicks) {
            if (departure && !crossed) {
                RiftCrossing.expired((ServerLevel) level(), this);
            }
            close();
            return;
        }
        if (departure && !crossed) {
            RiftCrossing.tick((ServerLevel) level(), this);
        }
    }

    /** Ticks restants avant la fermeture. */
    public int ticksLeft() {
        return Math.max(0, openTicks - tickCount);
    }

    /** Boite qui contient la faille (pour l'affichage et la detection). */
    public AABB riftBox() {
        final Vec3 n = normal();
        final Vec3[] axes = axes(n);
        final double hw = riftWidth() / 2.0;
        final double hh = riftHeight() / 2.0;
        final double ex = Math.abs(axes[0].x) * hw + Math.abs(axes[1].x) * hh + Math.abs(n.x) * 0.5;
        final double ey = Math.abs(axes[0].y) * hw + Math.abs(axes[1].y) * hh + Math.abs(n.y) * 0.5;
        final double ez = Math.abs(axes[0].z) * hw + Math.abs(axes[1].z) * hh + Math.abs(n.z) * 0.5;
        return new AABB(getX() - ex, getY() - ey, getZ() - ez, getX() + ex, getY() + ey, getZ() + ez);
    }

    /** Axes du plan de la faille, voir {@link fr.luc.therift.dimension.rift.RiftShape#axes}. */
    public static Vec3[] axes(Vec3 normal) {
        return fr.luc.therift.dimension.rift.RiftShape.axes(normal);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // Vitre brisee, eclats et poussieres depassent tout autour de la faille.
        return riftBox().inflate(Math.max(riftWidth(), riftHeight() * 0.5));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 512.0 * 512.0;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public void remove(RemovalReason reason) {
        if (shipId != null && DEPARTURES.get(shipId) == this) {
            DEPARTURES.remove(shipId);
        }
        super.remove(reason);
    }

    /** Vaisseau Sable concerne, s'il est encore dans ce monde. */
    @Nullable
    ServerSubLevel ship() {
        return shipId == null ? null : JumpService.findShip((ServerLevel) level(), shipId);
    }
}

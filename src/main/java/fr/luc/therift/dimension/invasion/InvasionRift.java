package fr.luc.therift.dimension.invasion;

import fr.luc.therift.dimension.client.LoopSounds;
import fr.luc.therift.dimension.content.InvasionContent;
import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Breche d'ou sortent les envahisseurs, posee au sol. Elle perce la terre, fermee comme un bourgeon, s'ouvre a chaque vague, crache les monstres un par
 * un depuis le fond de son couloir, puis se referme en attendant la suivante. {@link Invasion} la mene ; non sauvegardee.
 */
public class InvasionRift extends Entity {
    /** Durees des clips du modele, en ticks. */
    public static final int RISING = 60, OPENING = 32, SHUTTING = 24, SINKING = 28;
    /** Entre le gonflement et la sortie d'un monstre. */
    static final int SWELL = 8;
    private static final int EMERGING = 16;

    public enum State { BUD, OPEN, GONE }

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(InvasionRift.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(InvasionRift.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SPITS = SynchedEntityData.defineId(InvasionRift.class, EntityDataSerializers.INT);

    private int changedAt = -1000, spatAt = -1000;
    private boolean opened, opening;
    /** Monstres encore dans le couloir : temps qui leur reste pour en sortir. */
    private final Map<Mob, Integer> emerging = new HashMap<>();

    public InvasionRift(EntityType<? extends InvasionRift> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static InvasionRift crack(ServerLevel level, Vec3 floor, Vec3 towards, Attacker kind) {
        final InvasionRift rift = new InvasionRift(InvasionContent.RIFT.get(), level);
        rift.setPos(floor);
        rift.setYRot((float) (Mth.atan2(towards.z - floor.z, towards.x - floor.x) * Mth.RAD_TO_DEG) - 90);
        rift.entityData.set(KIND, kind.ordinal());
        level.addFreshEntity(rift);
        level.playSound(null, rift, SoundContent.RIFT_WARNING.get(), SoundSource.HOSTILE, 4, 0.7f);
        return rift;
    }

    /** S'ouvre, des qu'elle a fini de sortir du sol. */
    void open() {
        opening = true;
    }

    /** Se referme jusqu'a la prochaine vague. */
    void rest() {
        opening = false;
        if (state() == State.OPEN && emerging.isEmpty()) {
            set(State.BUD);
            level().playSound(null, this, SoundContent.RIFT_CLOSE.get(), SoundSource.HOSTILE, 2.5f, 1.15f);
        }
    }

    void close() {
        opening = false;
        if (state() != State.GONE) {
            set(State.GONE);
            level().playSound(null, this, SoundContent.RIFT_CLOSE.get(), SoundSource.HOSTILE, 3, 0.9f);
        }
    }

    /** Grande ouverte : un monstre peut sortir. */
    boolean ready() {
        return state() == State.OPEN && since(0) >= OPENING - 8;
    }

    /** Elle se gonfle : quelque chose arrive. */
    void swell() {
        entityData.set(SPITS, entityData.get(SPITS) + 1);
        level().playSound(null, this, kind().voice(), SoundSource.HOSTILE, 2, 0.5f);
    }

    /** Place au fond du couloir ou ce monstre apparait ; devant la gueule si un mur est derriere elle. */
    Vec3 birth(Mob mob) {
        final Vec3 deep = position().subtract(facing().scale(1.3)).add(0, 0.1, 0);
        return level().noCollision(mob, mob.getType().getDimensions().makeBoundingBox(deep)) ? deep : mouth();
    }

    /** Il vient d'apparaitre au fond : elle le pousse dehors. */
    void emerge(Mob mob) {
        emerging.put(mob, EMERGING);
    }

    /** Devant elle, au sol. */
    public Vec3 mouth() {
        return position().add(facing().scale(1.2));
    }

    public Vec3 facing() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    public State state() {
        return State.values()[entityData.get(STATE)];
    }

    public Attacker kind() {
        return Attacker.values()[entityData.get(KIND)];
    }

    /** Ticks depuis le dernier changement d'etat, ou depuis le dernier monstre. */
    public float since(float partial) {
        return tickCount - changedAt + partial;
    }

    public float sinceSpit(float partial) {
        return tickCount - spatAt + partial;
    }

    public boolean wasOpen() {
        return opened;
    }

    private void set(State state) {
        entityData.set(STATE, state.ordinal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STATE, 0);
        builder.define(KIND, 0);
        builder.define(SPITS, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        // recu avec l'entite : elle est deja dans cet etat depuis un moment
        final boolean fresh = tickCount > 1;
        if (STATE.equals(key)) {
            changedAt = fresh ? tickCount : -1000;
            opened |= state() == State.OPEN;
        } else if (SPITS.equals(key) && fresh) {
            spatAt = tickCount;
        }
    }

    @Override
    public void tick() {
        super.tick();
        final State state = state();
        if (level().isClientSide) {
            alive(state);
            return;
        }
        if (state == State.BUD && !opened && tickCount < RISING && tickCount % 9 == 1) {
            level().playSound(null, this, kind().voice(), SoundSource.HOSTILE, 2.5f, 0.45f + 0.004f * tickCount);
        }
        if (opening && state == State.BUD && (opened ? since(0) >= SHUTTING : tickCount >= RISING - 10)) {
            set(State.OPEN);
            level().playSound(null, this, SoundContent.RIFT_OPEN.get(), SoundSource.HOSTILE, 4, 0.8f);
            level().playSound(null, this, kind().voice(), SoundSource.HOSTILE, 4, 0.6f);
        }
        push();
        if (state == State.GONE && since(0) >= SINKING + (opened ? SHUTTING : 0) || state != State.GONE && !Invasion.owns(this)) {
            discard();
        }
    }

    private void push() {
        final Vec3 way = facing(), edge = mouth();
        for (Iterator<Map.Entry<Mob, Integer>> all = emerging.entrySet().iterator(); all.hasNext(); ) {
            final Map.Entry<Mob, Integer> one = all.next();
            final Mob mob = one.getKey();
            if (!mob.isAlive() || one.getValue() <= 0 || mob.position().subtract(edge).dot(way) > 0.8) {
                all.remove();
                continue;
            }
            one.setValue(one.getValue() - 1);
            mob.setYRot(getYRot());
            mob.setYBodyRot(getYRot());
            mob.setDeltaMovement(way.x * 0.32, Math.max(mob.getDeltaMovement().y, one.getValue() == EMERGING - 1 ? 0.18 : -0.1), way.z * 0.32);
        }
    }

    // --- chez le client : terre qui saute, lueurs qui s'echappent ----------------------------------------------------------

    private void alive(State state) {
        if (state != State.GONE) {
            LoopSounds.keep(this, SoundContent.RIFT_AMBIENT.get(), SoundSource.HOSTILE, position(), state == State.BUD ? 0.8f : 1.6f, state == State.BUD ? 1.3f : 0.85f);
        }
        final float since = since(0);
        if (!opened && tickCount < RISING) {
            earth(tickCount == 2 ? 40 : tickCount < 40 ? 7 : 2, 0.12);
        } else if (state == State.OPEN && since < 14) {
            earth(since < 2 ? 50 : 6, 0.22);
        } else if (state == State.GONE && since > (opened ? SHUTTING : 0)) {
            earth(4, 0.06);
        }
        final Vec3 way = facing(), heart = position().add(0, 2.3, 0);
        if (state == State.OPEN && random.nextInt(2) == 0) {
            glow(heart, way, 1, 0.07);
        }
        if (sinceSpit(0) == SWELL) {
            glow(heart, way, 26, 0.3);
            for (int i = 0; i < 12; i++) {
                level().addParticle(ParticleContent.RIFT_DUST_PUFF.get(), heart.x + way.x * 0.3 + random.nextGaussian() * 0.7, getY() + 0.3 + random.nextDouble() * 2,
                        heart.z + way.z * 0.3 + random.nextGaussian() * 0.7, way.x * 0.14, 0.02, way.z * 0.14);
            }
        }
    }

    private void glow(Vec3 heart, Vec3 way, int count, double speed) {
        final ParticleOptions light = kind().spark();
        for (int i = 0; i < count; i++) {
            final double a = random.nextDouble() * Mth.TWO_PI, r = random.nextDouble() * 1.7;
            final double side = Math.cos(a) * r, up = Math.sin(a) * r * 1.15;
            level().addParticle(light, heart.x - way.z * side - way.x * 0.6, heart.y + up, heart.z + way.x * side - way.z * 0.6,
                    way.x * speed * (0.6 + random.nextDouble()) - way.z * side * 0.02, up * 0.03, way.z * speed * (0.6 + random.nextDouble()) + way.x * side * 0.02);
        }
    }

    /** Morceaux du sol qui est vraiment la. */
    private void earth(int count, double speed) {
        final Vec3 way = facing();
        for (int i = 0; i < count; i++) {
            final double a = random.nextDouble() * Mth.TWO_PI, r = 2 + random.nextDouble() * 1.1;
            final double x = getX() + Math.cos(a) * r - way.x * 0.9, z = getZ() + Math.sin(a) * r - way.z * 0.9;
            final BlockState ground = level().getBlockState(BlockPos.containing(x, getY() - 0.5, z));
            if (!ground.isAir()) {
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, getY() + 0.15, z, Math.cos(a) * speed, 0.1 + speed * (0.8 + random.nextDouble()), Math.sin(a) * speed);
            }
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return AABB.ofSize(position().add(0, 2, 0), 11, 12, 11);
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

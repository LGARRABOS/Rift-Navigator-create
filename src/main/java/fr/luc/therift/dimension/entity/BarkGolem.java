package fr.luc.therift.dimension.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import fr.luc.therift.dimension.content.SoundContent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.function.Predicate;
import org.jetbrains.annotations.Nullable;

/**
 * Mini golem d'ecorce : le Gardien sylvestre en leve tant qu'il est immortel ({@code ArenaTrial}) ; ils s'effondrent tous
 * quand l'enigme est resolue. Sans butin ni experience, jamais sauvegarde.
 */
public class BarkGolem extends RiftMonster {

    private static final EntityDataAccessor<Boolean> CRUMBLING = SynchedEntityData.defineId(BarkGolem.class, EntityDataSerializers.BOOLEAN);
    private static final int SPAWN_TICKS = 20, CRUMBLE_TICKS = 20;
    /** Cote client : tick du dernier coup et du debut de l'effondrement. */
    public int struckAt = -100, crumbledAt = -1;
    private int crumbling;
    /** Match retour : il transporte de l'energie, rendue la ou un joueur l'abat ({@code SylvanGuardian.golems}). */
    private static final EntityDataAccessor<Boolean> CHARGED = SynchedEntityData.defineId(BarkGolem.class, EntityDataSerializers.BOOLEAN);
    @Nullable
    private java.util.function.Consumer<Vec3> release;

    void carry(java.util.function.Consumer<Vec3> release) {
        this.release = release;
        entityData.set(CHARGED, true);
        getAttribute(Attributes.SCALE).setBaseValue(1.25);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
        setHealth(20);
    }

    public boolean isCharged() {
        return entityData.get(CHARGED);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (release != null && !level().isClientSide && source.getEntity() instanceof Player) {
            release.accept(position());
            release = null;
        }
    }

    /**
     * Le grand golem d'une salle d'apprentissage ({@code DungeonLessons}) : il ne craint aucun coup et ne fait que charger, comme le Gardien.
     *
     * @param inside case ou se tiennent ses proies, et ou il reste
     * @param crash  ce que son corps heurte en courant, et dans quel sens il court
     */
    public record Ram(Vec3 home, double radius, Predicate<BlockPos> inside, java.util.function.BiFunction<AABB, Vec3, Crash> crash) {
    }

    public enum Crash {
        NONE,
        /** Un pilier vient de tomber sur lui : sonne un moment. */
        STUNNED,
        /** Le dernier : il se brise. */
        BROKEN
    }

    private static final int AIM_TICKS = 45, RUSH_TICKS = 40, REST_TICKS = 45, STUN_TICKS = 80;
    @Nullable
    private Ram ram;
    /** Positif : il vise ; negatif : il court ; {@link #rest} : il souffle. */
    private int aim, rest = 30;
    private Vec3 heading = Vec3.ZERO;
    /** Un seul coup par charge : une erreur ne doit presque rien couter. */
    private boolean struck, stunned;

    public void ram(Ram ram) {
        this.ram = ram;
        removeAllGoals(goal -> true);
        targetSelector.removeAllGoals(goal -> true);
        getAttribute(Attributes.SCALE).setBaseValue(1.8);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
    }

    private void charge(ServerLevel server, Ram ram) {
        if (rest > 0) {
            rest--;
            if (stunned && rest % 8 == 0) {
                server.sendParticles(fr.luc.therift.dimension.content.ParticleContent.sap(isCharged()), getX(), getY() + 2.4, getZ(), 3, 0.5, 0.2, 0.5, 0.01);
            }
            stunned &= rest > 0;
            return;
        }
        final Player prey = server.getNearestPlayer(getX(), getY(), getZ(), 40, e -> e instanceof Player p && !p.isCreative() && !p.isSpectator() && p.isAlive() && !(p instanceof net.minecraft.server.level.ServerPlayer s && fr.luc.therift.dimension.rift.RiftVoice.listening(s)) && ram.inside.test(p.blockPosition()));
        if (aim == 0) {
            if (prey == null) {
                return;
            }
            aim = AIM_TICKS;
            new Telegraph(server, this, ram.home, ram.radius).lane(1.2, AIM_TICKS);
        }
        if (aim > 0) {
            // les huit derniers ticks, il ne tourne plus : le temps de s'ecarter
            if (prey != null && aim > 8) {
                final float to = (float) Math.toDegrees(Math.atan2(prey.getZ() - getZ(), prey.getX() - getX())) - 90;
                setYRot(Mth.approachDegrees(getYRot(), to, 9));
            }
            yBodyRot = yHeadRot = getYRot();
            if (--aim == 0) {
                heading = Vec3.directionFromRotation(0, getYRot());
                aim = -RUSH_TICKS;
                struck = false;
                playSound(SoundContent.GOLEM_AMBIENT.get(), 2f, 0.6f);
            }
            return;
        }
        setDeltaMovement(heading.x * 0.7, getDeltaMovement().y, heading.z * 0.7);
        hasImpulse = true;
        yBodyRot = yHeadRot = getYRot();
        for (Player player : server.getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.3))) {
            if (!struck && player.hurt(damageSources().mobAttack(this), 4)) {
                struck = true;
                player.knockback(1.2, -heading.x, -heading.z);
            }
        }
        final Crash crash = ram.crash.apply(getBoundingBox(), heading);
        if (crash != Crash.NONE) {
            aim = 0;
            setDeltaMovement(heading.scale(-0.3));
            if (crash == Crash.BROKEN) {
                crumble();
            } else {
                rest = STUN_TICKS;
                stunned = true;
                playSound(SoundContent.GOLEM_HURT.get(), 2f, 0.5f);
            }
            return;
        }
        final boolean wall = aim < -1 && horizontalCollision && aim > -RUSH_TICKS + 1 || !ram.inside.test(BlockPos.containing(position().add(heading)));
        if (++aim == 0 || wall) {
            aim = 0;
            rest = REST_TICKS;
            setDeltaMovement(heading.scale(-0.3));
            playSound(SoundContent.GOLEM_HURT.get(), 1.5f, 0.6f);
            server.sendParticles(fr.luc.therift.dimension.content.ParticleContent.RIFT_DUST_PUFF.get(), getX() + heading.x, getY() + 1.5, getZ() + heading.z, 12, 0.4, 0.4, 0.4, 0.03);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        // charge : seul un joueur peut l'achever, sinon les coups du gardien voleraient l'energie des bobines ; il lui reste la moitie de sa vie
        final float most = isCharged() && !(source.getEntity() instanceof Player) ? getHealth() - getMaxHealth() / 2 : amount;
        return ram == null && (most > 0 || amount <= 0) && super.hurt(source, Math.min(amount, most));
    }

    /** Sans lui, la salle ne s'ouvrirait pas en mode paisible. */
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return ram == null && super.shouldDespawnInPeaceful();
    }

    @Override
    public boolean isPushable() {
        return ram == null && super.isPushable();
    }

    public BarkGolem(EntityType<? extends BarkGolem> type, Level level) {
        super(type, level, new Voice(SoundContent.GOLEM_AMBIENT.get(), SoundContent.GOLEM_HURT.get(), SoundContent.GOLEM_DEATH.get(), 1f));
        xpReward = 0;
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 5, false, false, null));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        walkerGoals();
    }

    public void crumble() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(fr.luc.therift.dimension.content.ParticleContent.BARK_CHIP.get(),
                    getX(), getY() + 0.6, getZ(), 24, 0.3, 0.4, 0.3, 0.1);
            playSound(SoundContent.GOLEM_DEATH.get(), 1f, 1f);
        }
        setTarget(null);
        setInvulnerable(true);
        entityData.set(CRUMBLING, true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CRUMBLING, false);
        builder.define(CHARGED, false);
    }

    public boolean isCrumbling() {
        return entityData.get(CRUMBLING);
    }

    /** Immobile le temps de sortir de terre, puis de s'effondrer. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || tickCount < SPAWN_TICKS || isCrumbling();
    }

    @Override
    public void tick() {
        if (ram != null && level() instanceof ServerLevel server && !isCrumbling() && tickCount >= SPAWN_TICKS) {
            charge(server, ram);
        }
        super.tick();
        if (!isCrumbling()) {
            return;
        }
        if (level().isClientSide && crumbledAt < 0) {
            crumbledAt = tickCount;
        } else if (!level().isClientSide && ++crumbling >= CRUMBLE_TICKS) {
            discard();
        }
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        level().broadcastEntityEvent(this, (byte) 4);
        return super.doHurtTarget(target);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) {
            struckAt = tickCount;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOOD_STEP, 0.3f, 0.7f);
    }
}

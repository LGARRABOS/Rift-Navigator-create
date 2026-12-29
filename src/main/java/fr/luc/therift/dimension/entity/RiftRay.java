package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.content.FloraContent;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Raie de faille : neutre, s'apprivoise avec des baies de faille, se selle, et se monte en vol dans la direction du regard.
 * Le vol monte fatigue ; a bout de souffle, elle ralentit et va d'elle-meme se poser sur l'ile la plus proche (ou plane a
 * hauteur constante s'il n'y en a pas) : elle ne tombe jamais. Le mouvement monte est calcule chez le client du cavalier,
 * l'endurance sur le serveur.
 */
public class RiftRay extends TamableAnimal implements Saddleable {
    private static final EntityDataAccessor<Boolean> SADDLED =
            SynchedEntityData.defineId(RiftRay.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> STAMINA = SynchedEntityData.defineId(RiftRay.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TIRED = SynchedEntityData.defineId(RiftRay.class, EntityDataSerializers.BOOLEAN);
    /** Une minute et demie de vol. */
    public static final int MAX_STAMINA = 1800;
    /** Fatiguee, elle refuse de repartir tant qu'elle n'a pas repris ce souffle, posee. */
    private static final int RESTED = 600;
    private static final double SPEED = 0.45;
    private static final double TIRED_SPEED = 0.22;
    private static final int SEARCH = 96;

    @Nullable
    private Vec3 landing;
    @Nullable
    private Vec3 exit;
    private int searchIn;

    public RiftRay(EntityType<? extends RiftRay> type, Level level) {
        super(type, level);
        moveControl = new GlideControl(this, 8f, 0.12);
        setNoGravity(true);
    }

    /** Toujours vrai : /summon et le chargement remettent l'indicateur a faux, et un serveur sans vol expulse alors le cavalier. */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SADDLED, false);
        builder.define(STAMINA, MAX_STAMINA);
        builder.define(TIRED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new RamGoal());
        goalSelector.addGoal(2, new FollowGoal());
        goalSelector.addGoal(3, new MateGoal());
        goalSelector.addGoal(5, new DriftGoal());
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    public int stamina() {
        return entityData.get(STAMINA);
    }

    public boolean tired() {
        return entityData.get(TIRED);
    }

    /** Posee : un sol a moins d'un bloc sous elle. */
    public boolean landed() {
        final int floor = Flight.floor(level(), getX(), getY(), getZ(), 2);
        return onGround() || floor != Flight.NONE && getY() - floor < 0.7;
    }

    // ------------------------------------------------------------------ vol

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !isAlive()) {
            return;
        }
        int stamina = stamina();
        if (landed()) {
            stamina += 6;
        } else if (isVehicle()) {
            stamina--;
        } else {
            stamina += 2;
        }
        stamina = Mth.clamp(stamina, 0, MAX_STAMINA);
        entityData.set(STAMINA, stamina);
        if (stamina == 0 && !tired()) {
            entityData.set(TIRED, true);
            playSound(SoundEvents.PHANTOM_HURT, 1f, 0.6f);
            if (getControllingPassenger() instanceof Player rider) {
                rider.displayClientMessage(Component.translatable("message.therift.ray.tired"), true);
            }
        } else if (tired() && stamina >= RESTED) {
            entityData.set(TIRED, false);
        }
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return isSaddled() && getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        if (!tired() || landed()) {
            setYRot(Mth.approachDegrees(getYRot(), player.getYRot(), 7f));
            setXRot(Mth.approach(getXRot(), Mth.clamp(player.getXRot(), -45f, 45f), 5f));
        }
        yRotO = yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        return new Vec3(player.xxa, 0, player.zza);
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            if (getControllingPassenger() instanceof Player rider) {
                setDeltaMovement(getDeltaMovement().lerp(ridden(rider, input), 0.12));
            }
            move(MoverType.SELF, getDeltaMovement());
        }
        calculateEntityAnimation(true);
    }

    /** Vitesse voulue par le cavalier, ou par la raie quand elle est a bout de souffle. */
    private Vec3 ridden(Player rider, Vec3 input) {
        Vec3 wanted;
        if (tired() && !landed()) {
            wanted = glideDown();
        } else {
            landing = null;
            searchIn = 0;
            final double speed = tired() ? TIRED_SPEED * 0.5 : SPEED;
            final Vec3 look = rider.getLookAngle();
            final Vec3 side = Vec3.directionFromRotation(0, rider.getYRot() - 90);
            wanted = (input.z > 0 ? look.scale(speed) : input.z < 0 ? look.multiply(-0.15, 0, -0.15) : Vec3.ZERO)
                    .add(side.scale(Math.signum(input.x) * 0.1));
            if (tired()) {
                wanted = new Vec3(wanted.x, Math.min(wanted.y, 0), wanted.z);
            }
        }
        if (getY() < level().getMinBuildHeight() + 24) {
            wanted = new Vec3(wanted.x, Math.max(wanted.y, 0.15), wanted.z); // jamais dans le vide
        } else if (getY() > level().getMaxBuildHeight() - 12) {
            wanted = new Vec3(wanted.x, Math.min(wanted.y, -0.1), wanted.z);
        }
        return wanted;
    }

    private Vec3 glideDown() {
        if (--searchIn <= 0) {
            searchIn = 20;
            landing = nearestGround();
            exit = landing != null && getY() < landing.y + 1 && !openAbove(getX(), getZ(), 2) ? nearestOpening() : null;
        }
        if (landing == null) {
            return Vec3.directionFromRotation(0, getYRot()).scale(TIRED_SPEED); // rien en vue : elle plane droit devant
        }
        if (getY() < landing.y + 1) { // plus bas que l'ile visee : sortir de dessous, puis monter
            if (openAbove(getX(), getZ(), 2)) {
                return new Vec3(0, 0.25, 0);
            }
            if (exit == null) {
                return Vec3.directionFromRotation(0, getYRot()).scale(TIRED_SPEED);
            }
            final Vec3 out = new Vec3(exit.x - getX(), 0, exit.z - getZ());
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(out.z, out.x) * Mth.RAD_TO_DEG) - 90f, 6f));
            final Vec3 step = out.normalize().scale(Math.min(TIRED_SPEED, out.length() * 0.2));
            return new Vec3(step.x, horizontalCollision ? -0.1 : 0, step.z);
        }
        final Vec3 to = landing.subtract(position());
        final double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        if (flat > 1.5) {
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90f, 6f));
        }
        final double speed = Math.min(TIRED_SPEED, flat * 0.2);
        // reste au-dessus du sol vise tant qu'elle n'y est pas ; un obstacle la fait monter
        final double rise = horizontalCollision ? 0.2 : flat > 3 ? Mth.clamp(to.y + 2, -0.12, 0.2) : -0.12;
        return new Vec3(flat < 0.1 ? 0 : to.x / flat * speed, rise, flat < 0.1 ? 0 : to.z / flat * speed);
    }

    private boolean openAbove(double x, double z, int margin) {
        for (int dx = -margin; dx <= margin; dx += margin) {
            for (int dz = -margin; dz <= margin; dz += margin) {
                if (level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x) + dx, Mth.floor(z) + dz) > getY()) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Colonne la plus proche ou rien ne la separe du ciel. */
    @Nullable
    private Vec3 nearestOpening() {
        Vec3 best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -SEARCH; dx <= SEARCH; dx += 4) {
            for (int dz = -SEARCH; dz <= SEARCH; dz += 4) {
                final double distance = dx * dx + dz * dz;
                final int x = Mth.floor(getX()) + dx, z = Mth.floor(getZ()) + dz;
                if (distance < bestDistance && level().hasChunk(x >> 4, z >> 4) && openAbove(x, z, 4)) {
                    bestDistance = distance;
                    best = new Vec3(x + 0.5, getY(), z + 0.5);
                }
            }
        }
        return best;
    }

    @Nullable
    private Vec3 nearestGround() {
        Vec3 best = null;
        double bestScore = Double.MAX_VALUE;
        for (int dx = -SEARCH; dx <= SEARCH; dx += 4) {
            for (int dz = -SEARCH; dz <= SEARCH; dz += 4) {
                final int x = Mth.floor(getX()) + dx, z = Mth.floor(getZ()) + dz;
                if (!level().hasChunk(x >> 4, z >> 4)) {
                    continue;
                }
                final int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                final double score = Math.sqrt(dx * dx + dz * dz) + Math.max(0, top - getY()) * 2;
                if (top > level().getMinBuildHeight() + 1 && score < bestScore) {
                    bestScore = score;
                    best = new Vec3(x + 0.5, top, z + 0.5);
                }
            }
        }
        return best;
    }

    /** On ne descend pas de selle au-dessus du vide (seulement quand le joueur s'accroupit : la deconnexion passe). */
    static void onMount(EntityMountEvent event) {
        if (event.isDismounting() && !event.getLevel().isClientSide() && event.getEntityBeingMounted() instanceof RiftRay ray
                && ray.isAlive() && event.getEntityMounting() instanceof Player player && player.isAlive()
                && player.isShiftKeyDown() && !player.isCreative()
                && Flight.floor(ray.level(), ray.getX(), ray.getY(), ray.getZ(), 6) == Flight.NONE) {
            event.setCanceled(true);
            player.displayClientMessage(Component.translatable("message.therift.ray.land_first"), true);
        }
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean onClimbable() {
        return false;
    }

    // ------------------------------------------------------------------ apprivoisement, selle

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(FloraContent.RIFT_BERRIES.get());
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        final ItemStack held = player.getItemInHand(hand);
        final boolean client = level().isClientSide;
        if (!isTame()) {
            if (!isFood(held) || isBaby()) {
                return super.mobInteract(player, hand);
            }
            if (!client) {
                held.consume(1, player);
                playSound(SoundEvents.PARROT_EAT, 1f, 0.6f);
                if (random.nextInt(3) == 0) {
                    tame(player);
                    if (player instanceof net.minecraft.server.level.ServerPlayer owner) {
                        fr.luc.therift.dimension.progress.Milestones.award(owner, "life/ray");
                    }
                    setTarget(null);
                    ((GlideControl) moveControl).stop();
                    level().broadcastEntityEvent(this, (byte) 7);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isFood(held)) {
            if (getHealth() < getMaxHealth()) {
                if (!client) {
                    held.consume(1, player);
                    heal(4f);
                    playSound(SoundEvents.PARROT_EAT, 1f, 0.6f);
                }
                return InteractionResult.sidedSuccess(client);
            }
            return super.mobInteract(player, hand); // reproduction
        }
        if (isBaby() || !isOwnedBy(player)) {
            return super.mobInteract(player, hand);
        }
        if (held.is(RiftCreatures.RIFT_RAY_SADDLE.get()) && !isSaddled()) {
            if (!client) {
                equipSaddle(held.copyWithCount(1), SoundSource.NEUTRAL);
                held.consume(1, player);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (held.is(Items.SHEARS) && isSaddled() && !isVehicle()) {
            if (!client) {
                entityData.set(SADDLED, false);
                spawnAtLocation(RiftCreatures.RIFT_RAY_SADDLE.get());
                playSound(SoundEvents.SHEEP_SHEAR, 1f, 1f);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (player.isSecondaryUseActive()) {
            if (!client) {
                setOrderedToSit(!isOrderedToSit());
                setInSittingPose(isOrderedToSit());
                ((GlideControl) moveControl).stop();
                player.displayClientMessage(Component.translatable(isOrderedToSit() ? "message.therift.ray.stay"
                        : "message.therift.ray.follow"), true);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isSaddled() && !isVehicle()) {
            if (!client) {
                setOrderedToSit(false);
                setInSittingPose(false);
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(client);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean isSaddleable() {
        return isAlive() && !isBaby() && isTame();
    }

    @Override
    public void equipSaddle(ItemStack stack, @Nullable SoundSource source) {
        entityData.set(SADDLED, true);
        if (source != null) {
            level().playSound(null, this, SoundEvents.HORSE_SADDLE, source, 0.5f, 1f);
        }
    }

    @Override
    public boolean isSaddled() {
        return entityData.get(SADDLED);
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (isSaddled()) {
            spawnAtLocation(RiftCreatures.RIFT_RAY_SADDLE.get());
        }
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        final RiftRay baby = RiftCreatures.RIFT_RAY.get().create(level);
        if (baby != null && isTame()) {
            baby.setOwnerUUID(getOwnerUUID());
            baby.setTame(true, true);
        }
        return baby;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("saddled", isSaddled());
        tag.putInt("stamina", stamina());
        tag.putBoolean("tired", tired());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(SADDLED, tag.getBoolean("saddled"));
        if (tag.contains("stamina")) {
            entityData.set(STAMINA, tag.getInt("stamina"));
        }
        entityData.set(TIRED, tag.getBoolean("tired"));
    }

    @Override
    protected boolean canFlyToOwner() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return !isVehicle();
    }

    // ------------------------------------------------------------------ sons

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundContent.RIFT_RAY.ambient().get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundContent.RIFT_RAY.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundContent.RIFT_RAY.death().get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.5f;
    }

    // ------------------------------------------------------------------ comportement

    private void flyTo(Vec3 to, double speed) {
        moveControl.setWantedPosition(to.x, to.y, to.z, speed);
    }

    private boolean free() {
        return !isVehicle() && !isInSittingPose();
    }

    private final class DriftGoal extends Goal {
        DriftGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!free() || getRandom().nextInt(reducedTickDelay(40)) != 0) {
                return false;
            }
            final Vec3 to = Flight.pick(RiftRay.this, position(), 24, 3, 14);
            if (to != null) {
                flyTo(to, 0.6);
            }
            return to != null;
        }

        @Override
        public boolean canContinueToUse() {
            return free() && moveControl.hasWanted();
        }

        @Override
        public void stop() {
            ((GlideControl) moveControl).stop();
        }
    }

    /** Apprivoisee : vole vers son proprietaire quand il s'eloigne, et le rejoint d'un coup s'il est trop loin. */
    private final class FollowGoal extends Goal {
        FollowGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return isTame() && free() && !unableToMoveToOwner() && getOwner() != null && distanceToSqr(getOwner()) > 144;
        }

        @Override
        public boolean canContinueToUse() {
            return isTame() && free() && !unableToMoveToOwner() && getOwner() != null && distanceToSqr(getOwner()) > 36;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            final LivingEntity owner = getOwner();
            if (owner == null) {
                return;
            }
            if (distanceToSqr(owner) > 40 * 40) {
                tryToTeleportToOwner();
            } else if (tickCount % 5 == 0) {
                final Vec3 to = owner.position().add(0, 2.5, 0);
                // un mur entre les deux : elle passe par-dessus
                flyTo(Flight.clear(RiftRay.this, to) ? to : new Vec3(getX(), getY() + 4, getZ()).lerp(to.add(0, 6, 0), 0.3), 1.2);
            }
        }

        @Override
        public void stop() {
            ((GlideControl) moveControl).stop();
        }
    }

    /** Frappee, elle fonce une fois sur l'agresseur puis se calme. */
    private final class RamGoal extends Goal {
        private int left;

        RamGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return free() && getTarget() != null && getTarget().isAlive() && canAttack(getTarget());
        }

        @Override
        public void start() {
            left = 200;
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            left--;
            final LivingEntity target = getTarget();
            if (target == null) {
                // comme pour le rodeur : la cible peut etre retiree entre deux controles
                return;
            }
            flyTo(target.position().add(0, target.getBbHeight() * 0.4, 0), 1.4);
            if (getBoundingBox().inflate(0.4).intersects(target.getBoundingBox())) {
                doHurtTarget(target);
                left = 0;
            }
        }

        @Override
        public void stop() {
            setTarget(null);
            setLastHurtByMob(null);
            ((GlideControl) moveControl).stop();
        }
    }

    /** Reproduction en vol (celle des animaux marche). */
    private final class MateGoal extends Goal {
        @Nullable
        private RiftRay mate;
        private int together;

        MateGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!isInLove() || !free()) {
                return false;
            }
            mate = level().getEntitiesOfClass(RiftRay.class, getBoundingBox().inflate(16), r -> r != RiftRay.this && canMate(r))
                    .stream().findFirst().orElse(null);
            together = 0;
            return mate != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mate != null && mate.isAlive() && isInLove() && mate.isInLove() && free();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (distanceToSqr(mate) > 9) {
                flyTo(mate.position(), 0.8);
            } else if (++together >= 60) {
                spawnChildFromBreeding((ServerLevel) level(), mate);
            }
        }
    }
}

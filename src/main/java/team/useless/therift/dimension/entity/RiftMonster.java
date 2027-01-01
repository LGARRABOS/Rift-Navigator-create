package team.useless.therift.dimension.entity;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.dimension.content.RiftPulse;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Base of the hostile creatures of The Rift: health and damage multipliers from the configuration, island edge guard,
 * spawning in broad daylight (the dimension has no night), twice as frequent during the dark phase.
 */
public abstract class RiftMonster extends Monster {
    private static final ResourceLocation TUNING = TheRift.id("config");
    private static final double CROWD = 64;
    /** One spawn attempt in this number succeeds during the dark phase, half as many otherwise. */
    private static final int RARITY = 20;

    /** Placeholder cries, taken from the game. */
    record Voice(@Nullable SoundEvent ambient, SoundEvent hurt, SoundEvent death, float pitch) {
    }

    private final Voice voice;

    protected RiftMonster(EntityType<? extends RiftMonster> type, Level level, Voice voice) {
        super(type, level);
        this.voice = voice;
    }

    /** Common spawn rule; the ground or free air is checked by the caller. */
    static boolean canAppear(EntityType<?> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (MobSpawnType.isSpawner(reason)) {
            return true;
        }
        if (team.useless.therift.dimension.dungeon.DungeonRules.isQuiet(level.getLevel(), pos)) {
            return false;
        }
        // it is always daytime: without this brake, the game's cap (70) would be full in three seconds, everywhere, all
        // the time
        final boolean dark = !RiftPulse.lit(level.getLevel(), pos);
        final int crowd = DimensionConfig.MONSTER_CROWD.get();
        final int most = dark ? crowd : (crowd + 1) / 2;
        if (random.nextInt(dark ? RARITY : RARITY * 2) != 0 || level.getBiome(pos).is(RiftWorld.CRASH_ISLAND)
                || count(level, Vec3.atCenterOf(pos), CROWD) >= most) {
            return false;
        }
        // and at most three times this number around the player, as far out as they spawn
        final Player player = level.getLevel().getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 160, false);
        return player == null || count(level, player.position(), 128) < most * 3;
    }

    private static int count(ServerLevelAccessor level, Vec3 around, double range) {
        return level.getLevel().getEntitiesOfClass(RiftMonster.class, AABB.ofSize(around, range * 2, range * 2, range * 2)).size();
    }

    /** Common targets, and wandering for those that walk. */
    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    protected void walkerGoals() {
        walkerGoals(0.8);
    }

    protected void walkerGoals(double speedModifier) {
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, speedModifier));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) {
            final boolean full = getHealth() >= getMaxHealth();
            tune(Attributes.MAX_HEALTH, DimensionConfig.MONSTER_HEALTH.get());
            tune(Attributes.ATTACK_DAMAGE, DimensionConfig.MONSTER_DAMAGE.get());
            setHealth(full ? getMaxHealth() : Math.min(getHealth(), getMaxHealth()));
        }
    }

    private void tune(Holder<Attribute> attribute, double factor) {
        getAttribute(attribute).addOrReplacePermanentModifier(
                new AttributeModifier(TUNING, factor - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** Goes in a straight line to this point; false for those that walk. */
    public boolean flyTo(Vec3 to) {
        return false;
    }

    /** Otherwise monsters refuse lit places, that is, the whole dimension. */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0f;
    }

    @Override
    protected Vec3 maybeBackOffFromEdge(Vec3 motion, MoverType mover) {
        return mover == MoverType.SELF ? Flight.holdEdge(this, motion, 5) : motion;
    }

    @Override
    public boolean isSuppressingBounce() {
        return true;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        if (!isNoGravity()) {
            super.checkFallDamage(y, onGround, state, pos);
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return voice.ambient;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return voice.hurt;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return voice.death;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * voice.pitch;
    }
}

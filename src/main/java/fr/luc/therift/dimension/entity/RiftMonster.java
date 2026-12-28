package fr.luc.therift.dimension.entity;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.DimensionConfig;
import fr.luc.therift.dimension.content.RiftPulse;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * Base des creatures hostiles de The Rift : multiplicateurs de vie et de degats de la configuration, garde-fou du bord des
 * iles, apparition en plein jour (la dimension n'a pas de nuit), deux fois plus frequente pendant la phase sombre.
 */
public abstract class RiftMonster extends Monster {
    private static final ResourceLocation TUNING = TheRift.id("config");
    private static final double CROWD = 64;
    /** Une tentative d'apparition sur ce nombre aboutit pendant la phase sombre, deux fois moins sinon. */
    private static final int RARITY = 20;

    /** Cris provisoires, pris dans le jeu. */
    record Voice(@Nullable SoundEvent ambient, SoundEvent hurt, SoundEvent death, float pitch) {
    }

    private final Voice voice;

    protected RiftMonster(EntityType<? extends RiftMonster> type, Level level, Voice voice) {
        super(type, level);
        this.voice = voice;
    }

    /** Regle commune d'apparition ; le sol ou l'air libre est controle par l'appelant. */
    static boolean canAppear(EntityType<?> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (MobSpawnType.isSpawner(reason)) {
            return true;
        }
        if (fr.luc.therift.dimension.dungeon.DungeonRules.isQuiet(level.getLevel(), pos)) {
            return false;
        }
        // il fait toujours jour : sans ce frein, le plafond du jeu (70) serait plein en trois secondes, partout, tout le temps
        final boolean dark = !RiftPulse.lit(level.getLevel(), pos);
        final int crowd = DimensionConfig.MONSTER_CROWD.get();
        final int most = dark ? crowd : (crowd + 1) / 2;
        if (random.nextInt(dark ? RARITY : RARITY * 2) != 0 || level.getBiome(pos).is(RiftWorld.CRASH_ISLAND)
                || count(level, Vec3.atCenterOf(pos), CROWD) >= most) {
            return false;
        }
        // et trois fois ce nombre au plus autour du joueur, aussi loin qu'il en apparait
        final Player player = level.getLevel().getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 160, false);
        return player == null || count(level, player.position(), 128) < most * 3;
    }

    private static int count(ServerLevelAccessor level, Vec3 around, double range) {
        return level.getLevel().getEntitiesOfClass(RiftMonster.class, AABB.ofSize(around, range * 2, range * 2, range * 2)).size();
    }

    /** Cibles communes, et promenade pour celles qui marchent. */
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

    /** Part en ligne droite vers ce point ; faux pour celles qui marchent. */
    public boolean flyTo(Vec3 to) {
        return false;
    }

    /** Sinon les monstres refusent les endroits eclaires, c'est-a-dire toute la dimension. */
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

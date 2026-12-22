package fr.luc.therift.dimension.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Base des volants du ciel : pas de gravite, pas de chute, vol plane vers des points choisis au-dessus des iles. */
abstract class SkyCreature extends PathfinderMob {
    /** Point autour duquel elle vit : la ou elle est apparue. */
    @Nullable
    protected Vec3 home;

    protected SkyCreature(EntityType<? extends SkyCreature> type, Level level, float turn, double inertia) {
        super(type, level);
        moveControl = new GlideControl(this, turn, inertia);
        setNoGravity(true);
    }

    /** Prochain but, ou null pour rester sur place un moment. */
    @Nullable
    protected abstract Vec3 nextTarget();

    /** Une chance sur ce nombre, a chaque tick, de repartir quand elle s'est arretee. */
    protected int restTicks() {
        return 20;
    }

    /** Toujours vrai : /summon et le chargement remettent l'indicateur a faux. */
    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(5, new Drift());
    }

    protected Vec3 home() {
        if (home == null) {
            home = position();
        }
        return home;
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
        }
        calculateEntityAnimation(true);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean onClimbable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.putDouble("homeX", home.x);
            tag.putDouble("homeY", home.y);
            tag.putDouble("homeZ", home.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("homeX")) {
            home = new Vec3(tag.getDouble("homeX"), tag.getDouble("homeY"), tag.getDouble("homeZ"));
        }
    }

    /** Fuite : s'eloigner du joueur le plus proche, en montant. */
    @Nullable
    protected Vec3 flee(double distance) {
        final Player player = level().getNearestPlayer(this, distance);
        if (player == null || player.isCreative() || player.isSpectator()) {
            return null;
        }
        final Vec3 away = position().subtract(player.position()).multiply(1, 0, 1).normalize().scale(10);
        final Vec3 to = position().add(away.x, 3, away.z);
        return Flight.clear(this, to) && Flight.floor(level(), to.x, to.y, to.z, 48) != Flight.NONE ? to : null;
    }

    private final class Drift extends Goal {
        private int left;

        Drift() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (getRandom().nextInt(Math.max(1, reducedTickDelay(restTicks()))) != 0) {
                return false;
            }
            home();
            final Vec3 to = nextTarget();
            if (to == null) {
                return false;
            }
            moveControl.setWantedPosition(to.x, to.y, to.z, 1.0);
            left = 1200;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return --left > 0 && moveControl.hasWanted();
        }

        @Override
        public void stop() {
            ((GlideControl) moveControl).stop();
        }
    }
}

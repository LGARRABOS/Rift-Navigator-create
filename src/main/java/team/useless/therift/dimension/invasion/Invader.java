package team.useless.therift.dimension.invasion;

import team.useless.therift.dimension.content.InvasionContent;
import team.useless.therift.dimension.content.ParticleContent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.town.Resident;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.EnumSet;

/** What makes an ordinary monster an invader: its mark, saved with it, and its goals. */
final class Invader {
    private static final String TAG = "therift_invader";
    /** Within this distance, it stops marching to fight. */
    private static final double FIGHTS = 12;
    /** Extra health and damage, per dungeon beaten beyond the one expected. */
    private static final double LIFE = 0.2, DAMAGE = 0.1;

    enum Role {
        /** Marches to the core and fights on the way. */ FIGHTER,
        /** Carries the graft and does not get distracted. */ CARRIER,
        /** Guards a captured quarter. */ GUARD,
        /** Chief of these guards: while it lives, the graft is untouchable. */ LEADER,
        /** Born from the graft of a captured quarter; gives nothing. */ SPAWNED,
        /** Its quarter is freed: it runs to the breach. */ FLEEING,
        /** Sent by the Queen: goes straight to the players. */ HUNTER
    }

    private Invader() {
    }

    static void enlist(Mob mob, String quarter, Role role, @Nullable BlockPos post) {
        final CompoundTag tag = new CompoundTag();
        tag.putString("quarter", quarter);
        tag.putString("role", role.name());
        if (post != null) {
            tag.putLong("post", post.asLong());
        }
        mob.getPersistentData().put(TAG, tag);
        mob.setPersistenceRequired();
        if (role == Role.CARRIER) {
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(InvasionContent.GRAFT_ITEM.get()));
            mob.setDropChance(EquipmentSlot.HEAD, 0);
        }
        orders(mob);
    }

    /**
     * Sturdier and stronger, according to how advanced the defenders are; saved with it. To be called before adding it to
     * the world.
     */
    static void strengthen(Mob mob, int excess) {
        if (excess > 0) {
            boost(mob, Attributes.MAX_HEALTH, LIFE * excess);
            boost(mob, Attributes.ATTACK_DAMAGE, DAMAGE * excess);
            mob.setHealth(mob.getMaxHealth());
        }
    }

    private static void boost(Mob mob, Holder<Attribute> attribute, double share) {
        final AttributeInstance value = mob.getAttribute(attribute);
        if (value != null) {
            value.addOrReplacePermanentModifier(new AttributeModifier(TheRift.id("invasion_strength"), share, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    @Nullable
    static Role role(Entity entity) {
        final CompoundTag tag = entity.getPersistentData().getCompound(TAG);
        return tag.isEmpty() ? null : Role.valueOf(tag.getString("role"));
    }

    /** On the side of those who hold this quarter, or one of its survivors. */
    static boolean belongs(Entity entity, String quarter) {
        final Role role = role(entity);
        return (role == Role.GUARD || role == Role.LEADER || role == Role.SPAWNED) && entity.getPersistentData().getCompound(TAG).getString("quarter").equals(quarter);
    }

    /** Goals on top of those of the species; Minecraft does not save them, they come back when a guard reloads. */
    static void orders(Mob mob) {
        final Role role = role(mob);
        if (role == Role.GUARD || role == Role.LEADER) {
            mob.restrictTo(BlockPos.of(mob.getPersistentData().getCompound(TAG).getLong("post")), 12);
            if (mob instanceof PathfinderMob walker) {
                mob.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(walker, 1));
            }
        } else if (role == Role.CARRIER) {
            mob.targetSelector.removeAllGoals(goal -> true);
            mob.goalSelector.removeAllGoals(goal -> goal.getFlags().contains(Goal.Flag.MOVE) || goal.getFlags().contains(Goal.Flag.LOOK));
            mob.goalSelector.addGoal(0, new March(mob, true));
        } else if (role == Role.FLEEING) {
            mob.targetSelector.removeAllGoals(goal -> true);
            mob.goalSelector.removeAllGoals(goal -> true);
            mob.goalSelector.addGoal(0, new FloatGoal(mob));
            mob.goalSelector.addGoal(1, new Flee(mob));
        } else if (role == Role.FIGHTER || role == Role.HUNTER && !mob.isNoGravity()) {
            if (role == Role.FIGHTER) {
                // the residents defending their quarter; players first
                mob.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(mob, Resident.class, 10, true, false, who -> who instanceof Resident resident && resident.fights()));
            }
            mob.goalSelector.addGoal(1, new March(mob, false));
        }
    }

    static void flee(Mob mob) {
        mob.getPersistentData().getCompound(TAG).putBoolean("worthless", worthless(mob));
        mob.getPersistentData().getCompound(TAG).putString("role", Role.FLEEING.name());
        mob.clearRestriction();
        mob.setTarget(null);
        mob.setGlowingTag(false);
        mob.getNavigation().stop();
        orders(mob);
    }

    /** No loot or experience: otherwise one could stay there forever. */
    static boolean worthless(Entity entity) {
        return role(entity) == Role.SPAWNED || role(entity) == Role.FLEEING && entity.getPersistentData().getCompound(TAG).getBoolean("worthless");
    }

    /** To the breach, no longer caring about the players. */
    private static final class Flee extends Goal {
        private final Mob mob;
        private int least = Integer.MAX_VALUE, still;

        Flee(Mob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return Siege.routOf(mob) != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            final Siege.Rout rout = Siege.routOf(mob);
            if (rout == null) {
                return;
            }
            mob.setTarget(null);
            final int left = rout.field.steps(mob.blockPosition());
            if (left >= 0 && left < least) {
                least = left;
                still = 0;
            } else if (++still > 120) {
                still = 0;
                final BlockPos to = rout.field.ahead(mob.blockPosition(), 6);
                leap(mob, to == null ? rout.field.goal : to);
            }
            if (left >= 0 && left <= 2) {
                mob.getMoveControl().setWantedPosition(rout.rift.getX(), rout.rift.getY(), rout.rift.getZ(), 1.3);
            } else if (mob.tickCount % 10 == 0 || mob.getNavigation().isDone()) {
                final BlockPos to = rout.field.ahead(mob.blockPosition(), 9);
                if (to != null) {
                    mob.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 1.5);
                }
            }
        }
    }

    /** The graft is planted: the carrier fights like the others. */
    static void unload(Mob mob) {
        mob.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        mob.goalSelector.removeAllGoals(goal -> goal instanceof March);
        mob.getPersistentData().getCompound(TAG).putString("role", Role.FIGHTER.name());
        mob.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(mob, net.minecraft.world.entity.player.Player.class, true));
        if (mob instanceof PathfinderMob walker) {
            mob.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.MeleeAttackGoal(walker, 1, true));
        }
    }

    /** It crumbles to dust: the rift has taken it back. */
    static void vanish(Entity mob) {
        if (mob.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), mob.getX(), mob.getY() + mob.getBbHeight() / 2, mob.getZ(), 16, 0.4, 0.5, 0.4, 0.05);
        }
        mob.discard();
    }

    /** The rift moves it in one go to this cell. */
    static void leap(Mob mob, BlockPos to) {
        final ServerLevel level = (ServerLevel) mob.level();
        level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), mob.getX(), mob.getY() + 0.5, mob.getZ(), 10, 0.3, 0.4, 0.3, 0.04);
        final Vec3 at = Vec3.atBottomCenterOf(to);
        mob.teleportTo(at.x, at.y, at.z);
        level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), at.x, at.y + 0.5, at.z, 10, 0.3, 0.4, 0.3, 0.04);
    }

    /** Follows the common path ({@link FlowField}) in small stretches, which Minecraft's pathfinding can handle. */
    private static final class March extends Goal {
        private static final int STEPS = 9, STUCK = 160, PLANTING = 60;
        private final Mob mob;
        private final boolean carrier;
        private int best = Integer.MAX_VALUE, still, planting;

        March(Mob mob, boolean carrier) {
            this.mob = mob;
            this.carrier = carrier;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            final FlowField field = Invasion.field();
            if (field == null) {
                return false;
            }
            if (carrier) {
                return true;
            }
            final LivingEntity prey = mob.getTarget();
            return (prey == null || !prey.isAlive() || mob.distanceToSqr(prey) > FIGHTS * FIGHTS) && field.steps(mob.blockPosition()) > 4;
        }

        @Override
        public void start() {
            still = 0;
            best = Integer.MAX_VALUE;
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            final FlowField field = Invasion.field();
            if (field == null) {
                return;
            }
            final int left = field.steps(mob.blockPosition());
            if (carrier && left >= 0 && left <= 2) {
                plant((ServerLevel) mob.level(), field.goal);
                return;
            }
            planting = 0;
            if (left >= 0 && left < best) {
                best = left;
                still = 0;
            } else if (++still >= STUCK) {
                leap(field);
                return;
            }
            if (mob.tickCount % 10 == 0 || mob.getNavigation().isDone()) {
                final BlockPos to = field.ahead(mob.blockPosition(), STEPS);
                if (to != null) {
                    mob.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, carrier ? 0.9 : 1);
                }
            }
        }

        /** Stuck (too wide for a passage, pushed off the path): the rift moves it on by a notch. */
        private void leap(FlowField field) {
            still = 0;
            best = Integer.MAX_VALUE;
            BlockPos to = field.ahead(mob.blockPosition(), 6);
            if (to == null) {
                to = Invasion.mouth();
            }
            if (to != null) {
                Invader.leap(mob, to);
            }
        }

        private void plant(ServerLevel level, BlockPos heart) {
            mob.getNavigation().stop();
            still = 0;
            mob.getLookControl().setLookAt(Vec3.atCenterOf(heart));
            if (++planting % 8 == 0) {
                level.sendParticles(ParticleContent.SAP_GLOW.get(), heart.getX() + 0.5, heart.getY() + 0.3, heart.getZ() + 0.5, 8, 0.35, 0.2, 0.35, 0.03);
                mob.playSound(SoundEvents.ROOTED_DIRT_PLACE, 1.4f, 0.6f);
            }
            if (planting >= PLANTING) {
                planting = 0;
                if (Invasion.plant(level, mob)) {
                    unload(mob);
                }
            }
        }
    }
}

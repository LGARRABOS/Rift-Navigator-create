package team.useless.therift.dimension.rift;

import team.useless.therift.dimension.entity.RiftMonster;
import team.useless.therift.dimension.entity.SylvanGuardian;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/**
 * While the eye is speaking, monsters leave the player alone and back away (asked by the team, 26 December 2026): frozen and protected, they saw
 * them pile up on them. Bosses do not move.
 */
final class VoiceHush {
    /** Distance the monsters retreat to, and the one within which they are also pushed back (blocks). */
    private static final double AWAY = 12, PUSHED = 6;
    /** A new escape path every so many ticks. */
    private static final int REPATH = 10;

    private VoiceHush() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingChangeTargetEvent event) -> {
            if (event.getEntity() instanceof Mob mob && !isBoss(mob) && event.getNewAboutToBeSetTarget() instanceof ServerPlayer player
                    && RiftVoice.listening(player)) {
                event.setCanceled(true);
            }
        });
    }

    private static boolean isBoss(Mob mob) {
        return mob instanceof SylvanGuardian || mob.getType().is(Tags.EntityTypes.BOSSES);
    }

    static void scatter(ServerPlayer player, int now) {
        for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32),
                m -> m.isAlive() && !m.isNoAi() && !isBoss(m) && (m instanceof Enemy || m.getTarget() == player))) {
            if (mob.getTarget() == player) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
            // a fight with another player goes on, but not on the feet of the one who is listening
            final double distance = mob.distanceTo(player);
            if (distance >= (mob.getTarget() == null ? AWAY : PUSHED)) {
                continue;
            }
            Vec3 out = mob.position().subtract(player.position()).multiply(1, 0, 1);
            if (out.lengthSqr() < 0.01) {
                // right on the player: each to its own side
                final double a = mob.getId() * 2.4;
                out = new Vec3(Math.cos(a), 0, Math.sin(a));
            }
            out = out.normalize();
            if (mob.getTarget() == null && (now + mob.getId()) % REPATH == 0) {
                retreat(mob, player, out);
            }
            if (distance < PUSHED && standsAt(mob, mob.position().add(out.scale(1.2)))) {
                final Vec3 v = mob.getDeltaMovement();
                final double along = v.x * out.x + v.z * out.z, wanted = 0.22;
                if (along < wanted) {
                    mob.setDeltaMovement(v.add(out.scale(wanted - along)));
                    mob.hasImpulse = true;
                }
            }
        }
    }

    private static void retreat(Mob mob, LivingEntity from, Vec3 out) {
        if (mob instanceof RiftMonster monster && monster.flyTo(from.position().add(out.scale(AWAY + 2)).add(0, 2, 0))) {
            return;
        }
        if (mob instanceof PathfinderMob walker) {
            final Vec3 to = DefaultRandomPos.getPosAway(walker, 14, 5, from.position());
            if (to != null && to.distanceToSqr(from.position()) > walker.distanceToSqr(from)) {
                walker.getNavigation().moveTo(to.x, to.y, to.z, 1.3);
            }
        }
    }

    /** Ground three blocks below at most: nobody is pushed into the void. */
    private static boolean standsAt(Mob mob, Vec3 at) {
        if (mob.isNoGravity()) {
            return true;
        }
        for (int i = 0; i <= 3; i++) {
            final BlockPos below = BlockPos.containing(at.x, at.y - 0.1 - i, at.z);
            if (!mob.level().getBlockState(below).getCollisionShape(mob.level(), below).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}

package team.useless.therift.dimension.entity;

import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Area attacks of bosses: they also hurt the small monsters of the arena, without these turning against the boss (asked by the team, 28
 * December 2026). To be reused for each coming boss.
 */
final class BossBlow {

    private BossBlow() {
    }

    /** Small monster a boss can hurt: neither a boss or a watcher, nor a shell (the Lagoon Hermit needs it). */
    static boolean isMinion(Entity e) {
        return e instanceof Mob && e instanceof Enemy && e.isAlive() && !(e instanceof SylvanGuardian) && !(e instanceof HermitBoss) && !(e instanceof StoneWatcher)
                && !(e instanceof ReefShell);
    }

    static List<Mob> minions(Level level, AABB box) {
        return level.getEntitiesOfClass(Mob.class, box, BossBlow::isMinion);
    }

    /** Hurts; a small monster immediately forgets where the blow came from, and keeps the player it was chasing. */
    static boolean hurt(LivingEntity victim, DamageSource source, float damage) {
        if (!isMinion(victim)) {
            return victim.hurt(source, damage);
        }
        final LivingEntity foe = victim.getLastHurtByMob();
        final boolean hurt = victim.hurt(source, damage);
        victim.setLastHurtByMob(foe);
        return hurt;
    }
}

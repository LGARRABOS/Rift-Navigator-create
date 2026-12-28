package fr.luc.therift.dimension.entity;

import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Attaques de zone des boss : elles blessent aussi les petits monstres de l'arene, sans qu'ils se retournent contre lui (demande de Luc,
 * 28 decembre 2026). A reprendre pour chaque prochain boss.
 */
final class BossBlow {

    private BossBlow() {
    }

    /** Petit monstre qu'un boss peut blesser : ni un boss ou un veilleur, ni une coquille (l'Ermite des lagons en a besoin). */
    static boolean isMinion(Entity e) {
        return e instanceof Mob && e instanceof Enemy && e.isAlive() && !(e instanceof SylvanGuardian) && !(e instanceof HermitBoss) && !(e instanceof StoneWatcher)
                && !(e instanceof ReefShell);
    }

    static List<Mob> minions(Level level, AABB box) {
        return level.getEntitiesOfClass(Mob.class, box, BossBlow::isMinion);
    }

    /** Blesse ; un petit monstre oublie aussitot d'ou venait le coup, et garde le joueur qu'il poursuivait. */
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

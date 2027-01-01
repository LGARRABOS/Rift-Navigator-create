package team.useless.therift.dimension.entity;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** Shard swarm: fast and fragile; it cuts as it passes, moves away, then comes back. */
public class ShardSwarm extends FloatingMonster {
    private int retreat;

    public ShardSwarm(EntityType<? extends ShardSwarm> type, Level level) {
        super(type, level, new Voice(SoundEvents.AMETHYST_BLOCK_CHIME, SoundEvents.AMETHYST_BLOCK_HIT, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4f), 0.18);
        xpReward = 3;
    }

    @Override
    protected void fight(LivingEntity target) {
        pace = getAttributeValue(Attributes.FLYING_SPEED);
        if (retreat > 0) {
            retreat--;
            return;
        }
        goal = target.position().add(0, target.getBbHeight() * 0.35, 0);
        if (touches(target, 0.25)) {
            doHurtTarget(target);
            retreat = 25;
            goal = beside(target, 5, 2 + random.nextDouble() * 2);
        }
    }
}

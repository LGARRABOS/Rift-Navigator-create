package team.useless.therift.dev.showcase;

import team.useless.therift.dev.showcase.ShowcaseCreatures.Creature;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;

/** Showcase creature: motionless (no AI), never removed, named after the list. */
public class ShowcaseEntity extends PathfinderMob {

    public ShowcaseEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setNoAi(true);
        setPersistenceRequired();
        Creature c = ShowcaseContent.info(type);
        if (c != null && c.flying()) {
            setNoGravity(true);
        }
    }

    @Override
    protected Component getTypeName() {
        Creature c = ShowcaseContent.info(getType());
        return c != null ? Component.literal(c.name()) : super.getTypeName();
    }
}

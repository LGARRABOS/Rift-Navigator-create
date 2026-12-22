package fr.luc.therift.dimension.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Base des animaux qui marchent : ne franchissent pas le bord d'une ile et ne rebondissent pas sur les nuages. */
abstract class GroundCreature extends Animal {

    protected GroundCreature(EntityType<? extends GroundCreature> type, Level level) {
        super(type, level);
    }

    @Override
    protected Vec3 maybeBackOffFromEdge(Vec3 motion, MoverType mover) {
        return mover == MoverType.SELF ? Flight.holdEdge(this, motion, 5) : motion;
    }

    @Override
    public boolean isSuppressingBounce() {
        return true;
    }
}

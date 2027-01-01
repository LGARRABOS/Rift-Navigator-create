package team.useless.therift.dimension.client;

import net.minecraft.world.phys.Vec3;

/** What Minecraft really draws ({@code mixin/LevelRendererMixin}). */
public interface SectionWatch {
    /** All visible bits of terrain at this horizontal distance or less have been drawn at least once. */
    boolean therift$drawn(Vec3 from, double range);
}

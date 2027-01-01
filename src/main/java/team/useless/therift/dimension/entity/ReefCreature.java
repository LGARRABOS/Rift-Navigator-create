package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.content.TerrainContent;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;

/** Reef creature whose current gesture is decided on the server and played by the client (client/ReefClient). */
public interface ReefCreature {
    /** Current gesture; 0: nothing in particular. */
    int action();

    /** Tick of the entity ({@code tickCount}) when this gesture began. */
    int actionStart();

    /** Rift water has its own fluid type: NeoForge does not count it as water for entities. */
    static boolean wet(Entity entity) {
        return entity.isInFluidType(TerrainContent.RIFT_WATER_TYPE.get());
    }

    static boolean eyesWet(Entity entity, TagKey<Fluid> tag) {
        return tag == FluidTags.WATER && entity.isEyeInFluidType(TerrainContent.RIFT_WATER_TYPE.get());
    }
}

package team.useless.therift.dimension.rift;

import net.minecraft.world.phys.Vec3;

/**
 * What rendering and particles need to know about a rift: ships' rifts (navigation) and natural rifts ({@link
 * NaturalRiftEntity}). To be implemented by an entity, placed at the centre of the rift.
 */
public interface RiftView {
    /** Share of the opening taken by the crack alone (see rendering): an announcement goes no further. */
    float CRACK_END = 0.35f;

    float riftWidth();

    float riftHeight();

    int color();

    Vec3 normal();

    /** Visible opening, from 0 (closed) to 1 (wide open). */
    float openness(float partialTick);

    /** Progress of the closing of a rift that had opened fully, from 0 (not started) to 1. */
    float closing(float partialTick);

    /** The tear alone, without broken glass around it. */
    default boolean isBare() {
        return false;
    }

    /** In The Rift, a rift shows the normal world, unless it does not lead there. */
    default boolean leadsHome() {
        return true;
    }

    /** Mere announcement: the glass cracks, nothing opens. */
    default boolean isPreview() {
        return false;
    }
}

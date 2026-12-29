package fr.luc.therift.dimension.client;

import net.minecraft.world.phys.Vec3;

/** Ce que Minecraft dessine vraiment ({@code mixin/LevelRendererMixin}). */
public interface SectionWatch {
    /** Tous les bouts de terrain visibles a cette distance horizontale ou moins ont ete dessines au moins une fois. */
    boolean therift$drawn(Vec3 from, double range);
}

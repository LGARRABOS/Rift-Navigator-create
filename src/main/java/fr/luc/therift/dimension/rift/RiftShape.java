package fr.luc.therift.dimension.rift;

import net.minecraft.world.phys.Vec3;

/** Orientation d'une faille, commune au rendu, aux mesures et aux traversees. */
public final class RiftShape {

    private RiftShape() {
    }

    /**
     * Axes du plan d'une faille : [0] = largeur, [1] = hauteur. La hauteur suit la verticale du monde, sauf pour
     * une faille horizontale (vaisseau qui monte ou descend), ou elle suit le nord.
     */
    public static Vec3[] axes(Vec3 normal) {
        final Vec3 reference = Math.abs(normal.y) > 0.9 ? new Vec3(0, 0, -1) : new Vec3(0, 1, 0);
        final Vec3 widthAxis = reference.cross(normal).normalize();
        final Vec3 heightAxis = normal.cross(widthAxis).normalize();
        return new Vec3[]{widthAxis, heightAxis};
    }
}

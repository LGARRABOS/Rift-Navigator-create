package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.network.ZonePayload;
import fr.luc.therift.dimension.network.ZonePayload.Shape;
import fr.luc.therift.dimension.network.ZonePayload.Tint;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Annonces d'attaque des boss : chaque zone frappee se dessine au sol et se remplit jusqu'au coup, a l'instant exact ou elle est
 * pleine. Du rouge partout ou le coup touche, et rien la ou l'on est a l'abri : jamais de marque verte (demande de Luc). Le dessin est chez le client, un paquet suffit par attaque.
 */
public final class Telegraph {
    private static final double SEEN = 96;

    private final ServerLevel level;
    private final Entity owner;
    private final Vec3 home;
    private final float radius;

    /** @param home milieu de l'arene, au sol : rien ne se dessine a plus de {@code radius} blocs */
    Telegraph(ServerLevel level, Entity owner, Vec3 home, double radius) {
        this.level = level;
        this.owner = owner;
        this.home = home;
        this.radius = (float) radius;
    }

    private void send(Shape shape, Tint tint, Entity tied, boolean anchored, int target, Vec3 at, double yaw, double size, double width, int ticks, int total) {
        send(shape, tint, tied, anchored, target, at, yaw, size, width, ticks, total, new byte[0]);
    }

    private void send(Shape shape, Tint tint, Entity tied, boolean anchored, int target, Vec3 at, double yaw, double size, double width, int ticks, int total,
                      byte[] safe) {
        PacketDistributor.sendToPlayersNear(level, null, home.x, home.y, home.z, SEEN, new ZonePayload(shape, tint, tied == null ? 0 : tied.getId(), anchored, target,
                at.x, at.y, at.z, (float) yaw, (float) size, (float) width, ticks, total, home.x, home.z, radius, safe));
    }

    /** Cercle au sol, a un endroit fixe. */
    void circle(Vec3 at, double size, int ticks) {
        send(Shape.CIRCLE, Tint.DANGER, null, false, 0, new Vec3(at.x, home.y, at.z), 0, size, 0, ticks, ticks);
    }

    /** Cercle qui suit {@code on}, a {@code ahead} blocs devant. */
    void follow(Entity on, double ahead, double size, int ticks) {
        send(Shape.CIRCLE, Tint.DANGER, on, true, 0, new Vec3(ahead, home.y, 0), 0, size, 0, ticks, ticks);
    }

    /** Secteur devant le proprietaire, qui tourne avec lui. */
    void cone(double size, double half, int ticks) {
        send(Shape.CONE, Tint.DANGER, owner, true, 0, new Vec3(0, home.y, 0), 0, size, half, ticks, ticks);
    }

    /** Secteur fixe, tourne vers {@code to}. */
    void cone(Vec3 to, double size, double half, int ticks) {
        send(Shape.CONE, Tint.DANGER, owner, false, 0, new Vec3(owner.getX(), home.y, owner.getZ()),
                Math.atan2(to.z - owner.getZ(), to.x - owner.getX()), size, half, ticks, ticks);
    }

    /** Couloir devant le proprietaire, jusqu'au mur. */
    void lane(double half, int ticks) {
        send(Shape.LANE, Tint.DANGER, owner, true, 0, new Vec3(0, home.y, 0), 0, radius * 2, half, ticks, ticks);
    }

    /** Toute l'arene, sauf les cases {@code safe} (voir {@link ZonePayload}) ; s'efface si l'attaque s'interrompt. */
    void arena(int ticks, byte[] safe) {
        send(Shape.CIRCLE, Tint.DANGER, owner, false, 0, home, 0, radius, 0, ticks, ticks, safe);
    }

    /** Cercle sous {@code prey}, visible seulement tant qu'un trait d'energie la tient : il disparait des qu'elle est a l'abri. */
    void grip(Entity prey, double size, int ticks) {
        send(Shape.CIRCLE, Tint.DANGER, prey, true, owner.getId(), new Vec3(0, home.y, 0), 0, size, 0, ticks, ticks);
    }

    /** Dalle electrifiee, de {@code half} radians de part et d'autre de {@code yaw}. */
    void electric(double yaw, double half, int ticks) {
        send(Shape.ELECTRIC, Tint.DANGER, owner, false, 0, home, yaw, radius, half, ticks, ticks);
    }

    void wave(Vec3 from, double start, double speed) {
        final int ticks = (int) (radius * 2 / speed);
        send(Shape.WAVE, Tint.DANGER, null, false, 0, new Vec3(from.x, home.y, from.z), 0, start, speed, ticks, ticks);
    }

    void burst(double speed, Tint tint) {
        final int ticks = (int) (radius / speed);
        send(Shape.BURST, tint, null, false, 0, new Vec3(owner.getX(), home.y, owner.getZ()), 0, speed, speed, ticks, ticks);
    }

    /** Trait d'energie vers {@code prey} ; a renvoyer tant qu'il dure. */
    void beam(Entity prey, int ticks) {
        send(Shape.BEAM, Tint.DANGER, owner, false, prey.getId(), home, 0, 0, 0, ticks, ticks);
    }

    /** Cadran d'une enigme, contre un mur ; a renvoyer de temps en temps, comme une bobine. */
    void clock(Vec3 at, double yaw, int ticks, int total) {
        send(Shape.CLOCK, Tint.LIT, owner, false, 0, at, yaw, 1.7, 0, ticks, total);
    }

    /** Bobine sous tension ; {@code feeding} : elle nourrit le proprietaire. A renvoyer de temps en temps pour ceux qui arrivent. */
    void coil(Vec3 at, boolean feeding, int ticks, int total) {
        send(Shape.COIL, feeding ? Tint.CHARGE : Tint.LIT, feeding ? owner : null, false, 0, new Vec3(at.x, home.y, at.z), 0, 2.3, 0, ticks, total);
    }
}

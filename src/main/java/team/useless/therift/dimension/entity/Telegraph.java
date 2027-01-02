package team.useless.therift.dimension.entity;

import team.useless.therift.dimension.network.ZonePayload;
import team.useless.therift.dimension.network.ZonePayload.Shape;
import team.useless.therift.dimension.network.ZonePayload.Tint;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Attack warnings reserved for the bosses and the stone watcher (asked by the team, 2 January 2027): an ordinary monster warns by its gesture, its
 * sound and its particles, never by a zone on the ground. The traps of a room may use them. Each struck zone is drawn on the ground and fills until the blow, at the exact moment it is full. Red everywhere the blow
 * hits, and nothing where one is sheltered: never a green mark (asked by the team). The drawing is on the client, one packet per attack is enough.
 */
public final class Telegraph {
    private static final double SEEN = 96;

    private final ServerLevel level;
    private final Entity owner;
    private final Vec3 home;
    private final float radius;

    /** @param home middle of the arena, on the ground: nothing is drawn more than {@code radius} blocks away */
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

    /** Circle on the ground, at a fixed spot. */
    void circle(Vec3 at, double size, int ticks) {
        send(Shape.CIRCLE, Tint.DANGER, null, false, 0, new Vec3(at.x, home.y, at.z), 0, size, 0, ticks, ticks);
    }

    /** Circle that follows {@code on}, {@code ahead} blocks in front. */
    void follow(Entity on, double ahead, double size, int ticks) {
        send(Shape.CIRCLE, Tint.DANGER, on, true, 0, new Vec3(ahead, home.y, 0), 0, size, 0, ticks, ticks);
    }

    /** Sector in front of the owner, turning with it. */
    void cone(double size, double half, int ticks) {
        send(Shape.CONE, Tint.DANGER, owner, true, 0, new Vec3(0, home.y, 0), 0, size, half, ticks, ticks);
    }

    /** Secteur fixe, tourne vers {@code to}. */
    void cone(Vec3 to, double size, double half, int ticks) {
        send(Shape.CONE, Tint.DANGER, owner, false, 0, new Vec3(owner.getX(), home.y, owner.getZ()),
                Math.atan2(to.z - owner.getZ(), to.x - owner.getX()), size, half, ticks, ticks);
    }

    /** Corridor in front of the owner, up to the wall. */
    void lane(double half, int ticks) {
        send(Shape.LANE, Tint.DANGER, owner, true, 0, new Vec3(0, home.y, 0), 0, radius * 2, half, ticks, ticks);
    }

    /** Straight lane between two fixed points, {@code half} blocks on each side. */
    void lane(Vec3 from, Vec3 to, double half, int ticks) {
        send(Shape.LANE, Tint.DANGER, null, false, 0, new Vec3(from.x, home.y, from.z), Math.atan2(to.z - from.z, to.x - from.x), from.distanceTo(to), half, ticks, ticks);
    }

    /**
     * The whole arena, except the {@code safe} cells (see {@link ZonePayload}); clears if the attack is interrupted.
     */
    void arena(int ticks, byte[] safe) {
        send(Shape.CIRCLE, Tint.DANGER, owner, false, 0, home, 0, radius, 0, ticks, ticks, safe);
    }

    /**
     * Circle under {@code prey}, visible only as long as a beam of energy holds them: it disappears as soon as they are
     * sheltered.
     */
    void grip(Entity prey, double size, int ticks) {
        send(Shape.CIRCLE, Tint.DANGER, prey, true, owner.getId(), new Vec3(0, home.y, 0), 0, size, 0, ticks, ticks);
    }

    /** Electrified slab, {@code half} radians on either side of {@code yaw}. */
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

    /** Beam of energy to {@code prey}; to be sent again as long as it lasts. */
    void beam(Entity prey, int ticks) {
        send(Shape.BEAM, Tint.DANGER, owner, false, prey.getId(), home, 0, 0, 0, ticks, ticks);
    }

    /** Dial of a puzzle, against a wall; to be sent again from time to time, like a coil. */
    void clock(Vec3 at, double yaw, int ticks, int total) {
        send(Shape.CLOCK, Tint.LIT, owner, false, 0, at, yaw, 1.7, 0, ticks, total);
    }

    /** Live coil; {@code feeding}: it feeds the owner. To be sent again from time to time for newcomers. */
    void coil(Vec3 at, boolean feeding, int ticks, int total) {
        send(Shape.COIL, feeding ? Tint.CHARGE : Tint.LIT, feeding ? owner : null, false, 0, new Vec3(at.x, home.y, at.z), 0, 2.3, 0, ticks, total);
    }
}

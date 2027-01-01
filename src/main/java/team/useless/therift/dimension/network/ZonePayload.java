package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: a combat zone to draw ({@code client/ZoneRenderer}), sent by {@code entity/Telegraph}.
 * @param owner    entity whose death or change of attack clears the zone (0: none)
 * @param anchored the zone follows its owner: {@code x} is then a distance in front of it, {@code y} the height of the ground
 * @param target   {@link Shape#BEAM}: the other end
 * @param yaw      direction, in radians: (cos, sin)
 * @param size     radius or length; for a wave, its starting radius
 * @param width    half-angle, half-width, or speed of a wave
 * @param ticks    time left, out of {@code total}
 * @param clipR    nothing is drawn beyond this distance from (clipX, clipZ)
 * @param safe     {@link Shape#CIRCLE} over the whole arena: half-block cells where one is sheltered, left empty (one bit per cell,
 * {@link #cells} per side, around (clipX, clipZ)); empty if there are none
 */
public record ZonePayload(Shape shape, Tint tint, int owner, boolean anchored, int target, double x, double y, double z, float yaw, float size, float width,
                          int ticks, int total, double clipX, double clipZ, float clipR, byte[] safe) implements CustomPacketPayload {
    public ZonePayload(Shape shape, Tint tint, int owner, boolean anchored, int target, double x, double y, double z, float yaw, float size, float width,
                       int ticks, int total, double clipX, double clipZ, float clipR) {
        this(shape, tint, owner, anchored, target, x, y, z, yaw, size, width, ticks, total, clipX, clipZ, clipR, new byte[0]);
    }

    /** Half-block cells along one side of the arena. */
    public static int cells(double radius) {
        return 4 * (int) Math.ceil(radius);
    }

    public enum Shape {
        CIRCLE, CONE, LANE, ELECTRIC,
        /** Ground wave, to be jumped. */
        WAVE,
        /** Blast, cut by the pillars. */
        BURST,
        BEAM,
        /** Live coil: arcs, countdown, and an arc to its owner if there is one. */
        COIL,
        /** Time of a puzzle: dial against a wall, facing {@code yaw}, that empties. */
        CLOCK
    }

    public enum Tint {
        DANGER(0xFF3B5C), CHARGE(0xFF4A3A), LIT(0x5CC8FF), LIGHT(0xFFD9F2);

        public final int color;

        Tint(int color) {
            this.color = color;
        }
    }

    public static final Type<ZonePayload> TYPE = new Type<>(TheRift.id("zone"));

    public static final StreamCodec<FriendlyByteBuf, ZonePayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeEnum(p.shape).writeEnum(p.tint).writeVarInt(p.owner).writeBoolean(p.anchored);
                buf.writeVarInt(p.target);
                buf.writeDouble(p.x).writeDouble(p.y).writeDouble(p.z).writeFloat(p.yaw).writeFloat(p.size).writeFloat(p.width);
                buf.writeVarInt(p.ticks).writeVarInt(p.total).writeDouble(p.clipX).writeDouble(p.clipZ).writeFloat(p.clipR);
                buf.writeByteArray(p.safe);
            },
            buf -> new ZonePayload(buf.readEnum(Shape.class), buf.readEnum(Tint.class), buf.readVarInt(), buf.readBoolean(), buf.readVarInt(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readByteArray(8192)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

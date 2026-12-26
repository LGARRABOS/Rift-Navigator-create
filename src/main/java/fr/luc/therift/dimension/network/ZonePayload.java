package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Serveur vers client : une zone de combat a dessiner ({@code client/ZoneRenderer}), envoyee par {@code entity/Telegraph}.
 *
 * @param owner    entite dont la mort ou le changement d'attaque efface la zone (0 : aucune)
 * @param anchored la zone suit son proprietaire : {@code x} est alors une distance devant lui, {@code y} la hauteur du sol
 * @param target   {@link Shape#BEAM} : l'autre bout
 * @param yaw      direction, en radians : (cos, sin)
 * @param size     rayon ou longueur ; pour une onde, son rayon de depart
 * @param width    demi-angle, demi-largeur, ou vitesse d'une onde
 * @param ticks    temps restant, sur {@code total}
 * @param clipR    rien n'est dessine a plus de cette distance de (clipX, clipZ)
 * @param safe     {@link Shape#CIRCLE} sur toute l'arene : cases d'un demi-bloc ou l'on est a l'abri, laissees vides (un bit par case,
 *                 {@link #cells} par cote, autour de (clipX, clipZ)) ; vide s'il n'y en a pas
 */
public record ZonePayload(Shape shape, Tint tint, int owner, boolean anchored, int target, double x, double y, double z, float yaw, float size, float width,
                          int ticks, int total, double clipX, double clipZ, float clipR, byte[] safe) implements CustomPacketPayload {
    public ZonePayload(Shape shape, Tint tint, int owner, boolean anchored, int target, double x, double y, double z, float yaw, float size, float width,
                       int ticks, int total, double clipX, double clipZ, float clipR) {
        this(shape, tint, owner, anchored, target, x, y, z, yaw, size, width, ticks, total, clipX, clipZ, clipR, new byte[0]);
    }

    /** Cases d'un demi-bloc sur un cote de l'arene. */
    public static int cells(double radius) {
        return 4 * (int) Math.ceil(radius);
    }

    public enum Shape {
        CIRCLE, CONE, LANE, ELECTRIC,
        /** Onde au sol, a sauter. */
        WAVE,
        /** Souffle, coupe par les piliers. */
        BURST,
        BEAM,
        /** Bobine sous tension : arcs, compte a rebours, et un arc vers son proprietaire s'il y en a un. */
        COIL,
        /** Temps d'une enigme : cadran contre un mur, tourne vers {@code yaw}, qui se vide. */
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

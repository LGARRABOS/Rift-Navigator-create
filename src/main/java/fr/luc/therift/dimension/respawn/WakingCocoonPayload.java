package fr.luc.therift.dimension.respawn;

import fr.luc.therift.TheRift;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Serveur vers client : cocon de pierre du voyage par la carte ({@link WakingTrip}), dessine par {@code client/WakingCocoonClient}. */
public record WakingCocoonPayload(int step, int entity, Vec3 pos, float yaw) implements CustomPacketPayload {
    /** Il se referme sur ce joueur ; annule ; le voyageur est deplace (pour lui seul) ; ce qu'en voient les autres, la d'ou il part et la ou il arrive. */
    public static final int CLOSE = 0, CUT = 1, COVER = 2, LEAVE = 3, ARRIVE = 4;
    /** Duree du clip « close ». */
    public static final int CLOSE_TICKS = 40;

    public static final Type<WakingCocoonPayload> TYPE = new Type<>(TheRift.id("waking_cocoon"));
    private static final StreamCodec<ByteBuf, Vec3> POS = StreamCodec.composite(ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y,
            ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    public static final StreamCodec<ByteBuf, WakingCocoonPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, WakingCocoonPayload::step,
            ByteBufCodecs.INT, WakingCocoonPayload::entity, POS, WakingCocoonPayload::pos, ByteBufCodecs.FLOAT, WakingCocoonPayload::yaw, WakingCocoonPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

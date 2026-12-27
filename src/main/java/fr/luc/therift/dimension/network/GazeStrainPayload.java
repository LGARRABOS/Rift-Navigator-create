package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur vers client : ce que le joueur a deja subi du regard, de 0 a 1 (1 : la faille le rejette). */
public record GazeStrainPayload(float strain) implements CustomPacketPayload {
    public static final Type<GazeStrainPayload> TYPE = new Type<>(TheRift.id("gaze_strain"));
    public static final StreamCodec<ByteBuf, GazeStrainPayload> CODEC = ByteBufCodecs.FLOAT.map(GazeStrainPayload::new, GazeStrainPayload::strain);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

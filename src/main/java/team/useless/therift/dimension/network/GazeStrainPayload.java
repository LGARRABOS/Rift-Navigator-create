package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: what the player has already endured from the gaze, from 0 to 1 (1: the rift expels them). */
public record GazeStrainPayload(float strain) implements CustomPacketPayload {
    public static final Type<GazeStrainPayload> TYPE = new Type<>(TheRift.id("gaze_strain"));
    public static final StreamCodec<ByteBuf, GazeStrainPayload> CODEC = ByteBufCodecs.FLOAT.map(GazeStrainPayload::new, GazeStrainPayload::strain);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

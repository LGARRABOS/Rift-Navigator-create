package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the player skips the scene of the eye or the cutscene. */
public record VoiceSkipPayload() implements CustomPacketPayload {
    public static final Type<VoiceSkipPayload> TYPE = new Type<>(TheRift.id("voice_skip"));
    public static final StreamCodec<FriendlyByteBuf, VoiceSkipPayload> CODEC = StreamCodec.unit(new VoiceSkipPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

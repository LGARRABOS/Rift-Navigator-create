package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: plays a scene of the final boss's voice ({@code client/RiftVoiceOverlay}).
 * @param lines translation keys of the lines, in order
 * @param chat  key of the message shown in chat at the end, or empty
 */
public record VoicePayload(List<String> lines, String chat) implements CustomPacketPayload {
    public static final Type<VoicePayload> TYPE = new Type<>(TheRift.id("voice"));
    public static final StreamCodec<FriendlyByteBuf, VoicePayload> CODEC = StreamCodec.of((buf, p) -> {
        buf.writeCollection(p.lines(), FriendlyByteBuf::writeUtf);
        buf.writeUtf(p.chat());
    }, buf -> new VoicePayload(buf.readList(FriendlyByteBuf::readUtf), buf.readUtf()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

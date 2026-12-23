package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Serveur vers client : joue une scene de la voix du boss final ({@code client/RiftVoiceOverlay}).
 *
 * @param lines cles de traduction des repliques, dans l'ordre
 * @param chat  cle du message affiche dans le chat a la fin, ou vide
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

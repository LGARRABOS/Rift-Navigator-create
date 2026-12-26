package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client vers serveur : le joueur passe la scene de l'oeil ou la cinematique. */
public record VoiceSkipPayload() implements CustomPacketPayload {
    public static final Type<VoiceSkipPayload> TYPE = new Type<>(TheRift.id("voice_skip"));
    public static final StreamCodec<FriendlyByteBuf, VoiceSkipPayload> CODEC = StreamCodec.unit(new VoiceSkipPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

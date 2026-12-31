package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur vers client : un habitant parle, avec son portrait ({@code client/TalkOverlay}). */
public record TalkPayload(String folk, Component line) implements CustomPacketPayload {
    public static final Type<TalkPayload> TYPE = new Type<>(TheRift.id("talk"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TalkPayload> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, TalkPayload::folk,
            ComponentSerialization.TRUSTED_STREAM_CODEC, TalkPayload::line, TalkPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

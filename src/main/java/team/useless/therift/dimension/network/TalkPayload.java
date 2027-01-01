package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: a resident speaks, with their portrait ({@code client/TalkOverlay}). */
public record TalkPayload(String folk, Component line) implements CustomPacketPayload {
    public static final Type<TalkPayload> TYPE = new Type<>(TheRift.id("talk"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TalkPayload> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, TalkPayload::folk,
            ComponentSerialization.TRUSTED_STREAM_CODEC, TalkPayload::line, TalkPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

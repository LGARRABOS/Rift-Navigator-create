package team.useless.therift.navigation.network;

import team.useless.therift.TheRift;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: announcement in the middle of the screen, for {@code ticks} (see client/RiftBanner). */
public record BannerPayload(Component text, int ticks) implements CustomPacketPayload {
    public static final Type<BannerPayload> TYPE = new Type<>(TheRift.id("banner"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BannerPayload> CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, BannerPayload::text,
            ByteBufCodecs.VAR_INT, BannerPayload::ticks,
            BannerPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

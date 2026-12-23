package fr.luc.therift.navigation.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur vers client : annonce au milieu de l'ecran, pendant {@code ticks} (voir client/RiftBanner). */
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

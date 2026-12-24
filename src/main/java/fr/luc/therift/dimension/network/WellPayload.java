package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur vers client, chaque seconde passee dans le puits du Gardien : garde son vent ({@code client/WellWind}). Le client ne connait pas le plan du donjon. */
public record WellPayload() implements CustomPacketPayload {
    public static final Type<WellPayload> TYPE = new Type<>(TheRift.id("well"));
    public static final StreamCodec<FriendlyByteBuf, WellPayload> CODEC = StreamCodec.unit(new WellPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Serveur vers client, plusieurs fois par seconde : ce joueur porte une braise du temple ({@code client/CarriedEmber}).
 *
 * @param life ce qui lui reste, sur 100
 */
public record EmberPayload(int player, int life) implements CustomPacketPayload {
    public static final Type<EmberPayload> TYPE = new Type<>(TheRift.id("ember"));
    public static final StreamCodec<FriendlyByteBuf, EmberPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EmberPayload::player, ByteBufCodecs.VAR_INT, EmberPayload::life, EmberPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

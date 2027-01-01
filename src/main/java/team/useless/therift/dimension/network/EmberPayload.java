package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client, several times per second: this player carries an ember of the temple ({@code client/CarriedEmber}).
 * @param life what is left of it, out of 100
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

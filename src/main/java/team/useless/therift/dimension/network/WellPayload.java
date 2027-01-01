package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client, every second spent in the Guardian's shaft: keeps its wind going ({@code client/WellWind}). The client does not know the plan of the
 * dungeon.
 */
public record WellPayload() implements CustomPacketPayload {
    public static final Type<WellPayload> TYPE = new Type<>(TheRift.id("well"));
    public static final StreamCodec<FriendlyByteBuf, WellPayload> CODEC = StreamCodec.unit(new WellPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

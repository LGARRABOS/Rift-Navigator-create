package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: state of The Rift's weather ({@code world/RiftWeather}): offset of the pulse (sleep) and storm in
 * progress (start and end times, 0 without a storm).
 */
public record RiftStatePayload(long pulseOffset, long stormStart, long stormEnd) implements CustomPacketPayload {

    public static final Type<RiftStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, "rift_state"));

    public static final StreamCodec<FriendlyByteBuf, RiftStatePayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarLong(p.pulseOffset());
                buf.writeVarLong(p.stormStart());
                buf.writeVarLong(p.stormEnd());
            },
            buf -> new RiftStatePayload(buf.readVarLong(), buf.readVarLong(), buf.readVarLong()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

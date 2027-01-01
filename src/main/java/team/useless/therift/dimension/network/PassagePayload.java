package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: the player is about to cross a rift (jumping ship, or traveller on foot). The client covers the
 * jump with the vortex ({@code client/RiftPassage}) instead of the loading screen.
 * @param minMillis  minimum length of the vortex, in milliseconds (according to distance)
 * @param otherLevel the player changes worlds (the vortex waits for the new world)
 * @param wreck      diverted jump: the vortex turns red, with jolts and alarm
 */
public record PassagePayload(int minMillis, boolean otherLevel, boolean wreck) implements CustomPacketPayload {

    public static final Type<PassagePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, "passage"));

    public static final StreamCodec<FriendlyByteBuf, PassagePayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.minMillis());
                buf.writeBoolean(p.otherLevel());
                buf.writeBoolean(p.wreck());
            },
            buf -> new PassagePayload(buf.readVarInt(), buf.readBoolean(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

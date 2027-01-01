package fr.luc.therift.navigation.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: the player's ship has just jumped. For {@code ticks} ticks, the client erases the speed Sable makes
 * the player inherit from their ship (see {@link fr.luc.therift.navigation.warp.JumpInertia}).
 */
public record JumpSettlePayload(int ticks) implements CustomPacketPayload {

    public static final Type<JumpSettlePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, "jump_settle"));

    public static final StreamCodec<FriendlyByteBuf, JumpSettlePayload> CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeVarInt(payload.ticks()),
            buf -> new JumpSettlePayload(buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

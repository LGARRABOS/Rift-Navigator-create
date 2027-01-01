package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: the player is in a dungeon, or leaves one; the dark phase does not enter it ({@code dungeon/DungeonCalm}). */
public record CalmPayload(boolean calm) implements CustomPacketPayload {
    public static final Type<CalmPayload> TYPE = new Type<>(TheRift.id("calm"));
    public static final StreamCodec<FriendlyByteBuf, CalmPayload> CODEC = ByteBufCodecs.BOOL.map(CalmPayload::new, CalmPayload::calm).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

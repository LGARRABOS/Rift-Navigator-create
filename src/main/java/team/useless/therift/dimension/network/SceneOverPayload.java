package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the scene that froze the player is over, their gadgets work again. */
public record SceneOverPayload() implements CustomPacketPayload {
    public static final Type<SceneOverPayload> TYPE = new Type<>(TheRift.id("scene_over"));
    public static final StreamCodec<FriendlyByteBuf, SceneOverPayload> CODEC = StreamCodec.unit(new SceneOverPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the scene stops under the black until the scenery arrives, then resumes ({@code rift/SceneView#pause}). */
public record ScenePausePayload(boolean paused) implements CustomPacketPayload {
    public static final Type<ScenePausePayload> TYPE = new Type<>(TheRift.id("scene_pause"));
    public static final StreamCodec<FriendlyByteBuf, ScenePausePayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, ScenePausePayload::paused,
            ScenePausePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

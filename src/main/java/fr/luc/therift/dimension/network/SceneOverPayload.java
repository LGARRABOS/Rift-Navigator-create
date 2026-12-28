package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client vers serveur : la scene qui figeait le joueur est finie, ses gadgets remarchent. */
public record SceneOverPayload() implements CustomPacketPayload {
    public static final Type<SceneOverPayload> TYPE = new Type<>(TheRift.id("scene_over"));
    public static final StreamCodec<FriendlyByteBuf, SceneOverPayload> CODEC = StreamCodec.unit(new SceneOverPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

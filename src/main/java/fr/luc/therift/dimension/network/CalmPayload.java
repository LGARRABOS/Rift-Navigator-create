package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur vers client : le joueur est dans un donjon, ou en sort ; la phase sombre n'y entre pas ({@code dungeon/DungeonCalm}). */
public record CalmPayload(boolean calm) implements CustomPacketPayload {
    public static final Type<CalmPayload> TYPE = new Type<>(TheRift.id("calm"));
    public static final StreamCodec<FriendlyByteBuf, CalmPayload> CODEC = ByteBufCodecs.BOOL.map(CalmPayload::new, CalmPayload::calm).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client vers serveur : une decision prise sur l'ecran de la ville ({@code town/TownView}). */
public record TownActionPayload(String what, String who, String value) implements CustomPacketPayload {
    public static final Type<TownActionPayload> TYPE = new Type<>(TheRift.id("town_action"));
    private static final StreamCodec<ByteBuf, String> WORD = ByteBufCodecs.stringUtf8(32);
    public static final StreamCodec<ByteBuf, TownActionPayload> CODEC = StreamCodec.composite(WORD, TownActionPayload::what, WORD, TownActionPayload::who,
            WORD, TownActionPayload::value, TownActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

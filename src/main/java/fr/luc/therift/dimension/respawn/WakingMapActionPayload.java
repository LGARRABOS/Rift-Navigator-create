package fr.luc.therift.dimension.respawn;

import fr.luc.therift.TheRift;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client vers serveur : partir vers cette pierre, ou la renommer si un nom est donne. Cle vide : ouvrir la carte portee (touche). */
public record WakingMapActionPayload(String key, Optional<String> name) implements CustomPacketPayload {
    public static final Type<WakingMapActionPayload> TYPE = new Type<>(TheRift.id("waking_map_action"));
    public static final StreamCodec<ByteBuf, WakingMapActionPayload> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), WakingMapActionPayload::key,
            ByteBufCodecs.optional(ByteBufCodecs.stringUtf8(64)), WakingMapActionPayload::name, WakingMapActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

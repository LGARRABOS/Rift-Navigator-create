package fr.luc.therift.dimension.respawn;

import fr.luc.therift.TheRift;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Serveur vers client : un carreau de terrain au bloc pres ({@link WakingDetail}), compresse, sans ce que le joueur n'a pas vu. */
public record WakingDetailPayload(ResourceLocation world, long plate, byte[] columns) implements CustomPacketPayload {
    public static final Type<WakingDetailPayload> TYPE = new Type<>(TheRift.id("waking_detail"));
    public static final StreamCodec<ByteBuf, WakingDetailPayload> CODEC = StreamCodec.composite(ResourceLocation.STREAM_CODEC, WakingDetailPayload::world,
            ByteBufCodecs.VAR_LONG, WakingDetailPayload::plate, ByteBufCodecs.byteArray(40000), WakingDetailPayload::columns, WakingDetailPayload::new);

    /** Client vers serveur : carreaux que la carte montre de pres, chacun avec l'empreinte de ce que le client en a deja (0 : rien). */
    public record Ask(List<Wanted> plates) implements CustomPacketPayload {
        public static final int MOST = 256;
        public static final Type<Ask> TYPE = new Type<>(TheRift.id("waking_detail_ask"));
        public static final StreamCodec<ByteBuf, Ask> CODEC = StreamCodec.composite(Wanted.CODEC.apply(ByteBufCodecs.list(MOST)), Ask::plates, Ask::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Wanted(long plate, int print) {
        static final StreamCodec<ByteBuf, Wanted> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Wanted::plate, ByteBufCodecs.INT, Wanted::print, Wanted::new);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

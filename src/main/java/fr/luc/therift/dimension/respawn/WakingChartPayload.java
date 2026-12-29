package fr.luc.therift.dimension.respawn;

import fr.luc.therift.TheRift;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Serveur vers client : une feuille de terrain ({@link WakingChart}), compressee, sans ce que le joueur n'a pas vu. */
public record WakingChartPayload(ResourceLocation world, long sheet, byte[] cells) implements CustomPacketPayload {
    public static final Type<WakingChartPayload> TYPE = new Type<>(TheRift.id("waking_chart"));
    public static final StreamCodec<ByteBuf, WakingChartPayload> CODEC = StreamCodec.composite(ResourceLocation.STREAM_CODEC, WakingChartPayload::world,
            ByteBufCodecs.VAR_LONG, WakingChartPayload::sheet, ByteBufCodecs.byteArray(16384), WakingChartPayload::cells, WakingChartPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

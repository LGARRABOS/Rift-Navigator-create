package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.invasion.District;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/** Serveur vers client, a chaque changement : l'etat de chaque quartier, dans l'ordre de {@link DistrictsPayload}. */
public record DistrictStatePayload(List<District.Status> states) implements CustomPacketPayload {
    public static final Type<DistrictStatePayload> TYPE = new Type<>(TheRift.id("district_state"));

    public static final StreamCodec<FriendlyByteBuf, DistrictStatePayload> CODEC = StreamCodec.of(
            (buf, p) -> buf.writeCollection(p.states, (out, state) -> state.write(out)),
            buf -> new DistrictStatePayload(buf.readCollection(ArrayList::new, District.Status::read)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

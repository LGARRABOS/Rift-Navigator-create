package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Serveur vers client : etat du temps de The Rift ({@code world/RiftWeather}) : decalage de la pulsation (sommeil) et
 * tempete en cours (heures de debut et de fin, 0 sans tempete).
 */
public record RiftStatePayload(long pulseOffset, long stormStart, long stormEnd) implements CustomPacketPayload {

    public static final Type<RiftStatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, "rift_state"));

    public static final StreamCodec<FriendlyByteBuf, RiftStatePayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarLong(p.pulseOffset());
                buf.writeVarLong(p.stormStart());
                buf.writeVarLong(p.stormEnd());
            },
            buf -> new RiftStatePayload(buf.readVarLong(), buf.readVarLong(), buf.readVarLong()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

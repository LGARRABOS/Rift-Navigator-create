package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Serveur vers client : ou en est l'invasion, pour sa musique ({@code invasion/InvasionMusic}).
 *
 * @param hunt chasse des cristaux (musique nerveuse) plutot qu'un quartier a prendre (musique lourde)
 * @param left ticks avant la premiere vague, pendant l'alerte seulement
 */
public record InvasionMusicPayload(Cue cue, boolean hunt, int left) implements CustomPacketPayload {
    public enum Cue {
        NONE, ALERT, FIGHT, WON, LOST
    }

    public static final Type<InvasionMusicPayload> TYPE = new Type<>(TheRift.id("invasion_music"));
    public static final StreamCodec<FriendlyByteBuf, InvasionMusicPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> Cue.values()[Math.floorMod(i, Cue.values().length)], Cue::ordinal), InvasionMusicPayload::cue,
            ByteBufCodecs.BOOL, InvasionMusicPayload::hunt, ByteBufCodecs.VAR_INT, InvasionMusicPayload::left, InvasionMusicPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

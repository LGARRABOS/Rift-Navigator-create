package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: where the invasion stands, for its music ({@code invasion/InvasionMusic}).
 * @param hunt hunt of the crystals (nervous music) rather than a quarter to take (heavy music)
 * @param left ticks before the first wave, during the alert only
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

package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * Server to client: the player's camera leaves their eyes and follows a path ({@code client/SceneCamera}).
 * @param keys   steps of the path, in order; the camera passes through each without stopping; two steps in the same place make a pause
 * @param length duration in ticks, before returning to the player
 * @param entry  way of leaving the player's eyes
 * @param start  game time when the path begins, to follow what moves on the server; -1: as soon as possible
 * @param aboard player aboard a ship: they follow its movement, the client does not hold them in place
 * @param cut    the camera moves to another place at this tick, under full black; -1: a single path. The last step before and the first after (at
 * this tick) are not linked
 * @param timed  the server does something at a fixed time after the change of place: the scene does not wait for the scenery to be ready
 * @param more   another scene follows ({@code Cinematic.next}): at the end, the client stays in the black and asks for it; it has {@code cut} 0
 */
public record ScenePayload(List<Key> keys, int length, Entry entry, long start, boolean aboard, int cut, boolean timed, boolean more) implements CustomPacketPayload {
    /** Fade to black; hard cut; or at the exit of the vortex, under its white flash. */
    public enum Entry {
        FADE, CUT, VORTEX
    }

    public ScenePayload(List<Key> keys, int length, Entry entry, long start, boolean aboard) {
        this(keys, length, entry, start, aboard, -1);
    }

    public ScenePayload(List<Key> keys, int length, Entry entry, long start, boolean aboard, int cut) {
        this(keys, length, entry, start, aboard, cut, false, false);
    }

    public ScenePayload onTime() {
        return new ScenePayload(keys, length, entry, start, aboard, cut, true, more);
    }

    public ScenePayload followed() {
        return new ScenePayload(keys, length, entry, start, aboard, cut, timed, true);
    }

    public ScenePayload(List<Key> keys, int length) {
        this(keys, length, Entry.FADE, -1, false);
    }

    /**
     * @param tick  moment of the step
     * @param at    position of the camera
     * @param look  point looked at
     * @param shake shaking, in blocks; only for a shock of a few ticks: any longer, it is unpleasant (the team, 27 December 2026)
     */
    public record Key(int tick, Vec3 at, Vec3 look, float shake) {
    }

    public static final Type<ScenePayload> TYPE = new Type<>(TheRift.id("scene"));
    public static final StreamCodec<FriendlyByteBuf, ScenePayload> CODEC = StreamCodec.of((buf, p) -> {
        buf.writeCollection(p.keys(), (b, key) -> {
            b.writeVarInt(key.tick());
            b.writeVec3(key.at());
            b.writeVec3(key.look());
            b.writeFloat(key.shake());
        });
        buf.writeVarInt(p.length());
        buf.writeEnum(p.entry());
        buf.writeVarLong(p.start());
        buf.writeBoolean(p.aboard());
        buf.writeVarInt(p.cut());
        buf.writeBoolean(p.timed());
        buf.writeBoolean(p.more());
    }, buf -> new ScenePayload(buf.readList(b -> new Key(b.readVarInt(), b.readVec3(), b.readVec3(), b.readFloat())), buf.readVarInt(),
            buf.readEnum(Entry.class), buf.readVarLong(), buf.readBoolean(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

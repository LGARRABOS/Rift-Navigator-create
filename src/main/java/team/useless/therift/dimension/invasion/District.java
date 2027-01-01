package team.useless.therift.dimension.invasion;

import team.useless.therift.dimension.network.DistrictStatePayload;
import team.useless.therift.dimension.network.DistrictsPayload;
import team.useless.therift.dimension.village.Quarter;
import team.useless.therift.dimension.village.QuarterServices;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** What the players of The Rift know of the quarters: place, state, progress of a capture or a recapture. Read on the client by {@code client/Districts}. */
public final class District {
    public enum State {
        CALM,
        /** The lookout saw the attack coming. */ ALERT,
        /** Monsters arrive, wave after wave. */ ATTACKED,
        /** The graft is planted and growing. */ CAPTURING,
        /** Captured, the chief protects the graft. */ TAKEN,
        /** Captured, the graft is exposed. */ EXPOSED;

        public boolean isTaken() {
            return this == TAKEN || this == EXPOSED;
        }

        public boolean isFight() {
            return this == ATTACKED || this == CAPTURING;
        }
    }

    /**
     * @param attacker who attacks or holds, {@code null} otherwise
     * @param since    start and end of what is progressing, in game time: alert, or growing graft
     * @param amount   health of the graft (captured), or number of the wave (attack)
     * @param focus    what must be reached: the core, or the graft
     * @param ready    the service awaits someone; otherwise, minutes before it returns, 0 if there is nothing to wait
     * for
     * @param rebuilt  the town has raised it again; otherwise it is only a ruin, and nothing announces it while it is
     * calm
     */
    public record Status(State state, @Nullable Attacker attacker, long since, long until, float amount, BlockPos focus, boolean ready, int minutes, boolean rebuilt) {
        /** A ruin of no interest: no name, no boundary, no posts, no sign for whoever walks there (the team, 31 December 2026). */
        public boolean isSilent() {
            return !rebuilt && state == State.CALM;
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeEnum(state);
            buf.writeByte(attacker == null ? -1 : attacker.ordinal());
            buf.writeVarLong(since);
            buf.writeVarLong(until);
            buf.writeFloat(amount);
            buf.writeBlockPos(focus);
            buf.writeBoolean(ready);
            buf.writeVarInt(minutes);
            buf.writeBoolean(rebuilt);
        }

        public static Status read(FriendlyByteBuf buf) {
            final State state = buf.readEnum(State.class);
            final int who = buf.readByte();
            return new Status(state, who < 0 ? null : Attacker.values()[who], buf.readVarLong(), buf.readVarLong(), buf.readFloat(), buf.readBlockPos(), buf.readBoolean(), buf.readVarInt(), buf.readBoolean());
        }
    }

    private static final int EVERY = 5;
    private static List<Status> sent = List.of();
    private static List<Quarter> known = List.of();
    /** Players who have received the place of the quarters since they arrived. */
    private static final Set<UUID> TOLD = new HashSet<>();

    private District() {
    }

    static void clear() {
        sent = List.of();
        known = List.of();
        TOLD.clear();
    }

    /** A player who left or died receives everything again: their client changed worlds. */
    static void forget(UUID player) {
        TOLD.remove(player);
    }

    static void tick(ServerLevel level) {
        if (level.getGameTime() % EVERY != 0) {
            return;
        }
        final List<Quarter> all = QuarterServices.built(level) ? Quarter.all() : List.of();
        if (all != known) {
            known = all;
            TOLD.clear();
        }
        TOLD.removeIf(id -> !(level.getPlayerByUUID(id) instanceof ServerPlayer));
        final List<Status> now = all.stream().map(q -> Invasion.statusOf(level, q)).toList();
        final boolean changed = !now.equals(sent);
        sent = now;
        for (ServerPlayer player : level.players()) {
            final boolean fresh = TOLD.add(player.getUUID());
            if (fresh) {
                PacketDistributor.sendToPlayer(player, new DistrictsPayload(all.stream().map(q -> new DistrictsPayload.Shape(q.id(), q.service(), q.box(), q.mask(), q.heart(), q.color(), q.useful())).toList()));
            }
            if (fresh || changed) {
                PacketDistributor.sendToPlayer(player, new DistrictStatePayload(now));
            }
        }
    }

    /** Nothing announces this quarter: a ruin nobody has raised again. */
    public static boolean isSilent(ServerLevel level, Quarter quarter) {
        return Invasion.statusOf(level, quarter).isSilent();
    }

    /** State shown by the posts: 0 calm, 1 attacked, 2 captured. */
    public static int mark(ServerLevel level, Quarter quarter) {
        final State state = RiftWorld.isRift(level) ? Invasion.statusOf(level, quarter).state() : State.CALM;
        return state.isTaken() ? 2 : state == State.CALM ? 0 : 1;
    }
}

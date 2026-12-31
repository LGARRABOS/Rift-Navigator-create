package fr.luc.therift.dimension.invasion;

import fr.luc.therift.dimension.network.DistrictStatePayload;
import fr.luc.therift.dimension.network.DistrictsPayload;
import fr.luc.therift.dimension.village.Quarter;
import fr.luc.therift.dimension.village.QuarterServices;
import fr.luc.therift.dimension.world.RiftWorld;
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

/** Ce que les joueurs de The Rift savent des quartiers : place, etat, avancement d'une prise ou d'une reprise. Lu chez le client par {@code client/Districts}. */
public final class District {
    public enum State {
        CALM,
        /** Le guet a vu venir l'attaque. */ ALERT,
        /** Des monstres arrivent, vague apres vague. */ ATTACKED,
        /** La greffe est plantee et pousse. */ CAPTURING,
        /** Pris, le chef protege la greffe. */ TAKEN,
        /** Pris, la greffe est a nu. */ EXPOSED;

        public boolean isTaken() {
            return this == TAKEN || this == EXPOSED;
        }

        public boolean isFight() {
            return this == ATTACKED || this == CAPTURING;
        }
    }

    /**
     * @param attacker qui attaque ou tient, {@code null} sinon
     * @param since    debut et fin de ce qui avance, en heure du jeu : alerte, ou greffe qui pousse
     * @param amount   vie de la greffe (pris), ou numero de la vague (attaque)
     * @param focus    ce qu'il faut rejoindre : le coeur, ou la greffe
     * @param ready    le service attend quelqu'un ; sinon, minutes avant qu'il revienne, 0 s'il n'y a rien a attendre
     * @param rebuilt  la ville l'a releve ; sinon ce n'est qu'une ruine, et rien ne l'annonce tant qu'il est calme
     */
    public record Status(State state, @Nullable Attacker attacker, long since, long until, float amount, BlockPos focus, boolean ready, int minutes, boolean rebuilt) {
        /** Une ruine sans histoire : ni nom, ni limite, ni bornes, ni panneau pour qui s'y promene (Luc, 31 decembre 2026). */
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
    /** Joueurs qui ont recu la place des quartiers depuis leur arrivee. */
    private static final Set<UUID> TOLD = new HashSet<>();

    private District() {
    }

    static void clear() {
        sent = List.of();
        known = List.of();
        TOLD.clear();
    }

    /** Un joueur parti ou mort recoit tout de nouveau : son client a change de monde. */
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

    /** Rien n'annonce ce quartier : une ruine que personne n'a relevee. */
    public static boolean isSilent(ServerLevel level, Quarter quarter) {
        return Invasion.statusOf(level, quarter).isSilent();
    }

    /** Etat montre par les bornes : 0 calme, 1 attaque, 2 pris. */
    public static int mark(ServerLevel level, Quarter quarter) {
        final State state = RiftWorld.isRift(level) ? Invasion.statusOf(level, quarter).state() : State.CALM;
        return state.isTaken() ? 2 : state == State.CALM ? 0 : 1;
    }
}

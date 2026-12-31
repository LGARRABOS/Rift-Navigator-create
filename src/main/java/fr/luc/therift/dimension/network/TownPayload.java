package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * Serveur vers client, chaque seconde tant que l'ecran est ouvert : toute la ville.
 *
 * @param open    ouvrir l'ecran, sinon seulement le mettre a jour
 * @param store   place pour chaque ressource ; {@code taking} : ce joueur est a l'entrepot, et peut y reprendre des objets
 * @param manages ce joueur peut depenser la reserve
 * @param journal de la page la plus recente a la plus ancienne
 */
public record TownPayload(boolean open, boolean manages, boolean operator, boolean everyone, int store, boolean taking, int[] reserve, int[] perCycle, int morale, boolean shortage, int beds,
                          List<Site> sites, List<Person> people, List<Component> journal, int unread) implements CustomPacketPayload {
    /**
     * @param why      pourquoi le niveau suivant ne peut pas commencer, vide sinon
     * @param progress pour mille du chantier en cours, -1 sans chantier
     * @param danger   0 calme, 1 attaque, 2 pris
     * @param stuck    coordonnees de ce qui gene le chantier, vide sinon
     * @param waiting  recoltes qui attendent qu'on les rapporte ; {@code full} : la place pour chacune, 0 si ce quartier ne produit rien
     */
    public record Site(String id, int level, int top, String why, int[] cost, int work, int progress, int left, int danger, String stuck, int jobs, int nextJobs, int beds, int nextBeds, int waiting, int full) {
        void write(RegistryFriendlyByteBuf buf) {
            buf.writeUtf(id).writeVarInt(level).writeVarInt(top).writeUtf(why).writeVarIntArray(cost).writeVarInt(work).writeVarInt(progress + 1).writeVarInt(left)
                    .writeVarInt(danger).writeUtf(stuck).writeVarInt(jobs).writeVarInt(nextJobs).writeVarInt(beds).writeVarInt(nextBeds).writeVarInt(waiting).writeVarInt(full);
        }

        static Site read(RegistryFriendlyByteBuf buf) {
            return new Site(buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(), buf.readVarIntArray(), buf.readVarInt(), buf.readVarInt() - 1, buf.readVarInt(),
                    buf.readVarInt(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        }
    }

    /**
     * @param healed secondes avant d'etre remis d'une blessure
     * @param at     ou le trouver
     */
    public record Person(String id, String job, String gift, String activity, int healed, BlockPos at) {
        void write(RegistryFriendlyByteBuf buf) {
            buf.writeUtf(id).writeUtf(job).writeUtf(gift).writeUtf(activity).writeVarInt(healed).writeBlockPos(at);
        }

        static Person read(RegistryFriendlyByteBuf buf) {
            return new Person(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readBlockPos());
        }
    }

    public static final Type<TownPayload> TYPE = new Type<>(TheRift.id("town"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TownPayload> CODEC = StreamCodec.of(TownPayload::write, TownPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, TownPayload p) {
        buf.writeBoolean(p.open).writeBoolean(p.manages).writeBoolean(p.operator).writeBoolean(p.everyone);
        buf.writeVarInt(p.store).writeBoolean(p.taking);
        buf.writeVarIntArray(p.reserve);
        // les gains peuvent etre negatifs
        for (int gain : p.perCycle) {
            buf.writeInt(gain);
        }
        buf.writeVarInt(p.morale).writeBoolean(p.shortage);
        buf.writeVarInt(p.beds).writeVarInt(p.sites.size());
        p.sites.forEach(site -> site.write(buf));
        buf.writeVarInt(p.people.size());
        p.people.forEach(person -> person.write(buf));
        buf.writeVarInt(p.journal.size());
        p.journal.forEach(line -> ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, line));
        buf.writeVarInt(p.unread);
    }

    private static TownPayload read(RegistryFriendlyByteBuf buf) {
        final boolean open = buf.readBoolean(), manages = buf.readBoolean(), operator = buf.readBoolean(), everyone = buf.readBoolean();
        final int store = buf.readVarInt();
        final boolean taking = buf.readBoolean();
        final int[] reserve = buf.readVarIntArray(), gains = new int[reserve.length];
        for (int i = 0; i < gains.length; i++) {
            gains[i] = buf.readInt();
        }
        final int morale = buf.readVarInt();
        final boolean shortage = buf.readBoolean();
        final int beds = buf.readVarInt();
        final List<Site> sites = new ArrayList<>();
        for (int n = buf.readVarInt(); n > 0; n--) {
            sites.add(Site.read(buf));
        }
        final List<Person> people = new ArrayList<>();
        for (int n = buf.readVarInt(); n > 0; n--) {
            people.add(Person.read(buf));
        }
        final List<Component> journal = new ArrayList<>();
        for (int n = buf.readVarInt(); n > 0; n--) {
            journal.add(ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf));
        }
        return new TownPayload(open, manages, operator, everyone, store, taking, reserve, gains, morale, shortage, beds, sites, people, journal, buf.readVarInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client, every second as long as the screen is open: the whole town.
 * @param open    open the screen, otherwise only update it
 * @param store   room for each resource; {@code taking}: this player is at the warehouse, and can take items back there
 * @param manages this player can spend the reserve
 * @param journal from the most recent page to the oldest
 */
public record TownPayload(boolean open, boolean manages, boolean operator, boolean everyone, int store, boolean taking, int[] reserve, int[] perCycle, int morale, boolean shortage, int beds,
                          List<Site> sites, List<Person> people, List<Component> journal, int unread) implements CustomPacketPayload {
    /**
     * @param why      why the next level cannot begin, empty otherwise
     * @param progress per mille of the current construction, -1 without one
     * @param danger   0 calm, 1 attack, 2 captured
     * @param stuck    coordinates of what is in the way of the construction, empty otherwise
     * @param waiting  harvests waiting to be brought back; {@code full}: the room for each, 0 if this quarter produces nothing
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
     * @param healed seconds before recovering from a wound
     * @param at     where to find them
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
        // gains can be negative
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

package fr.luc.therift.navigation.network;

import fr.luc.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Server to client: content of the console screen.
 * @param shipProblem translation key of the ship's problem (not on a ship, no emitter...), or empty
 * @param cooldown    seconds of cooldown left
 * @param shipBlocks  number of blocks of the ship (part of the cost)
 * @param energy      rotation energy to accumulate before a jump, in kSU.s
 * @param instability vague state of the rift: 0 calm, 1 unstable, 2 very unstable (shipwreck risk)
 * @param heading     heading of the ship in degrees (0 = north, clockwise), for the radar
 */
public record ConsoleViewPayload(BlockPos pos, String shipName, String shipCode, String shipProblem,
                                   int cooldown, int shipBlocks, int energy, float heading, @Nullable UUID selected,
                                   List<Entry> anchors, String dockedTo, String motherName, List<Member> fleet, int instability)
        implements CustomPacketPayload {

    /**
     * A ship of the fleet (linked, or docked to a connector anchor of this ship without being linked).
     * @param state docked (docked to this ship), away (loaded, elsewhere) or unloaded (not found)
     */
    public record Member(UUID id, String name, boolean linked, String state, String dimension, int distance) {
    }

    /**
     * A known anchor.
     * @param cost   CU the jump would withdraw from the cells in place (the price if they are not enough)
     * @param status translation key of the reason that prevents the jump (apart from the charge of the cells, which the
     * client itself compares with the cells in place), or empty
     * @param local  anchor in the ship's dimension: {@code dx} and {@code dz} place it on the radar
     * @param dx     difference in X between the ship and the anchor, in blocks
     * @param dz     difference in Z between the ship and the anchor, in blocks
     */
    public record Entry(UUID id, String name, String code, int tier, String dimension, int distance, int arrivalY,
                        int cost, String status, boolean local, int dx, int dz) {
        public boolean available() {
            return status.isEmpty();
        }
    }

    public static final Type<ConsoleViewPayload> TYPE = new Type<>(TheRift.id("console_view"));
    public static final StreamCodec<FriendlyByteBuf, ConsoleViewPayload> CODEC =
            StreamCodec.ofMember(ConsoleViewPayload::write, ConsoleViewPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeUtf(shipName);
        buf.writeUtf(shipCode);
        buf.writeUtf(shipProblem);
        buf.writeVarInt(cooldown);
        buf.writeVarInt(shipBlocks);
        buf.writeVarInt(energy);
        buf.writeFloat(heading);
        buf.writeBoolean(selected != null);
        if (selected != null) {
            buf.writeUUID(selected);
        }
        buf.writeVarInt(anchors.size());
        for (Entry e : anchors) {
            buf.writeUUID(e.id());
            buf.writeUtf(e.name());
            buf.writeUtf(e.code());
            buf.writeVarInt(e.tier());
            buf.writeUtf(e.dimension());
            buf.writeVarInt(e.distance());
            buf.writeInt(e.arrivalY());
            buf.writeVarInt(e.cost());
            buf.writeUtf(e.status());
            buf.writeBoolean(e.local());
            buf.writeInt(e.dx());
            buf.writeInt(e.dz());
        }
        buf.writeUtf(dockedTo);
        buf.writeUtf(motherName);
        buf.writeVarInt(fleet.size());
        for (Member m : fleet) {
            buf.writeUUID(m.id());
            buf.writeUtf(m.name());
            buf.writeBoolean(m.linked());
            buf.writeUtf(m.state());
            buf.writeUtf(m.dimension());
            buf.writeVarInt(m.distance());
        }
        buf.writeVarInt(instability);
    }

    private static ConsoleViewPayload read(FriendlyByteBuf buf) {
        final BlockPos pos = buf.readBlockPos();
        final String shipName = buf.readUtf();
        final String shipCode = buf.readUtf();
        final String shipProblem = buf.readUtf();
        final int cooldown = buf.readVarInt();
        final int shipBlocks = buf.readVarInt();
        final int energy = buf.readVarInt();
        final float heading = buf.readFloat();
        final UUID selected = buf.readBoolean() ? buf.readUUID() : null;
        final int count = Math.min(buf.readVarInt(), 1024);
        final List<Entry> anchors = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            anchors.add(new Entry(buf.readUUID(), buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readUtf(),
                    buf.readVarInt(), buf.readInt(), buf.readVarInt(), buf.readUtf(), buf.readBoolean(), buf.readInt(),
                    buf.readInt()));
        }
        final String dockedTo = buf.readUtf();
        final String motherName = buf.readUtf();
        final int members = Math.min(buf.readVarInt(), 256);
        final List<Member> fleet = new ArrayList<>(members);
        for (int i = 0; i < members; i++) {
            fleet.add(new Member(buf.readUUID(), buf.readUtf(), buf.readBoolean(), buf.readUtf(), buf.readUtf(),
                    buf.readVarInt()));
        }
        return new ConsoleViewPayload(pos, shipName, shipCode, shipProblem, cooldown, shipBlocks, energy, heading,
                selected, anchors, dockedTo, motherName, fleet, buf.readVarInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

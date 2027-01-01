package team.useless.therift.navigation.network;

import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Server to client: opens the settings screen of an anchor.
 * @param editable the player can change the settings (otherwise the screen shows only the rescue entrance)
 * @param rescue   the anchor opens a rescue rift to The Rift as long as the expedition lasts
 */
public record AnchorViewPayload(BlockPos pos, String code, int tier, String name, int height,
                                int minHeight, int maxHeight, boolean privateMode, List<Ship> ships,
                                boolean editable, boolean rescue)
        implements CustomPacketPayload {

    /** A ship that has learnt the anchor, and whether it is allowed in private mode. */
    public record Ship(UUID id, String name, boolean allowed) {
    }

    public static final Type<AnchorViewPayload> TYPE = new Type<>(TheRift.id("anchor_view"));
    public static final StreamCodec<FriendlyByteBuf, AnchorViewPayload> CODEC =
            StreamCodec.ofMember(AnchorViewPayload::write, AnchorViewPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeUtf(code);
        buf.writeVarInt(tier);
        buf.writeUtf(name);
        buf.writeVarInt(height);
        buf.writeVarInt(minHeight);
        buf.writeVarInt(maxHeight);
        buf.writeBoolean(privateMode);
        buf.writeVarInt(ships.size());
        for (Ship ship : ships) {
            buf.writeUUID(ship.id());
            buf.writeUtf(ship.name());
            buf.writeBoolean(ship.allowed());
        }
        buf.writeBoolean(editable);
        buf.writeBoolean(rescue);
    }

    private static AnchorViewPayload read(FriendlyByteBuf buf) {
        final BlockPos pos = buf.readBlockPos();
        final String code = buf.readUtf();
        final int tier = buf.readVarInt();
        final String name = buf.readUtf();
        final int height = buf.readVarInt();
        final int minHeight = buf.readVarInt();
        final int maxHeight = buf.readVarInt();
        final boolean privateMode = buf.readBoolean();
        final int count = Math.min(buf.readVarInt(), 256);
        final List<Ship> ships = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            ships.add(new Ship(buf.readUUID(), buf.readUtf(), buf.readBoolean()));
        }
        return new AnchorViewPayload(pos, code, tier, name, height, minHeight, maxHeight, privateMode, ships,
                buf.readBoolean(), buf.readBoolean());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

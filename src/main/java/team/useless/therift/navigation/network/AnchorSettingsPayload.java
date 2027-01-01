package team.useless.therift.navigation.network;

import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Client to server: new settings of an anchor (checked again by the server). */
public record AnchorSettingsPayload(BlockPos pos, String name, int height, boolean privateMode, List<UUID> allowed)
        implements CustomPacketPayload {

    public static final Type<AnchorSettingsPayload> TYPE = new Type<>(TheRift.id("anchor_settings"));
    public static final StreamCodec<FriendlyByteBuf, AnchorSettingsPayload> CODEC =
            StreamCodec.ofMember(AnchorSettingsPayload::write, AnchorSettingsPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeUtf(name, 64);
        buf.writeVarInt(height);
        buf.writeBoolean(privateMode);
        buf.writeVarInt(allowed.size());
        for (UUID id : allowed) {
            buf.writeUUID(id);
        }
    }

    private static AnchorSettingsPayload read(FriendlyByteBuf buf) {
        final BlockPos pos = buf.readBlockPos();
        final String name = buf.readUtf(64);
        final int height = buf.readVarInt();
        final boolean privateMode = buf.readBoolean();
        final int count = Math.min(buf.readVarInt(), 256);
        final List<UUID> allowed = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            allowed.add(buf.readUUID());
        }
        return new AnchorSettingsPayload(pos, name, height, privateMode, allowed);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

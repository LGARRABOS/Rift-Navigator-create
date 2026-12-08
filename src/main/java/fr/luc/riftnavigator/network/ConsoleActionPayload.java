package fr.luc.riftnavigator.network;

import fr.luc.riftnavigator.RiftNavigator;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import javax.annotation.Nullable;
import java.util.UUID;

/** Client vers serveur : une action sur l'ecran de la console. */
public record ConsoleActionPayload(BlockPos pos, Action action, @Nullable UUID anchor) implements CustomPacketPayload {

    public enum Action {
        REFRESH, SELECT, FORGET, JUMP, CANCEL, LINK, UNLINK, RECALL
    }

    public static final Type<ConsoleActionPayload> TYPE = new Type<>(RiftNavigator.id("console_action"));
    public static final StreamCodec<FriendlyByteBuf, ConsoleActionPayload> CODEC =
            StreamCodec.ofMember(ConsoleActionPayload::write, ConsoleActionPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeEnum(action);
        buf.writeBoolean(anchor != null);
        if (anchor != null) {
            buf.writeUUID(anchor);
        }
    }

    private static ConsoleActionPayload read(FriendlyByteBuf buf) {
        return new ConsoleActionPayload(buf.readBlockPos(), buf.readEnum(Action.class),
                buf.readBoolean() ? buf.readUUID() : null);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

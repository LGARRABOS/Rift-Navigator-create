package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server to client: a message from the dungeon, on its plaque ({@code client/NoticeOverlay}). The team no longer wants Minecraft's white text
 * (26 December 2026). Never a combat instruction: an attack is announced in the arena ({@link ZonePayload}).
 */
public record NoticePayload(Component text) implements CustomPacketPayload {
    public static final Type<NoticePayload> TYPE = new Type<>(TheRift.id("notice"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NoticePayload> CODEC = ComponentSerialization.TRUSTED_STREAM_CODEC.map(NoticePayload::new, NoticePayload::text);

    /** Key without {@code message.therift.}. */
    public static void show(Player player, String key, Object... args) {
        show(player, Component.translatable("message.therift." + key, args));
    }

    public static void show(Player player, Component text) {
        if (player instanceof ServerPlayer to) {
            PacketDistributor.sendToPlayer(to, new NoticePayload(text));
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

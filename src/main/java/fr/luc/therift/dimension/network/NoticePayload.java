package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Serveur vers client : un message du donjon, sur sa plaque ({@code client/NoticeOverlay}). Luc ne veut plus du texte blanc de Minecraft
 * (26 decembre 2026). Jamais une consigne de combat : une attaque s'annonce dans l'arene ({@link ZonePayload}).
 */
public record NoticePayload(Component text) implements CustomPacketPayload {
    public static final Type<NoticePayload> TYPE = new Type<>(TheRift.id("notice"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NoticePayload> CODEC = ComponentSerialization.TRUSTED_STREAM_CODEC.map(NoticePayload::new, NoticePayload::text);

    /** Cle sans {@code message.therift.}. */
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

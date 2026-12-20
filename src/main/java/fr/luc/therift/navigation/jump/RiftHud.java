package fr.luc.therift.navigation.jump;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Annonces a l'ecran, identiques au depart et a l'arrivee : une ligne au milieu de l'ecran (sous-titre, titre
 * vide : lisible sans couvrir l'ecran) aux moments cles, et la barre d'action pour le suivi continu. Le chat ne
 * garde que les comptes rendus (charge lancee, saut reussi ou refuse).
 */
public final class RiftHud {

    private RiftHud() {
    }

    /** Ligne au milieu de l'ecran pendant {@code seconds} secondes. */
    public static void banner(Player player, Component text, int seconds) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        serverPlayer.connection.send(new ClientboundSetTitlesAnimationPacket(4, seconds * 20, 8));
        serverPlayer.connection.send(new ClientboundSetSubtitleTextPacket(text));
        serverPlayer.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
    }

    /** Suivi continu au-dessus de la barre d'objets. */
    public static void status(Player player, Component text) {
        player.displayClientMessage(text, true);
    }
}

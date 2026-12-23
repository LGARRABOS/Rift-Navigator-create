package fr.luc.therift.navigation.jump;

import fr.luc.therift.navigation.network.BannerPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Annonces a l'ecran, identiques au depart et a l'arrivee : une annonce au milieu de l'ecran
 * (client/RiftBanner : lisible sans couvrir l'ecran) aux moments cles, et la barre d'action pour le suivi continu. Le chat ne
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
        PacketDistributor.sendToPlayer(serverPlayer, new BannerPayload(text, seconds * 20));
    }

    /** Suivi continu au-dessus de la barre d'objets. */
    public static void status(Player player, Component text) {
        player.displayClientMessage(text, true);
    }
}

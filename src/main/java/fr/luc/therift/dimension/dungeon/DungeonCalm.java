package fr.luc.therift.dimension.dungeon;

import fr.luc.therift.dimension.network.CalmPayload;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * La phase sombre de la faille n'assombrit pas les donjons (demande de Luc, 28 decembre 2026) : ciel, brouillard et lumiere restent ceux du
 * calme pour qui est dedans, les champignons y restent allumes et les creatures n'y sont pas plus nombreuses. Le client ne connait pas la
 * graine du monde : le serveur lui dit s'il est dans un donjon, et il passe de l'un a l'autre en fondu ({@code client/PulseCalm}).
 */
public final class DungeonCalm {
    private static final Set<UUID> INSIDE = new HashSet<>();

    private DungeonCalm() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 10 == 0) {
                tick(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> INSIDE.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event) -> INSIDE.clear());
    }

    private static void tick(ServerPlayer player) {
        final boolean inside = RiftWorld.isRift(player.level()) && DungeonRules.holds(player.serverLevel(), BlockPos.containing(player.getEyePosition()));
        final boolean changed = inside ? INSIDE.add(player.getUUID()) : INSIDE.remove(player.getUUID());
        // rappele de temps en temps a ceux qui sont dedans : reconnexion, mort, changement de monde
        if (changed || inside && player.tickCount % 60 == 0) {
            PacketDistributor.sendToPlayer(player, new CalmPayload(inside));
        }
    }
}

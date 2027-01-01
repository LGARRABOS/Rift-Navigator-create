package team.useless.therift.dimension.dungeon;

import team.useless.therift.dimension.network.CalmPayload;
import team.useless.therift.dimension.world.RiftWorld;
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
 * The rift's dark phase does not darken the dungeons (asked by the team, 28 December 2026): sky, fog and light stay those of the calm for
 * whoever is inside, mushrooms stay lit there and creatures are not more numerous. The client does not know the world seed: the server
 * tells it whether it is in a dungeon, and it fades from one to the other ({@code client/PulseCalm}).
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
        // repeated from time to time to those inside: reconnection, death, change of world
        if (changed || inside && player.tickCount % 60 == 0) {
            PacketDistributor.sendToPlayer(player, new CalmPayload(inside));
        }
    }
}

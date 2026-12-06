package fr.luc.riftnavigator.command;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import fr.luc.riftnavigator.RiftNavigator;
import fr.luc.riftnavigator.warp.ShipWarpService;
import fr.luc.riftnavigator.warp.WarpResult;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Execute les series de sauts lancees par {@code /rift test}, un saut toutes les 5 secondes,
 * pour verifier la porte du jalon 1 : 20 sauts sans perte ni plantage.
 */
public final class RiftTestRunner {

    private static final int TICKS_BETWEEN_JUMPS = 60;
    private static final List<Run> RUNS = new ArrayList<>();

    private RiftTestRunner() {
    }

    static void start(CommandSourceStack source, ServerSubLevel ship, int jumps, int distance, ServerLevel otherDimension) {
        final ServerLevel home = ship.getLevel();
        final Vector3d homePos = new Vector3d(ship.logicalPose().position());
        final ResourceKey<Level> other = otherDimension != null ? otherDimension.dimension() : home.dimension();
        RUNS.add(new Run(source, ship.getUniqueId(), home.dimension(), other, homePos, jumps, distance));
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        if (RUNS.isEmpty()) {
            return;
        }
        final Iterator<Run> it = RUNS.iterator();
        while (it.hasNext()) {
            final Run run = it.next();
            if (--run.cooldown > 0) {
                continue;
            }
            run.cooldown = TICKS_BETWEEN_JUMPS;
            if (run.step(event.getServer())) {
                it.remove();
            }
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        RUNS.clear();
    }

    private static final class Run {
        final CommandSourceStack source;
        final UUID shipId;
        final ResourceKey<Level> home;
        final ResourceKey<Level> other;
        final Vector3d homePos;
        final int jumps;
        final int distance;
        int done;
        int succeeded;
        long totalMs;
        long maxMs;
        int cooldown = 20;

        Run(CommandSourceStack source, UUID shipId, ResourceKey<Level> home, ResourceKey<Level> other,
            Vector3d homePos, int jumps, int distance) {
            this.source = source;
            this.shipId = shipId;
            this.home = home;
            this.other = other;
            this.homePos = homePos;
            this.jumps = jumps;
            this.distance = distance;
        }

        /** @return vrai quand la serie est terminee */
        boolean step(MinecraftServer server) {
            final ServerSubLevel ship = find(server, shipId);
            if (ship == null) {
                source.sendFailure(Component.literal("[Rift] Vaisseau " + shipId + " introuvable apres "
                        + done + " sauts : test arrete."));
                RiftNavigator.LOGGER.error("Rift test : vaisseau {} perdu apres {} sauts", shipId, done);
                return true;
            }

            // Sauts impairs : aller (a +distance en X, dans l'autre dimension si demandee).
            // Sauts pairs : retour au point de depart.
            final boolean outbound = done % 2 == 0;
            final ServerLevel target = server.getLevel(outbound ? other : home);
            final Vector3d pos = new Vector3d(homePos).add(outbound ? distance : 0, 0, 0);

            final long start = System.nanoTime();
            final WarpResult result = ShipWarpService.get().warp(ship, target, pos);
            final long ms = (System.nanoTime() - start) / 1_000_000L;

            done++;
            totalMs += ms;
            maxMs = Math.max(maxMs, ms);
            if (result.success()) {
                succeeded++;
            }
            final String status = result.success() ? "OK" : "ECHEC (" + result.error() + ")";
            source.sendSuccess(() -> Component.translatable("commands.riftnavigator.test.jump", done, jumps, status, ms), false);

            if (done >= jumps) {
                final long avg = totalMs / Math.max(1, done);
                source.sendSuccess(() -> Component.translatable("commands.riftnavigator.test.done",
                        succeeded, jumps, avg, maxMs), true);
                RiftNavigator.LOGGER.info("Rift test : {}/{} sauts reussis, moyenne {} ms, max {} ms",
                        succeeded, jumps, avg, maxMs);
                return true;
            }
            return false;
        }

        private static ServerSubLevel find(MinecraftServer server, UUID id) {
            for (ServerLevel level : server.getAllLevels()) {
                final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
                if (container == null) {
                    continue;
                }
                final SubLevel subLevel = container.getSubLevel(id);
                if (subLevel instanceof ServerSubLevel serverSubLevel && !serverSubLevel.isRemoved()) {
                    return serverSubLevel;
                }
            }
            return null;
        }
    }
}

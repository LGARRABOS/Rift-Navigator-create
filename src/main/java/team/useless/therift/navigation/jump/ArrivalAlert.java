package team.useless.therift.navigation.jump;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import team.useless.therift.navigation.RiftConfig;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.navigation.anchor.AnchorRules;
import team.useless.therift.navigation.anchor.AnchorScan;
import team.useless.therift.navigation.content.RiftGeneratorBlockEntity;
import team.useless.therift.navigation.warp.ShipGroup;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Arrival alert: as long as a ship is charging a jump to an anchor (then as long as its departure rift is open), the
 * anchor warns the surroundings. Called once a second.
 * <ul>
 * <li>a column of light in the colour of the rift rises from the anchor to the arrival point, with a ring marking the arrival zone
 * (particles visible from afar);</li>
 * <li>siren and bell audible 96 blocks away, higher and higher in pitch;</li>
 * <li>title on the screen for players less than 96 blocks away (at the first alert, then countdown of the last 5
 * seconds), permanent message above the hotbar.</li>
 * </ul>
 * No rift opens there before the ship arrives (asked by the team, 1 January 2027). Very short jump, the ship already being at
 * the arrival point: no column nor ring either, they would go through it.
 */
public final class ArrivalAlert {

    public static final double RADIUS = 96.0;
    /** Distance at which the particles are sent (visible from afar). */
    private static final double PARTICLE_RADIUS = 256.0;
    /** Without a new alert for this delay (server ticks), the alert is forgotten. */
    private static final int STALE_TICKS = 100;

    private static final Map<String, Alert> ALERTS = new HashMap<>();

    private static final class Alert {
        final Set<UUID> warned = new HashSet<>();
        int lastPulse;
        int lastTitle = Integer.MAX_VALUE;
    }

    private ArrivalAlert() {
    }

    /** Key of an alert: the ship's generator (unique in its dimension). */
    public static String key(RiftGeneratorBlockEntity generator) {
        return (generator.getLevel() == null ? "?" : generator.getLevel().dimension().location().toString())
                + "@" + generator.getBlockPos().asLong();
    }

    /** While charging. */
    public static void pulse(MinecraftServer server, RiftGeneratorBlockEntity generator, @Nullable ServerSubLevel ship,
                             String shipName) {
        if (generator.chargeTarget() == null) {
            return;
        }
        final double progress = generator.chargeRequired() <= 0 ? 0
                : Math.min(1.0, generator.chargeStored() / generator.chargeRequired());
        final int eta = generator.getSpeed() != 0 && generator.chargeDraw() > 0
                ? (int) Math.ceil((generator.chargeRequired() - generator.chargeStored()) / generator.chargeDraw())
                : -1;
        warn(server, generator.chargeTarget(), key(generator), ship, shipName, progress, eta);
    }

    /** Departure rift open: the ship may arrive at any moment. */
    public static void imminent(MinecraftServer server, UUID anchorId, RiftGeneratorBlockEntity generator,
                                ServerSubLevel ship, String shipName) {
        warn(server, anchorId, key(generator), ship, shipName, 1.0, -2);
    }

    /** End of the alert (jump gone, rift closed). */
    public static void end(RiftGeneratorBlockEntity generator) {
        ALERTS.remove(key(generator));
    }

    /**
     * @param eta seconds left, -1 if charging is paused, -2 if the departure rift is already open
     */
    private static void warn(MinecraftServer server, UUID anchorId, String key, @Nullable ServerSubLevel ship,
                             String shipName, double progress, int eta) {
        forgetStale(server);
        final AnchorRecord record = AnchorRegistry.get(server).get(anchorId);
        if (record == null) {
            return;
        }
        final ServerLevel level = server.getLevel(record.dimension);
        if (level == null || !level.isLoaded(record.pos)) {
            return;
        }
        final Vec3 opening = JumpService.arrivalPoint(server, record);
        if (opening == null) {
            return;
        }
        final Alert alert = ALERTS.computeIfAbsent(key, k -> new Alert());
        alert.lastPulse = server.getTickCount();

        final BlockPos pos = record.pos;
        final double x = opening.x;
        final double z = opening.z;
        final double topY = opening.y;
        // Column of particles from the anchor (or the top of the mothership) to the opening point.
        final int height = Math.max(0, (int) Math.round(topY - pos.getY()));
        final int color = RiftConfig.riftColor(record.dimension);
        final int portal = AnchorScan.portalWidth(record.tier);
        final double reach = portal / 2.0;
        final boolean onSite = ship != null && ship.getLevel() == level
                && isOnSite(ship, new AABB(x - reach, pos.getY(), z - reach, x + reach, topY, z + reach));

        // Siren and bell: volume 6 = audible 96 blocks away.
        final float pitch = 0.75f + (float) progress * 0.5f;
        level.playSound(null, pos, team.useless.therift.navigation.content.RiftSounds.ARRIVAL_SIREN.get(), SoundSource.BLOCKS, 6.0f, pitch);
        level.playSound(null, BlockPos.containing(x, topY, z), team.useless.therift.navigation.content.RiftSounds.ARRIVAL_BELL.get(),
                SoundSource.BLOCKS, 6.0f, pitch);

        // Column of light and ring of the arrival zone, sent from afar.
        final DustParticleOptions dust = new DustParticleOptions(new Vector3f(((color >> 16) & 0xFF) / 255f,
                ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f), 3.0f);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(x, player.getY(), z) > PARTICLE_RADIUS * PARTICLE_RADIUS) {
                continue;
            }
            for (int dy = 1; !onSite && dy <= height; dy += 2) {
                level.sendParticles(player, dust, true, x, pos.getY() + dy, z, 2, 0.12, 0.6, 0.12, 0.0);
                if (dy % 6 == 1) {
                    level.sendParticles(player, ParticleTypes.END_ROD, true, x, pos.getY() + dy, z, 1, 0.1, 0.5, 0.1,
                            0.01);
                }
            }
            final int points = Math.max(24, portal * 3);
            final double turn = server.getTickCount() * 0.02;
            for (int i = 0; !onSite && i < points; i++) {
                final double a = turn + i * Math.PI * 2 / points;
                level.sendParticles(player, dust, true, x + Math.cos(a) * reach, topY, z + Math.sin(a) * reach,
                        1, 0.0, 0.0, 0.0, 0.0);
            }
            // Small ring on the ground around the anchor.
            for (int i = 0; i < 16; i++) {
                final double a = -turn * 2 + i * Math.PI / 8;
                level.sendParticles(player, ParticleTypes.END_ROD, true, x + Math.cos(a) * 2.5, pos.getY() + 1.2,
                        z + Math.sin(a) * 2.5, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }

        // Messages: title at the first alert and for the last 5 seconds, action bar otherwise.
        final Component line = (switch (eta) {
            case -1 -> Component.translatable("message.therift.arrival.paused", shipName);
            case -2 -> Component.translatable("message.therift.arrival.imminent", shipName);
            default -> Component.translatable("message.therift.arrival.eta", shipName, eta);
        }).withStyle(ChatFormatting.LIGHT_PURPLE);
        final boolean countdown = eta >= 1 && eta <= 5 && eta < alert.lastTitle;
        final boolean imminentTitle = eta == -2 && alert.lastTitle != -2;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(x, player.getY(), z) > RADIUS * RADIUS) {
                continue;
            }
            final boolean first = alert.warned.add(player.getUUID());
            // Same presentation as aboard the departing ship (RiftHud): line in the middle of the screen at the first
            // alert, for the last 5 seconds and when the arrival becomes imminent; action bar otherwise.
            if (first) {
                RiftHud.banner(player, Component.translatable("message.therift.arrival.title")
                        .withStyle(ChatFormatting.LIGHT_PURPLE).append(" ").append(line), 3);
            } else if (countdown || imminentTitle) {
                RiftHud.banner(player, line, countdown ? 1 : 3);
            }
            RiftHud.status(player, line);
        }
        if (countdown) {
            alert.lastTitle = eta;
        } else if (imminentTitle) {
            alert.lastTitle = -2;
        }
    }

    /** Would the column or the ring of the arrival zone go through the ship, or one it carries along? */
    private static boolean isOnSite(ServerSubLevel ship, AABB zone) {
        for (ServerSubLevel carried : ShipGroup.carried(ship)) {
            if (carried.boundingBox().toMojang().intersects(zone)) {
                return true;
            }
        }
        return false;
    }

    private static void forgetStale(MinecraftServer server) {
        final int now = server.getTickCount();
        ALERTS.values().removeIf(alert -> now - alert.lastPulse > STALE_TICKS);
    }

    /** Server stop. */
    public static void clear() {
        ALERTS.clear();
    }
}

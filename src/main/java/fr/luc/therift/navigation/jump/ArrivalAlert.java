package fr.luc.therift.navigation.jump;

import fr.luc.therift.navigation.RiftConfig;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import fr.luc.therift.navigation.anchor.AnchorRules;
import fr.luc.therift.navigation.anchor.AnchorScan;
import fr.luc.therift.navigation.content.RiftContent;
import fr.luc.therift.navigation.content.RiftGeneratorBlockEntity;
import fr.luc.therift.navigation.rift.RiftEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Arrival alert: as long as a ship is charging a jump to an anchor (then as long as its departure rift is open), the
 * anchor warns the surroundings. Called once a second.
 * <ul>
 * <li>a rift crack already appears at the arrival point and lengthens with the charge;</li>
 * <li>a column of light in the colour of the rift rises from the anchor to it, with a ring marking the arrival zone
 * (particles visible from afar);</li>
 * <li>siren and bell audible 96 blocks away, higher and higher in pitch;</li>
 * <li>title on the screen for players less than 96 blocks away (at the first alert, then countdown of the last 5
 * seconds), permanent message above the hotbar.</li>
 * </ul>
 */
public final class ArrivalAlert {

    public static final double RADIUS = 96.0;
    /** Distance at which the particles are sent (visible from afar). */
    private static final double PARTICLE_RADIUS = 256.0;
    /** Without a new alert for this delay (server ticks), the alert is forgotten. */
    private static final int STALE_TICKS = 100;

    private static final Map<String, Alert> ALERTS = new HashMap<>();

    private static final class Alert {
        @Nullable
        RiftEntity preview;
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
    public static void pulse(MinecraftServer server, RiftGeneratorBlockEntity generator, String shipName, Vec3 direction) {
        if (generator.chargeTarget() == null) {
            return;
        }
        final double progress = generator.chargeRequired() <= 0 ? 0
                : Math.min(1.0, generator.chargeStored() / generator.chargeRequired());
        final int eta = generator.getSpeed() != 0
                ? (int) Math.ceil((generator.chargeRequired() - generator.chargeStored()) / JumpCost.chargeStress())
                : -1;
        warn(server, generator.chargeTarget(), key(generator), shipName, progress, eta, direction);
    }

    /** Departure rift open: the ship may arrive at any moment. */
    public static void imminent(MinecraftServer server, UUID anchorId, RiftGeneratorBlockEntity generator,
                                String shipName, Vec3 direction) {
        warn(server, anchorId, key(generator), shipName, 1.0, -2, direction);
    }

    /** End of the alert (jump gone, rift closed): the announcement crack closes. */
    public static void end(RiftGeneratorBlockEntity generator) {
        final Alert alert = ALERTS.remove(key(generator));
        if (alert != null && alert.preview != null) {
            alert.preview.close();
        }
    }

    /**
     * @param eta seconds left, -1 if charging is paused, -2 if the departure rift is already open
     */
    private static void warn(MinecraftServer server, UUID anchorId, String key, String shipName, double progress,
                             int eta, Vec3 direction) {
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
        preview(level, alert, new Vec3(x, topY, z), direction, portal, color, progress);

        // Siren and bell: volume 6 = audible 96 blocks away.
        final float pitch = 0.75f + (float) progress * 0.5f;
        level.playSound(null, pos, fr.luc.therift.navigation.content.RiftSounds.ARRIVAL_SIREN.get(), SoundSource.BLOCKS, 6.0f, pitch);
        level.playSound(null, BlockPos.containing(x, topY, z), fr.luc.therift.navigation.content.RiftSounds.ARRIVAL_BELL.get(),
                SoundSource.BLOCKS, 6.0f, pitch);

        // Column of light and ring of the arrival zone, sent from afar.
        final DustParticleOptions dust = new DustParticleOptions(new Vector3f(((color >> 16) & 0xFF) / 255f,
                ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f), 3.0f);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(x, player.getY(), z) > PARTICLE_RADIUS * PARTICLE_RADIUS) {
                continue;
            }
            for (int dy = 1; dy <= height; dy += 2) {
                level.sendParticles(player, dust, true, x, pos.getY() + dy, z, 2, 0.12, 0.6, 0.12, 0.0);
                if (dy % 6 == 1) {
                    level.sendParticles(player, ParticleTypes.END_ROD, true, x, pos.getY() + dy, z, 1, 0.1, 0.5, 0.1,
                            0.01);
                }
            }
            final double radius = portal / 2.0;
            final int points = Math.max(24, portal * 3);
            final double turn = server.getTickCount() * 0.02;
            for (int i = 0; i < points; i++) {
                final double a = turn + i * Math.PI * 2 / points;
                level.sendParticles(player, dust, true, x + Math.cos(a) * radius, topY, z + Math.sin(a) * radius,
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

    /** Announcement crack at the arrival point, lengthening with the charge. */
    private static void preview(ServerLevel level, Alert alert, Vec3 center, Vec3 direction, int portal, int color,
                                double progress) {
        if (alert.preview != null && (alert.preview.isRemoved() || alert.preview.level() != level)) {
            alert.preview = null;
        }
        if (alert.preview == null) {
            final RiftEntity rift = RiftContent.RIFT.get().create(level);
            if (rift == null) {
                return;
            }
            final float height = Math.min(32f, portal * 1.2f);
            rift.setup(center, direction, portal, height, color);
            rift.setPreview((float) progress);
            level.addFreshEntity(rift);
            alert.preview = rift;
        } else {
            alert.preview.setPreview((float) progress);
        }
    }

    private static void forgetStale(MinecraftServer server) {
        final int now = server.getTickCount();
        final Iterator<Alert> it = ALERTS.values().iterator();
        while (it.hasNext()) {
            final Alert alert = it.next();
            if (now - alert.lastPulse > STALE_TICKS) {
                if (alert.preview != null) {
                    alert.preview.close();
                }
                it.remove();
            }
        }
    }

    /** Server stop. */
    public static void clear() {
        ALERTS.clear();
    }
}

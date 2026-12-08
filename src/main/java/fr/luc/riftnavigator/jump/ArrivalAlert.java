package fr.luc.riftnavigator.jump;

import fr.luc.riftnavigator.RiftConfig;
import fr.luc.riftnavigator.anchor.AnchorRecord;
import fr.luc.riftnavigator.anchor.AnchorRegistry;
import fr.luc.riftnavigator.anchor.AnchorRules;
import fr.luc.riftnavigator.anchor.AnchorScan;
import fr.luc.riftnavigator.content.RiftContent;
import fr.luc.riftnavigator.content.RiftGeneratorBlockEntity;
import fr.luc.riftnavigator.rift.RiftEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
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
 * Alerte d'arrivee : tant qu'un vaisseau charge un saut vers une ancre (puis tant que sa faille de depart est
 * ouverte), l'ancre previent les alentours. Appelee une fois par seconde.
 * <ul>
 *     <li>une fissure de faille apparait deja au point d'arrivee et s'allonge avec la charge ;</li>
 *     <li>une colonne lumineuse de la couleur de la faille monte de l'ancre jusqu'a elle, avec un anneau qui marque
 *     la zone d'arrivee (particules visibles de loin) ;</li>
 *     <li>sirene et cloche audibles a 96 blocs, de plus en plus aigues ;</li>
 *     <li>titre a l'ecran pour les joueurs a moins de 96 blocs (a la premiere alerte, puis compte a rebours des
 *     5 dernieres secondes), message permanent au-dessus de la barre d'objets.</li>
 * </ul>
 */
public final class ArrivalAlert {

    public static final double RADIUS = 96.0;
    /** Distance a laquelle les particules sont envoyees (visibles de loin). */
    private static final double PARTICLE_RADIUS = 256.0;
    /** Sans nouvelle alerte depuis ce delai (ticks du serveur), l'alerte est oubliee. */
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

    /** Cle d'une alerte : le generateur du vaisseau (unique dans sa dimension). */
    public static String key(RiftGeneratorBlockEntity generator) {
        return (generator.getLevel() == null ? "?" : generator.getLevel().dimension().location().toString())
                + "@" + generator.getBlockPos().asLong();
    }

    /** Pendant la charge. */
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

    /** Faille de depart ouverte : le vaisseau peut arriver a tout instant. */
    public static void imminent(MinecraftServer server, UUID anchorId, RiftGeneratorBlockEntity generator,
                                String shipName, Vec3 direction) {
        warn(server, anchorId, key(generator), shipName, 1.0, -2, direction);
    }

    /** Fin de l'alerte (saut parti, faille refermee) : la fissure d'annonce se referme. */
    public static void end(RiftGeneratorBlockEntity generator) {
        final Alert alert = ALERTS.remove(key(generator));
        if (alert != null && alert.preview != null) {
            alert.preview.close();
        }
    }

    /**
     * @param eta secondes restantes, -1 si la charge est en pause, -2 si la faille de depart est deja ouverte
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
        // Colonne de particules de l'ancre (ou du haut du vaisseau-mere) jusqu'au point d'ouverture.
        final int height = Math.max(0, (int) Math.round(topY - pos.getY()));
        final int color = RiftConfig.riftColor(record.dimension);
        final int portal = AnchorScan.portalWidth(record.tier);
        // Fissure d'annonce seulement pour un saut direct : par le sous-espace, la faille d'arrivee ne s'ouvre qu'a la
        // sortie du transit, et une fissure qui apparait puis se referme au depart ne laisse rien passer (Luc).
        if (!SubspaceTransit.enabled(server)) {
            preview(level, alert, new Vec3(x, topY, z), direction, portal, color, progress);
        }

        // Sirene et cloche : volume 6 = audible a 96 blocs.
        final float pitch = 0.5f + (float) progress * 0.9f;
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.BLOCKS, 6.0f, pitch);
        level.playSound(null, BlockPos.containing(x, topY, z), SoundEvents.NOTE_BLOCK_BELL.value(),
                SoundSource.BLOCKS, 6.0f, pitch);

        // Colonne lumineuse et anneau de la zone d'arrivee, envoyes de loin.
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
            // Petit anneau au sol autour de l'ancre.
            for (int i = 0; i < 16; i++) {
                final double a = -turn * 2 + i * Math.PI / 8;
                level.sendParticles(player, ParticleTypes.END_ROD, true, x + Math.cos(a) * 2.5, pos.getY() + 1.2,
                        z + Math.sin(a) * 2.5, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }

        // Messages : titre a la premiere alerte et pour les 5 dernieres secondes, barre d'action sinon.
        final Component line = (switch (eta) {
            case -1 -> Component.translatable("message.riftnavigator.arrival.paused", shipName);
            case -2 -> Component.translatable("message.riftnavigator.arrival.imminent", shipName);
            default -> Component.translatable("message.riftnavigator.arrival.eta", shipName, eta);
        }).withStyle(ChatFormatting.LIGHT_PURPLE);
        final boolean countdown = eta >= 1 && eta <= 5 && eta < alert.lastTitle;
        final boolean imminentTitle = eta == -2 && alert.lastTitle != -2;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(x, player.getY(), z) > RADIUS * RADIUS) {
                continue;
            }
            final boolean first = alert.warned.add(player.getUUID());
            // Meme presentation qu'a bord du vaisseau qui part (RiftHud) : ligne au milieu de l'ecran a la premiere
            // alerte, pour les 5 dernieres secondes et quand l'arrivee devient imminente ; barre d'action sinon.
            if (first) {
                RiftHud.banner(player, Component.translatable("message.riftnavigator.arrival.title")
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

    /** Fissure d'annonce au point d'arrivee, qui s'allonge avec la charge. */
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

    /** Arret du serveur. */
    public static void clear() {
        ALERTS.clear();
    }
}

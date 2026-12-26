package fr.luc.therift.dimension.dungeon;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.network.ScenePayload;
import fr.luc.therift.dimension.rift.RiftVoice;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Cinematique de la grande porte (demande de Luc, 26 decembre 2026 : que tous les joueurs la voient s'ouvrir) : la camera de chaque joueur du
 * donjon part du sceau, recule dans l'allee pendant que la porte se defait, puis passe le seuil vers le puits du Gardien.
 */
final class DoorScene {
    /** La porte commence a se defaire a ce tick, une fois l'image installee ; duree totale, puis retour au joueur et une seconde de repit. */
    static final int OPENING = 44;
    private static final int LENGTH = 184, AFTER = 30;

    private DoorScene() {
    }

    /** Joueurs concernes : dans le donjon, et assez pres pour que leur jeu connaisse la porte. */
    private static List<ServerPlayer> audience(ServerLevel level, DungeonSite site) {
        final ChunkPos door = new ChunkPos(site.toWorld(127, ForestDungeon.H2, 127));
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && DungeonRules.isInside(level, p.blockPosition())
                && p.getChunkTrackingView().contains(door)).toList();
    }

    /** Personne n'est deja pris par une scene : sinon il manquerait celle-ci. */
    static boolean ready(ServerLevel level, DungeonSite site) {
        return audience(level, site).stream().noneMatch(RiftVoice::listening);
    }

    static void play(ServerLevel level, DungeonSite site) {
        final List<ScenePayload.Key> keys = List.of(
                key(site, 0, 4.5, 1.6, 3.4, 0, 5.6, 0),
                key(site, OPENING, 5.5, 1.3, 3.4, 0, 5.5, 0.015f),
                key(site, 118, 13, 0, 4.6, 0, 5.2, 0.03f),
                key(site, 130, 13, 0, 4.6, 0, 5.2, 0),
                key(site, LENGTH, 1.5, 0, 4.6, -13, 6, 0));
        final List<ServerPlayer> audience = audience(level, site);
        for (ServerPlayer player : audience) {
            PacketDistributor.sendToPlayer(player, new ScenePayload(keys, LENGTH));
            RiftVoice.stage(player, LENGTH + AFTER);
        }
        // trop loin pour voir la porte : la plaque suffit
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !audience.contains(player) && DungeonRules.isInside(level, player.blockPosition())) {
                NoticePayload.show(player, "mechanism_open");
            }
        }
        TheRift.LOGGER.info("Cinematique de la grande porte en {} {} : {} joueur(s)", site.cx(), site.cz(), audience.size());
    }

    /** Etape du trajet ; {@code d} : distance devant la porte, {@code side} : ecart a l'axe, hauteurs au-dessus du sol du temple. */
    private static ScenePayload.Key key(DungeonSite site, int tick, double d, double side, double up, double lookD, double lookUp, float shake) {
        return new ScenePayload.Key(tick, point(site, d, side, up), point(site, lookD, 0, lookUp), shake);
    }

    static Vec3 point(DungeonSite site, double d, double side, double up) {
        // centre du bloc du sceau, puis les deux axes locaux tournes comme le donjon
        final BlockPos seal = new BlockPos(127, ForestDungeon.H2, 127);
        final Vec3 origin = Vec3.atBottomCenterOf(site.toWorld(seal)), x = Vec3.atBottomCenterOf(site.toWorld(seal.east())).subtract(origin),
                z = Vec3.atBottomCenterOf(site.toWorld(seal.south())).subtract(origin);
        final double s = Math.sqrt(0.5);
        return origin.add(x.scale(-(d + side) * s)).add(z.scale((side - d) * s)).add(0, up, 0);
    }

    /** Son entendu par ceux qui sont pres, et par tous les spectateurs de la scene. */
    static void sound(ServerLevel level, BlockPos at, SoundEvent sound, float volume, float pitch) {
        final double range = 16 * Math.max(1, volume);
        final long seed = level.random.nextLong();
        for (ServerPlayer p : level.players()) {
            if (RiftVoice.listening(p) || p.distanceToSqr(Vec3.atCenterOf(at)) < range * range) {
                p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.BLOCKS,
                        at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, volume, pitch, seed));
            }
        }
    }

    static void particles(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread, double speed) {
        for (ServerPlayer p : level.players()) {
            level.sendParticles(p, type, RiftVoice.listening(p), at.x, at.y, at.z, count, spread, spread, spread, speed);
        }
    }
}

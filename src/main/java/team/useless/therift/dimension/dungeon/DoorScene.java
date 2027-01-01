package team.useless.therift.dimension.dungeon;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.network.ScenePayload;
import team.useless.therift.dimension.rift.Cinematic;
import team.useless.therift.dimension.rift.RiftVoice;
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

/**
 * Cinematic of the great door (asked by the team, 26 December 2026: that every player sees it open): the camera of each player in the dungeon
 * starts at the seal, moves back along the aisle while the door comes apart, then crosses the threshold towards the Guardian's well.
 */
final class DoorScene {
    /**
     * The door starts coming apart at this tick, once the picture has settled; total duration, then return to the player and one second
     * of respite.
     */
    static final int OPENING = 44;
    private static final int LENGTH = 184, AFTER = 30;

    private DoorScene() {
    }

    /** Players concerned: in the dungeon, and close enough for their game to know about the door. */
    private static List<ServerPlayer> audience(ServerLevel level, DungeonSite site) {
        final ChunkPos door = new ChunkPos(site.toWorld(127, ForestDungeon.H2, 127));
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && DungeonRules.isInside(level, p.blockPosition())
                && p.getChunkTrackingView().contains(door)).toList();
    }

    /** Nobody is already caught in a scene: otherwise they would miss this one. */
    static boolean ready(ServerLevel level, DungeonSite site) {
        return audience(level, site).stream().noneMatch(RiftVoice::listening);
    }

    static void play(ServerLevel level, DungeonSite site) {
        final List<ScenePayload.Key> keys = List.of(
                key(site, 0, 4.5, 1.6, 3.4, 0, 5.6, 0),
                key(site, OPENING, 5.5, 1.3, 3.4, 0, 5.5, 0),
                key(site, 118, 13, 0, 4.6, 0, 5.2, 0),
                key(site, 130, 13, 0, 4.6, 0, 5.2, 0),
                key(site, LENGTH, 1.5, 0, 4.6, -13, 6, 0));
        final List<ServerPlayer> audience = audience(level, site);
        for (ServerPlayer player : audience) {
            Cinematic.send(player, new ScenePayload(keys, LENGTH), LENGTH + AFTER);
        }
        // too far to see the door: the plaque is enough
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !audience.contains(player) && DungeonRules.isInside(level, player.blockPosition())) {
                NoticePayload.show(player, "mechanism_open");
            }
        }
        TheRift.LOGGER.info("Cinematique de la grande porte en {} {} : {} joueur(s)", site.cx(), site.cz(), audience.size());
    }

    /**
     * Keyframe of the path; {@code d}: distance in front of the door, {@code side}: offset from the axis, heights above the
     * temple floor.
     */
    private static ScenePayload.Key key(DungeonSite site, int tick, double d, double side, double up, double lookD, double lookUp, float shake) {
        return new ScenePayload.Key(tick, point(site, d, side, up), point(site, lookD, 0, lookUp), shake);
    }

    static Vec3 point(DungeonSite site, double d, double side, double up) {
        // centre of the seal block, then the two local axes turned like the dungeon
        final BlockPos seal = new BlockPos(127, ForestDungeon.H2, 127);
        final Vec3 origin = Vec3.atBottomCenterOf(site.toWorld(seal)), x = Vec3.atBottomCenterOf(site.toWorld(seal.east())).subtract(origin),
                z = Vec3.atBottomCenterOf(site.toWorld(seal.south())).subtract(origin);
        final double s = Math.sqrt(0.5);
        return origin.add(x.scale(-(d + side) * s)).add(z.scale((side - d) * s)).add(0, up, 0);
    }

    /** Sound heard by those nearby, and by every viewer of the scene. */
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

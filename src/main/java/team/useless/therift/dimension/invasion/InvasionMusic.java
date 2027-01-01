package team.useless.therift.dimension.invasion;

import team.useless.therift.dimension.dungeon.DungeonRules;
import team.useless.therift.dimension.network.InvasionMusicPayload;
import team.useless.therift.dimension.network.InvasionMusicPayload.Cue;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Music of the invasions (asked by the team, 29 December 2026): the server tells the players of the village where the attack stands, the client plays
 * ({@code client/InvasionMusicClient}). {@link Invasion} calls {@link #alert}, {@link #fight}, then {@link #over} or {@link #stop}; whoever enters
 * the village, leaves it or reconnects is tracked here.
 */
final class InvasionMusic {
    private static final int EVERY = 10, REMIND = 60;
    /** Last signal sent to each player who hears the music. */
    private static final Map<UUID, Cue> HEARS = new HashMap<>();
    private static Cue cue = Cue.NONE;
    private static boolean hunt;
    private static long begins;

    private InvasionMusic() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && level.getGameTime() % EVERY == 0 && RiftWorld.isRift(level)) {
                follow(level);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> HEARS.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            HEARS.clear();
            cue = Cue.NONE;
        });
    }

    /** The alert sounds; first wave at world time {@code at}. */
    static void alert(ServerLevel level, Attacker attacker, long at) {
        hunt = attacker.hunts();
        begins = at;
        cue = Cue.ALERT;
        follow(level);
    }

    static void fight(ServerLevel level, Attacker attacker) {
        hunt = attacker.hunts();
        cue = Cue.FIGHT;
        follow(level);
    }

    /** Ending heard by those who followed the attack. */
    static void over(ServerLevel level, boolean won) {
        finish(level, won ? Cue.WON : Cue.LOST);
    }

    /** Attack cancelled: the music dies away. */
    static void stop(ServerLevel level) {
        finish(level, Cue.NONE);
    }

    private static void finish(ServerLevel level, Cue last) {
        cue = Cue.NONE;
        HEARS.keySet().forEach(id -> {
            if (level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new InvasionMusicPayload(last, hunt, 0));
            }
        });
        HEARS.clear();
    }

    private static void follow(ServerLevel level) {
        if (cue == Cue.NONE) {
            return;
        }
        final boolean remind = level.getGameTime() % REMIND == 0;
        final int left = cue == Cue.ALERT ? (int) Math.max(0, begins - level.getGameTime()) : 0;
        for (ServerPlayer player : level.players()) {
            final boolean here = Invasion.inVillage(player) && !DungeonRules.holds(level, player.blockPosition());
            if (here && (HEARS.put(player.getUUID(), cue) != cue || remind)) {
                PacketDistributor.sendToPlayer(player, new InvasionMusicPayload(cue, hunt, left));
            } else if (!here && HEARS.remove(player.getUUID()) != null) {
                PacketDistributor.sendToPlayer(player, new InvasionMusicPayload(Cue.NONE, hunt, 0));
            }
        }
    }
}

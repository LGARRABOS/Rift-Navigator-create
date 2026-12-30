package fr.luc.therift.dimension.rift;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.network.ScenePayload;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Cinematiques vues une seule fois par joueur (demande de Luc, 27 decembre 2026). Une scene de groupe se joue pour tous des qu'un seul
 * ne l'a pas vue. Nouvelle scene : un {@link Id}, une liste d'etapes, {@link #play}, et une commande {@code /rift scene} pour la rejouer.
 */
public final class Cinematic {
    public enum Id {
        /** Reveil des deux Gardiens, victoire sur le premier. */
        GUARDIAN, MACHINE, VICTORY,
        /** Premiere arrivee a pied, premier passage d'une faille en vaisseau. */
        ARRIVAL, CROSSING,
        /** Donjon des recifs : decouverte, chaque grande vanne, le lac vide, reveil et defaite de chaque Ermite, le gong. */
        REEF_DISCOVERY, REEF_VALVE_1, REEF_VALVE_2, REEF_VALVE_3, REEF_GONG,
        REEF_LAKE, REEF_BELL, HERMIT, HERMIT_VICTORY, DEEP_HERMIT, DEEP_VICTORY,
        /** Temple de l'ile de crash : grande porte, montee de la cheminee, sommet embrase ; forge du village rallumee ; grand foyer de la nef. */
        ENTRANCE, CLIMB, SUMMIT, FORGE, HEARTH,
        /** Naufrage : se joue a chaque fois. */
        WRECK
    }

    /** Scenes ou le serveur agit a heure fixe apres le changement de lieu (sons, etincelles, yeux qui s'allument). */
    private static final Set<Id> TIMED = EnumSet.of(Id.VICTORY, Id.SUMMIT, Id.HEARTH);

    /** Repit entre le retour au joueur et la fin de sa protection (ticks). */
    private static final int AFTER = 30;

    private record Task(int at, Runnable run) {
    }

    /** Suite d'une scene au serveur (grille qui tombe, bobines...) ; perdue si le serveur s'arrete, l'etat du monde doit s'en passer. */
    private static final List<Task> LATER = new ArrayList<>();

    /** Suites d'une scene ({@link ScenePayload#more}) : d'autres trajets, meme loin du joueur. */
    private static final java.util.Map<java.util.UUID, java.util.ArrayDeque<ScenePayload>> NEXT = new java.util.HashMap<>();

    private Cinematic() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            final int now = event.getServer().getTickCount();
            SceneView.tick(event.getServer());
            for (Task task : List.copyOf(LATER)) {
                if (task.at() <= now) {
                    LATER.remove(task);
                    task.run().run();
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            LATER.clear();
            NEXT.clear();
            SceneView.clear();
        });
    }

    public static void later(ServerLevel level, int ticks, Runnable run) {
        LATER.add(new Task(level.getServer().getTickCount() + ticks, run));
    }

    private static String key(Id id) {
        return "cinematic_" + id.name().toLowerCase(Locale.ROOT);
    }

    /** Oublie avec les scenes de la voix par {@code /rift voice reset}. */
    public static boolean seen(ServerPlayer player, Id id) {
        return player.hasData(RiftTravel.VOICE_SCENES.get()) && player.getData(RiftTravel.VOICE_SCENES.get()).getBoolean(key(id));
    }

    public static void mark(ServerPlayer player, Id id, boolean seen) {
        final CompoundTag scenes = player.getData(RiftTravel.VOICE_SCENES.get()).copy();
        if (seen) {
            scenes.putBoolean(key(id), true);
        } else {
            scenes.remove(key(id));
        }
        player.setData(RiftTravel.VOICE_SCENES.get(), scenes);
    }

    public static boolean wanted(Collection<ServerPlayer> players, Id id) {
        return players.stream().anyMatch(p -> !seen(p, id));
    }

    /** @param wait ticks avant que le client puisse commencer (vortex) ; le joueur est deja fige et protege */
    public static void play(Collection<ServerPlayer> players, Id id, ScenePayload scene, int wait) {
        for (ServerPlayer player : players) {
            mark(player, id, true);
            send(player, TIMED.contains(id) ? scene.onTime() : scene, wait + scene.length() + AFTER);
        }
        TheRift.LOGGER.info("Cinematique {} : {} joueur(s), {} ticks", id, players.size(), scene.length());
    }

    /**
     * Lance la scene chez ce joueur, le fige et fait suivre le terrain ; toute scene passe par ici.
     *
     * @param ticks duree de sa protection, sans le temps que le client peut garder le noir en plus
     */
    public static void send(ServerPlayer player, ScenePayload scene, int ticks) {
        PacketDistributor.sendToPlayer(player, scene);
        final boolean strays = SceneView.follow(player, scene);
        RiftVoice.stage(player, ticks + (scene.cut() >= 0 ? SceneView.PAUSE + SceneView.EXTRA : strays ? SceneView.EXTRA : 0));
    }

    /** {@code first} et les suites sauf la derniere sont {@link ScenePayload#more} : le client reste dans le noir, puis demande la suite. */
    public static void play(Collection<ServerPlayer> players, Id id, ScenePayload first, List<ScenePayload> then) {
        play(players, id, first, 0);
        for (ServerPlayer player : players) {
            NEXT.put(player.getUUID(), new java.util.ArrayDeque<>(then));
        }
    }

    /** Un trajet se termine chez ce joueur. Vrai s'il y en a un autre, envoye tout de suite. */
    static boolean next(ServerPlayer player) {
        final java.util.ArrayDeque<ScenePayload> left = NEXT.remove(player.getUUID());
        final ScenePayload next = left == null || !player.isAlive() ? null : left.poll();
        if (next == null) {
            return false;
        }
        send(player, next, next.length() + AFTER);
        NEXT.put(player.getUUID(), left);
        return true;
    }

    static void drop(ServerPlayer player) {
        NEXT.remove(player.getUUID());
    }

    /** Rien entre ces deux points, a un demi-bloc pres : ni la camera ni ce qu'elle regarde ne sont dans un mur. */
    public static boolean open(ServerLevel level, Vec3 from, Vec3 to) {
        final int steps = Math.max(1, (int) Math.ceil(from.distanceTo(to) * 2));
        for (int i = 0; i <= steps; i++) {
            final BlockPos pos = BlockPos.containing(from.lerp(to, i / (double) steps));
            if (!level.isLoaded(pos) || !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Tout le trajet de la camera est libre. */
    public static boolean open(ServerLevel level, List<ScenePayload.Key> keys) {
        for (int i = 0; i < keys.size() - 1; i++) {
            if (!open(level, keys.get(i).at(), keys.get(i + 1).at())) {
                return false;
            }
        }
        return true;
    }

    public static ScenePayload.Key key(int tick, Vec3 at, Vec3 look) {
        return new ScenePayload.Key(tick, at, look, 0);
    }
}

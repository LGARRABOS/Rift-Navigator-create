package fr.luc.therift.dimension.rift;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.DimensionConfig;
import fr.luc.therift.dimension.network.VoicePayload;
import fr.luc.therift.dimension.travel.RiftGlider;
import fr.luc.therift.dimension.travel.RiftGrapple;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Le boss final de The Rift parle aux grands moments (demandes de Luc, 23 decembre 2026) : chaque {@link Scene} est jouee
 * une seule fois par joueur, quand il est pose et en vie. Un joueur absent l'entend a sa prochaine connexion. Le client
 * fige le joueur pendant la scene ({@code client/RiftVoiceOverlay}) ; ici, on le protege.
 */
public final class RiftVoice {

    /** Scenes, dans l'ordre ou elles passent si plusieurs attendent ; {@code lines} : nombre de repliques. */
    public enum Scene {
        /** Le dragon de l'End est mort : failles naturelles si elles sont actives, sinon sauts qui finiront chez lui. */
        DRAGON(5),
        /** Premiere entree dans The Rift, par n'importe quel moyen. */
        ENTRY(3),
        /** Premiere mort dans The Rift, a la reapparition. */
        DEATH(2),
        /** Premiers pas dans l'abime, son domaine. */
        ABYSS(2),
        /** Premier retour chez soi. */
        RETURN(2),
        /** Premiers pas dans la caverne du donjon de la foret petrifiee ; aucun indice (demande de Luc). */
        DUNGEON_FOREST(3),
        /** Premiere victoire sur chaque boss : a declencher par {@link #trigger} quand ils existeront (etape 6f). */
        BOSS_REEF(3),
        BOSS_FOREST(3),
        BOSS_CRYSTAL(3),
        BOSS_FINAL(4);

        private final int lines;

        Scene(int lines) {
            this.lines = lines;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Duree de protection : la scene la plus longue possible, un peu plus (ticks). */
        private int ticks() {
            return 90 + 140 * lines;
        }
    }

    /** Fermeture de l'oeil chez le client (30 ticks), et une seconde pour se remettre. */
    private static final int SKIP_TICKS = 50;
    /** Silence avant la voix (ticks). */
    private static final int DELAY_TICKS = 100;
    private static final byte WAITING = 1;
    private static final byte HEARD = 2;

    /** Le client a eu le temps de se figer (ticks) ; ensuite, un joueur qui bouge d'un bloc est de nouveau libre. */
    private static final int SETTLE_TICKS = 60;
    /** Scene partie au sol : apres ce delai, un joueur encore en l'air a saute dans le vide et le client le tient (ticks). */
    private static final int LEAP_TICKS = 30;

    /** Joueur tenu en l'air : {@code settled}, moment ou {@code at} devient sa place definitive. */
    private record Held(int settled, Vec3 at) {
    }

    private record Planned(Scene scene, int at) {
    }

    private static final Map<UUID, Planned> PLANNED = new HashMap<>();

    /** Fin de la scene en cours de chaque joueur (ticks du serveur). */
    private static final Map<UUID, Integer> LISTENING = new HashMap<>();
    /** Joueurs pris en l'air : aucun degat de chute jusqu'a ce qu'ils touchent le sol, meme apres la scene. */
    private static final Set<UUID> AIRBORNE = new HashSet<>();
    /** Joueurs qui ont le droit de vol passager {@link #HOLD}. */
    private static final Map<UUID, Held> HELD = new HashMap<>();
    /** Joueurs au sol au depart de la scene, et moment ou verifier qu'ils n'ont pas saute dans le vide entre-temps. */
    private static final Map<UUID, Integer> LEAPING = new HashMap<>();
    /** Joueurs figes : ni grappin, ni planeur, ni perle, ni chorus, ni souffle (demande de Luc, 27 decembre 2026), jusqu'a la fin de la scene chez leur client. */
    private static final Set<UUID> FROZEN = new HashSet<>();
    /** Joueurs dont la scene a coupe le vol au grappin ou au planeur : ils retombent en douceur le temps de le rouvrir (ticks). */
    private static final Set<UUID> CUT = new HashSet<>();
    private static final int SOFT_TICKS = 100;
    /** Le client tient le joueur en l'air : sans ce droit de vol, le serveur l'expulserait. */
    static final ResourceLocation HOLD = TheRift.id("voice_hold");

    private RiftVoice() {
    }

    static void register() {
        VoiceHush.register();
        NeoForge.EVENT_BUS.addListener(RiftVoice::onServerTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, RiftVoice::onDeath);
        NeoForge.EVENT_BUS.addListener(RiftVoice::onDamage);
        NeoForge.EVENT_BUS.addListener((EntityTeleportEvent.EnderPearl event) -> {
            if (frozen(event.getPlayer()) && !event.isCanceled()) {
                event.setCanceled(true);
                if (!event.getPlayer().isCreative()) {
                    event.getPlayer().getInventory().placeItemBackInInventory(Items.ENDER_PEARL.getDefaultInstance());
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityTeleportEvent.ChorusFruit event) -> {
            if (event.getEntityLiving() instanceof Player player && frozen(player)) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ExplosionKnockbackEvent event) -> {
            if (event.getAffectedEntity() instanceof Player player && frozen(player)) {
                event.setKnockbackVelocity(Vec3.ZERO);
            }
        });
        // son client a oublie la scene : rien ne la finirait
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            FROZEN.remove(event.getEntity().getUUID());
            CUT.remove(event.getEntity().getUUID());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            FROZEN.clear();
            CUT.clear();
            PLANNED.clear();
            LISTENING.clear();
            AIRBORNE.clear();
            HELD.clear();
            LEAPING.clear();
        });
    }

    /** Un grand moment vient d'arriver a ce joueur : la voix en parlera des que possible, une seule fois. */
    public static void trigger(ServerPlayer player, Scene scene) {
        if (state(player, scene) == 0) {
            mark(player, scene, WAITING);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && RiftWorld.isRift(player.level())) {
            trigger(player, Scene.DEATH);
        }
    }

    /** Ce joueur a vecu ce moment, scene entendue ou encore en attente. */
    public static boolean known(ServerPlayer player, Scene scene) {
        return state(player, scene) != 0;
    }

    private static byte state(ServerPlayer player, Scene scene) {
        // Ancienne donnee, d'avant les autres scenes.
        if (scene == Scene.DRAGON) {
            return player.getData(RiftTravel.VOICE_HEARD.get()) ? HEARD : 0;
        }
        return player.hasData(RiftTravel.VOICE_SCENES.get()) ? player.getData(RiftTravel.VOICE_SCENES.get()).getByte(scene.id()) : 0;
    }

    private static void mark(ServerPlayer player, Scene scene, byte state) {
        if (scene == Scene.DRAGON) {
            player.setData(RiftTravel.VOICE_HEARD.get(), state == HEARD);
            return;
        }
        final CompoundTag scenes = player.getData(RiftTravel.VOICE_SCENES.get()).copy();
        scenes.putByte(scene.id(), state);
        player.setData(RiftTravel.VOICE_SCENES.get(), scenes);
    }

    /** Oublie toutes les scenes entendues ou en attente (debug). */
    public static void forget(ServerPlayer player) {
        player.removeData(RiftTravel.VOICE_HEARD.get());
        player.removeData(RiftTravel.VOICE_SCENES.get());
        player.removeData(RiftTravel.NO_FLIGHT_TOLD.get());
        PLANNED.remove(player.getUUID());
    }

    /** Premiere scene a jouer maintenant pour ce joueur, ou null. */
    @Nullable
    private static Scene next(ServerPlayer player) {
        final boolean inRift = RiftWorld.isRift(player.level());
        for (Scene scene : Scene.values()) {
            final byte state = state(player, scene);
            if (state != HEARD && switch (scene) {
                case DRAGON -> NaturalRifts.dragonDefeated(player.server);
                case ENTRY -> inRift;
                // pas pendant que le regard chasse le joueur
                case ABYSS -> inRift && BiomeGaze.isOpen(player, fr.luc.therift.dimension.world.GiantIslands.Kind.ABYSS)
                        && player.level().getBiome(player.blockPosition()).is(RiftWorld.ABYSS);
                case DEATH, DUNGEON_FOREST -> inRift && state == WAITING;
                case RETURN -> !inRift && state == WAITING;
                case BOSS_REEF, BOSS_FOREST, BOSS_CRYSTAL, BOSS_FINAL -> state == WAITING;
            }) {
                return scene;
            }
        }
        return null;
    }

    /** L'oeil est en train de parler a ce joueur, ou il regarde une cinematique. */
    public static boolean listening(ServerPlayer player) {
        return LISTENING.containsKey(player.getUUID());
    }

    /** Ce joueur est fige par une scene : aucun gadget ne le deplace (serveur ; chez le client, {@code SceneHold.active}). */
    public static boolean frozen(Player player) {
        return FROZEN.contains(player.getUUID()) && player instanceof ServerPlayer;
    }

    /** La scene est finie chez le client ({@code SceneOverPayload}) : tout remarche, meme si la protection dure encore un peu. */
    public static void over(ServerPlayer player) {
        if (!FROZEN.contains(player.getUUID()) || Cinematic.next(player)) {
            return;
        }
        FROZEN.remove(player.getUUID());
        allowHold(player, false);
        HELD.remove(player.getUUID());
        LEAPING.remove(player.getUUID());
        if (CUT.remove(player.getUUID()) && !player.onGround() && !player.isInWater()) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SOFT_TICKS, 0, false, false, true));
        }
    }

    /** Grappin decroche, planeur replie, objet en cours d'usage relache. */
    private static void freeze(ServerPlayer player) {
        FROZEN.add(player.getUUID());
        if (RiftGrapple.pulled(player) || RiftGlider.gliding(player)) {
            CUT.add(player.getUUID());
        } else {
            CUT.remove(player.getUUID());
        }
        RiftGrapple.set(player, false);
        RiftGlider.set(player, false);
        player.stopUsingItem();
    }

    /**
     * Un generateur de creatures se tait tant que l'oeil parle a un joueur proche et que personne d'autre ne joue autour (demande de Luc,
     * 26 decembre 2026) ; creatifs et spectateurs ne comptent pas.
     */
    public static boolean stopsSpawner(ServerLevel level, BlockPos pos, int range) {
        if (LISTENING.isEmpty()) {
            return false;
        }
        boolean heard = false;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) >= range * range) {
                continue;
            }
            if (listening(player)) {
                heard = true;
            } else if (!player.isCreative() && !player.isSpectator()) {
                return false;
            }
        }
        return heard;
    }

    /** Comme {@link #quiet}, des que le client a fini la scene : la protection peut durer encore. */
    public static boolean free(ServerPlayer player) {
        return !FROZEN.contains(player.getUUID()) && (player.isPassenger() || next(player) == null);
    }

    /** Ni scene en cours, ni scene sur le point de partir (un joueur assis n'en entend pas avant de se lever). */
    static boolean quiet(ServerPlayer player) {
        return !LISTENING.containsKey(player.getUUID()) && (player.isPassenger() || next(player) == null);
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        final MinecraftServer server = event.getServer();
        final int now = server.getTickCount();
        LISTENING.entrySet().removeIf(scene -> {
            final ServerPlayer player = server.getPlayerList().getPlayer(scene.getKey());
            if (player != null && now < scene.getValue()) {
                return false;
            }
            if (player != null) {
                over(player);
                allowHold(player, false);
            }
            return true;
        });
        for (UUID id : LISTENING.keySet()) {
            final ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null && player.isAlive()) {
                VoiceHush.scatter(player, now);
            }
        }
        LEAPING.entrySet().removeIf(leap -> {
            if (now < leap.getValue()) {
                return false;
            }
            final ServerPlayer player = server.getPlayerList().getPlayer(leap.getKey());
            if (player != null && player.isAlive() && LISTENING.containsKey(leap.getKey()) && !settled(player) && !player.isPassenger()) {
                hold(player);
            }
            return true;
        });
        // La scene du client finit avant la protection : des que le joueur repart, plus de vol creatif possible.
        HELD.entrySet().removeIf(held -> {
            final ServerPlayer player = server.getPlayerList().getPlayer(held.getKey());
            if (player == null) {
                return true;
            }
            if (now < held.getValue().settled()) {
                held.setValue(new Held(held.getValue().settled(), player.position()));
                return false;
            }
            if (player.position().distanceToSqr(held.getValue().at()) > 1) {
                allowHold(player, false);
                return true;
            }
            return !LISTENING.containsKey(held.getKey());
        });
        AIRBORNE.removeIf(id -> {
            final ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || !player.isAlive()) {
                return true;
            }
            player.resetFallDistance();
            return !LISTENING.containsKey(id) && (player.onGround() || player.isInWater() || player.isPassenger());
        });
        if (now % 20 == 0) {
            PLANNED.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            final Planned planned = PLANNED.get(player.getUUID());
            if (planned == null ? now % 20 != 0 : now % 20 != 0 && now < planned.at()) {
                continue;
            }
            // Mort, en plein vortex ou deja en train d'ecouter : l'attente recommencera apres.
            final boolean awake = player.isAlive() && !player.isSpectator() && !RiftTravel.justTravelled(player);
            final Scene scene = awake ? next(player) : null;
            if (scene == null) {
                PLANNED.remove(player.getUUID());
            } else if (planned == null || planned.scene() != scene) {
                PLANNED.put(player.getUUID(), new Planned(scene, now + DELAY_TICKS));
            } else if (now >= planned.at() && settled(player)) {
                PLANNED.remove(player.getUUID());
                mark(player, scene, HEARD);
                speak(player, scene);
                TheRift.LOGGER.info("{} entend la voix de The Rift ({})", player.getScoreboardName(), scene.id());
            }
        }
    }

    /**
     * En l'air ou aux commandes d'un vaisseau, etre fige serait dangereux : la voix attend, prete a partir des que le joueur
     * touche le sol. L'attente ne repart pas de zero, sinon un joueur qui court en sautant ne l'entendrait jamais.
     */
    private static boolean settled(ServerPlayer player) {
        return !player.isPassenger() && (player.onGround() || player.isInWater() || player.getAbilities().flying);
    }

    /** Joue la scene tout de suite, sans la compter comme entendue. */
    public static void speak(ServerPlayer player, Scene scene) {
        final boolean natural = DimensionConfig.naturalRifts();
        final List<String> lines = new ArrayList<>();
        for (int i = 1; i <= scene.lines; i++) {
            lines.add("voice.therift." + scene.id() + "_" + i + (scene == Scene.DRAGON && i == 4 && !natural ? "_jump" : ""));
        }
        final String chat = scene != Scene.DRAGON ? "" : natural ? "message.therift.natural_rifts_awake"
                : TheRift.jumpsCanFail.getAsBoolean() ? "message.therift.shipwrecks_awake" : "";
        PacketDistributor.sendToPlayer(player, new VoicePayload(lines, chat));
        stage(player, scene.ticks());
    }

    /** Le client fige ce joueur pour une scene, voix ou cinematique : protege, laisse par les monstres, et tenu s'il est en l'air. */
    public static void stage(ServerPlayer player, int ticks) {
        Cinematic.drop(player);
        RiftTravel.protect(player, ticks);
        LISTENING.put(player.getUUID(), player.server.getTickCount() + ticks);
        freeze(player);
        // La voix attend le sol, mais la commande de debug, ou un saut juste avant l'arrivee du paquet, peuvent la lancer en vol.
        AIRBORNE.add(player.getUUID());
        if (!player.onGround() && !player.isInWater()) {
            LEAPING.remove(player.getUUID());
            hold(player);
        } else {
            allowHold(player, false);
            HELD.remove(player.getUUID());
            LEAPING.put(player.getUUID(), player.server.getTickCount() + LEAP_TICKS);
        }
    }

    /** Le joueur passe la scene : elle se ferme chez lui ({@link #SKIP_TICKS}), puis protection, vol prete et recul des monstres s'arretent. */
    public static void skip(ServerPlayer player) {
        Cinematic.drop(player);
        final int ticks = SKIP_TICKS + SceneView.leave(player), end = player.server.getTickCount() + ticks;
        if (LISTENING.computeIfPresent(player.getUUID(), (id, old) -> Math.min(old, end)) != null) {
            RiftTravel.shorten(player, ticks);
        }
    }

    private static void hold(ServerPlayer player) {
        allowHold(player, true);
        HELD.put(player.getUUID(), new Held(player.server.getTickCount() + SETTLE_TICKS, player.position()));
    }

    private static void allowHold(ServerPlayer player, boolean allow) {
        final AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight != null) {
            flight.removeModifier(HOLD);
            if (allow) {
                flight.addTransientModifier(new AttributeModifier(HOLD, 1, AttributeModifier.Operation.ADD_VALUE));
            }
        }
    }

    private static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && AIRBORNE.contains(player.getUUID())
                && (event.getSource().is(DamageTypeTags.IS_FALL) || event.getSource().is(DamageTypes.FLY_INTO_WALL))) {
            event.setCanceled(true);
        }
    }
}

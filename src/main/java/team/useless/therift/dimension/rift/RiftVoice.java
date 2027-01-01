package team.useless.therift.dimension.rift;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.dimension.network.VoicePayload;
import team.useless.therift.dimension.travel.RiftGlider;
import team.useless.therift.dimension.travel.RiftGrapple;
import team.useless.therift.dimension.world.RiftWorld;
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
 * The final boss of The Rift speaks at the great moments (asked by the team, 23 December 2026): each {@link Scene} is played
 * only once per player, when they are settled and alive. An absent player hears it at their next connection. The client
 * freezes the player during the scene ({@code client/RiftVoiceOverlay}); here, they are protected.
 */
public final class RiftVoice {

    /** Scenes, in the order they go if several are waiting; {@code lines}: number of lines spoken. */
    public enum Scene {
        /** The End dragon is dead: natural rifts if they are enabled, otherwise jumps that will end up at its home. */
        DRAGON(5),
        /** First entry into The Rift, by any means. */
        ENTRY(3),
        /** First death in The Rift, on respawning. */
        DEATH(2),
        /** First steps in the abyss, its domain. */
        ABYSS(2),
        /** First return home. */
        RETURN(2),
        /** First steps in the cavern of the petrified forest dungeon; no hint (asked by the team). */
        DUNGEON_FOREST(3),
        /** First victory over each boss: to be triggered through {@link #trigger} when they exist (step 6f). */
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

        /** Length of protection: the longest possible scene, a little more (ticks). */
        private int ticks() {
            return 90 + 140 * lines;
        }
    }

    /** Closing of the eye on the client (30 ticks), and a second to recover. */
    private static final int SKIP_TICKS = 50;
    /** Silence before the voice (ticks). */
    private static final int DELAY_TICKS = 100;
    private static final byte WAITING = 1;
    private static final byte HEARD = 2;

    /** The client has had time to freeze (ticks); after that, a player who moves by a block is free again. */
    private static final int SETTLE_TICKS = 60;
    /**
     * Scene started on the ground: after this delay, a player still in the air has jumped into the void and the client is
     * holding them (ticks).
     */
    private static final int LEAP_TICKS = 30;

    /** Player held in the air: {@code settled}, moment when {@code at} becomes their final place. */
    private record Held(int settled, Vec3 at) {
    }

    private record Planned(Scene scene, int at) {
    }

    private static final Map<UUID, Planned> PLANNED = new HashMap<>();

    /** End of each player's current scene (server ticks). */
    private static final Map<UUID, Integer> LISTENING = new HashMap<>();
    /** Players caught in the air: no fall damage until they touch the ground, even after the scene. */
    private static final Set<UUID> AIRBORNE = new HashSet<>();
    /** Players who have the temporary right to fly {@link #HOLD}. */
    private static final Map<UUID, Held> HELD = new HashMap<>();
    /**
     * Players on the ground when the scene started, and moment to check that they have not jumped into the void in the
     * meantime.
     */
    private static final Map<UUID, Integer> LEAPING = new HashMap<>();
    /** Frozen players: no grapple, glider, pearl, chorus or wind charge (asked by the team, 27 December 2026), until the end of the scene on their client. */
    private static final Set<UUID> FROZEN = new HashSet<>();
    /** Players whose grapple or glider flight was cut by the scene: they come down gently, time to open it again (ticks). */
    private static final Set<UUID> CUT = new HashSet<>();
    private static final int SOFT_TICKS = 100;
    /** The client holds the player in the air: without this right to fly, the server would kick them. */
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
        // their client has forgotten the scene: nothing would end it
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

    /** A great moment has just happened to this player: the voice will speak of it as soon as possible, only once. */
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

    /** This player has lived this moment, scene heard or still pending. */
    public static boolean known(ServerPlayer player, Scene scene) {
        return state(player, scene) != 0;
    }

    private static byte state(ServerPlayer player, Scene scene) {
        // Old data, from before the other scenes.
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

    /** Forgets all the scenes heard or pending (debug). */
    public static void forget(ServerPlayer player) {
        player.removeData(RiftTravel.VOICE_HEARD.get());
        player.removeData(RiftTravel.VOICE_SCENES.get());
        player.removeData(RiftTravel.NO_FLIGHT_TOLD.get());
        PLANNED.remove(player.getUUID());
    }

    /** First scene to play now for this player, or null. */
    @Nullable
    private static Scene next(ServerPlayer player) {
        final boolean inRift = RiftWorld.isRift(player.level());
        for (Scene scene : Scene.values()) {
            final byte state = state(player, scene);
            if (state != HEARD && switch (scene) {
                case DRAGON -> NaturalRifts.dragonDefeated(player.server);
                case ENTRY -> inRift;
                // not while the gaze is driving the player out
                case ABYSS -> inRift && BiomeGaze.isOpen(player, team.useless.therift.dimension.world.GiantIslands.Kind.ABYSS)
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

    /** The eye is speaking to this player, or they are watching a cutscene. */
    public static boolean listening(ServerPlayer player) {
        return LISTENING.containsKey(player.getUUID());
    }

    /** This player is frozen by a scene: no gadget moves them (server; on the client, {@code SceneHold.active}). */
    public static boolean frozen(Player player) {
        return FROZEN.contains(player.getUUID()) && player instanceof ServerPlayer;
    }

    /**
     * The scene is over on the client ({@code SceneOverPayload}): everything works again, even if the protection lasts a
     * little longer.
     */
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

    /** Grapple unhooked, glider folded, item in use released. */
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
     * A creature spawner keeps quiet as long as the eye is speaking to a nearby player and nobody else is playing around (asked by the team,
     * 26 December 2026); creative players and spectators do not count.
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

    /** Like {@link #quiet}, as soon as the client has finished the scene: the protection may last longer. */
    public static boolean free(ServerPlayer player) {
        return !FROZEN.contains(player.getUUID()) && (player.isPassenger() || next(player) == null);
    }

    /** No scene in progress, and none about to start (a seated player hears none before standing up). */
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
        // The client's scene ends before the protection: as soon as the player moves off, no more creative flight
        // possible.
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
            // Dead, in mid-vortex or already listening: the wait will start again afterwards.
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
     * In the air or at the controls of a ship, being frozen would be dangerous: the voice waits, ready to start as soon as
     * the player touches the ground. The wait does not start from zero, otherwise a player running and jumping would never
     * hear it.
     */
    private static boolean settled(ServerPlayer player) {
        return !player.isPassenger() && (player.onGround() || player.isInWater() || player.getAbilities().flying);
    }

    /** Plays the scene at once, without counting it as heard. */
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

    /**
     * The client freezes this player for a scene, voice or cutscene: protected, left alone by monsters, and held if they are in
     * the air.
     */
    public static void stage(ServerPlayer player, int ticks) {
        Cinematic.drop(player);
        RiftTravel.protect(player, ticks);
        LISTENING.put(player.getUUID(), player.server.getTickCount() + ticks);
        freeze(player);
        // The voice waits for the ground, but the debug command, or a jump just before the packet arrives, can start it
        // in flight.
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

    /** The player skips the scene: it closes for them ({@link #SKIP_TICKS}), then protection, lent flight and the monsters' retreat stop. */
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

package team.useless.therift.dimension.rift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.api.RiftEntryEvent;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.network.PassagePayload;
import team.useless.therift.dimension.network.ScenePayload;
import team.useless.therift.dimension.world.RiftWorld;
import team.useless.therift.dimension.world.RiftWorldData;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import team.useless.therift.dimension.temple.VillageRiftEntity;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Entering The Rift and leaving it on foot: entry point of each player (kept after death and disconnection), vortex,
 * arrival on the crash island's area, return to the entry point. The Rift is never erased.
 */
public final class RiftTravel {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, TheRift.MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TheRift.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<NaturalRiftEntity>> NATURAL_RIFT = ENTITIES.register("natural_rift",
            () -> EntityType.Builder.<NaturalRiftEntity>of(NaturalRiftEntity::new, MobCategory.MISC).sized(0.5f, 0.5f)
                    .clientTrackingRange(12).updateInterval(20).noSave().fireImmune().build("natural_rift"));
    /** Summit of the temple, to the village. */
    public static final DeferredHolder<EntityType<?>, EntityType<VillageRiftEntity>> VILLAGE_RIFT = ENTITIES.register("village_rift",
            () -> EntityType.Builder.<VillageRiftEntity>of(VillageRiftEntity::new, MobCategory.MISC).sized(0.5f, 0.5f)
                    .clientTrackingRange(12).updateInterval(20).noSave().fireImmune().build("village_rift"));

    /**
     * Where the player comes from: place where the rift took them, and their bed at that time (sleeping in The Rift
     * replaces it; it is given back on return).
     */
    public record Entry(ResourceKey<Level> level, Vec3 pos, float yaw, Optional<GlobalPos> bed, float bedAngle, boolean bedForced) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceKey.codec(Registries.DIMENSION).fieldOf("level").forGetter(Entry::level),
                Vec3.CODEC.fieldOf("pos").forGetter(Entry::pos),
                Codec.FLOAT.fieldOf("yaw").forGetter(Entry::yaw),
                GlobalPos.CODEC.optionalFieldOf("bed").forGetter(Entry::bed),
                Codec.FLOAT.optionalFieldOf("bed_angle", 0f).forGetter(Entry::bedAngle),
                Codec.BOOL.optionalFieldOf("bed_forced", false).forGetter(Entry::bedForced)
        ).apply(i, Entry::new));
    }

    /** Read by {@link #entry} only (no useful default value). */
    private static final Supplier<AttachmentType<Entry>> ENTRY = ATTACHMENTS.register("rift_entry",
            () -> AttachmentType.builder(() -> new Entry(Level.OVERWORLD, Vec3.ZERO, 0f, Optional.empty(), 0f, false))
                    .serialize(Entry.CODEC).copyOnDeath().build());
    /** Inventory and experience set aside between death in The Rift and respawn ({@link RiftDeath}). */
    static final Supplier<AttachmentType<CompoundTag>> KEPT = ATTACHMENTS.register("kept_on_death",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).build());
    /** World time from which the distress beacon can be used again. */
    public static final Supplier<AttachmentType<Long>> DISTRESS_READY = ATTACHMENTS.register("distress_ready",
            () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG).copyOnDeath().build());
    /** The player has heard the voice after the dragon's death ({@link RiftVoice}). */
    static final Supplier<AttachmentType<Boolean>> VOICE_HEARD = ATTACHMENTS.register("voice_heard",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    /** Flight given by a mod and taken away in The Rift, to be given back on leaving ({@link NoFlight}). */
    static final Supplier<AttachmentType<Boolean>> FLIGHT_LENT = ATTACHMENTS.register("flight_lent",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).build());

    /** The player knows that nobody flies in The Rift ({@link NoFlight}). */
    static final Supplier<AttachmentType<Boolean>> NO_FLIGHT_TOLD = ATTACHMENTS.register("no_flight_told",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    /** Other voice scenes: identifier to "pending" or "heard" ({@link RiftVoice}). */
    static final Supplier<AttachmentType<CompoundTag>> VOICE_SCENES = ATTACHMENTS.register("voice_scenes",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).copyOnDeath().build());

    /** Biomes open to this player and their last safe place ({@link BiomeGaze}). */
    static final Supplier<AttachmentType<CompoundTag>> BIOMES = ATTACHMENTS.register("biomes",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).copyOnDeath().build());

    /** Minimum length of the vortex, both ways. */
    private static final int VORTEX_MS = 4000;
    /** No damage while the vortex hides the screen, then a short respite (ticks). */
    private static final int PROTECTED_TICKS = 160;
    private static final int LANDING_SCATTER = 14;

    /** End of the protection, and moment when a rift can take the player again (server ticks). */
    private static final Map<UUID, Integer> PROTECTED = new HashMap<>();
    private static final Map<UUID, Integer> AWAY = new HashMap<>();

    private RiftTravel() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(RiftTravel::onDamage);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            PROTECTED.clear();
            AWAY.clear();
        });
        NeoForge.EVENT_BUS.addListener(NaturalRifts::onServerTick);
        RiftDeath.register();
        RiftVoice.register();
        NoFlight.register();
        BiomeGaze.register();
        Cinematic.register();
    }

    public static Optional<Entry> entry(ServerPlayer player) {
        return player.hasData(ENTRY.get()) ? Optional.of(player.getData(ENTRY.get())) : Optional.empty();
    }

    // --- going -------------------------------------------------------------------------------------------------------

    /** A rift has taken this player: entry point recorded, vortex, arrival on the crash island's area. */
    public static boolean enter(ServerPlayer player) {
        return enter(player, null, null);
    }

    /**
     * Like {@link #enter(ServerPlayer)}, with a chosen entry point and arrival.
     * @param from entry point to record in the player's world, or null for their position
     * @param to   place of arrival in The Rift, or null for the crash island's area
     */
    public static boolean enter(ServerPlayer player, @Nullable Vec3 from, @Nullable Vec3 to) {
        final ServerLevel level = player.serverLevel();
        final ServerLevel rift = level.getServer().getLevel(RiftWorld.LEVEL);
        if (rift == null || level == rift) {
            return false;
        }
        player.stopRiding();
        player.ejectPassengers();
        final Entry entry = entryAt(player, level, from != null ? from : player.position());
        if (!travel(player, rift, to != null ? to : landing(rift), -90f)) {
            return false;
        }
        if (arrive(player, entry)) {
            player.sendSystemMessage(Component.translatable("message.therift.arrival"));
        }
        NeoForge.EVENT_BUS.post(new RiftEntryEvent(player));
        if (!Cinematic.seen(player, Cinematic.Id.ARRIVAL)) {
            ArrivalScene.play(player, ScenePayload.Entry.VORTEX, VORTEX_MS / 50 + 20);
        }
        return true;
    }

    /**
     * A player has just arrived in The Rift aboard a ship (navigation moved them): entry point and beacon, as for an entry
     * on foot. The caller sends the arrival message.
     */
    public static void boarded(ServerPlayer player, ServerLevel from, Vec3 pos) {
        arrive(player, entryAt(player, from, pos));
    }

    private static Entry entryAt(ServerPlayer player, ServerLevel level, Vec3 pos) {
        final Optional<GlobalPos> bed = Optional.ofNullable(player.getRespawnPosition())
                .map(at -> GlobalPos.of(player.getRespawnDimension(), at));
        return new Entry(level.dimension(), pos, player.getYRot(), bed, player.getRespawnAngle(), player.isRespawnForced());
    }

    /** Entry point recorded, distress beacon given; true if the player had none. */
    private static boolean arrive(ServerPlayer player, Entry entry) {
        player.setData(ENTRY.get(), entry);
        TheRift.LOGGER.info("{} entre dans The Rift depuis {} {}", player.getScoreboardName(), entry.level().location(), entry.pos());
        final ItemStack beacon = new ItemStack(ItemContent.DISTRESS_BEACON.get());
        if (!player.getInventory().hasAnyMatching(stack -> stack.is(ItemContent.DISTRESS_BEACON.get()))) {
            if (!player.getInventory().add(beacon)) {
                player.drop(beacon, false);
            }
            return true;
        }
        return false;
    }

    /** Loads the area's chunks ahead: the vortex waits less. */
    static void preloadLanding(MinecraftServer server) {
        final ServerLevel rift = server.getLevel(RiftWorld.LEVEL);
        if (rift != null) {
            rift.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(RiftWorld.LANDING), 3, RiftWorld.LANDING);
        }
    }

    static Vec3 landing(ServerLevel rift) {
        final BlockPos center = landingCenter(rift);
        // A wreck may cover the middle of the area: we look beside it, further and further.
        for (int radius = LANDING_SCATTER; radius <= 4 * LANDING_SCATTER; radius += LANDING_SCATTER) {
            for (int i = 0; i < 8; i++) {
                final Optional<Vec3> at = SafeSpots.scattered(rift, center, radius);
                if (at.isPresent() && !TheRift.occupied.test(rift, at.get())) {
                    return at.get();
                }
            }
        }
        return Vec3.atBottomCenterOf(SafeSpots.surface(rift, center));
    }

    /** Centre of the crash island's landing area. */
    public static BlockPos landingCenter(ServerLevel rift) {
        return marker(rift, "landing_center", RiftWorld.LANDING);
    }

    /** Place of the colony where the shipwrecked respawn. */
    static Vec3 village(ServerLevel rift) {
        final BlockPos center = marker(rift, "village_spawn", RiftWorld.VILLAGE);
        return SafeSpots.near(rift, center, 10).orElseGet(() -> landing(rift));
    }

    /** Village chunks requested ahead. */
    public static void preloadVillage(ServerLevel rift) {
        final BlockPos center = RiftWorldData.get(rift).marker(TheRift.MOD_ID + ":village_spawn").orElse(RiftWorld.VILLAGE);
        rift.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(center), 3, center);
    }

    /** From The Rift to the refuge of the village, by the vortex, without changing worlds. */
    public static void toVillage(ServerPlayer player) {
        leap(player, village(player.serverLevel()), player.getYRot());
    }

    /** To this place in the same world, by the vortex. The caller has loaded the arrival chunks. */
    public static void leap(ServerPlayer player, Vec3 to, float yaw) {
        final ServerLevel level = player.serverLevel();
        final Vec3 left = player.position();
        PacketDistributor.sendToPlayer(player, new PassagePayload(VORTEX_MS, false, false));
        carry(player, to, yaw);
        level.playSound(null, left.x, left.y, left.z, SoundContent.RIFT_TRANSIT.get(), SoundSource.PLAYERS, 1f, 1f);
        level.playSound(null, to.x, to.y, to.z, SoundContent.RIFT_TRANSIT.get(), SoundSource.PLAYERS, 1f, 1f);
    }

    /** The move alone: the caller hides the loading from the player. */
    public static void carry(ServerPlayer player, Vec3 to, float yaw) {
        final ServerLevel level = player.serverLevel();
        team.useless.therift.dimension.travel.RiftGrapple.set(player, false);
        team.useless.therift.dimension.travel.RiftGlider.set(player, false);
        player.stopRiding();
        player.ejectPassengers();
        protect(player, PROTECTED_TICKS);
        player.teleportTo(level, to.x, to.y, to.z, yaw, 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
    }

    private static BlockPos marker(ServerLevel rift, String name, BlockPos fallback) {
        rift.getChunk(fallback.getX() >> 4, fallback.getZ() >> 4);
        RiftWorldData.flush(rift);
        return RiftWorldData.get(rift).marker(TheRift.MOD_ID + ":" + name).orElse(fallback);
    }

    // --- coming back
    // ------------------------------------------------------------------------------------------------------

    /**
     * Brings the player back to their entry point, otherwise to the nearest safe place, otherwise to their bed,
     * otherwise to the world's spawn point. True if the return happened.
     */
    public static boolean returnHome(ServerPlayer player) {
        if (!RiftWorld.isRift(player.level())
                || team.useless.therift.dimension.dungeon.ForestArena.isLocked(player.level(), player.blockPosition())) {
            return false;
        }
        final MinecraftServer server = player.server;
        final Optional<Entry> entry = entry(player);
        ServerLevel level = entry.map(e -> server.getLevel(e.level())).orElse(null);
        Optional<Vec3> target = Optional.empty();
        float yaw = entry.map(Entry::yaw).orElse(player.getYRot());
        if (level != null) {
            final Vec3 pos = entry.get().pos();
            loadAround(level, pos);
            target = SafeSpots.safe(level, pos) ? Optional.of(pos) : SafeSpots.near(level, BlockPos.containing(pos), 12);
        }
        if (target.isEmpty()) {
            final Optional<GlobalPos> bed = entry.isPresent() ? entry.get().bed() : Optional.ofNullable(player.getRespawnPosition())
                    .map(pos -> GlobalPos.of(player.getRespawnDimension(), pos));
            level = bed.map(b -> server.getLevel(b.dimension())).orElse(null);
            if (level != null && !RiftWorld.isRift(level)) {
                loadAround(level, Vec3.atCenterOf(bed.get().pos()));
                target = SafeSpots.near(level, bed.get().pos(), 4);
            }
        }
        if (target.isEmpty()) {
            level = server.overworld();
            final BlockPos spawn = SafeSpots.surface(level, level.getSharedSpawnPos());
            target = SafeSpots.near(level, spawn, 12);
        }
        if (target.isEmpty() || !travel(player, level, target.get(), yaw)) {
            return false;
        }
        // A bed placed in The Rift must not bring back a player who later dies elsewhere.
        if (player.getRespawnDimension() == RiftWorld.LEVEL) {
            final Optional<GlobalPos> bed = entry.flatMap(Entry::bed);
            player.setRespawnPosition(bed.map(GlobalPos::dimension).orElse(Level.OVERWORLD), bed.map(GlobalPos::pos).orElse(null),
                    entry.map(Entry::bedAngle).orElse(0f), entry.map(Entry::bedForced).orElse(false), false);
        }
        player.removeData(ENTRY.get());
        RiftVoice.trigger(player, RiftVoice.Scene.RETURN);
        TheRift.LOGGER.info("{} quitte The Rift vers {} {}", player.getScoreboardName(), level.dimension().location(), target.get());
        return true;
    }

    private static void loadAround(ServerLevel level, Vec3 pos) {
        final ChunkPos chunk = new ChunkPos(BlockPos.containing(pos));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.getChunk(chunk.x + dx, chunk.z + dz);
            }
        }
    }

    // --- common ------------------------------------------------------------------------------------------------------

    private static boolean travel(ServerPlayer player, ServerLevel to, Vec3 pos, float yaw) {
        final ServerLevel from = player.serverLevel();
        final Vec3 left = player.position();
        final BlockPos ticket = BlockPos.containing(pos);
        to.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(ticket), 3, ticket);
        PacketDistributor.sendToPlayer(player, new PassagePayload(VORTEX_MS, true, false));
        final int now = player.server.getTickCount();
        PROTECTED.put(player.getUUID(), now + PROTECTED_TICKS);
        AWAY.put(player.getUUID(), now + PROTECTED_TICKS);
        if (player.changeDimension(new DimensionTransition(to, pos, Vec3.ZERO, yaw, 0f, DimensionTransition.DO_NOTHING)) == null) {
            PROTECTED.remove(player.getUUID());
            TheRift.LOGGER.warn("{} n'a pas pu changer de monde", player.getScoreboardName());
            return false;
        }
        player.resetFallDistance();
        from.playSound(null, left.x, left.y, left.z, SoundContent.RIFT_TRANSIT.get(), SoundSource.PLAYERS, 1f, 1f);
        to.playSound(null, pos.x, pos.y, pos.z, SoundContent.RIFT_TRANSIT.get(), SoundSource.PLAYERS, 1f, 1f);
        return true;
    }

    /** No damage and no taking by a rift for this number of ticks. */
    public static void protect(ServerPlayer player, int ticks) {
        final int end = player.server.getTickCount() + ticks;
        PROTECTED.merge(player.getUUID(), end, Math::max);
        AWAY.merge(player.getUUID(), end, Math::max);
    }

    /**
     * A protection longer than this number of ticks is brought down to it: otherwise, skipping a scene would make one
     * untouchable.
     */
    static void shorten(ServerPlayer player, int ticks) {
        final int end = player.server.getTickCount() + ticks;
        PROTECTED.computeIfPresent(player.getUUID(), (id, old) -> Math.min(old, end));
        AWAY.computeIfPresent(player.getUUID(), (id, old) -> Math.min(old, end));
    }

    /** Has just travelled, or is still in the rift they came out of: it does not take them again. */
    static boolean justTravelled(ServerPlayer player) {
        return AWAY.getOrDefault(player.getUUID(), 0) > player.server.getTickCount();
    }

    /** As long as they touch the rift, the delay starts again: they must first move away from it. */
    static void keepAway(ServerPlayer player) {
        final int now = player.server.getTickCount();
        AWAY.merge(player.getUUID(), now + 20, Math::max);
    }

    private static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && PROTECTED.getOrDefault(player.getUUID(), 0) > player.server.getTickCount()) {
            event.setCanceled(true);
        }
    }
}

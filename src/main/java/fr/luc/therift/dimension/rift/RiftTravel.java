package fr.luc.therift.dimension.rift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.api.RiftEntryEvent;
import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.network.PassagePayload;
import fr.luc.therift.dimension.network.ScenePayload;
import fr.luc.therift.dimension.world.RiftWorld;
import fr.luc.therift.dimension.world.RiftWorldData;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import fr.luc.therift.dimension.temple.VillageRiftEntity;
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
 * Entrer dans The Rift et en sortir a pied : point d'entree de chaque joueur (garde apres la mort et la deconnexion),
 * vortex, arrivee sur l'aire de l'ile de crash, retour au point d'entree. The Rift n'est jamais effacee.
 */
public final class RiftTravel {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, TheRift.MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TheRift.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<NaturalRiftEntity>> NATURAL_RIFT = ENTITIES.register("natural_rift",
            () -> EntityType.Builder.<NaturalRiftEntity>of(NaturalRiftEntity::new, MobCategory.MISC).sized(0.5f, 0.5f)
                    .clientTrackingRange(12).updateInterval(20).noSave().fireImmune().build("natural_rift"));
    /** Sommet du temple, vers le village. */
    public static final DeferredHolder<EntityType<?>, EntityType<VillageRiftEntity>> VILLAGE_RIFT = ENTITIES.register("village_rift",
            () -> EntityType.Builder.<VillageRiftEntity>of(VillageRiftEntity::new, MobCategory.MISC).sized(0.5f, 0.5f)
                    .clientTrackingRange(12).updateInterval(20).noSave().fireImmune().build("village_rift"));

    /**
     * D'ou vient le joueur : endroit ou la faille l'a pris, et son lit d'alors (dormir dans The Rift le remplace ; il est
     * rendu au retour).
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

    /** Lu par {@link #entry} seulement (pas de valeur par defaut utile). */
    private static final Supplier<AttachmentType<Entry>> ENTRY = ATTACHMENTS.register("rift_entry",
            () -> AttachmentType.builder(() -> new Entry(Level.OVERWORLD, Vec3.ZERO, 0f, Optional.empty(), 0f, false))
                    .serialize(Entry.CODEC).copyOnDeath().build());
    /** Inventaire et experience mis de cote entre la mort dans The Rift et la reapparition ({@link RiftDeath}). */
    static final Supplier<AttachmentType<CompoundTag>> KEPT = ATTACHMENTS.register("kept_on_death",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).build());
    /** Heure du monde a partir de laquelle la balise de detresse peut resservir. */
    public static final Supplier<AttachmentType<Long>> DISTRESS_READY = ATTACHMENTS.register("distress_ready",
            () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG).copyOnDeath().build());
    /** Le joueur a entendu la voix apres la mort du dragon ({@link RiftVoice}). */
    static final Supplier<AttachmentType<Boolean>> VOICE_HEARD = ATTACHMENTS.register("voice_heard",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    /** Vol donne par un mod et retire dans The Rift, a rendre a la sortie ({@link NoFlight}). */
    static final Supplier<AttachmentType<Boolean>> FLIGHT_LENT = ATTACHMENTS.register("flight_lent",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).build());

    /** Le joueur sait qu'on ne vole pas dans The Rift ({@link NoFlight}). */
    static final Supplier<AttachmentType<Boolean>> NO_FLIGHT_TOLD = ATTACHMENTS.register("no_flight_told",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    /** Autres scenes de la voix : identifiant vers « en attente » ou « entendue » ({@link RiftVoice}). */
    static final Supplier<AttachmentType<CompoundTag>> VOICE_SCENES = ATTACHMENTS.register("voice_scenes",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).copyOnDeath().build());

    /** Biomes ouverts a ce joueur et son dernier endroit sur ({@link BiomeGaze}). */
    static final Supplier<AttachmentType<CompoundTag>> BIOMES = ATTACHMENTS.register("biomes",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).copyOnDeath().build());

    /** Duree minimale du vortex, a l'aller et au retour. */
    private static final int VORTEX_MS = 4000;
    /** Aucun degat pendant que le vortex cache l'ecran, puis un court repit (ticks). */
    private static final int PROTECTED_TICKS = 160;
    private static final int LANDING_SCATTER = 14;

    /** Fin de la protection, et moment ou une faille peut reprendre le joueur (ticks du serveur). */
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

    // --- aller -------------------------------------------------------------------------------------------------------

    /** Une faille a pris ce joueur : point d'entree note, vortex, arrivee sur l'aire de l'ile de crash. */
    public static boolean enter(ServerPlayer player) {
        return enter(player, null, null);
    }

    /**
     * Comme {@link #enter(ServerPlayer)}, avec un point d'entree et une arrivee choisis.
     *
     * @param from point d'entree a noter dans le monde du joueur, ou null pour sa position
     * @param to   place d'arrivee dans The Rift, ou null pour l'aire de l'ile de crash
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
     * Un joueur vient d'arriver dans The Rift a bord d'un vaisseau (la navigation l'a deplace) : point d'entree et balise,
     * comme pour une entree a pied. L'appelant envoie le message d'arrivee.
     */
    public static void boarded(ServerPlayer player, ServerLevel from, Vec3 pos) {
        arrive(player, entryAt(player, from, pos));
    }

    private static Entry entryAt(ServerPlayer player, ServerLevel level, Vec3 pos) {
        final Optional<GlobalPos> bed = Optional.ofNullable(player.getRespawnPosition())
                .map(at -> GlobalPos.of(player.getRespawnDimension(), at));
        return new Entry(level.dimension(), pos, player.getYRot(), bed, player.getRespawnAngle(), player.isRespawnForced());
    }

    /** Point d'entree note, balise de detresse donnee ; vrai si le joueur n'en avait pas. */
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

    /** Charge en avance les tronçons de l'aire : le vortex attend moins longtemps. */
    static void preloadLanding(MinecraftServer server) {
        final ServerLevel rift = server.getLevel(RiftWorld.LEVEL);
        if (rift != null) {
            rift.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(RiftWorld.LANDING), 3, RiftWorld.LANDING);
        }
    }

    static Vec3 landing(ServerLevel rift) {
        final BlockPos center = landingCenter(rift);
        // Une epave peut couvrir le milieu de l'aire : on cherche a cote, de plus en plus loin.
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

    /** Centre de l'aire d'atterrissage de l'ile de crash. */
    public static BlockPos landingCenter(ServerLevel rift) {
        return marker(rift, "landing_center", RiftWorld.LANDING);
    }

    /** Place de la colonie ou reapparaissent les naufrages. */
    static Vec3 village(ServerLevel rift) {
        final BlockPos center = marker(rift, "village_spawn", RiftWorld.VILLAGE);
        return SafeSpots.near(rift, center, 10).orElseGet(() -> landing(rift));
    }

    /** Troncons du village demandes d'avance. */
    public static void preloadVillage(ServerLevel rift) {
        final BlockPos center = RiftWorldData.get(rift).marker(TheRift.MOD_ID + ":village_spawn").orElse(RiftWorld.VILLAGE);
        rift.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(center), 3, center);
    }

    /** De The Rift au refuge du village, par le vortex, sans changer de monde. */
    public static void toVillage(ServerPlayer player) {
        leap(player, village(player.serverLevel()), player.getYRot());
    }

    /** Vers cette place du meme monde, par le vortex. L'appelant a charge les troncons d'arrivee. */
    public static void leap(ServerPlayer player, Vec3 to, float yaw) {
        final ServerLevel level = player.serverLevel();
        final Vec3 left = player.position();
        PacketDistributor.sendToPlayer(player, new PassagePayload(VORTEX_MS, false, false));
        carry(player, to, yaw);
        level.playSound(null, left.x, left.y, left.z, SoundContent.RIFT_TRANSIT.get(), SoundSource.PLAYERS, 1f, 1f);
        level.playSound(null, to.x, to.y, to.z, SoundContent.RIFT_TRANSIT.get(), SoundSource.PLAYERS, 1f, 1f);
    }

    /** Le deplacement seul : l'appelant cache le chargement chez le joueur. */
    public static void carry(ServerPlayer player, Vec3 to, float yaw) {
        final ServerLevel level = player.serverLevel();
        fr.luc.therift.dimension.travel.RiftGrapple.set(player, false);
        fr.luc.therift.dimension.travel.RiftGlider.set(player, false);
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

    // --- retour ------------------------------------------------------------------------------------------------------

    /**
     * Ramene le joueur a son point d'entree, sinon a la place sure la plus proche, sinon a son lit, sinon au point
     * d'apparition du monde. Vrai si le retour a eu lieu.
     */
    public static boolean returnHome(ServerPlayer player) {
        if (!RiftWorld.isRift(player.level())
                || fr.luc.therift.dimension.dungeon.ForestArena.isLocked(player.level(), player.blockPosition())) {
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
        // Un lit pose dans The Rift ne doit pas y ramener un joueur qui meurt ensuite ailleurs.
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

    // --- commun ------------------------------------------------------------------------------------------------------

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

    /** Ni degats ni prise par une faille pendant ce nombre de ticks. */
    public static void protect(ServerPlayer player, int ticks) {
        final int end = player.server.getTickCount() + ticks;
        PROTECTED.merge(player.getUUID(), end, Math::max);
        AWAY.merge(player.getUUID(), end, Math::max);
    }

    /** Une protection plus longue que ce nombre de ticks y est ramenee : sinon, passer une scene rendrait intouchable. */
    static void shorten(ServerPlayer player, int ticks) {
        final int end = player.server.getTickCount() + ticks;
        PROTECTED.computeIfPresent(player.getUUID(), (id, old) -> Math.min(old, end));
        AWAY.computeIfPresent(player.getUUID(), (id, old) -> Math.min(old, end));
    }

    /** Vient de voyager, ou est encore dans la faille d'ou il sort : elle ne le reprend pas. */
    static boolean justTravelled(ServerPlayer player) {
        return AWAY.getOrDefault(player.getUUID(), 0) > player.server.getTickCount();
    }

    /** Tant qu'il touche la faille, le delai recommence : il doit d'abord s'en ecarter. */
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

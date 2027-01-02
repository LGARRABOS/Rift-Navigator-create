package team.useless.therift.dimension.progress;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.CastawayContent;
import team.useless.therift.dimension.content.WakingStoneContent;
import team.useless.therift.dimension.dungeon.DungeonRules;
import team.useless.therift.dimension.entity.RiftRay;
import team.useless.therift.dimension.entity.SkyWhale;
import team.useless.therift.dimension.content.BlueprintItem;
import team.useless.therift.dimension.reef.ReefRules;
import team.useless.therift.dimension.rift.BiomeGaze;
import team.useless.therift.dimension.rift.RiftVoice;
import team.useless.therift.dimension.temple.Temple;
import team.useless.therift.dimension.travel.RiftGlider;
import team.useless.therift.dimension.world.GiantIslands;
import team.useless.therift.dimension.world.RiftWorld;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Advancements of the mod (29 December 2026, journey approved by the team): data and texts written by {@code tools/make_advancements.py}, game
 * moments announced by {@link #award}. An advancement earned during a cutscene or while the eye is speaking waits for it to end.
 * <p> New advancement: add it to the script, then call {@code award(player, "tab/name")} in the right place.
 */
public final class Milestones {
    private static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE, TheRift.MOD_ID);
    private static final Supplier<Trigger> REACHED = TRIGGERS.register("milestone", Trigger::new);

    /** An advancement to give at this server tick at the earliest. */
    private record Waiting(String id, int due) {
    }

    /** Player launched by the grapple: from where, and have they opened the glider. */
    private static final class Sling {
        final ResourceKey<net.minecraft.world.level.Level> level;
        final Vec3 from;
        boolean glided;

        Sling(ServerPlayer player) {
            level = player.level().dimension();
            from = player.position();
        }
    }

    private static final Map<UUID, List<Waiting>> WAITING = new HashMap<>();
    private static final Map<UUID, Sling> SLINGS = new HashMap<>();
    /** Seconds spent in the air on a ray's back. */
    private static final Map<UUID, Integer> RIDES = new HashMap<>();

    private static final double SLING = 60, WHALE = 24, REEF_FAUNA = 6;
    private static final int RIDE_SECONDS = 10;
    /** The same names in {@code tools/make_advancements.py}. */
    private static final Set<String> REEF_CREATURES = Set.of("tide_grazer", "air_minnow", "coralback_turtle", "mist_seahorse", "lantern_jelly",
            "rift_moray", "reef_angelfish");
    /** A ruin may have settled a few blocks from its piece. */
    private static final int RUIN_MARGIN = 5;

    private Milestones() {
    }

    public static void register(IEventBus modBus) {
        TRIGGERS.register(modBus);
        NeoForge.EVENT_BUS.addListener(Milestones::onServerTick);
        NeoForge.EVENT_BUS.addListener(Milestones::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Milestones::onLogin);
        NeoForge.EVENT_BUS.addListener(Milestones::onClone);
        NeoForge.EVENT_BUS.addListener(Milestones::onCrafted);
        NeoForge.EVENT_BUS.addListener(Milestones::onBook);
        // nothing is lost if the player leaves, or if the server stops, in the middle of a scene
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                flush(player);
                SLINGS.remove(player.getUUID());
                RIDES.remove(player.getUUID());
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> event.getServer().getPlayerList().getPlayers().forEach(Milestones::flush));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            WAITING.clear();
            SLINGS.clear();
            RIDES.clear();
        });
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> layout(event.getServer()));
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            if (event.getPlayer() == null) {
                layout(event.getPlayerList().getServer());
            }
        });
    }

    // ------------------------------------------------------------------ granting

    /**
     * This player has just lived this moment ({@code tab/name}, or {@code tab/name/part}). No effect if they already
     * have it.
     */
    public static void award(ServerPlayer player, String id) {
        award(player, id, 0);
    }

    /** Like {@link #award(ServerPlayer, String)}, not before this delay: the vortex hides the screen. */
    public static void award(ServerPlayer player, String id, int delay) {
        final List<Waiting> list = WAITING.computeIfAbsent(player.getUUID(), key -> new ArrayList<>());
        if (list.stream().noneMatch(w -> w.id.equals(id))) {
            list.add(new Waiting(id, player.server.getTickCount() + delay));
        }
    }

    /** All the players within this distance. */
    public static void awardAround(ServerLevel level, Vec3 at, double range, String id) {
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.position().distanceToSqr(at) <= range * range) {
                award(player, id);
            }
        }
    }

    /** Do they already have this advancement ({@code tab/name})? To avoid an expensive search. */
    public static boolean has(ServerPlayer player, String id) {
        final AdvancementHolder holder = player.server.getAdvancements().get(TheRift.id(id));
        return holder == null || player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    private static void flush(ServerPlayer player) {
        final List<Waiting> list = WAITING.remove(player.getUUID());
        if (list != null) {
            list.forEach(w -> REACHED.get().trigger(player, w.id));
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        final MinecraftServer server = event.getServer();
        if (WAITING.isEmpty() || server.getTickCount() % 5 != 0) {
            return;
        }
        final Iterator<Map.Entry<UUID, List<Waiting>>> all = WAITING.entrySet().iterator();
        while (all.hasNext()) {
            final Map.Entry<UUID, List<Waiting>> entry = all.next();
            final ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                all.remove();
            } else if (player.isAlive() && RiftVoice.free(player)) {
                entry.getValue().removeIf(w -> {
                    if (server.getTickCount() < w.due) {
                        return false;
                    }
                    REACHED.get().trigger(player, w.id);
                    return true;
                });
                if (entry.getValue().isEmpty()) {
                    all.remove();
                }
            }
        }
    }

    // ------------------------------------------------------------------ simple moments

    /**
     * A player from before the advancements receives what the world already knows about them; the rest comes from their position
     * and inventory.
     */
    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (RiftVoice.known(player, RiftVoice.Scene.ENTRY)) {
            award(player, "adventure/root");
        }
        if (player.getData(CastawayContent.CLAIMED)) {
            award(player, "adventure/castaway");
        }
        if (RiftVoice.known(player, RiftVoice.Scene.DEATH)) {
            award(player, "adventure/death");
        }
        if (RiftVoice.known(player, RiftVoice.Scene.BOSS_REEF)) {
            award(player, "adventure/lagoon_hermit");
        }
        if (RiftVoice.known(player, RiftVoice.Scene.BOSS_FOREST)) {
            award(player, "adventure/guardian");
        }
        final ServerLevel level = player.getRespawnPosition() == null ? null : player.server.getLevel(player.getRespawnDimension());
        if (level != null && level.isLoaded(player.getRespawnPosition())
                && WakingStoneContent.isStone(level.getBlockState(player.getRespawnPosition()))) {
            award(player, "life/waking");
        }
    }

    private static void onClone(PlayerEvent.Clone event) {
        if (event.isWasDeath() && event.getEntity() instanceof ServerPlayer player && RiftWorld.isRift(event.getOriginal().level())) {
            award(player, "adventure/death");
        }
    }

    /** Machine made at the crafting table: the only recipe where the blueprint is an ingredient. */
    private static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            for (int i = 0; i < event.getInventory().getContainerSize(); i++) {
                if (event.getInventory().getItem(i).getItem() instanceof BlueprintItem) {
                    award(player, "life/machine");
                    return;
                }
            }
        }
    }

    private static void onBook(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        final ItemStack stack = event.getItemStack();
        final WrittenBookContent book = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (book != null && !book.pages().isEmpty() && book.pages().getFirst().raw().getContents() instanceof TranslatableContents text
                && text.getKey().startsWith("book.therift.journal_")) {
            award(player, "life/journal");
        }
    }

    // ------------------------------------------------------------------ grapple then glider

    /** The grapple has just pulled or released this player. */
    public static void grapple(ServerPlayer player, boolean pulled) {
        if (pulled || !player.isAlive() || player.onGround() || !RiftWorld.isRift(player.level())) {
            SLINGS.remove(player.getUUID());
        } else {
            SLINGS.put(player.getUUID(), new Sling(player));
        }
    }

    private static void sling(ServerPlayer player) {
        final Sling sling = SLINGS.get(player.getUUID());
        if (sling == null) {
            return;
        }
        if (!player.isAlive() || player.isPassenger() || player.getAbilities().flying || player.level().dimension() != sling.level) {
            SLINGS.remove(player.getUUID());
            return;
        }
        sling.glided |= RiftGlider.gliding(player);
        if (player.onGround()) {
            SLINGS.remove(player.getUUID());
            if (sling.glided && player.position().subtract(sling.from).horizontalDistance() > SLING) {
                award(player, "adventure/sling");
            }
        }
    }

    // ------------------------------------------------------------------ once per second

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        sling(player);
        if ((player.tickCount + player.getId()) % 20 != 0 || !player.isAlive() || player.isSpectator() || !RiftWorld.isRift(player.level())) {
            return;
        }
        final ServerLevel rift = player.serverLevel();
        final BlockPos pos = player.blockPosition();
        award(player, "adventure/root");
        if (Temple.isVisited(rift, pos)) {
            award(player, "adventure/temple");
        } else if (Temple.isOnIslet(pos)) {
            award(player, "adventure/islet");
        }
        final Holder<Biome> biome = rift.getBiome(pos);
        final boolean reefs = biome.is(RiftWorld.REEFS);
        if (reefs) {
            award(player, "adventure/reefs");
            if (ReefRules.isDrawn(pos) && ReefRules.isQuiet(pos) && ReefRules.isInside(rift, pos)) {
                award(player, "adventure/reef_dungeon");
            }
        } else if (biome.is(RiftWorld.PETRIFIED_FOREST) && BiomeGaze.isOpen(player, GiantIslands.Kind.FOREST)) {
            award(player, "adventure/forest");
            if (DungeonRules.isInside(rift, pos)) {
                award(player, "adventure/forest_dungeon");
            }
        }
        ruins(player, rift, pos);
        fauna(player, rift, reefs);
        ride(player);
    }

    private static void ruins(ServerPlayer player, ServerLevel rift, BlockPos pos) {
        if (has(player, "life/ruins")) {
            return;
        }
        final var structures = rift.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (Ruins ruins : Ruins.values()) {
            for (StructureStart start : rift.structureManager().startsForStructure(new ChunkPos(pos), s -> structures.wrapAsHolder(s).is(ruins.tag))) {
                for (StructurePiece piece : start.getPieces()) {
                    if (piece.getBoundingBox().inflatedBy(RUIN_MARGIN).isInside(pos)) {
                        award(player, "life/ruins/" + ruins.name().toLowerCase(java.util.Locale.ROOT));
                    }
                }
            }
        }
    }

    private enum Ruins {
        ISLES, REEFS, FOREST;

        final TagKey<Structure> tag = TagKey.create(Registries.STRUCTURE, TheRift.id("ruins/" + name().toLowerCase(java.util.Locale.ROOT)));
    }

    private static void fauna(ServerPlayer player, ServerLevel rift, boolean reefs) {
        if (!has(player, "life/whale") && rift.getEntitiesOfClass(SkyWhale.class, player.getBoundingBox().inflate(WHALE)).stream().anyMatch(Entity::isAlive)) {
            award(player, "life/whale");
        }
        if (reefs && !has(player, "life/aquarium")) {
            for (Entity near : rift.getEntities(player, player.getBoundingBox().inflate(REEF_FAUNA), Entity::isAlive)) {
                final ResourceLocation type = BuiltInRegistries.ENTITY_TYPE.getKey(near.getType());
                if (type.getNamespace().equals(TheRift.MOD_ID) && REEF_CREATURES.contains(type.getPath())) {
                    award(player, "life/aquarium/" + type.getPath());
                }
            }
        }
    }

    private static void ride(ServerPlayer player) {
        if (player.getVehicle() instanceof RiftRay ray && ray.isSaddled() && !ray.onGround() && !ray.isInWater()) {
            if (RIDES.merge(player.getUUID(), 1, Integer::sum) == RIDE_SECONDS) {
                award(player, "life/ride");
            }
        } else {
            RIDES.remove(player.getUUID());
        }
    }

    // ------------------------------------------------------------------ place in the tree

    /** Minecraft lays out the tree by itself; we impose the journey approved by the team (a main line, branches around it). */
    private static void layout(MinecraftServer server) {
        try (Reader in = server.getResourceManager().openAsReader(TheRift.id("advancement_layout.json"))) {
            for (Map.Entry<String, JsonElement> place : JsonParser.parseReader(in).getAsJsonObject().entrySet()) {
                final AdvancementHolder holder = server.getAdvancements().get(TheRift.id(place.getKey()));
                if (holder != null) {
                    holder.value().display().ifPresent(display -> display.setLocation(
                            place.getValue().getAsJsonArray().get(0).getAsFloat(), place.getValue().getAsJsonArray().get(1).getAsFloat()));
                }
            }
        } catch (IOException | RuntimeException e) {
            TheRift.LOGGER.warn("Place des progres illisible, Minecraft les range lui-meme", e);
        }
    }

    // ------------------------------------------------------------------ criterion

    /** Criterion {@code therift:milestone}: the moment of this name has just happened. */
    public static final class Trigger extends SimpleCriterionTrigger<Trigger.Instance> {
        @Override
        public Codec<Instance> codec() {
            return Instance.CODEC;
        }

        void trigger(ServerPlayer player, String id) {
            trigger(player, instance -> instance.id.equals(id));
        }

        public record Instance(Optional<ContextAwarePredicate> player, String id) implements SimpleInstance {
            static final Codec<Instance> CODEC = RecordCodecBuilder.create(in -> in.group(
                    EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                    Codec.STRING.fieldOf("id").forGetter(Instance::id)).apply(in, Instance::new));
        }
    }
}

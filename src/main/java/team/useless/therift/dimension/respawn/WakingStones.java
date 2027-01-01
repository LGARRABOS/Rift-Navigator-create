package team.useless.therift.dimension.respawn;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.content.WakingStoneContent;
import team.useless.therift.dimension.dungeon.DungeonRules;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.world.RiftWorld;
import team.useless.therift.dimension.world.RiftWorldData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Respawn stones (asked by the team, 28 December 2026): a click makes the stone the player's respawn point. In The Rift, they alone set it; a bed
 * there only serves to skip the dark phase. Stone destroyed: the village ({@code rift/RiftDeath}).
 * <p> The game places some in the refuge of the village, at the entrance of the dungeons and in front of the boss doors. They are neither in
 * the island tiles nor in the plans: they are placed when a player approaches, so also in already explored worlds, and come back after a
 * {@code rebuild}. New dungeon: add it to {@link DungeonRules#wakingPlaces}.
 */
public final class WakingStones {
    /** Middle of the recess south of the refuge, from the corner of the island. */
    private static final BlockPos REFUGE = new BlockPos(703, 107, 380);
    private static final int PERIOD = 20, NEAR = 40, SEARCH = 8, SEARCH_UP = 5;
    /** Last stone sent to each player. */
    private static final Map<UUID, Optional<GlobalPos>> SENT = new HashMap<>();

    /** Blocks of the small places built around the stones, unbreakable; recognised the first time a player passes. */
    private static final Map<BlockPos, Block> SHRINES = new HashMap<>();

    /**
     * Spot where the game places a stone: in its own small place, or, if that cannot be built (a player's chest in the way), as near as
     * possible to {@code center}, among the allowed cells.
     */
    public record Place(String id, BlockPos center, Predicate<BlockPos> allowed, WakingShrine shrine) {
    }

    private WakingStones() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(WakingStones::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(WakingStones::onSetSpawn);
        WakingTrip.register();
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> SENT.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            SHRINES.clear();
            WakingDetail.stop();
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> SENT.remove(event.getEntity().getUUID()));
    }

    /** Block of a small place built around a stone. */
    public static boolean isShrine(ServerLevel level, BlockPos pos) {
        final Block block = SHRINES.get(pos);
        return block != null && RiftWorld.isRift(level) && level.getBlockState(pos).is(block);
    }

    static void wake(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        final Vec3 center = Vec3.atCenterOf(pos);
        if (WakingAtlas.aboard(level, pos)) {
            NoticePayload.show(player, "waking_stone_aboard");
            return;
        }
        // otherwise a stone brought into an arena would bring players back in mid-fight
        if (!state.getValue(WakingStoneBlock.NATURAL) && DungeonRules.isInside(level, pos)) {
            NoticePayload.show(player, "waking_stone_dungeon");
            return;
        }
        meet(level, pos, state, player);
        if (pos.equals(player.getRespawnPosition()) && player.getRespawnDimension() == level.dimension()) {
            NoticePayload.show(player, "waking_stone_already");
            return;
        }
        player.setRespawnPosition(level.dimension(), pos.immutable(), player.getYRot(), false, false);
        if (!pos.equals(player.getRespawnPosition())) {
            return; // refused by another mod
        }
        level.playSound(null, pos, SoundContent.WAKING_STONE.get(), SoundSource.BLOCKS, 0.9f, 1);
        level.sendParticles(player, state.is(WakingStoneContent.WAYFARER) ? ParticleContent.CRYSTAL_SHARD.get() : ParticleContent.TEMPLE_EMBER.get(), false, center.x, center.y + 0.6, center.z, 14, 0.3, 0.2, 0.3, 0.08);
        NoticePayload.show(player, "waking_stone_set");
        team.useless.therift.dimension.progress.Milestones.award(player, "life/waking");
        sync(player);
    }

    /** Touched: it is now on this player's map. */
    private static void meet(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        if (state.getValue(WakingStoneBlock.NATURAL)) {
            placed(level).forEach((id, at) -> {
                if (at.equals(pos)) {
                    WakingAtlas.learn(player, id);
                }
            });
        } else {
            WakingAtlas.made(level, pos, player, "");
            WakingAtlas.learn(player, WakingAtlas.key(pos));
        }
    }

    /** Stones placed by the game: place name, position. */
    public static Map<String, BlockPos> placed(ServerLevel level) {
        return RiftWorld.isRift(level) ? Placed.get(level).stones : Map.of();
    }

    /** In The Rift, a bed no longer changes the respawn point. */
    private static void onSetSpawn(PlayerSetSpawnEvent event) {
        if (event.getSpawnLevel() == RiftWorld.LEVEL && event.getNewSpawn() != null && RiftWorld.isRift(event.getEntity().level())
                && event.getEntity().level().getBlockState(event.getNewSpawn()).getBlock() instanceof BedBlock) {
            event.setCanceled(true);
        }
    }

    private static void sync(ServerPlayer player) {
        final Optional<GlobalPos> now = Optional.ofNullable(player.getRespawnPosition()).map(pos -> GlobalPos.of(player.getRespawnDimension(), pos));
        if (!now.equals(SENT.put(player.getUUID(), now))) {
            PacketDistributor.sendToPlayer(player, new WakingStonePayload(now));
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        WakingDetail.tick(player);
        if (player.tickCount % PERIOD != 1) {
            return;
        }
        follow(player);
        sync(player);
        WakingAtlas.look(player);
        WakingChart.survey(player);
        WakingAtlas.follow(player);
        if (!RiftWorld.isRift(player.level())) {
            return;
        }
        final ServerLevel level = player.serverLevel();
        final List<Place> places = new ArrayList<>(DungeonRules.wakingPlaces(level, player.blockPosition()));
        RiftWorldData.get(level).marker(TheRift.MOD_ID + ":village_spawn").ifPresent(center ->
                // the middle of the refuge stays free: one respawns there without a stone
                places.add(new Place("village", center, pos -> Math.abs(pos.getY() - center.getY()) <= 1 && pos.distSqr(center) >= 5,
                        WakingShrine.refuge(RiftWorld.ISLAND_ORIGIN.offset(REFUGE)))));
        for (Place place : places) {
            if (place.shrine().stone().closerToCenterThan(player.position(), NEAR) && loaded(level, place.center()) && loaded(level, place.shrine().stone())) {
                keep(level, place);
            }
        }
    }

    private static final String ENTRANCE = "_entrance";

    /**
     * A dungeon starts again: its stones beyond the entrance go back to sleep, so nobody arrives by the map or by dying behind puzzles that are closed again. Each player
     * has to find them once more.
     */
    public static void sleep(ServerLevel level, List<Place> places) {
        final Placed placed = Placed.get(level);
        for (Place place : places) {
            if (!place.id().endsWith(ENTRANCE)) {
                placed.asleep.put(place.id(), level.getGameTime());
            }
        }
        placed.setDirty();
    }

    /** Puts the stones of a renewed dungeon back without waiting for a player. */
    public static void restore(ServerLevel level, List<Place> places) {
        places.stream().filter(place -> loaded(level, place.center()) && loaded(level, place.shrine().stone())).forEach(place -> keep(level, place));
    }

    /** World time from which this stone must have been found to still count. */
    static long asleep(ServerLevel level, String id) {
        return RiftWorld.isRift(level) ? Placed.get(level).asleep.getOrDefault(id, 0L) : 0;
    }

    private static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.hasChunksAt(pos.offset(-SEARCH - 1, 0, -SEARCH - 1), pos.offset(SEARCH + 1, 0, SEARCH + 1));
    }

    private static void keep(ServerLevel level, Place place) {
        final Placed placed = Placed.get(level);
        final BlockPos known = placed.stones.get(place.id());
        if (build(level, place.shrine())) {
            final BlockPos at = place.shrine().stone();
            if (level.getBlockState(at).is(WakingStoneContent.STONE) && !level.getChunkAt(at).getBlockEntities().containsKey(at)) {
                // a rebuild has redone the cell under the stone: without its entity, the player would see only the base; placed
                // again the next second
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                return;
            }
            if (!at.equals(known) || !level.getBlockState(at).is(WakingStoneContent.STONE)) {
                if (known != null && !at.equals(known)) {
                    // placed by an earlier version, with nothing around: those who respawned there follow
                    if (isNatural(level.getBlockState(known))) {
                        level.removeBlock(known, false);
                    }
                    placed.moved.put(known, at);
                }
                put(level, placed, place.id(), at);
            }
            return;
        }
        if (known != null && !level.getBlockState(known).isAir()) {
            return; // in place, or cell taken by a player
        }
        final BlockPos at = known != null && place.allowed().test(known) && around(level, known, false) >= 0 ? known : find(level, place);
        if (at != null) {
            put(level, placed, place.id(), at);
        }
    }

    private static void put(ServerLevel level, Placed placed, String id, BlockPos at) {
        level.setBlock(at, WakingStoneContent.STONE.get().defaultBlockState().setValue(WakingStoneBlock.NATURAL, true), Block.UPDATE_ALL);
        placed.stones.put(id, at);
        placed.setDirty();
        TheRift.LOGGER.info("Pierre de reapparition posee ({}) en {}", id, at.toShortString());
    }

    private static boolean isNatural(BlockState state) {
        return state.is(WakingStoneContent.STONE) && state.getValue(WakingStoneBlock.NATURAL);
    }

    /**
     * Builds or repairs the small place; false if the stone's spot is taken. A chest or a machine is never replaced, and in the refuge nothing a
     * player has placed.
     */
    private static boolean build(ServerLevel level, WakingShrine shrine) {
        final BlockState there = level.getBlockState(shrine.stone());
        if (!there.is(WakingStoneContent.STONE) && (there.hasBlockEntity() || shrine.gentle() && !there.canBeReplaced())) {
            return false;
        }
        shrine.blocks().forEach((pos, state) -> {
            final BlockState now = level.getBlockState(pos);
            if (!now.is(state.getBlock())) {
                if (now.hasBlockEntity() && !isNatural(now) || shrine.gentle() && !now.canBeReplaced()) {
                    return;
                }
                level.setBlock(pos, state, Block.UPDATE_ALL);
            }
            if (!state.isAir()) {
                SHRINES.put(pos, state.getBlock());
            }
        });
        return true;
    }

    /** A player's respawn point follows a stone the game has moved; that of a stone asleep again goes back to the entrance of its dungeon. */
    private static void follow(ServerPlayer player) {
        if (player.getRespawnPosition() == null || player.getRespawnDimension() != RiftWorld.LEVEL) {
            return;
        }
        final ServerLevel rift = player.server.getLevel(RiftWorld.LEVEL);
        final BlockPos to = rift == null ? null : Placed.get(rift).moved.get(player.getRespawnPosition());
        if (to != null) {
            player.setRespawnPosition(RiftWorld.LEVEL, to, player.getRespawnAngle(), false, false);
        }
        if (rift == null) {
            return;
        }
        final Placed placed = Placed.get(rift);
        for (String id : placed.asleep.keySet()) {
            if (player.getRespawnPosition().equals(placed.stones.get(id)) && !WakingAtlas.knows(player, rift, id)) {
                final BlockPos entrance = placed.stones.get(id.replaceFirst("^([a-z]+_-?\\d+_-?\\d+)_.*$", "$1" + ENTRANCE));
                if (entrance != null) {
                    player.setRespawnPosition(RiftWorld.LEVEL, entrance, player.getRespawnAngle(), false, false);
                }
                return;
            }
        }
    }

    /**
     * First a flat floor that can be walked all around, otherwise the clearest. Failing a flat floor (the Hermit's arena has only steps in front
     * of its door), a step against a wall, to leave the way clear.
     */
    @Nullable
    private static BlockPos find(ServerLevel level, Place place) {
        BlockPos best = null;
        int score = 0;
        for (BlockPos pos : BlockPos.betweenClosed(place.center().offset(-SEARCH, -SEARCH_UP, -SEARCH), place.center().offset(SEARCH, SEARCH_UP, SEARCH))) {
            if (!place.allowed().test(pos)) {
                continue;
            }
            final int flat = around(level, pos, false), steps = flat < 5 ? around(level, pos, true) : 0;
            final int found = flat >= 5 ? 10 + flat : steps >= 5 ? 10 - steps : 0;
            if (found > score || found > 0 && found == score && pos.distSqr(place.center()) < best.distSqr(place.center())) {
                best = pos.immutable();
                score = found;
            }
        }
        return best;
    }

    /**
     * How many of the eight neighbouring columns one can stand in, at the same height or within a step; -1 if the stone does
     * not fit there.
     */
    private static int around(ServerLevel level, BlockPos pos, boolean steps) {
        if (!stands(level, pos) || !level.isEmptyBlock(pos.above(2))) {
            return -1;
        }
        int free = 0;
        for (BlockPos side : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            if (!side.equals(pos) && (stands(level, side) || steps && (stands(level, side.above()) || stands(level, side.below())))) {
                free++;
            }
        }
        return free;
    }

    private static boolean stands(ServerLevel level, BlockPos pos) {
        return level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    /** Stones placed by the game. */
    private static final class Placed extends SavedData {
        private static final String MOVED = "moved", ASLEEP = "asleep";
        private final Map<String, BlockPos> stones = new HashMap<>();
        /** Old places, to the new ones. */
        private final Map<BlockPos, BlockPos> moved = new HashMap<>();
        /** Stones of a dungeon that has started again, and when. */
        private final Map<String, Long> asleep = new HashMap<>();

        static Placed get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Placed::new, (tag, registries) -> {
                final Placed data = new Placed();
                for (String id : tag.getAllKeys()) {
                    NbtUtils.readBlockPos(tag, id).ifPresent(pos -> data.stones.put(id, pos));
                }
                for (Tag entry : tag.getList(MOVED, Tag.TAG_COMPOUND)) {
                    NbtUtils.readBlockPos((CompoundTag) entry, "from").ifPresent(from -> NbtUtils.readBlockPos((CompoundTag) entry, "to").ifPresent(to -> data.moved.put(from, to)));
                }
                final CompoundTag asleep = tag.getCompound(ASLEEP);
                asleep.getAllKeys().forEach(id -> data.asleep.put(id, asleep.getLong(id)));
                return data;
            }, null), "therift_waking_stones");
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            stones.forEach((id, pos) -> tag.put(id, NbtUtils.writeBlockPos(pos)));
            final ListTag list = new ListTag();
            moved.forEach((from, to) -> {
                final CompoundTag entry = new CompoundTag();
                entry.put("from", NbtUtils.writeBlockPos(from));
                entry.put("to", NbtUtils.writeBlockPos(to));
                list.add(entry);
            });
            tag.put(MOVED, list);
            final CompoundTag times = new CompoundTag();
            asleep.forEach(times::putLong);
            tag.put(ASLEEP, times);
            return tag;
        }
    }
}

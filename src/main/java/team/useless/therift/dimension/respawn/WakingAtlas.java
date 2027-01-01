package team.useless.therift.dimension.respawn;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.content.WakingStoneContent;
import team.useless.therift.dimension.dungeon.DungeonRules;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.temple.Temple;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Waking stones each player knows, for their map ({@link WakingMapItem}; asked by the team, 29 December 2026). The game's are discovered by passing
 * near them, without touching, like those of other players (asked by the team); one's own are known as soon as they are placed.
 * <p> Key of a stone: its place name ({@code WakingStones.Place}) for the game's, which may move, or {@code @} and its position for players'.
 */
public final class WakingAtlas {
    /** From there, a visible stone is discovered; from very near, even if something hides it. */
    private static final double SEEN = 24, BESIDE = 8;
    static final int NAME_LENGTH = 32;
    private static final char MADE = '@';

    private WakingAtlas() {
    }

    // --- players' stones -----------------------------------------------------------------------------------------

    /** Crafted stone: who placed it, and the name they gave it (empty: none). */
    record Made(UUID owner, String ownerName, String name) {
    }

    /** Players' stones of a world. */
    static final class MadeStones extends SavedData {
        final Map<BlockPos, Made> stones = new HashMap<>();

        static MadeStones get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(MadeStones::new, (tag, registries) -> {
                final MadeStones data = new MadeStones();
                for (Tag entry : tag.getList("stones", Tag.TAG_COMPOUND)) {
                    final CompoundTag one = (CompoundTag) entry;
                    data.stones.put(BlockPos.of(one.getLong("pos")), new Made(one.getUUID("owner"), one.getString("owner_name"), one.getString("name")));
                }
                return data;
            }, null), "therift_made_waking_stones");
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            final ListTag list = new ListTag();
            stones.forEach((pos, made) -> {
                final CompoundTag one = new CompoundTag();
                one.putLong("pos", pos.asLong());
                one.putUUID("owner", made.owner());
                one.putString("owner_name", made.ownerName());
                one.putString("name", made.name());
                list.add(one);
            });
            tag.put("stones", list);
            return tag;
        }
    }

    static String key(BlockPos pos) {
        return MADE + Long.toString(pos.asLong());
    }

    /** Placed by this player, or touched by them while nobody is known to have placed it. */
    static void made(ServerLevel level, BlockPos pos, ServerPlayer player, String name) {
        final MadeStones data = MadeStones.get(level);
        if (data.stones.putIfAbsent(pos.immutable(), new Made(player.getUUID(), player.getScoreboardName(), clean(name))) == null) {
            data.setDirty();
        }
    }

    static void unmade(ServerLevel level, BlockPos pos) {
        final MadeStones data = MadeStones.get(level);
        if (data.stones.remove(pos) != null) {
            data.setDirty();
        }
    }

    /** A stone wakes nobody aboard a ship, nor in a dungeon: it has no business on the map. */
    static boolean useless(ServerLevel level, BlockPos pos) {
        return aboard(level, pos) || DungeonRules.isInside(level, pos);
    }

    static boolean aboard(ServerLevel level, BlockPos pos) {
        final Vec3 center = Vec3.atCenterOf(pos);
        return TheRift.worldPosition.apply(level, center).distanceToSqr(center) > 1;
    }

    private static String clean(String name) {
        final String text = net.minecraft.util.StringUtil.filterText(name).strip();
        return text.length() > NAME_LENGTH ? text.substring(0, NAME_LENGTH) : text;
    }

    public static void rename(ServerPlayer player, String key, String name) {
        final BlockPos pos = madeAt(key);
        final MadeStones data = MadeStones.get(player.serverLevel());
        final Made made = pos == null ? null : data.stones.get(pos);
        if (made != null && made.owner().equals(player.getUUID())) {
            data.stones.put(pos, new Made(made.owner(), player.getScoreboardName(), clean(name)));
            data.setDirty();
            show(player, false);
        }
    }

    @Nullable
    private static BlockPos madeAt(String key) {
        try {
            return key.length() > 1 && key.charAt(0) == MADE ? BlockPos.of(Long.parseLong(key.substring(1))) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // --- what a player knows ---------------------------------------------------------------------------------------

    /** Known keys, per world, with the world time at which each was found. */
    private static CompoundTag known(ServerPlayer player, ServerLevel level) {
        return player.getData(WakingStoneContent.KNOWN).getCompound(level.dimension().location().toString());
    }

    static boolean knows(ServerPlayer player, String key) {
        return knows(player, player.serverLevel(), key);
    }

    static boolean knows(ServerPlayer player, ServerLevel level, String key) {
        return knows(known(player, level), level, key);
    }

    /** Found, and since the last time it fell asleep. Maps from before 1 January 2027 hold no time, which reads as 1. */
    private static boolean knows(CompoundTag known, ServerLevel level, String key) {
        return known.contains(key) && known.getLong(key) >= WakingStones.asleep(level, key);
    }

    /** True if the player did not know it. */
    static boolean learn(ServerPlayer player, String key) {
        final CompoundTag known = known(player, player.serverLevel());
        if (knows(known, player.serverLevel(), key)) {
            return false;
        }
        known.putLong(key, Math.max(1, player.level().getGameTime()));
        store(player, known);
        return true;
    }

    static void forget(ServerPlayer player, String key) {
        final CompoundTag known = known(player, player.serverLevel());
        known.remove(key);
        store(player, known);
    }

    private static void store(ServerPlayer player, CompoundTag known) {
        final CompoundTag all = player.getData(WakingStoneContent.KNOWN).copy();
        all.put(player.level().dimension().location().toString(), known);
        player.setData(WakingStoneContent.KNOWN, all);
    }

    /** Called every second. */
    static void look(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }
        final ServerLevel level = player.serverLevel();
        final BlockPos home = player.getRespawnPosition();
        if (home != null && player.getRespawnDimension() == level.dimension() && level.isLoaded(home) && !knows(player, key(home))) {
            // crafted before the map: their respawn point, therefore theirs
            final BlockState state = level.getBlockState(home);
            if (WakingStoneContent.isStone(state) && !state.getValue(WakingStoneBlock.NATURAL)) {
                made(level, home, player, "");
                learn(player, key(home));
            }
        }
        WakingStones.placed(level).forEach((id, pos) -> pass(player, level, id, pos));
        MadeStones.get(level).stones.keySet().forEach(pos -> {
            if (pos.closerToCenterThan(player.position(), SEEN) && !useless(level, pos)) {
                pass(player, level, key(pos), pos);
            }
        });
    }

    private static void pass(ServerPlayer player, ServerLevel level, String id, BlockPos pos) {
        if (pos.closerToCenterThan(player.position(), SEEN) && !knows(player, id) && level.isLoaded(pos) && WakingStoneContent.isStone(level.getBlockState(pos))
                && (pos.closerToCenterThan(player.position(), BESIDE) || sees(player, level, pos))) {
            discover(player, id);
        }
    }

    private static boolean sees(ServerPlayer player, ServerLevel level, BlockPos pos) {
        final BlockHitResult hit = level.clip(new ClipContext(player.getEyePosition(), Vec3.atCenterOf(pos), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos);
    }

    static void discover(ServerPlayer player, String key) {
        if (learn(player, key)) {
            NoticePayload.show(player, "waking_map_found");
            player.playNotifySound(SoundContent.WAKING_STONE.get(), SoundSource.BLOCKS, 0.45f, 1.35f);
        }
    }

    // --- map -------------------------------------------------------------------------------------------------------

    /** Place of a stone known to this player in their world, if it still exists. */
    static Optional<BlockPos> find(ServerPlayer player, String key) {
        if (!knows(player, key)) {
            return Optional.empty();
        }
        final BlockPos made = madeAt(key);
        if (made != null) {
            return MadeStones.get(player.serverLevel()).stones.containsKey(made) ? Optional.of(made) : Optional.empty();
        }
        return RiftWorld.isRift(player.level()) ? Optional.ofNullable(WakingStones.placed(player.serverLevel()).get(key)) : Optional.empty();
    }

    /** @param open opens the screen; otherwise, only updates it */
    static void show(ServerPlayer player, boolean open) {
        PacketDistributor.sendToPlayer(player, new WakingMapPayload(open, stones(player)));
        if (open) {
            WakingChart.send(player, null);
        }
    }

    /** What a player's client already knows, for their small compass map: world, stones, progress of the explorer. */
    private static final class Told {
        ServerLevel level;
        List<WakingMapPayload.Stone> stones;
        int sketch;
    }

    private static final Map<ServerPlayer, Told> TOLD = new WeakHashMap<>();

    /**
     * Every second: whoever carries the map keeps it up to date without opening it (asked by the team, 29 December 2026: the compass
     * map).
     */
    static void follow(ServerPlayer player) {
        if (!WakingMapItem.carries(player)) {
            TOLD.remove(player);
            return;
        }
        final Told told = TOLD.computeIfAbsent(player, key -> new Told());
        final List<WakingMapPayload.Stone> stones = stones(player);
        final int sketch = WakingSketch.of(player.serverLevel()).size();
        final boolean all = told.level != player.serverLevel() || told.sketch != sketch;
        if (all || !stones.equals(told.stones)) {
            PacketDistributor.sendToPlayer(player, new WakingMapPayload(false, stones));
        }
        if (all) {
            WakingChart.send(player, null);
        } else if (player.tickCount / 20 % 3 == 0) {
            WakingChart.sendFresh(player);
        }
        told.level = player.serverLevel();
        told.stones = stones;
        told.sketch = sketch;
    }

    private static List<WakingMapPayload.Stone> stones(ServerPlayer player) {
        final ServerLevel level = player.serverLevel();
        final Map<BlockPos, Made> stones = MadeStones.get(level).stones;
        final List<WakingMapPayload.Stone> list = new ArrayList<>();
        final BlockPos temple = RiftWorld.isRift(level) ? Temple.unfinished(level, player) : null;
        if (temple != null) {
            list.add(WakingMapPayload.Stone.temple(temple));
        }
        for (String key : List.copyOf(known(player, level).getAllKeys())) {
            final Optional<BlockPos> at = find(player, key);
            if (at.isEmpty()) {
                if (madeAt(key) != null) {
                    forget(player, key); // destroyed
                }
                continue;
            }
            final BlockPos pos = at.get();
            final Made made = madeAt(key) == null ? null : stones.get(pos);
            final boolean home = player.getRespawnDimension() == level.dimension() && pos.equals(player.getRespawnPosition());
            list.add(new WakingMapPayload.Stone(key, pos, made == null ? "" : made.name(), made == null ? "" : made.ownerName(),
                    made != null && made.owner().equals(player.getUUID()), home));
        }
        return list;
    }
}

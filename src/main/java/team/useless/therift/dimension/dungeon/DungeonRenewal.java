package team.useless.therift.dimension.dungeon;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.dimension.command.DungeonCommands;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.reef.ReefData;
import team.useless.therift.dimension.reef.ReefRegrow;
import team.useless.therift.dimension.reef.ReefRenewal;
import team.useless.therift.dimension.reef.ReefSite;
import team.useless.therift.dimension.respawn.WakingStones;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Dungeons that reset by themselves some time after their first boss is beaten (asked by the team, 1 January 2027; config {@code dungeons.resetHours}, off by default). The
 * time is the world's own: a stopped server does not count. The renewal waits until nobody is around, then puts the plan back chunk by chunk: walls, chests, creatures,
 * puzzles and bosses. What players own stays theirs: keys to the biomes, advancements, scenes seen, captives freed.
 * <p> A new dungeon is one more {@link RenewableDungeon}, in {@link #all} and {@link #at}.
 */
public final class DungeonRenewal {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("therift_renewal", Comparator.comparingLong(ChunkPos::toLong));
    private static final int PERIOD = 100, AT_ONCE = 10, ALONE = 64, DOORSTEP = 12, BURIED = 6, HOUR = 72_000;
    private static final long BUDGET = 8_000_000L;
    private static final String LEFT = "therift_last_seen";

    private static final class Work {
        final ServerLevel level;
        final RenewableDungeon dungeon;
        final long started = System.currentTimeMillis();
        final List<ChunkPos> chunks = new ArrayList<>(), held = new ArrayList<>(), coming = new ArrayList<>();
        final ArrayDeque<ChunkPos> needed = new ArrayDeque<>(), todo = new ArrayDeque<>();
        final CompletableFuture<?> drawn;
        boolean begun;
        int pass = -1, stones;

        Work(ServerLevel level, RenewableDungeon dungeon) {
            this.level = level;
            this.dungeon = dungeon;
            this.drawn = CompletableFuture.runAsync(dungeon::draw, Util.backgroundExecutor());
            final int r = dungeon.reach(), x = dungeon.middle().getX(), z = dungeon.middle().getZ();
            // walls at the edge look at the neighbouring chunk
            for (int i = (x - r >> 4) - 1; i <= (x + r >> 4) + 1; i++) {
                for (int j = (z - r >> 4) - 1; j <= (z + r >> 4) + 1; j++) {
                    needed.add(new ChunkPos(i, j));
                    if (i >= x - r >> 4 && i <= x + r >> 4 && j >= z - r >> 4 && j <= z + r >> 4) {
                        chunks.add(new ChunkPos(i, j));
                    }
                }
            }
        }
    }

    @Nullable
    private static Work work;

    private DungeonRenewal() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DungeonRenewal::onServerTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> work = null);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                player.getPersistentData().putLong(LEFT, player.serverLevel().getGameTime());
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                back(player);
            }
        });
    }

    // --- Which dungeons ---

    /** Every dungeon that has some progress. */
    private static List<RenewableDungeon> all(ServerLevel level) {
        final List<RenewableDungeon> all = new ArrayList<>();
        final DungeonData forests = DungeonData.get(level);
        for (ChunkPos c : forests.known()) {
            final DungeonSite site = DungeonSite.at(c.getMiddleBlockX(), c.getMiddleBlockZ());
            if (site != null && site.chunk().equals(c)) {
                all.add(new ForestRenewal(forests, site));
            }
        }
        final ReefData reefs = ReefData.get(level);
        for (ChunkPos c : reefs.known()) {
            final ReefSite site = ReefSite.at(c.getMiddleBlockX(), c.getMiddleBlockZ());
            if (site != null && site.chunk().equals(c)) {
                all.add(new ReefRenewal(reefs, site));
            }
        }
        return all;
    }

    @Nullable
    private static RenewableDungeon at(ServerLevel level, BlockPos pos) {
        final DungeonSite forest = DungeonSite.at(pos.getX(), pos.getZ());
        if (forest != null) {
            return new ForestRenewal(DungeonData.get(level), forest);
        }
        final ReefSite reef = ReefSite.at(pos.getX(), pos.getZ());
        return reef == null ? null : new ReefRenewal(ReefData.get(level), reef);
    }

    /** A renewal is under way, somewhere. */
    public static boolean isWorking() {
        return work != null;
    }

    /** The dungeon around this position is being renewed: its rooms and bosses wait. */
    public static boolean isRenewing(int x, int z) {
        return work != null && work.begun && distance(work.dungeon, x, z) <= work.dungeon.reach();
    }

    private static int distance(RenewableDungeon dungeon, int x, int z) {
        return Math.max(Math.abs(x - dungeon.middle().getX()), Math.abs(z - dungeon.middle().getZ()));
    }

    private static boolean isAlone(ServerLevel level, RenewableDungeon dungeon) {
        return level.players().stream().noneMatch(p -> !p.isSpectator() && distance(dungeon, p.getBlockX(), p.getBlockZ()) <= dungeon.reach() + ALONE);
    }

    /** Ticks left before the renewal is due; -1: never. */
    private static long left(ServerLevel level, RenewableDungeon dungeon) {
        final Renewal renewal = dungeon.renewal();
        if (renewal.renewing || renewal.forced && dungeon.isBeaten()) {
            return 0;
        }
        final double hours = DimensionConfig.DUNGEON_RESET_HOURS.get();
        return hours <= 0 || !dungeon.isBeaten() || renewal.beatenAt == 0 ? -1 : Math.max(0, renewal.beatenAt + (long) Math.ceil(hours * HOUR) - level.getGameTime());
    }

    // --- Clock ---

    private static void onServerTick(ServerTickEvent.Post event) {
        final ServerLevel level = event.getServer().getLevel(RiftWorld.LEVEL);
        if (level == null) {
            return;
        }
        if (work != null) {
            advance(level, work);
            return;
        }
        if (event.getServer().getTickCount() % PERIOD != 31) {
            return;
        }
        for (RenewableDungeon dungeon : all(level)) {
            final Renewal renewal = dungeon.renewal();
            if (dungeon.isBeaten() && renewal.beatenAt == 0) {
                // counted even while the option is off; a dungeon beaten before this version starts from here
                renewal.beatenAt = Math.max(1, level.getGameTime());
                dungeon.changed();
            } else if (!dungeon.isBeaten() && !renewal.renewing && (renewal.beatenAt != 0 || renewal.forced)) {
                renewal.beatenAt = 0;
                renewal.forced = false;
                dungeon.changed();
            }
            if (work == null && left(level, dungeon) == 0 && (renewal.renewing || isAlone(level, dungeon)) && !DungeonCommands.busy() && !ReefRegrow.isWorking()) {
                work = new Work(level, dungeon);
            }
        }
    }

    // --- Work ---

    private static void advance(ServerLevel level, Work w) {
        if (w.level != level) {
            work = null; // another save opened meanwhile
            return;
        }
        final Renewal renewal = w.dungeon.renewal();
        if (renewal.renewing && level.getGameTime() % 10 == 0) {
            clearOut(level, w.dungeon);
        }
        w.coming.removeIf(c -> level.getChunkSource().getChunkNow(c.x, c.z) != null && level.areEntitiesLoaded(c.toLong()));
        while (w.coming.size() < AT_ONCE && !w.needed.isEmpty()) {
            final ChunkPos c = w.needed.poll();
            level.getChunkSource().addRegionTicket(TICKET, c, 0, c);
            w.held.add(c);
            w.coming.add(c);
        }
        if (!w.coming.isEmpty() || !w.needed.isEmpty() || !w.drawn.isDone()) {
            return;
        }
        if (w.drawn.isCompletedExceptionally()) {
            TheRift.LOGGER.error("Dungeon renewal: the plan could not be drawn", w.drawn.exceptionNow());
            stop(w);
            return;
        }
        if (!w.begun) {
            if (!renewal.renewing && (!isAlone(level, w.dungeon) || left(level, w.dungeon) != 0)) {
                stop(w); // someone has come, or it has been played again since
                return;
            }
            w.begun = true;
            renewal.renewing = true;
            renewal.deepOnce |= w.dungeon.isDeepBeaten();
            renewal.forced = false;
            renewal.beatenAt = 0;
            renewal.renewedAt = level.getGameTime();
            w.dungeon.forget(level);
            w.dungeon.changed();
            WakingStones.sleep(level, places(level, w));
            TheRift.LOGGER.info("Renewing the {} dungeon at {} {}", w.dungeon.name(), w.dungeon.middle().getX(), w.dungeon.middle().getZ());
            return;
        }
        final long until = System.nanoTime() + BUDGET;
        do {
            if (w.todo.isEmpty()) {
                w.pass++;
                if (w.pass >= w.dungeon.passes()) {
                    break;
                }
                w.todo.addAll(w.chunks);
            }
            w.dungeon.lay(level, w.todo.poll(), w.pass);
        } while (System.nanoTime() < until);
        if (w.pass < w.dungeon.passes()) {
            return;
        }
        if (w.stones == 0) {
            w.dungeon.finish(level);
        }
        // no player is there to make the game place them again; twice, since a stone that has lost its entity first disappears
        if (w.stones++ < 2) {
            WakingStones.restore(level, places(level, w));
            return;
        }
        renewal.renewing = false;
        renewal.renewedAt = level.getGameTime();
        w.dungeon.changed();
        stop(w);
        TheRift.LOGGER.info("{} dungeon renewed in {} s", w.dungeon.name(), (System.currentTimeMillis() - w.started) / 1000);
    }

    private static List<WakingStones.Place> places(ServerLevel level, Work w) {
        return DungeonRules.wakingPlaces(level, w.dungeon.middle());
    }

    private static void stop(Work w) {
        w.held.forEach(c -> w.level.getChunkSource().removeRegionTicket(TICKET, c, 0, c));
        work = null;
    }

    // --- Players ---

    private static void clearOut(ServerLevel level, RenewableDungeon dungeon) {
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (!player.isCreative() && distance(dungeon, player.getBlockX(), player.getBlockZ()) <= dungeon.reach()) {
                leave(level, player, dungeon);
            }
        }
    }

    private static void leave(ServerLevel level, ServerPlayer player, RenewableDungeon dungeon) {
        final Vec3 entrance = dungeon.entrance();
        // under the ground too: a tunnel or a hidden room would be closed around the player
        final boolean inside = DungeonRules.holds(level, player.blockPosition()) || player.getY() < dungeon.middle().getY() - BURIED;
        if (player.isSpectator() || !player.isAlive() || player.position().closerThan(entrance, DOORSTEP) || !inside) {
            return;
        }
        player.stopRiding();
        player.teleportTo(entrance.x, entrance.y, entrance.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        NoticePayload.show(player, "dungeon_renewing");
    }

    /** Disconnected in a dungeon renewed since: in front of it, not in a wall or a boss's room. */
    private static void back(ServerPlayer player) {
        final ServerLevel level = player.serverLevel();
        final long seen = player.getPersistentData().getLong(LEFT);
        player.getPersistentData().putLong(LEFT, level.getGameTime());
        final RenewableDungeon dungeon = RiftWorld.isRift(level) ? at(level, player.blockPosition()) : null;
        if (dungeon != null && dungeon.renewal().renewedAt > seen) {
            leave(level, player, dungeon);
        }
    }

    // --- Commands ---

    /** {@code /rift dungeons}: beaten dungeons and time left; {@code /rift dungeons renew}: the nearest one is due at once. */
    public static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("dungeons").requires(s -> s.hasPermission(2)).executes(DungeonRenewal::list)
                .then(Commands.literal("renew").executes(DungeonRenewal::renew));
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        final ServerLevel level = ctx.getSource().getServer().getLevel(RiftWorld.LEVEL);
        int count = 0;
        for (RenewableDungeon dungeon : level == null ? List.<RenewableDungeon>of() : all(level)) {
            if (!dungeon.isBeaten() && !dungeon.renewal().renewing) {
                continue;
            }
            count++;
            final long left = left(level, dungeon);
            final String when = dungeon.renewal().renewing ? "resetting now" : left < 0 ? "never resets (dungeons.resetHours = 0)"
                    : left == 0 ? isAlone(level, dungeon) ? "about to reset" : "resets as soon as nobody is near"
                    : String.format(Locale.ROOT, "resets in %d h %02d min", left / HOUR, left % HOUR / 1200);
            ctx.getSource().sendSuccess(() -> Component.literal(dungeon.name() + " dungeon at " + dungeon.middle().getX() + " " + dungeon.middle().getZ() + ": beaten, " + when), false);
        }
        if (count == 0) {
            ctx.getSource().sendSuccess(() -> Component.literal("No beaten dungeon"), false);
        }
        return count;
    }

    private static int renew(CommandContext<CommandSourceStack> ctx) {
        final ServerLevel level = ctx.getSource().getServer().getLevel(RiftWorld.LEVEL);
        final BlockPos from = BlockPos.containing(ctx.getSource().getPosition());
        final RenewableDungeon dungeon = level == null ? null : all(level).stream().filter(RenewableDungeon::isBeaten)
                .min(Comparator.comparingInt(d -> distance(d, from.getX(), from.getZ()))).orElse(null);
        if (dungeon == null) {
            ctx.getSource().sendFailure(Component.literal("No beaten dungeon"));
            return 0;
        }
        dungeon.renewal().forced = true;
        dungeon.changed();
        ctx.getSource().sendSuccess(() -> Component.literal("The " + dungeon.name() + " dungeon at " + dungeon.middle().getX() + " " + dungeon.middle().getZ()
                + " resets as soon as nobody is within " + (dungeon.reach() + ALONE) + " blocks of its middle"), true);
        return 1;
    }
}

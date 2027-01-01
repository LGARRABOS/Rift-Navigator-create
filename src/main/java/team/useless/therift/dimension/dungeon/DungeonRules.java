package team.useless.therift.dimension.dungeon;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.DungeonContent;
import team.useless.therift.dimension.content.RiftConduitBlock;
import team.useless.therift.dimension.content.WakingStoneContent;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.reef.ReefArena;
import team.useless.therift.dimension.reef.ReefDungeon;
import team.useless.therift.dimension.reef.ReefRules;
import team.useless.therift.dimension.reef.ReefSite;
import team.useless.therift.dimension.reef.ReefWorks;
import team.useless.therift.dimension.respawn.WakingStoneBlock;
import team.useless.therift.dimension.respawn.WakingShrine;
import team.useless.therift.dimension.respawn.WakingStones;
import team.useless.therift.dimension.temple.Temple;
import team.useless.therift.dimension.world.IslandRules;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;

/**
 * Walls unbreakable as long as the dungeon's boss is alive (the team's decision of 24 December 2026). A block is protected if it
 * is still the plan's ({@link ForestDungeon#plan}): blocks placed by players can be taken back. Exceptions: creature
 * spawners, chests, conduits to salvage, ores and plants.
 */
public final class DungeonRules {
    private static final TagKey<Block> ROCK = TagKey.create(Registries.BLOCK, TheRift.id("carver_replaceable"));

    private DungeonRules() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, DungeonRules::onBreak);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, DungeonRules::onIce);
        NeoForge.EVENT_BUS.addListener(DungeonRules::onExplosion);
        NeoForge.EVENT_BUS.addListener(DungeonRules::onPiston);
        DungeonLessons.register();
        DungeonCalm.register();
        DungeonRenewal.register();
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, DungeonHeart::onUse);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, DungeonTomb::onUse);
        ForestArena.register();
        ReefWorks.register();
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, DungeonRules::onLeftClick);
    }

    /**
     * Accessibility (asked by the team, 26 December 2026): levers, pipes, steles, tomb... also answer to left click. These blocks are
     * unbreakable, except in Creative where left click breaks. The rest of the mod: {@code client/LeftClickUse}.
     */
    private static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        final Player player = event.getEntity();
        final BlockPos pos = event.getPos();
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || !(event.getLevel() instanceof ServerLevel level) || player.isCreative()
                || player.isSpectator() || !player.canInteractWithBlock(pos, 1) || !RiftWorld.isRift(level) || !isInside(level, pos) && !Temple.isNear(level, pos)) {
            return;
        }
        final PlayerInteractEvent.RightClickBlock same = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, pos,
                new BlockHitResult(Vec3.atCenterOf(pos), event.getFace() == null ? Direction.UP : event.getFace(), pos, false));
        for (Consumer<PlayerInteractEvent.RightClickBlock> use : List.<Consumer<PlayerInteractEvent.RightClickBlock>>of(DungeonLessons::onUse, DungeonHeart::onUse,
                DungeonTomb::onUse, ArenaTrial::onUse, CryptArena::onUse, ReefWorks::onUse, Temple::use)) {
            use.accept(same);
            if (same.isCanceled()) {
                event.setCanceled(true);
                return;
            }
        }
    }

    /**
     * Where the game places a respawn stone ({@code respawn/WakingStones}) in the dungeon containing this point: at the entrance and in front
     * of each boss's door, never in an arena. Each new dungeon is added here.
     */
    public static List<WakingStones.Place> wakingPlaces(ServerLevel level, BlockPos near) {
        if (RiftWorld.inIsland(near.getX(), near.getZ(), 0)) {
            return Temple.wakingPlaces(level);
        }
        final DungeonSite site = DungeonSite.at(near.getX(), near.getZ());
        if (site != null) {
            final String id = "forest_" + site.cx() + "_" + site.cz() + "_";
            final BlockPos gate = site.toWorld(ForestDungeon.gateFront()), machine = BlockPos.containing(CryptArena.outside(site));
            final Predicate<BlockPos> outside = pos -> {
                final BlockPos p = site.toLocal(pos);
                // a player reconnecting in the middle of a fight is put back in front of the door: that spot stays free
                return pos.distSqr(gate) >= 5 && pos.distSqr(machine) >= 5 && !inArena(p) && !ForestDungeon.gate().contains(p)
                        && Math.hypot(p.getX() - CryptArena.X, p.getZ() - CryptArena.Z) > CryptArena.RADIUS + 1;
            };
            return List.of(
                    new WakingStones.Place(id + "entrance", site.toWorld(ForestDungeon.TREE + 7, ForestDungeon.SURFACE + 1, ForestDungeon.TREE + 6), outside,
                            WakingShrine.forestNiche(site, ForestDungeon.TREE + 11, ForestDungeon.SURFACE + 1, ForestDungeon.TREE, 1, 0)),
                    new WakingStones.Place(id + "guardian", site.toWorld(ForestDungeon.WELL_X - 8, ForestDungeon.BALCONY, ForestDungeon.WELL_Z - 8),
                            outside, WakingShrine.belvedere(site, ForestDungeon.WELL_X, ForestDungeon.BALCONY, ForestDungeon.WELL_Z)),
                    new WakingStones.Place(id + "machine", machine, outside,
                            WakingShrine.forestNiche(site, CryptArena.X - 27, CryptArena.FLOOR + 1, CryptArena.Z + 3, 0, 1)));
        }
        final ReefSite reef = ReefSite.at(near.getX(), near.getZ());
        if (reef == null) {
            return List.of();
        }
        final String id = "reef_" + reef.cx() + "_" + reef.cz() + "_";
        final BlockPos hermit = BlockPos.containing(ReefArena.outside(reef, false)), deep = BlockPos.containing(ReefArena.outside(reef, true));
        final Predicate<BlockPos> outside = pos -> {
            final BlockPos p = reef.toLocal(pos);
            return pos.distSqr(hermit) >= 5 && pos.distSqr(deep) >= 5 && !ReefArena.inside(p, false) && !ReefArena.inside(p, true)
                    && !ReefWorks.nearGate(reef, p);
        };
        return List.of(
                new WakingStones.Place(id + "entrance", BlockPos.containing(reef.point(0, ReefDungeon.SURFACE + 2, -ReefDungeon.R - 5)), outside,
                        WakingShrine.kiosk(reef, 0, ReefDungeon.SURFACE + 1, -ReefDungeon.R - 5)),
                new WakingStones.Place(id + "hermit", hermit, outside, WakingShrine.kiosk(reef, 42, ReefDungeon.FLOOR + 1, 36)),
                new WakingStones.Place(id + "deep_hermit", deep, outside,
                        WakingShrine.reefNiche(reef, 3, ReefDungeon.CY + 1, -ReefDungeon.CR - 5, 1, 0)));
    }

    /** You never arrive, through a waking stone, in an arena or in a doorway. */
    public static boolean refusesArrival(ServerLevel level, BlockPos pos) {
        if (!RiftWorld.isRift(level)) {
            return false;
        }
        final DungeonSite site = DungeonSite.at(pos.getX(), pos.getZ());
        if (site != null) {
            final BlockPos p = site.toLocal(pos);
            return inArena(p) || ForestDungeon.gate().contains(p)
                    || p.getY() < 28 && Math.hypot(p.getX() - CryptArena.X, p.getZ() - CryptArena.Z) <= CryptArena.RADIUS + 1;
        }
        final ReefSite reef = ReefSite.at(pos.getX(), pos.getZ());
        if (reef == null) {
            return false;
        }
        final BlockPos p = reef.toLocal(pos);
        return ReefArena.inside(p, false) || ReefArena.inside(p, true) || ReefWorks.nearGate(reef, p);
    }

    /**
     * What a player arriving at this stone must look at, when the clearest view turns its back on the dungeon; otherwise null.
     */
    @Nullable
    public static Vec3 arrivalGoal(ServerLevel level, BlockPos stone) {
        final ReefSite reef = RiftWorld.isRift(level) ? ReefSite.at(stone.getX(), stone.getZ()) : null;
        final BlockPos entrance = reef == null ? null : reef.toWorld(0, ReefDungeon.SURFACE + 2, -ReefDungeon.R - 5);
        return entrance != null && stone.closerThan(entrance, 6) ? reef.point(0, ReefDungeon.SURFACE, 0) : null;
    }

    public static boolean isProtected(Level level, BlockPos pos) {
        final BlockState stone = level.getBlockState(pos);
        if (stone.is(WakingStoneContent.STONE) && stone.getValue(WakingStoneBlock.NATURAL)) {
            return true;
        }
        if (!(level instanceof ServerLevel rift) || !RiftWorld.isRift(level)) {
            return false;
        }
        if (WakingStones.isShrine(rift, pos) || ReefRules.isProtected(rift, pos) || Temple.isProtected(rift, pos) || IslandRules.isProtected(rift, pos)) {
            return true;
        }
        final DungeonSite site = DungeonSite.at(pos.getX(), pos.getZ());
        if (site == null) {
            return false;
        }
        final DungeonPlan plan = ForestDungeon.plan(site);
        final BlockPos local = site.toLocal(pos);
        // the forge's workshop cannot be stolen, even after the victory
        if (local.equals(plan.forge) && level.getBlockState(pos).is(team.useless.therift.dimension.content.MachineContent.RIFT_WORKSHOP.get())) {
            return true;
        }
        // nor the table of the archives
        if (local.equals(plan.library) && level.getBlockState(pos).is(Blocks.ENCHANTING_TABLE)) {
            return true;
        }
        final DungeonData.State progress = DungeonData.get(rift).of(site);
        // the mine's veins wait for the rematch (asked by the team on 25 December 2026)
        if (!progress.rematch && isVein(rift, pos)) {
            return true;
        }
        // its arena cannot be taken apart before then either
        if (!progress.rematch && CryptArena.isProtected(level, plan, pos, local)) {
            return true;
        }
        if (progress.defeated) {
            // the effigy hides the staircase: it opens, it does not break
            return !progress.tomb && (DungeonTomb.isTomb(plan, local) || CryptArena.isHatch(local)) && same(level, pos, plan, local);
        }
        if (plan.dynamic.contains(local) && !level.getBlockState(pos).isAir()) {
            return true;
        }
        final short code = plan.code(local.getX(), local.getY(), local.getZ());
        // roots of the arena's doors, and puzzles whose blocks change
        if (isRoot(local) && level.getBlockState(pos).is(BuiltInRegistries.BLOCK.get(TheRift.id("petrified_log")))
                || code > DungeonPlan.AIR && inSide(local)) {
            return true;
        }
        if (code == DungeonPlan.NOTHING || code == DungeonPlan.AIR) {
            return false;
        }
        final BlockState state = level.getBlockState(pos);
        if (code == DungeonPlan.SHELL) {
            return state.is(ROCK);
        }
        final Block block = state.getBlock();
        return state.is(plan.state(code).getBlock()) && !state.is(DungeonContent.CREATURE_GENERATOR.get())
                && !(block instanceof AbstractChestBlock) && !(block instanceof BarrelBlock) && !(block instanceof RiftConduitBlock)
                && !state.is(Tags.Blocks.ORES) && !state.getCollisionShape(level, pos).isEmpty()
                || state.is(DungeonContent.FINAL_DUNGEON_DOOR.get()) && state.is(plan.state(code).getBlock());
    }

    /** A vein of the mine, still in place. */
    private static boolean isVein(ServerLevel level, BlockPos pos) {
        final DungeonSite site = DungeonSite.at(pos.getX(), pos.getZ());
        return site != null && ForestDungeon.plan(site).veins.contains(site.toLocal(pos)) && same(level, pos, ForestDungeon.plan(site), site.toLocal(pos));
    }

    /** Still the plan's block. */
    static boolean same(Level level, BlockPos pos, DungeonPlan plan, BlockPos local) {
        final short code = plan.code(local.getX(), local.getY(), local.getZ());
        return code > DungeonPlan.AIR && level.getBlockState(pos).is(plan.state(code).getBlock());
    }

    /** In a dungeon whose boss is dead: the spawners stay off. */
    static boolean isDefeated(ServerLevel level, BlockPos pos) {
        if (ReefRules.isDefeated(level, pos)) {
            return true;
        }
        final DungeonSite site = RiftWorld.isRift(level) ? DungeonSite.at(pos.getX(), pos.getZ()) : null;
        return site != null && DungeonData.get(level).of(site).defeated;
    }

    /** In a dungeon whose mechanism is powered. */
    public static boolean isPowered(ServerLevel level, BlockPos pos) {
        final DungeonSite site = RiftWorld.isRift(level) ? DungeonSite.at(pos.getX(), pos.getZ()) : null;
        if (site != null && CryptArena.hasDrive(site.toLocal(pos))) {
            return CryptArena.isRunning(site) || DungeonData.get(level).of(site).rematch;
        }
        return site != null && DungeonData.get(level).of(site).open;
    }

    /** The temple and the arena have no wild creatures; a defeated dungeon, none anywhere. */
    public static boolean isQuiet(ServerLevel level, BlockPos pos) {
        final DungeonSite site = DungeonSite.at(pos.getX(), pos.getZ());
        if (site == null) {
            return ReefRules.isQuiet(pos);
        }
        final BlockPos p = site.toLocal(pos);
        if (p.getY() < ForestDungeon.SURFACE && ForestDungeon.plan(site).touched(p.getX(), p.getY(), p.getZ())
                && DungeonData.get(level).of(site).defeated) {
            return true;
        }
        return p.getX() >= 96 && p.getX() <= 132 && p.getZ() >= 96 && p.getZ() <= 132 && p.getY() >= ForestDungeon.H2 - 1 && p.getY() <= ForestDungeon.H2 + 14
                || inArena(p) || CryptArena.inside(p) || p.getY() >= 0 && p.getY() < 40 && Math.hypot(p.getX() - ForestDungeon.WELL_X, p.getZ() - ForestDungeon.WELL_Z) < 12;
    }

    /**
     * In a dungeon, walls included: the rift grapple does not work there (asked by the team, 26 December 2026). Each new dungeon is added here. The
     * dead tree and the top of its staircase stay outside. Server only: the client does not know the world seed.
     */
    public static boolean isInside(Level level, BlockPos pos) {
        if (level instanceof ServerLevel rift && RiftWorld.isRift(level) && Temple.isInside(rift, pos)) {
            return true;
        }
        final DungeonSite site = RiftWorld.isRift(level) ? DungeonSite.at(pos.getX(), pos.getZ()) : null;
        if (site == null) {
            return ReefRules.isInside(level, pos);
        }
        final BlockPos p = site.toLocal(pos);
        return p.getY() < ForestDungeon.SURFACE - 4 && ForestDungeon.plan(site).touched(p.getX(), p.getY(), p.getZ());
    }

    /** In a dungeon or the temple, defeated or not, tree and underground rooms included. Each new dungeon is added here. */
    public static boolean holds(ServerLevel level, BlockPos pos) {
        if (!RiftWorld.isRift(level)) {
            return false;
        }
        final DungeonSite site = DungeonSite.at(pos.getX(), pos.getZ());
        if (site != null) {
            final BlockPos p = site.toLocal(pos);
            return ForestDungeon.plan(site).touched(p.getX(), p.getY(), p.getZ());
        }
        return ReefRules.isInside(level, pos) || Temple.holds(level, pos);
    }

    /**
     * No liquid can be poured in a dungeon, even a defeated one (asked by the team, 28 December 2026): bucket, dispenser, Create pipe or
     * pulley. In Creative, everything stays allowed. Server only, like {@link #isInside}.
     */
    public static boolean refusesLiquid(@org.jetbrains.annotations.Nullable Level level, BlockPos pos, @org.jetbrains.annotations.Nullable Player player) {
        if (!(level instanceof ServerLevel rift) || !RiftWorld.isRift(level) || player != null && player.isCreative()) {
            return false;
        }
        if (!holds(rift, pos)) {
            if (IslandRules.refuses(rift, pos, player)) {
                IslandRules.warn(player);
                return true;
            }
            return false;
        }
        if (player instanceof net.minecraft.server.level.ServerPlayer to) {
            NoticePayload.show(player, "no_liquid");
            // their client already thinks the bucket is empty
            to.inventoryMenu.sendAllDataToRemote();
        }
        return true;
    }

    /** Ice melts or breaks into water. */
    private static void onIce(BlockEvent.EntityPlaceEvent event) {
        if (event.getPlacedBlock().is(Blocks.ICE) && event.getLevel() instanceof Level level
                && refusesLiquid(level, event.getPos(), event.getEntity() instanceof Player player ? player : null)) {
            event.setCanceled(true);
        }
    }

    /** Local position in the arena or one of its side rooms. */
    public static boolean inArena(BlockPos p) {
        return p.getY() >= 0 && p.getY() < 28 && Math.hypot(p.getX() - ForestDungeon.ARENA_X, p.getZ() - ForestDungeon.ARENA_Z) <= ForestDungeon.ARENA_R + 1
                || inSide(p);
    }

    private static boolean inSide(BlockPos p) {
        for (ForestDungeon.Side side : ForestDungeon.SIDES) {
            if (side.contains(p)) {
                return true;
            }
        }
        return false;
    }

    /** Cell of a root door (arena or side room). */
    static boolean isRoot(BlockPos p) {
        if (ForestDungeon.gate().contains(p)) {
            return true;
        }
        for (ForestDungeon.Side side : ForestDungeon.SIDES) {
            if (side.door().contains(p)) {
                return true;
            }
        }
        return false;
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && !event.getPlayer().isCreative() && isProtected(level, event.getPos())) {
            event.setCanceled(true);
            NoticePayload.show(event.getPlayer(), Component.translatable(isVein(level, event.getPos()) ? "message.therift.veins_sealed"
                    : ReefRules.isProtected(level, event.getPos()) ? "message.therift.reef_protected"
                    : Temple.isProtected(level, event.getPos()) ? "message.therift.temple_protected"
                    : IslandRules.isProtected(level, event.getPos()) ? "message.therift.island_protected" : "message.therift.dungeon_protected"));
        }
    }

    private static void onExplosion(ExplosionEvent.Detonate event) {
        if (RiftWorld.isRift(event.getLevel())) {
            event.getAffectedBlocks().removeIf(pos -> isProtected(event.getLevel(), pos));
        }
    }

    /**
     * Would a retracting sticky piston tear out a protected block? Minecraft's computation fails at that moment (the piston
     * head is still blocking): we follow the pulled block ourselves, with those dragged by slime or honey and those they
     * push.
     */
    private static boolean pulls(ServerLevel level, BlockPos piston, Direction facing) {
        if (!level.getBlockState(piston).is(Blocks.STICKY_PISTON)) {
            return false;
        }
        final Deque<BlockPos> todo = new ArrayDeque<>(List.of(piston.relative(facing, 2)));
        final Set<BlockPos> seen = new HashSet<>(List.of(piston, piston.relative(facing)));
        while (!todo.isEmpty() && seen.size() < 128) {
            final BlockPos pos = todo.poll();
            final BlockState state = level.getBlockState(pos);
            if (!seen.add(pos) || state.isAir()) {
                continue;
            }
            if (isProtected(level, pos)) {
                return true;
            }
            todo.add(pos.relative(facing.getOpposite()));
            if (state.isStickyBlock()) {
                for (final Direction side : Direction.values()) {
                    todo.add(pos.relative(side));
                }
            }
        }
        return false;
    }

    private static void onPiston(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !RiftWorld.isRift(level)) {
            return;
        }
        if (!event.getPistonMoveType().isExtend) {
            event.setCanceled(event.isCanceled() || pulls(level, event.getPos(), event.getDirection()));
            return;
        }
        if (event.getStructureHelper() == null) {
            return;
        }
        final var moved = event.getStructureHelper();
        if (moved.resolve() && (moved.getToPush().stream().anyMatch(p -> isProtected(level, p))
                || moved.getToDestroy().stream().anyMatch(p -> isProtected(level, p)))) {
            event.setCanceled(true);
        }
    }
}

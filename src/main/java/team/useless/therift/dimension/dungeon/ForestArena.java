package team.useless.therift.dimension.dungeon;

import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.entity.BarkGolem;
import team.useless.therift.dimension.entity.RiftCreatures;
import team.useless.therift.dimension.entity.SylvanGuardian;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Arena of the Sylvan Guardian: it puts it to sleep in the middle when a player approaches, and raises its pillars again
 * between two fights.
 */
public final class ForestArena {
    public static final int RADIUS = ForestDungeon.ARENA_R;

    private ForestArena() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && RiftWorld.isRift(level) && level.getGameTime() % 20 == 0) {
                for (ServerPlayer player : level.players()) {
                    final DungeonSite site = DungeonSite.at(player.getBlockX(), player.getBlockZ());
                    if (site != null && !player.isSpectator()) {
                        final BlockPos p = site.toLocal(player.blockPosition());
                        if (p.getY() >= 0 && p.getY() < ForestDungeon.H2 + 12 && Math.hypot(p.getX() - ForestDungeon.WELL_X, p.getZ() - ForestDungeon.WELL_Z) < 12) {
                            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new team.useless.therift.dimension.network.WellPayload());
                        }
                        if (p.getX() < 95 && p.getZ() < 95 && p.getY() >= ForestDungeon.H1 - 3 && p.getY() < ForestDungeon.H1 + 14
                                && ForestDungeon.plan(site).air(p.getX(), p.getY(), p.getZ())) {
                            team.useless.therift.dimension.rift.RiftVoice.trigger(player, team.useless.therift.dimension.rift.RiftVoice.Scene.DUNGEON_FOREST);
                        }
                    }
                    if (site != null && DungeonRenewal.isRenewing(site.cx(), site.cz())) {
                        continue;
                    }
                    if (site != null) {
                        CryptArena.tick(level, site, player);
                    }
                    if (site != null && player.position().closerThan(center(site), 56)) {
                        sides(level, site);
                        if (DungeonData.get(level).of(site).defeated && !FALLING.contains(site)) {
                            // the server stopped before the end of the victory scene
                            openLibrary(level, site);
                        }
                        if (prepare(level, site) == null && !fighting(level, site)) {
                            unlock(level, site);
                        }
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(ArenaTrial::onUse);
        NeoForge.EVENT_BUS.addListener(CryptArena::onUse);
        NeoForge.EVENT_BUS.addListener((EntityTeleportEvent event) -> {
            // pearl, chorus fruit...; commands go through
            if (event instanceof EntityTeleportEvent.TeleportCommand || event instanceof EntityTeleportEvent.SpreadPlayersCommand
                    || !(event.getEntity().level() instanceof ServerLevel level)) {
                return;
            }
            final BlockPos from = event.getEntity().blockPosition(), to = BlockPos.containing(event.getTarget());
            if (isLocked(level, from) && !inFight(level, to) || isLocked(level, to) && !inFight(level, from)) {
                event.setCanceled(true);
                refuse(event.getEntity());
            }
        });
        // reconnection in the middle of a fight: in front of the door
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            // a closed reef arena also counts as closed, but ReefArena is the one that puts its players back outside
            if (event.getEntity() instanceof ServerPlayer player && isLocked(player.serverLevel(), player.blockPosition())
                    && !team.useless.therift.dimension.reef.ReefArena.isLocked(player.level(), player.blockPosition())) {
                final DungeonSite site = site(player.level(), player.blockPosition());
                if (site == null) {
                    final Vec3 crypt = CryptArena.outside(CryptArena.site(player.level(), player.blockPosition()));
                    player.teleportTo(crypt.x, crypt.y, crypt.z);
                    return;
                }
                final Vec3 out = Vec3.atBottomCenterOf(site.toWorld(ForestDungeon.gateFront()));
                player.teleportTo(out.x, out.y, out.z);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event) -> {
            LOCKED.clear();
            FALLING.clear();
            ArenaTrial.clear();
            CryptArena.clear();
        });
    }

    /** Closed arenas. */
    private static final Set<DungeonSite> LOCKED = new HashSet<>();
    /** Guardian defeated, back gate still closed: it falls during the victory scene. */
    private static final Set<DungeonSite> FALLING = new HashSet<>();

    static void forget(DungeonSite site) {
        FALLING.remove(site);
    }

    @Nullable
    public static DungeonSite site(Level level, BlockPos pos) {
        final DungeonSite site = RiftWorld.isRift(level) ? DungeonSite.at(pos.getX(), pos.getZ()) : null;
        return site != null && DungeonRules.inArena(site.toLocal(pos)) ? site : null;
    }

    /** In a dungeon's arena or one of its side rooms. */
    public static boolean inFight(Level level, BlockPos pos) {
        return team.useless.therift.dimension.reef.ReefArena.inFight(level, pos) || site(level, pos) != null || CryptArena.site(level, pos) != null;
    }

    /** In a closed arena: no beacon, pearl or rift. */
    public static boolean isLocked(Level level, BlockPos pos) {
        final DungeonSite site = site(level, pos);
        return team.useless.therift.dimension.reef.ReefArena.isLocked(level, pos) || site != null && LOCKED.contains(site) || CryptArena.isLocked(level, pos);
    }

    public static void refuse(net.minecraft.world.entity.Entity entity) {
        if (entity instanceof ServerPlayer player) {
            NoticePayload.show(player, net.minecraft.network.chat.Component.translatable("message.therift.arena_no_escape"));
        }
    }

    private static boolean fighting(ServerLevel level, DungeonSite site) {
        final Vec3 center = center(site);
        return level.getEntitiesOfClass(SylvanGuardian.class, new AABB(center, center).inflate(RADIUS + 20)).stream()
                .anyMatch(g -> !g.dormant());
    }

    /** Closes the great root door; false if that was already done. */
    public static boolean lock(ServerLevel level, BlockPos pos, boolean sound) {
        final DungeonSite site = site(level, pos);
        if (site == null || !LOCKED.add(site)) {
            return false;
        }
        roots(level, site, ForestDungeon.gate(), true);
        final BlockPos gate = site.toWorld(ForestDungeon.gateMiddle());
        level.playSound(null, gate, SoundContent.ARENA_LOCK.get(), SoundSource.BLOCKS, 4f, 1f);
        return true;
    }

    private static void unlock(ServerLevel level, DungeonSite site) {
        final boolean closed = LOCKED.remove(site);
        ArenaTrial.forget(site);
        roots(level, site, ForestDungeon.gate(), false);
        if (closed) {
            level.playSound(null, site.toWorld(ForestDungeon.gateMiddle()), SoundContent.ARENA_UNLOCK.get(), SoundSource.BLOCKS, 4f, 1f);
        }
    }

    /** End of the fight, won or not: the door opens, the golems fall. */
    public static void reopen(ServerLevel level, BlockPos pos) {
        final DungeonSite site = site(level, pos);
        if (site != null) {
            // not while the entity is being removed, which may come from a chunk unloading
            level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount(), () -> {
                if (level.isLoaded(BlockPos.containing(center(site)))) {
                    unlock(level, site);
                    final Vec3 center = center(site);
                    level.getEntitiesOfClass(BarkGolem.class, new AABB(center, center).inflate(RADIUS + 20)).forEach(BarkGolem::crumble);
                } else {
                    LOCKED.remove(site);
                    ArenaTrial.forget(site);
                }
            }));
        }
    }

    static void door(ServerLevel level, DungeonSite site, ForestDungeon.Side side, boolean closed) {
        roots(level, site, side.door(), closed);
    }

    /** Roots across a passage: the door block, or nothing. */
    private static void roots(ServerLevel level, DungeonSite site, List<BlockPos> cells, boolean closed) {
        final BlockState root = BuiltInRegistries.BLOCK.get(TheRift.id("petrified_log")).defaultBlockState();
        for (BlockPos local : cells) {
            final BlockPos pos = site.toWorld(local);
            final BlockState old = level.getBlockState(pos);
            if (closed ? !old.is(root.getBlock()) : old.is(root.getBlock())) {
                level.setBlock(pos, closed ? root : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                level.levelEvent(2001, pos, Block.getId(root));
            }
        }
    }

    /** Closes the empty side rooms, except the one of the current puzzle. */
    private static void sides(ServerLevel level, DungeonSite site) {
        for (ForestDungeon.Side side : ForestDungeon.SIDES) {
            if (!ArenaTrial.running(site, side) && level.players().stream().noneMatch(p -> side.contains(site.toLocal(p.blockPosition())))) {
                door(level, site, side, !DungeonData.get(level).of(site).defeated);
            }
        }
    }

    public static Vec3 center(DungeonSite site) {
        return Vec3.atBottomCenterOf(site.toWorld(ForestDungeon.ARENA_X, ForestDungeon.ARENA_Y, ForestDungeon.ARENA_Z));
    }

    /** Puts the guardian back, asleep, if it is neither defeated nor already there. */
    @Nullable
    public static SylvanGuardian prepare(ServerLevel level, DungeonSite site) {
        final Vec3 center = center(site);
        if (DungeonData.get(level).of(site).defeated || !level.areEntitiesLoaded(ChunkPos.asLong(BlockPos.containing(center)))
                || !level.getEntitiesOfClass(SylvanGuardian.class, new AABB(center, center).inflate(RADIUS + 20)).isEmpty()) {
            return null;
        }
        restore(level, site);
        final SylvanGuardian guardian = RiftCreatures.SYLVAN_GUARDIAN.get().create(level);
        if (guardian == null) {
            return null;
        }
        // it faces the entrance
        final Vec3 door = Vec3.atBottomCenterOf(site.toWorld(ForestDungeon.gateMiddle()));
        final float yaw = (float) Math.toDegrees(Math.atan2(door.z - center.z, door.x - center.x)) - 90;
        guardian.moveTo(center.x, center.y, center.z, yaw, 0);
        guardian.yBodyRot = yaw;
        guardian.yHeadRot = yaw;
        level.addFreshEntity(guardian);
        return guardian;
    }

    /** Pillars and crystals of the arena, room frames included, as on the plan. */
    private static void restore(ServerLevel level, DungeonSite site) {
        final DungeonPlan plan = ForestDungeon.plan(site);
        final int reach = RADIUS + 4;
        for (int x = ForestDungeon.ARENA_X - reach; x <= ForestDungeon.ARENA_X + reach; x++) {
            for (int z = ForestDungeon.ARENA_Z - reach; z <= ForestDungeon.ARENA_Z + reach; z++) {
                for (int y = 1; y <= 16; y++) {
                    final short code = plan.code(x, y, z);
                    if (code > DungeonPlan.AIR) {
                        final BlockPos pos = site.toWorld(x, y, z);
                        if (level.getBlockState(pos).isAir()) {
                            level.setBlock(pos, site.orient(plan.state(code)), Block.UPDATE_ALL);
                        }
                    }
                }
            }
        }
    }

    /** What the guardian's body has hit: nothing, a pillar that hurts it, or an unlit coil, destroyed without hurting it. */
    public enum Impact {
        NONE, HARMLESS, PILLAR
    }

    /**
     * Destroys entirely whichever of the twelve pillars the guardian's body touches, in front of it. The frames of the
     * side rooms are made of the same block, but are part of the wall: they do not count.
     */
    public static Impact breakPillar(ServerLevel level, SylvanGuardian guardian, Vec3 heading) {
        final DungeonSite site = site(level, guardian.blockPosition());
        if (site == null) {
            return Impact.NONE;
        }
        final int i = struck(guardian, site, false, heading);
        return i >= 0 && shatter(level, guardian, site, false, i) ? Impact.PILLAR : Impact.NONE;
    }

    /** Pillar or coil still there, against the guardian's body and in front of it; -1 otherwise. */
    static int struck(SylvanGuardian guardian, DungeonSite site, boolean crypt, Vec3 heading) {
        final AABB body = guardian.getBoundingBox().inflate(0.6, 0, 0.6);
        for (int i = 0; i < ArenaPillars.count(crypt); i++) {
            final BlockPos corner = ArenaPillars.corner(crypt, i);
            final AABB foot = AABB.encapsulatingFullBlocks(site.toWorld(corner), site.toWorld(corner.offset(1, 0, 1)));
            if (body.intersects(foot.setMaxY(foot.maxY + 1)) && foot.getCenter().subtract(guardian.position()).multiply(1, 0, 1).dot(heading) > 0
                    && !guardian.level().getBlockState(site.toWorld(corner)).isAir()) {
                return i;
            }
        }
        return -1;
    }

    static boolean shatter(ServerLevel level, SylvanGuardian guardian, DungeonSite site, boolean crypt, int i) {
        guardian.pillars.broken(i);
        return ArenaPillars.shatter(level, site, crypt, i);
    }

    /** Middle of the twelve pillars, on the floor. */
    public static List<Vec3> pillars(DungeonSite site) {
        final List<Vec3> all = new java.util.ArrayList<>();
        for (int i = 0; i < ForestDungeon.PILLARS; i++) {
            all.add(ArenaPillars.middle(site, false, i));
        }
        return all;
    }

    public static BlockState rubble() {
        return BuiltInRegistries.BLOCK.get(TheRift.id("cobbled_rift_slate")).defaultBlockState();
    }

    /** Block that is not the dungeon's (outside a dungeon, the guardian breaks nothing). */
    public static boolean placedByPlayer(Level level, BlockPos pos) {
        final DungeonSite site = DungeonSite.at(pos.getX(), pos.getZ());
        if (site == null || !RiftWorld.isRift(level)) {
            return false;
        }
        final BlockPos p = site.toLocal(pos);
        return (DungeonRules.inArena(p) && !DungeonRules.isRoot(p) || CryptArena.inside(p)) && ForestDungeon.plan(site).air(p.getX(), p.getY(), p.getZ());
    }

    /** The gate at the back of the arena falls; {@link #restore} puts it back if the fight is replayed. */
    static void openLibrary(ServerLevel level, DungeonSite site) {
        FALLING.remove(site);
        if (ForestDungeon.LIBRARY_DOOR.stream().noneMatch(p -> level.getBlockState(site.toWorld(p)).is(CryptArena.gateBlock().getBlock()))) {
            return;
        }
        for (BlockPos p : ForestDungeon.LIBRARY_DOOR) {
            final BlockPos pos = site.toWorld(p);
            if (level.getBlockState(pos).is(CryptArena.gateBlock().getBlock())) {
                level.levelEvent(2001, pos, Block.getId(CryptArena.gateBlock()));
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        level.playSound(null, site.toWorld(ForestDungeon.LIBRARY_DOOR.get(12)), SoundContent.ARENA_UNLOCK.get(), SoundSource.BLOCKS, 3f, 0.8f);
    }

    /** Victory: walls breakable, spawners off, library open, no more guardian. */
    public static void defeated(ServerLevel level, SylvanGuardian guardian) {
        final BlockPos pos = guardian.blockPosition();
        final DungeonSite site = RiftWorld.isRift(level) ? DungeonSite.at(pos.getX(), pos.getZ()) : null;
        if (site != null && DungeonRules.inArena(site.toLocal(pos))) {
            final DungeonData data = DungeonData.get(level);
            data.of(site).defeated = true;
            data.setDirty();
            final Runnable notice = () -> {
                for (ServerPlayer player : level.players()) {
                    if (player.blockPosition().closerThan(pos, 80)) {
                        NoticePayload.show(player, net.minecraft.network.chat.Component.translatable("message.therift.forge_awake"));
                    }
                }
            };
            FALLING.add(site);
            if (!GuardianScene.victory(level, site, guardian, () -> openLibrary(level, site), notice)) {
                openLibrary(level, site);
                notice.run();
            }
            TheRift.LOGGER.info("Gardien sylvestre vaincu dans le donjon en {} {}", site.cx(), site.cz());
        }
    }
}

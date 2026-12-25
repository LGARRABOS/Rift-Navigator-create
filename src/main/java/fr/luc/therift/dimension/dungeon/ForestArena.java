package fr.luc.therift.dimension.dungeon;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.entity.BarkGolem;
import fr.luc.therift.dimension.entity.RiftCreatures;
import fr.luc.therift.dimension.entity.SylvanGuardian;
import fr.luc.therift.dimension.world.RiftWorld;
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

/** Arene du Gardien sylvestre : elle l'endort au milieu quand un joueur approche, et releve ses piliers entre deux combats. */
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
                            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new fr.luc.therift.dimension.network.WellPayload());
                        }
                        if (p.getX() < 95 && p.getZ() < 95 && p.getY() >= ForestDungeon.H1 - 3 && p.getY() < ForestDungeon.H1 + 14
                                && ForestDungeon.plan(site).air(p.getX(), p.getY(), p.getZ())) {
                            fr.luc.therift.dimension.rift.RiftVoice.trigger(player, fr.luc.therift.dimension.rift.RiftVoice.Scene.DUNGEON_FOREST);
                        }
                    }
                    if (site != null && player.position().closerThan(center(site), 56)) {
                        sides(level, site);
                        if (prepare(level, site) == null && !fighting(level, site)) {
                            unlock(level, site);
                        }
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(ArenaTrial::onUse);
        NeoForge.EVENT_BUS.addListener((EntityTeleportEvent event) -> {
            // perle, fruit de chorus... ; les commandes passent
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
        // reconnexion au milieu d'un combat : devant la porte
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && isLocked(player.serverLevel(), player.blockPosition())) {
                final DungeonSite site = site(player.level(), player.blockPosition());
                final Vec3 out = Vec3.atBottomCenterOf(site.toWorld(ForestDungeon.WELL_X, 1, ForestDungeon.WELL_Z));
                player.teleportTo(out.x + 4, out.y, out.z);
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event) -> {
            LOCKED.clear();
            ArenaTrial.clear();
        });
    }

    /** Arenes fermees. */
    private static final Set<DungeonSite> LOCKED = new HashSet<>();

    @Nullable
    public static DungeonSite site(Level level, BlockPos pos) {
        final DungeonSite site = RiftWorld.isRift(level) ? DungeonSite.at(pos.getX(), pos.getZ()) : null;
        return site != null && DungeonRules.inArena(site.toLocal(pos)) ? site : null;
    }

    /** Dans l'arene d'un donjon ou une de ses salles laterales. */
    public static boolean inFight(Level level, BlockPos pos) {
        return site(level, pos) != null;
    }

    /** Dans une arene fermee : ni balise, ni perle, ni faille. */
    public static boolean isLocked(Level level, BlockPos pos) {
        final DungeonSite site = site(level, pos);
        return site != null && LOCKED.contains(site);
    }

    public static void refuse(net.minecraft.world.entity.Entity entity) {
        if (entity instanceof ServerPlayer player) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.therift.arena_no_escape"), true);
        }
    }

    private static boolean fighting(ServerLevel level, DungeonSite site) {
        final Vec3 center = center(site);
        return level.getEntitiesOfClass(SylvanGuardian.class, new AABB(center, center).inflate(RADIUS + 20)).stream()
                .anyMatch(g -> g.action() != SylvanGuardian.Action.SLEEP);
    }

    /** Ferme la grande porte de racines ; faux si c'etait deja fait. */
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

    /** Fin du combat, gagne ou non : la porte s'ouvre, les golems tombent. */
    public static void reopen(ServerLevel level, BlockPos pos) {
        final DungeonSite site = site(level, pos);
        if (site != null) {
            // pas pendant le retrait de l'entite, qui peut venir d'un tronçon qui se decharge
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

    /** Racines en travers d'un passage : le bloc de la porte, ou rien. */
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

    /** Referme les salles laterales vides, sauf celle de l'enigme en cours. */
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

    /** Remet le gardien, endormi, s'il n'est ni vaincu ni deja la. */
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
        // il fait face a l'entree
        final Vec3 door = Vec3.atBottomCenterOf(site.toWorld(ForestDungeon.gateMiddle()));
        final float yaw = (float) Math.toDegrees(Math.atan2(door.z - center.z, door.x - center.x)) - 90;
        guardian.moveTo(center.x, center.y, center.z, yaw, 0);
        guardian.yBodyRot = yaw;
        guardian.yHeadRot = yaw;
        level.addFreshEntity(guardian);
        return guardian;
    }

    /** Piliers et cristaux de l'arene, encadrements des salles compris, tels que sur le plan. */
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

    /** Ce que le corps du gardien a heurte. */
    public enum Impact {
        NONE, STUMP, PILLAR
    }

    /**
     * Brise celui des douze piliers que le corps du gardien touche, devant lui ; {@link Impact#STUMP} s'il n'en restait que le socle.
     * Les encadrements des salles laterales sont faits du meme bloc, mais font partie du mur : ils ne comptent pas.
     */
    public static Impact breakPillar(ServerLevel level, SylvanGuardian guardian, Vec3 heading) {
        final DungeonSite site = site(level, guardian.blockPosition());
        if (site == null) {
            return Impact.NONE;
        }
        final Block pillar = BuiltInRegistries.BLOCK.get(TheRift.id("forest_dungeon_pillar"));
        final Block lamp = BuiltInRegistries.BLOCK.get(TheRift.id("forest_dungeon_lamp"));
        final AABB body = guardian.getBoundingBox().inflate(0.6, 0, 0.6);
        for (int i = 0; i < ForestDungeon.PILLARS; i++) {
            final BlockPos corner = ForestDungeon.pillar(i), a = site.toWorld(corner), b = site.toWorld(corner.offset(1, 0, 1));
            final AABB foot = AABB.encapsulatingFullBlocks(a, b);
            if (!body.intersects(foot.setMaxY(foot.maxY + 2)) || foot.getCenter().subtract(guardian.position()).multiply(1, 0, 1).dot(heading) <= 0) {
                continue;
            }
            Impact impact = Impact.STUMP;
            // le socle de deux blocs reste
            for (BlockPos p : BlockPos.betweenClosed(a.above(2), b.above(16))) {
                final BlockState state = level.getBlockState(p);
                if (state.is(pillar) || state.is(lamp)) {
                    level.levelEvent(2001, p, Block.getId(state));
                    level.setBlock(p.immutable(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    impact = Impact.PILLAR;
                }
            }
            return impact;
        }
        return Impact.NONE;
    }

    /** Milieu des douze piliers, au sol. */
    public static List<Vec3> pillars(DungeonSite site) {
        final List<Vec3> all = new java.util.ArrayList<>();
        for (int i = 0; i < ForestDungeon.PILLARS; i++) {
            final BlockPos p = ForestDungeon.pillar(i);
            // deux blocs de cote : le milieu est entre deux coins opposes
            all.add(Vec3.atBottomCenterOf(site.toWorld(p)).add(Vec3.atBottomCenterOf(site.toWorld(p.offset(1, 0, 1)))).scale(0.5));
        }
        return all;
    }

    public static BlockState rubble() {
        return BuiltInRegistries.BLOCK.get(TheRift.id("cobbled_rift_slate")).defaultBlockState();
    }

    /** Bloc qui n'est pas du donjon (hors d'un donjon, le gardien ne casse rien). */
    public static boolean placedByPlayer(Level level, BlockPos pos) {
        final DungeonSite site = DungeonSite.at(pos.getX(), pos.getZ());
        if (site == null || !RiftWorld.isRift(level)) {
            return false;
        }
        final BlockPos p = site.toLocal(pos);
        return DungeonRules.inArena(p) && !DungeonRules.isRoot(p) && ForestDungeon.plan(site).air(p.getX(), p.getY(), p.getZ());
    }

    /** Victoire : murs cassables, generateurs eteints, plus de gardien. */
    public static void defeated(ServerLevel level, BlockPos pos) {
        final DungeonSite site = RiftWorld.isRift(level) ? DungeonSite.at(pos.getX(), pos.getZ()) : null;
        if (site != null && DungeonRules.inArena(site.toLocal(pos))) {
            final DungeonData data = DungeonData.get(level);
            data.of(site).defeated = true;
            data.setDirty();
            for (ServerPlayer player : level.players()) {
                if (player.blockPosition().closerThan(pos, 80)) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.therift.forge_awake"));
                }
            }
            TheRift.LOGGER.info("Gardien sylvestre vaincu dans le donjon en {} {}", site.cx(), site.cz());
        }
    }
}

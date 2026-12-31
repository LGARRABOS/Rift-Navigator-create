package fr.luc.therift.dimension.dungeon;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.DungeonContent;
import fr.luc.therift.dimension.content.RiftConduitBlock;
import fr.luc.therift.dimension.content.WakingStoneContent;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.reef.ReefArena;
import fr.luc.therift.dimension.reef.ReefDungeon;
import fr.luc.therift.dimension.reef.ReefRules;
import fr.luc.therift.dimension.reef.ReefSite;
import fr.luc.therift.dimension.reef.ReefWorks;
import fr.luc.therift.dimension.respawn.WakingStoneBlock;
import fr.luc.therift.dimension.respawn.WakingShrine;
import fr.luc.therift.dimension.respawn.WakingStones;
import fr.luc.therift.dimension.temple.Temple;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * Murs incassables tant que le boss du donjon est vivant (decision de Luc du 24 decembre 2026). Un bloc est protege s'il est
 * encore celui du plan ({@link ForestDungeon#plan}) : les blocs poses par les joueurs se reprennent. Exceptions :
 * generateurs de creatures, coffres, conduits a recuperer, minerais et plantes.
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
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, DungeonHeart::onUse);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, DungeonTomb::onUse);
        ForestArena.register();
        ReefWorks.register();
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, DungeonRules::onLeftClick);
    }

    /**
     * Accessibilite (demande de Luc, 26 decembre 2026) : leviers, tuyaux, steles, tombe... repondent aussi au clic gauche. Ces blocs sont
     * incassables, sauf en Creatif ou le clic gauche casse. Le reste du mod : {@code client/LeftClickUse}.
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
     * Ou le jeu pose une pierre de reapparition ({@code respawn/WakingStones}) dans le donjon ou se trouve ce point : a l'entree et devant la
     * porte de chaque boss, jamais dans une arene. Chaque nouveau donjon s'ajoute ici.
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
                // un joueur reconnecte en plein combat est remis devant la porte : cette place reste libre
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

    /** On n'arrive jamais, par une pierre d'eveil, dans une arene ni dans le passage d'une porte. */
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

    /** Ce que doit regarder un joueur arrive a cette pierre, quand la vue la plus degagee tourne le dos au donjon ; sinon null. */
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
        if (WakingStones.isShrine(rift, pos) || ReefRules.isProtected(rift, pos) || Temple.isProtected(rift, pos)) {
            return true;
        }
        final DungeonSite site = DungeonSite.at(pos.getX(), pos.getZ());
        if (site == null) {
            return false;
        }
        final DungeonPlan plan = ForestDungeon.plan(site);
        final BlockPos local = site.toLocal(pos);
        // l'atelier de la forge ne se vole pas, meme apres la victoire
        if (local.equals(plan.forge) && level.getBlockState(pos).is(fr.luc.therift.dimension.content.MachineContent.RIFT_WORKSHOP.get())) {
            return true;
        }
        // ni la table des archives
        if (local.equals(plan.library) && level.getBlockState(pos).is(Blocks.ENCHANTING_TABLE)) {
            return true;
        }
        final DungeonData.State progress = DungeonData.get(rift).of(site);
        // les filons de la mine attendent le match retour (demande de Luc du 25 decembre 2026)
        if (!progress.rematch && isVein(rift, pos)) {
            return true;
        }
        // son arene non plus ne se demonte pas avant
        if (!progress.rematch && CryptArena.isProtected(level, plan, pos, local)) {
            return true;
        }
        if (progress.defeated) {
            // le gisant cache l'escalier : il s'ouvre, il ne se casse pas
            return !progress.tomb && (DungeonTomb.isTomb(plan, local) || CryptArena.isHatch(local)) && same(level, pos, plan, local);
        }
        if (plan.dynamic.contains(local) && !level.getBlockState(pos).isAir()) {
            return true;
        }
        final short code = plan.code(local.getX(), local.getY(), local.getZ());
        // racines des portes de l'arene, et enigmes dont les blocs changent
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

    /** Un filon de la mine, encore en place. */
    private static boolean isVein(ServerLevel level, BlockPos pos) {
        final DungeonSite site = DungeonSite.at(pos.getX(), pos.getZ());
        return site != null && ForestDungeon.plan(site).veins.contains(site.toLocal(pos)) && same(level, pos, ForestDungeon.plan(site), site.toLocal(pos));
    }

    /** Encore le bloc du plan. */
    static boolean same(Level level, BlockPos pos, DungeonPlan plan, BlockPos local) {
        final short code = plan.code(local.getX(), local.getY(), local.getZ());
        return code > DungeonPlan.AIR && level.getBlockState(pos).is(plan.state(code).getBlock());
    }

    /** Dans un donjon dont le boss est mort : les generateurs restent eteints. */
    static boolean isDefeated(ServerLevel level, BlockPos pos) {
        if (ReefRules.isDefeated(level, pos)) {
            return true;
        }
        final DungeonSite site = RiftWorld.isRift(level) ? DungeonSite.at(pos.getX(), pos.getZ()) : null;
        return site != null && DungeonData.get(level).of(site).defeated;
    }

    /** Dans un donjon dont le mecanisme est alimente. */
    public static boolean isPowered(ServerLevel level, BlockPos pos) {
        final DungeonSite site = RiftWorld.isRift(level) ? DungeonSite.at(pos.getX(), pos.getZ()) : null;
        if (site != null && CryptArena.hasDrive(site.toLocal(pos))) {
            return CryptArena.isRunning(site) || DungeonData.get(level).of(site).rematch;
        }
        return site != null && DungeonData.get(level).of(site).open;
    }

    /** Le temple et l'arene n'ont pas de creatures sauvages ; un donjon vaincu, nulle part. */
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
     * Dans un donjon, murs compris : le grappin de faille n'y marche pas (demande de Luc, 26 decembre 2026). Chaque nouveau donjon s'ajoute ici.
     * L'arbre mort et le haut de son escalier restent dehors. Serveur seulement : le client ne connait pas la graine du monde.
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

    /** Dans un donjon ou le temple, vaincu ou non, arbre et salles souterraines compris. Chaque nouveau donjon s'ajoute ici. */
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
     * Aucun liquide ne se verse dans un donjon, meme vaincu (demande de Luc, 28 decembre 2026) : seau, distributeur, tuyau ou poulie de
     * Create. En Creatif, tout reste permis. Serveur seulement, comme {@link #isInside}.
     */
    public static boolean refusesLiquid(@org.jetbrains.annotations.Nullable Level level, BlockPos pos, @org.jetbrains.annotations.Nullable Player player) {
        if (!(level instanceof ServerLevel rift) || !RiftWorld.isRift(level) || player != null && player.isCreative()) {
            return false;
        }
        if (!holds(rift, pos)) {
            return false;
        }
        if (player instanceof net.minecraft.server.level.ServerPlayer to) {
            NoticePayload.show(player, "no_liquid");
            // son client croit deja le seau vide
            to.inventoryMenu.sendAllDataToRemote();
        }
        return true;
    }

    /** La glace fond ou se casse en eau. */
    private static void onIce(BlockEvent.EntityPlaceEvent event) {
        if (event.getPlacedBlock().is(Blocks.ICE) && event.getLevel() instanceof Level level
                && refusesLiquid(level, event.getPos(), event.getEntity() instanceof Player player ? player : null)) {
            event.setCanceled(true);
        }
    }

    /** Position locale dans l'arene ou une de ses salles laterales. */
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

    /** Case d'une porte de racines (arene ou salle laterale). */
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
                    : Temple.isProtected(level, event.getPos()) ? "message.therift.temple_protected" : "message.therift.dungeon_protected"));
        }
    }

    private static void onExplosion(ExplosionEvent.Detonate event) {
        if (RiftWorld.isRift(event.getLevel())) {
            event.getAffectedBlocks().removeIf(pos -> isProtected(event.getLevel(), pos));
        }
    }

    /**
     * Un piston collant qui rentre arracherait-il un bloc protege ? Le calcul de Minecraft echoue a ce moment (la tete du
     * piston bloque encore) : on suit nous-memes le bloc tire, ceux que la glu ou le miel entraine et ceux qu'ils poussent.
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

package fr.luc.therift.dimension.dungeon;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.DungeonContent;
import fr.luc.therift.dimension.content.RiftConduitBlock;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
        NeoForge.EVENT_BUS.addListener(DungeonRules::onExplosion);
        NeoForge.EVENT_BUS.addListener(DungeonRules::onPiston);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, DungeonHeart::onUse);
        ForestArena.register();
    }

    public static boolean isProtected(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel rift) || !RiftWorld.isRift(level)) {
            return false;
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
        if (DungeonData.get(rift).of(site).defeated) {
            return false;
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

    /** Dans un donjon dont le boss est mort : les generateurs restent eteints. */
    static boolean isDefeated(ServerLevel level, BlockPos pos) {
        final DungeonSite site = RiftWorld.isRift(level) ? DungeonSite.at(pos.getX(), pos.getZ()) : null;
        return site != null && DungeonData.get(level).of(site).defeated;
    }

    /** Dans un donjon dont le mecanisme est alimente. */
    public static boolean isPowered(ServerLevel level, BlockPos pos) {
        final DungeonSite site = RiftWorld.isRift(level) ? DungeonSite.at(pos.getX(), pos.getZ()) : null;
        return site != null && DungeonData.get(level).of(site).open;
    }

    /** Le temple et l'arene n'ont pas de creatures sauvages ; un donjon vaincu, nulle part. */
    public static boolean isQuiet(ServerLevel level, BlockPos pos) {
        final DungeonSite site = DungeonSite.at(pos.getX(), pos.getZ());
        if (site == null) {
            return false;
        }
        final BlockPos p = site.toLocal(pos);
        if (p.getY() < ForestDungeon.SURFACE && ForestDungeon.plan(site).touched(p.getX(), p.getY(), p.getZ())
                && DungeonData.get(level).of(site).defeated) {
            return true;
        }
        return p.getX() >= 96 && p.getX() <= 132 && p.getZ() >= 96 && p.getZ() <= 132 && p.getY() >= ForestDungeon.H2 - 1 && p.getY() <= ForestDungeon.H2 + 14
                || inArena(p) || p.getY() >= 0 && p.getY() < 40 && Math.hypot(p.getX() - ForestDungeon.WELL_X, p.getZ() - ForestDungeon.WELL_Z) < 12;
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
            event.getPlayer().displayClientMessage(Component.translatable("message.therift.dungeon_protected"), true);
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

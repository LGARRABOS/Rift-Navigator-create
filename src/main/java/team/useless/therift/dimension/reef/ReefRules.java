package team.useless.therift.dimension.reef;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.DungeonContent;
import team.useless.therift.dimension.content.ReefDungeonContent;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Rules of the reef dungeon, called by {@code DungeonRules}: walls unbreakable while the Hermit lives, no grapple or wild creatures. After it, only
 * the cistern, the temple and the lake passage stay protected, until the second. The arena bell is protected forever.
 */
public final class ReefRules {
    private static final TagKey<Block> BUILT = TagKey.create(Registries.BLOCK, TheRift.id("dungeon")), ROCK = TagKey.create(Registries.BLOCK, TheRift.id("carver_replaceable"));
    /** Above, the garden and the ruins: only the dungeon's stones are protected there. */
    private static final int TOP = ReefDungeon.SURFACE - 8;

    private ReefRules() {
    }

    public static boolean isProtected(ServerLevel level, BlockPos pos) {
        final ReefSite site = ReefSite.at(pos.getX(), pos.getZ());
        if (site == null) {
            return false;
        }
        final ReefPlan plan = ReefDungeon.ready(site);
        final BlockPos p = site.toLocal(pos);
        final BlockState state = level.getBlockState(pos);
        if (plan == null) { // not drawn yet: for a few seconds, everything that could belong to the dungeon holds
            return !state.isAir() && (state.is(BUILT) || p.getY() < TOP);
        }
        final short code = plan.code(p);
        final ReefData.State progress = ReefData.get(level).of(site);
        if (state.isAir() || code == ReefPlan.NOTHING) {
            return false;
        }
        if (plan.dynamic.contains(p) && (code <= ReefPlan.LAKE && state.is(BUILT) || code > ReefPlan.LAKE && state.is(plan.state(code).getBlock()) || state.is(ReefDungeonContent.GRILLE.get()))
                || progress.defeated && ReefWorks.isWalkway(plan, p)) {
            return true;
        }
        // the arena is entered only by its staircase, even after the victory
        if (code > ReefPlan.LAKE && ReefDungeon.isSealed(p) && state.is(plan.state(code).getBlock()) && !(state.getBlock() instanceof AbstractChestBlock)) {
            return true;
        }
        if (progress.defeated && (progress.deepDefeated || !cistern(p) && !temple(p))) {
            return false;
        }
        if (plan.isSoft(code)) {
            return state.is(ROCK);
        }
        if (code <= ReefPlan.LAKE || !state.is(plan.state(code).getBlock())) {
            return false;
        }
        final Block block = state.getBlock();
        return !(block instanceof AbstractChestBlock) && !(block instanceof BarrelBlock) && !state.is(DungeonContent.CREATURE_GENERATOR.get())
                && (state.is(BUILT) || p.getY() < TOP && !state.getCollisionShape(level, pos).isEmpty());
    }

    private static boolean cistern(BlockPos p) {
        return p.getY() < ReefDungeon.FLOOR - 1 && Math.hypot(p.getX(), p.getZ()) < 62;
    }

    private static boolean temple(BlockPos p) {
        return Math.hypot(p.getX(), p.getZ()) <= ReefDungeon.HALL + 6 && p.getY() >= ReefDungeon.FLOOR - 1 && p.getY() <= ReefDungeon.FLOOR + 14;
    }

    /** A room outside the two circles: corners of the wings, fountain, first lesson room. It needs a ceiling: the garden and its ruins stay free. */
    private static boolean room(ReefSite site, BlockPos p) {
        final ReefPlan plan = ReefDungeon.ready(site);
        if (plan == null) {
            return false;
        }
        final short code = plan.code(p);
        if (code != ReefPlan.AIR && code != ReefPlan.LAKE || p.getY() < ReefDungeon.AY - 5
                || p.getY() >= TOP && Math.hypot(p.getX() - plan.valves[0].getX(), p.getZ() - plan.valves[0].getZ()) > 46) {
            return false;
        }
        for (int up = 1; up <= 40; up++) {
            if (plan.code(p.above(up)) > ReefPlan.LAKE) {
                return true;
            }
        }
        return false;
    }

    public static boolean isDefeated(ServerLevel level, BlockPos pos) {
        final ReefSite site = RiftWorld.isRift(level) ? ReefSite.at(pos.getX(), pos.getZ()) : null;
        return site != null && ReefData.get(level).of(site).defeated;
    }

    /** The plan of the dungeon here is in memory: until then, {@link #isQuiet} answers yes everywhere below the ground. */
    public static boolean isDrawn(BlockPos pos) {
        final ReefSite site = ReefSite.at(pos.getX(), pos.getZ());
        return site == null || ReefDungeon.ready(site) != null;
    }

    /** No wild creature in what is built, nor in the arenas. */
    public static boolean isQuiet(BlockPos pos) {
        final ReefSite site = ReefSite.at(pos.getX(), pos.getZ());
        if (site == null) {
            return false;
        }
        final BlockPos p = site.toLocal(pos);
        if (p.getY() >= TOP && !ReefDungeon.isLock(p)) {
            return false;
        }
        final ReefPlan plan = ReefDungeon.ready(site);
        return plan == null || plan.code(p) != ReefPlan.NOTHING;
    }

    /**
     * The grapple goes out there: everything the rampart surrounds, rampart included, below the surface and above, and the
     * arena.
     */
    public static boolean isInside(Level level, BlockPos pos) {
        final ReefSite site = RiftWorld.isRift(level) ? ReefSite.at(pos.getX(), pos.getZ()) : null;
        if (site == null || pos.getY() > ReefDungeon.SURFACE + 60) {
            return false;
        }
        final BlockPos p = site.toLocal(pos);
        return ReefWall.of(site).at(p.getX(), p.getZ()) < 5 || ReefRelief.gardens(p.getX(), p.getZ()) < 5 || Math.hypot(p.getX(), p.getZ()) < ReefSite.GROUND - 10 || Math.hypot(p.getX() - ReefDungeon.AX, p.getZ() - ReefDungeon.AZ) < ReefDungeon.AR + 8 || room(site, p);
    }
}

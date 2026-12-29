package fr.luc.therift.dimension.reef;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.DungeonContent;
import fr.luc.therift.dimension.content.ReefDungeonContent;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * Regles du donjon des recifs, appelees par {@code DungeonRules} : murs incassables tant que l'Ermite vit, ni grappin ni creatures
 * sauvages. Apres lui, seuls la citerne, le temple et le passage du lac restent proteges, jusqu'au second. La cloche de l'arene l'est pour toujours.
 */
public final class ReefRules {
    private static final TagKey<Block> BUILT = TagKey.create(Registries.BLOCK, TheRift.id("dungeon")), ROCK = TagKey.create(Registries.BLOCK, TheRift.id("carver_replaceable"));
    /** Au-dessus, le jardin et les ruines : seules les pierres du donjon y sont protegees. */
    private static final int TOP = ReefDungeon.SURFACE - 8;

    private ReefRules() {
    }

    public static boolean isProtected(ServerLevel level, BlockPos pos) {
        final ReefSite site = ReefSite.at(pos.getX(), pos.getZ());
        if (site == null) {
            return false;
        }
        final ReefPlan plan = ReefDungeon.plan(site);
        final BlockPos p = site.toLocal(pos);
        final short code = plan.code(p);
        final BlockState state = level.getBlockState(pos);
        final ReefData.State progress = ReefData.get(level).of(site);
        if (state.isAir() || code == ReefPlan.NOTHING) {
            return false;
        }
        if (plan.dynamic.contains(p) && (code <= ReefPlan.LAKE && state.is(BUILT) || code > ReefPlan.LAKE && state.is(plan.state(code).getBlock()) || state.is(ReefDungeonContent.GRILLE.get()))
                || progress.defeated && ReefWorks.isWalkway(plan, p)) {
            return true;
        }
        // on n'entre dans l'arene que par son escalier, meme apres la victoire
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

    /** Une salle hors des deux cercles : coins des ailes, fontaine, premiere salle d'apprentissage. Il faut un plafond : le jardin et ses ruines restent libres. */
    private static boolean room(ReefSite site, BlockPos p) {
        final ReefPlan plan = ReefDungeon.plan(site);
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

    /** Aucune creature sauvage dans ce qui est bati, ni dans les arenes. */
    public static boolean isQuiet(BlockPos pos) {
        final ReefSite site = ReefSite.at(pos.getX(), pos.getZ());
        if (site == null) {
            return false;
        }
        final BlockPos p = site.toLocal(pos);
        return (p.getY() < TOP || ReefDungeon.isLock(p)) && ReefDungeon.plan(site).code(p) != ReefPlan.NOTHING;
    }

    /** Le grappin y est eteint : tout ce que la muraille entoure, elle comprise, sous la surface comme au-dessus, et l'arene. */
    public static boolean isInside(Level level, BlockPos pos) {
        final ReefSite site = RiftWorld.isRift(level) ? ReefSite.at(pos.getX(), pos.getZ()) : null;
        if (site == null || pos.getY() > ReefDungeon.SURFACE + 60) {
            return false;
        }
        final BlockPos p = site.toLocal(pos);
        return ReefWall.of(site).at(p.getX(), p.getZ()) < 5 || ReefRelief.gardens(p.getX(), p.getZ()) < 5 || Math.hypot(p.getX(), p.getZ()) < ReefSite.GROUND - 10 || Math.hypot(p.getX() - ReefDungeon.AX, p.getZ() - ReefDungeon.AZ) < ReefDungeon.AR + 8 || room(site, p);
    }
}

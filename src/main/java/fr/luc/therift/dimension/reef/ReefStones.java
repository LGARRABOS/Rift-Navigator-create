package fr.luc.therift.dimension.reef;

import fr.luc.therift.dimension.content.ReefDungeonContent;
import fr.luc.therift.dimension.content.SoundContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Salle des canaux (principe choisi par Luc, 31 decembre 2026 : l'ancienne enigme se resolvait en tournant les vannes au hasard) : trois bouches
 * nourrissent trois chutes ; une statue poussee dans une bouche arrete la sienne. On pousse, on ne tire pas ; la cloche remet tout en place.
 */
final class ReefStones {
    /** Damier de cases de deux blocs : colonne {@code #}, canal {@code ~} que seul le joueur passe, bouche {@code x}, statue {@code O}. 21 poussees au moins. */
    static final String[] BOARD = {
            "##x##x##x##",
            ".......#...",
            "......#....",
            ".....#..O..",
            "..#.O..#.#.",
            "~~~..~~~.~~",
            ".........O.",
            "..........."};
    static final int WIDE = 11, DEEP = BOARD.length;
    static final int[] FIRST = first();
    private static final int[] MOUTHS = {2, 5, 8};
    private static final String MOVE = "stones";

    /** Coin ({@code x, z} les plus petits) de chaque case, au ras du sol ; et la cloche de remise en place. */
    static final class Plan {
        final List<BlockPos> cells = new ArrayList<>();
        BlockPos bell;
    }

    private ReefStones() {
    }

    private static int[] first() {
        final int[] all = new int[3];
        int n = 0;
        for (int i = 0; i < WIDE * DEEP; i++) {
            if (at(i) == 'O') {
                all[n++] = i;
            }
        }
        return all;
    }

    static char at(int cell) {
        return BOARD[cell / WIDE].charAt(cell % WIDE);
    }

    static BlockState stone(boolean main) {
        return ReefDungeonContent.STATUE.get().defaultBlockState().setValue(ReefDungeonContent.StatueBlock.MAIN, main);
    }

    /** Le bloc qui porte le dessin : celui des petites coordonnees du monde, quel que soit le sens du donjon. */
    private static boolean isMain(ReefSite site, List<BlockPos> blocks, BlockPos p) {
        final BlockPos at = site.toWorld(p);
        return blocks.stream().map(site::toWorld).allMatch(o -> o.getX() >= at.getX() && o.getY() >= at.getY() && o.getZ() >= at.getZ());
    }

    private static List<BlockPos> blocks(ReefPlan plan, int cell) {
        final BlockPos c = plan.stones.cells.get(cell);
        final List<BlockPos> all = new ArrayList<>();
        for (int k = 0; k < 8; k++) {
            all.add(c.offset(k & 1, k >> 2, k >> 1 & 1));
        }
        return all;
    }

    private static int mouth(int cell) {
        for (int i = 0; i < 3; i++) {
            if (cell == MOUTHS[i]) {
                return i;
            }
        }
        return -1;
    }

    /** Vrai si le clic etait pour cette salle. */
    static boolean use(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, BlockPos p, Direction face, ServerPlayer player) {
        if (plan.stones.bell == null) {
            return false;
        }
        if (p.equals(plan.stones.bell)) {
            ReefWorks.play(level, site.toWorld(p), SoundContent.TIDE_BELL.get(), 1.5f, 1f);
            if (s.curtains != 0 && !ReefMoves.moving(site, MOVE)) {
                for (int i = 0; i < 3; i++) {
                    puff(level, site, plan, s.stones[i]);
                    s.stones[i] = FIRST[i];
                    puff(level, site, plan, s.stones[i]);
                }
                s.curtains = 7;
                ReefWorks.refresh(level, site);
            }
            return true;
        }
        for (int i = 0; i < 3; i++) {
            if (blocks(plan, s.stones[i]).contains(p)) {
                push(level, site, plan, s, i, face, player);
                return true;
            }
        }
        return false;
    }

    private static void puff(ServerLevel level, ReefSite site, ReefPlan plan, int cell) {
        final BlockPos c = plan.stones.cells.get(cell);
        final Vec3 at = site.point(c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stone(true)), at.x, at.y, at.z, 40, 0.7, 0.7, 0.7, 0.1);
    }

    private static void push(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, int i, Direction face, ServerPlayer player) {
        final BlockPos from = plan.stones.cells.get(s.stones[i]);
        final Vec3 at = site.local(player.position());
        final double dx = from.getX() + 0.5 - at.x, dz = from.getZ() + 0.5 - at.z;
        int sx = 0, sz = 0;
        if (face.getAxis().isVertical()) {
            if (Math.abs(dx) > Math.abs(dz)) {
                sx = dx > 0 ? 1 : -1;
            } else {
                sz = dz > 0 ? 1 : -1;
            }
        } else {
            final Vec3 out = site.local(Vec3.atCenterOf(BlockPos.ZERO.relative(face))).subtract(site.local(Vec3.atCenterOf(BlockPos.ZERO)));
            sx = (int) -Math.round(out.x);
            sz = (int) -Math.round(out.z);
        }
        final int to = plan.stones.cells.indexOf(from.offset(2 * sx, 0, 2 * sz));
        final BlockPos middle = site.toWorld(from);
        if (ReefMoves.moving(site, MOVE)) {
            return;
        }
        boolean free = s.curtains != 0 && mouth(s.stones[i]) < 0 && to >= 0 && at(to) != '#' && at(to) != '~';
        for (int k = 0; k < 3; k++) {
            free &= s.stones[k] != to;
        }
        if (free) {
            final List<BlockPos> next = blocks(plan, to);
            final AABB box = AABB.encapsulatingFullBlocks(site.toWorld(next.getFirst()), site.toWorld(next.getLast())).deflate(0.1);
            free = level.players().stream().noneMatch(p -> !p.isSpectator() && p.getBoundingBox().intersects(box));
        }
        if (!free) {
            ReefWorks.play(level, middle, SoundEvents.STONE_HIT, 1.2f, 0.5f);
            return;
        }
        final List<BlockPos> old = blocks(plan, s.stones[i]), next = blocks(plan, to);
        final List<ReefMoves.Piece> pieces = new ArrayList<>();
        for (int k = 0; k < 4; k++) {
            if (isMain(site, old, old.get(k))) {
                pieces.add(ReefMoves.Piece.straight(stone(true), Vec3.atBottomCenterOf(site.toWorld(old.get(k))), Vec3.atBottomCenterOf(site.toWorld(next.get(k)))));
            }
        }
        s.stones[i] = to;
        ReefData.get(level).setDirty();
        ReefMoves.start(level, site, MOVE, pieces, 12, null, () -> {
            place(level, site, plan, s);
            final int mouth = mouth(to);
            if (mouth >= 0) {
                s.curtains &= ~(1 << mouth);
                ReefData.get(level).setDirty();
                ReefWorks.play(level, site.toWorld(next.getFirst()), SoundContent.ARENA_LOCK.get(), 2f, 0.8f);
                ReefWorks.play(level, site.toWorld(next.getFirst()), s.curtains == 0 ? SoundContent.PUZZLE_SOLVED.get() : SoundContent.LAKE_DRAIN.get(), 2f, 1.2f);
                ReefWorks.refresh(level, site);
            }
        });
        // une barriere le temps du trajet : on ne se glisse pas dessous
        old.forEach(p -> level.setBlock(site.toWorld(p), Blocks.AIR.defaultBlockState(), ReefWorks.QUIET));
        next.forEach(p -> level.setBlock(site.toWorld(p), Blocks.BARRIER.defaultBlockState(), ReefWorks.QUIET));
        ReefWorks.play(level, middle, SoundEvents.GRINDSTONE_USE, 1.3f, 0.5f);
        final Vec3 low = Vec3.atBottomCenterOf(middle);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stone(true)), low.x, low.y + 0.1, low.z, 16, 0.8, 0.05, 0.8, 0.05);
    }

    /** Statues la ou l'etat les veut. */
    static void place(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (plan.stones.bell == null || ReefMoves.moving(site, MOVE) || !level.isLoaded(site.toWorld(plan.stones.cells.getFirst()))
                || !level.isLoaded(site.toWorld(plan.stones.cells.getLast()))) {
            return;
        }
        if (!level.getBlockState(site.toWorld(plan.stones.bell)).is(ReefDungeonContent.BELL.get())) {
            if (s.curtains != 0 && !ReefRegrow.busy(site)) {
                s.curtains = 0; // donjon bati avant les statues : le passage reste ouvert
                ReefData.get(level).setDirty();
            }
            return;
        }
        if (s.curtains == 0) {
            System.arraycopy(MOUTHS, 0, s.stones, 0, 3);
        }
        for (int cell = 0; cell < WIDE * DEEP; cell++) {
            if (at(cell) == '#' || at(cell) == '~') {
                continue;
            }
            final boolean full = cell == s.stones[0] || cell == s.stones[1] || cell == s.stones[2];
            final List<BlockPos> all = blocks(plan, cell);
            for (BlockPos p : all) {
                final BlockPos pos = site.toWorld(p);
                final BlockState old = level.getBlockState(pos), wanted = full ? stone(isMain(site, all, p)) : Blocks.AIR.defaultBlockState();
                final Block b = old.getBlock();
                if (old != wanted && (full || b == Blocks.BARRIER || b == ReefDungeonContent.STATUE.get())) {
                    level.setBlock(pos, wanted, ReefWorks.QUIET);
                }
            }
        }
    }
}

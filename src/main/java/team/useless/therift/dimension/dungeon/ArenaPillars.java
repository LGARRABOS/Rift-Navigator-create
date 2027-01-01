package team.useless.therift.dimension.dungeon;

import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.entity.SylvanGuardian;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Pillars of the arena, coils in the workshop (asked by the team, 26 December 2026): a charge destroys them entirely, so they no longer shelter from
 * the blast; as soon as fewer than {@link #LEAST} are left, another grows back from the floor. One fight at a time: each guardian keeps its
 * own.
 */
public final class ArenaPillars {
    /** Minimum pillars standing; regrowth after this delay, one layer every {@link #STEP} ticks. */
    public static final int LEAST = 4;
    private static final int DELAY = 30, STEP = 2;

    private int growing = -1, layer, wait;

    static int count(boolean crypt) {
        return crypt ? CryptArena.COILS : ForestDungeon.PILLARS;
    }

    static BlockPos corner(boolean crypt, int i) {
        return crypt ? CryptArena.coil(i) : ForestDungeon.pillar(i);
    }

    /** Height above which nothing of the pillar is left. */
    private static int height(boolean crypt) {
        return crypt ? CryptArena.TOP : 16;
    }

    /** Block proving that it is whole; pillars drawn broken shelter nobody and do not count. */
    private static BlockPos witness(boolean crypt, int i) {
        return corner(crypt, i).above(crypt ? CryptArena.TOP - 1 : 10);
    }

    private static boolean solid(DungeonPlan plan, BlockPos local) {
        return plan.code(local.getX(), local.getY(), local.getZ()) > DungeonPlan.AIR;
    }

    public static boolean isStanding(Level level, DungeonSite site, boolean crypt, int i) {
        final BlockPos top = witness(crypt, i);
        return solid(ForestDungeon.plan(site), top) && !level.getBlockState(site.toWorld(top)).isAir();
    }

    public static List<Integer> standing(Level level, DungeonSite site, boolean crypt) {
        final List<Integer> all = new ArrayList<>();
        for (int i = 0; i < count(crypt); i++) {
            if (isStanding(level, site, crypt, i)) {
                all.add(i);
            }
        }
        return all;
    }

    static Vec3 middle(DungeonSite site, boolean crypt, int i) {
        // two blocks per side: the middle is between two opposite corners
        final BlockPos p = corner(crypt, i);
        return Vec3.atBottomCenterOf(site.toWorld(p)).add(Vec3.atBottomCenterOf(site.toWorld(p.offset(1, 0, 1)))).scale(0.5);
    }

    /** Destroys it down to the floor, from top to bottom; false if nothing was left of it. */
    static boolean shatter(ServerLevel level, DungeonSite site, boolean crypt, int i) {
        final DungeonPlan plan = ForestDungeon.plan(site);
        boolean any = false;
        for (int h = height(crypt) - 1; h >= 0; h--) {
            for (int k = 0; k < 4; k++) {
                final BlockPos local = corner(crypt, i).offset(k & 1, h, k >> 1), pos = site.toWorld(local);
                final BlockState state = level.getBlockState(pos);
                if (state.isAir() || !solid(plan, local)) {
                    continue;
                }
                any = true;
                level.levelEvent(2001, pos, Block.getId(state));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        if (any) {
            final Vec3 at = middle(site, crypt, i);
            level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), at.x, at.y + 0.5, at.z, 24, 1.3, 0.4, 1.3, 0.05);
        }
        return any;
    }

    /** On every tick of the fight, outside the blast. */
    public void tick(ServerLevel level, SylvanGuardian guardian, DungeonSite site) {
        final boolean crypt = guardian.awakened();
        if (growing >= 0) {
            if (guardian.tickCount % STEP == 0) {
                grow(level, site, crypt);
            }
            return;
        }
        if (standing(level, site, crypt).size() >= LEAST) {
            wait = 0;
        } else if (++wait >= DELAY) {
            growing = pick(level, site, crypt);
            layer = 0;
            if (growing >= 0) {
                wait = 0;
                final Vec3 at = middle(site, crypt, growing);
                level.playSound(null, at.x, at.y, at.z, SoundContent.GUARDIAN_ROOTS.get(), SoundSource.BLOCKS, 2f, 0.7f);
            }
        }
    }

    /** Before the blast: the one growing finishes at once, so the shadow drawn on the floor is right. */
    public void finish(ServerLevel level, SylvanGuardian guardian, DungeonSite site) {
        while (growing >= 0) {
            grow(level, site, guardian.awakened());
        }
    }

    /** A pillar destroyed while growing does not continue. */
    void broken(int i) {
        if (growing == i) {
            growing = -1;
        }
    }

    /** The farthest of those remaining, where there is nobody; -1 if everything is occupied. */
    private static int pick(ServerLevel level, DungeonSite site, boolean crypt) {
        final List<Integer> standing = standing(level, site, crypt);
        final DungeonPlan plan = ForestDungeon.plan(site);
        int best = -1;
        double most = -1;
        for (int i = 0; i < count(crypt); i++) {
            if (standing.contains(i) || !solid(plan, witness(crypt, i))) {
                continue;
            }
            final Vec3 at = middle(site, crypt, i);
            if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(2, 0, 2).expandTowards(0, height(crypt), 0),
                    e -> e.isAlive() && !e.isSpectator()).isEmpty()) {
                continue;
            }
            double near = 100;
            for (int other : standing) {
                near = Math.min(near, middle(site, crypt, other).distanceTo(at));
            }
            if (near > most) {
                most = near;
                best = i;
            }
        }
        return best;
    }

    private void grow(ServerLevel level, DungeonSite site, boolean crypt) {
        final DungeonPlan plan = ForestDungeon.plan(site);
        final Vec3 at = middle(site, crypt, growing);
        for (int k = 0; k < 4; k++) {
            final BlockPos local = corner(crypt, growing).offset(k & 1, layer, k >> 1), pos = site.toWorld(local);
            if (solid(plan, local) && level.getBlockState(pos).canBeReplaced()) {
                level.setBlock(pos, site.orient(plan.state(plan.code(local.getX(), local.getY(), local.getZ()))), Block.UPDATE_ALL);
            }
        }
        // anyone passing there is pushed aside, not walled in
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at.x - 1, at.y + layer, at.z - 1, at.x + 1, at.y + layer + 1, at.z + 1),
                e -> !(e instanceof SylvanGuardian) && !e.isSpectator())) {
            final Vec3 away = e.position().subtract(at).multiply(1, 0, 1);
            final Vec3 push = (away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize()).scale(0.6);
            e.setDeltaMovement(push.x, 0.25, push.z);
            e.hurtMarked = true;
        }
        level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), at.x, at.y + 0.2, at.z, 4, 1.2, 0.1, 1.2, 0.03);
        level.sendParticles(ParticleContent.shard(crypt), at.x, at.y + layer + 0.8, at.z, 4, 0.9, 0.2, 0.9, 0.08);
        if (++layer >= height(crypt)) {
            growing = -1;
            level.playSound(null, at.x, at.y, at.z, SoundContent.PUZZLE_TURN.get(), SoundSource.BLOCKS, 2f, 0.6f);
        }
    }
}

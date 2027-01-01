package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.dungeon.DungeonRenewal;
import team.useless.therift.dimension.dungeon.RenewableDungeon;
import team.useless.therift.dimension.dungeon.Renewal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The reef dungeon, for {@link DungeonRenewal}. Unlike {@link ReefRegrow}, only the blocks of the plan are put back: the land around it, and what players built there, stay.
 */
public record ReefRenewal(ReefData data, ReefSite site) implements RenewableDungeon {
    private ReefData.State state() {
        return data.of(site);
    }

    @Override
    public String name() {
        return "reef";
    }

    @Override
    public BlockPos middle() {
        return new BlockPos(site.cx(), ReefDungeon.SURFACE, site.cz());
    }

    @Override
    public int reach() {
        return ReefSite.REACH;
    }

    @Override
    public Renewal renewal() {
        return state().renewal;
    }

    @Override
    public boolean isBeaten() {
        return state().defeated;
    }

    @Override
    public boolean isDeepBeaten() {
        return state().deepDefeated;
    }

    @Override
    public void changed() {
        data.setDirty();
    }

    @Override
    public void draw() {
        ReefDungeon.plan(site);
    }

    @Override
    public void forget(ServerLevel level) {
        final Renewal kept = renewal();
        ReefWorks.forget(level, site);
        state().renewal = kept;
        ReefRegrow.clear(level, site);
    }

    @Override
    public int passes() {
        return 1;
    }

    @Override
    public void lay(ServerLevel level, ChunkPos chunk, int pass) {
        final ReefPlan plan = ReefDungeon.plan(site);
        // emptied before being replaced: nothing drops, and every mechanism starts afresh
        for (BlockPos pos : level.getChunk(chunk.x, chunk.z).getBlockEntitiesPos()) {
            final BlockPos p = site.toLocal(pos);
            final short code = plan.code(p.getX(), p.getY(), p.getZ());
            if (code != ReefPlan.NOTHING && !plan.isSoft(code)) {
                Clearable.tryClear(level.getBlockEntity(pos));
                level.removeBlockEntity(pos);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), ReefWorks.QUIET);
            }
        }
        ReefWorks.paste(level, site, chunk);
    }

    @Override
    public void finish(ServerLevel level) {
        ReefWorks.refresh(level, site);
    }

    @Override
    public Vec3 entrance() {
        return site.point(0, ReefDungeon.SURFACE + 2, -ReefDungeon.R - 8);
    }
}

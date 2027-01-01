package team.useless.therift.dimension.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** The forest dungeon, for {@link DungeonRenewal}. Unlike {@code /rift dungeon rebuild}, the land around it is not touched. */
record ForestRenewal(DungeonData data, DungeonSite site) implements RenewableDungeon {
    private DungeonData.State state() {
        return data.of(site);
    }

    @Override
    public String name() {
        return "forest";
    }

    @Override
    public BlockPos middle() {
        return new BlockPos(site.cx(), DungeonSite.BASE + ForestDungeon.SURFACE, site.cz());
    }

    @Override
    public int reach() {
        return DungeonSite.REACH;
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
        return state().rematch;
    }

    @Override
    public void changed() {
        data.setDirty();
    }

    @Override
    public void draw() {
        ForestDungeon.plan(site);
    }

    @Override
    public void forget(ServerLevel level) {
        final Renewal kept = renewal();
        DungeonRebuild.begin(level, site);
        state().renewal = kept;
    }

    @Override
    public int passes() {
        return 2;
    }

    @Override
    public void lay(ServerLevel level, ChunkPos chunk, int pass) {
        if (pass == 0) {
            DungeonRebuild.chunk(level, site, chunk, false);
        } else {
            DungeonRebuild.join(level, site, chunk);
        }
    }

    @Override
    public void finish(ServerLevel level) {
    }

    @Override
    public Vec3 entrance() {
        return Vec3.atBottomCenterOf(site.toWorld(ForestDungeon.TREE + 7, ForestDungeon.SURFACE + 1, ForestDungeon.TREE + 6));
    }
}

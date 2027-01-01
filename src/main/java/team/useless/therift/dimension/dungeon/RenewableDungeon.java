package team.useless.therift.dimension.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/** One dungeon as {@link DungeonRenewal} sees it. A new dungeon implements it and joins the list there. */
public interface RenewableDungeon {
    String name();

    BlockPos middle();

    /** Half side of its bounds. */
    int reach();

    Renewal renewal();

    /** Its first boss is beaten. */
    boolean isBeaten();

    boolean isDeepBeaten();

    /** Something of {@link #renewal()} has changed. */
    void changed();

    /** Draws the plan, which then stays in memory; called off the server thread. */
    void draw();

    /** Forgets the progress, the fights and the rooms in progress, but not {@link #renewal()}. */
    void forget(ServerLevel level);

    /** Number of times every chunk is gone through. */
    int passes();

    void lay(ServerLevel level, ChunkPos chunk, int pass);

    void finish(ServerLevel level);

    /** Where players found inside are put. */
    Vec3 entrance();
}

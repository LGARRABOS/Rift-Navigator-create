package team.useless.therift.dimension.temple;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import net.minecraft.core.registries.BuiltInRegistries;
import team.useless.therift.dimension.rift.RiftTravel;
import team.useless.therift.dimension.rift.RiftVoice;
import team.useless.therift.dimension.rift.SceneView;
import team.useless.therift.dimension.world.RiftGate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Return to the village (the team, 29 December 2026: "a quick way back to the village"). A broken arch rises from the ground to the right of the
 * altar when the summit is relit, then a real rift tears open between its two uprights ({@link VillageRiftEntity}): design chosen by the team, who
 * found the previous rift gate "really ugly". One way, unbreakable. Placed by the game, so also in a world where the summit is already burning,
 * in place of the old gate.
 */
final class TempleReturn {
    static final String UP = "arche_village";
    /** At the earliest, when nobody is watching it rise in the summit scene ({@link TempleScene#GATE}). */
    private static final int RISES = 150, ROW = 6, OPENS = 60;
    /** From the first block to the rift wide open, in ticks. */
    static final int LENGTH = OPENS + VillageRiftEntity.FORMING;
    private static final double NEAR = 24;
    /** Uprights, one block per height: distance to the middle. The south one is broken lower. */
    private static final int[] POST = {4, 4, 4, 4, 4, 4, 3, 3, 2};
    private static final int NORTH = 9, SOUTH = 7;
    private static Map<BlockPos, BlockState> cells;
    /** The old gate, placed there for a few hours: to be removed. */
    private static Map<BlockPos, BlockState> old;
    private static Vec3 rift;
    private static AABB passage;

    private TempleReturn() {
    }

    private static BlockState block(String name) {
        return BuiltInRegistries.BLOCK.get(TheRift.id(name)).defaultBlockState();
    }

    private static BlockState stairs(Direction high, Half half) {
        return block("temple_stone_stairs").setValue(StairBlock.FACING, high).setValue(StairBlock.HALF, half);
    }

    private static Map<BlockPos, BlockState> cells() {
        if (cells == null) {
            final BlockPos altar = TempleLayout.get().summit.get(4);
            // middle of the arch's paving, at ground level
            final BlockPos o = new BlockPos(altar.getX() + 8, TempleLayout.get().belvedere.getY() - 1, altar.getZ() + 4);
            final Map<BlockPos, BlockState> m = new LinkedHashMap<>();
            for (int z = -6; z <= 6; z++) {
                for (int x = -4; x <= 1; x++) {
                    final double r = Math.hypot(z / 6.3, x / 4.4);
                    // neither the grass at the edge, nor the stair trapdoor and the slabs the team placed around it
                    if (r <= 1 && !(z >= 3 && x <= -3) && !(z >= 5 && x == -2)) {
                        m.put(o.offset(x, 0, z), block(r > 0.8 ? "temple_bricks" : "temple_tiles"));
                    }
                }
            }
            for (int s : new int[] {-1, 1}) {
                final Direction in = s > 0 ? Direction.NORTH : Direction.SOUTH, out = in.getOpposite();
                final int height = s < 0 ? NORTH : SOUTH;
                for (int y = 1; y <= height; y++) {
                    m.put(o.offset(0, y, s * POST[y - 1]), y == height ? block("temple_stone") : y % 3 == 0 ? block("temple_brass_trim").setValue(BlockStateProperties.AXIS, Direction.Axis.Z)
                            : block("temple_bricks"));
                }
                for (int y = 1; y <= 4; y++) {
                    m.put(o.offset(0, y, s * 5), block("temple_bricks"));
                }
                m.put(o.offset(0, 5, s * 5), stairs(in, Half.BOTTOM));
                for (int x = -1; x <= 1; x += 2) {
                    m.put(o.offset(x, 1, s * 4), block("temple_bricks"));
                    m.put(o.offset(x, 2, s * 4), block("temple_bricks"));
                    m.put(o.offset(x, 3, s * 4), stairs(x < 0 ? Direction.EAST : Direction.WEST, Half.BOTTOM));
                }
                m.put(o.offset(0, 7, s * 4), stairs(in, Half.BOTTOM));
                m.put(o.offset(0, 6, s * 3), stairs(out, Half.TOP));
                if (height > 8) {
                    m.put(o.offset(0, 9, s * 3), stairs(in, Half.BOTTOM));
                    m.put(o.offset(0, 8, s * 2), stairs(out, Half.TOP));
                }
                m.put(o.offset(1, 1, s * 5), block("medium_rift_crystal_cluster"));
                m.put(o.offset(-2, 1, s * 4), block("medium_rift_crystal_cluster"));
                m.put(o.offset(-1, 1, s * 3), block("small_rift_crystal_cluster"));
            }
            // to the south, the parapet of the belvedere already holds this place
            m.put(o.offset(-1, 1, -5), block("large_rift_crystal_cluster"));
            m.put(o.offset(0, 1, -6), block("small_rift_crystal_cluster"));
            m.put(o.offset(1, 1, 6), block("large_rift_crystal_cluster"));
            rift = Vec3.atBottomCenterOf(o).add(0, 5.1, 0);
            passage = new AABB(rift.x - 0.3, o.getY() + 1, rift.z - 2.2, rift.x + 0.3, o.getY() + 8, rift.z + 2.2);
            old = RiftGate.repaired(o.offset(0, 0, 2), Direction.WEST);
            cells = m;
        }
        return cells;
    }

    static boolean holds(ServerLevel level, BlockPos pos) {
        return cells().containsKey(pos) && TempleData.get(level).time(Temple.SUMMIT) != null;
    }

    /** During a rehearsal, the arch is not recorded in the state of the temple: time when it rose, -1 before. */
    private static long rehearsed = -1;

    private static Long opened(TempleData data) {
        return data.rehearsal < 0 ? data.events.get(UP) : rehearsed < 0 ? null : Long.valueOf(rehearsed);
    }

    /**
     * {@code /rift scene summit} when the summit is cold (the team, 29 December 2026: the arch did not appear after a "New adventure"): fire, face and
     * arch are shown, then everything goes out when nobody is left there. The adventure in progress knows nothing of it.
     */
    static void rehearse(ServerLevel level) {
        final TempleData data = TempleData.get(level);
        close(level);
        if (!data.has(Temple.SUMMIT)) {
            data.rehearsal = level.getGameTime() + TempleScene.SUMMIT_AT;
            Temple.unsettle();
        }
    }

    /** The state only: the blocks are removed the next time a player passes ({@link #tick}), the place may no longer be loaded. */
    static void endRehearsal(ServerLevel level) {
        final TempleData data = TempleData.get(level);
        if (data.rehearsal >= 0) {
            data.rehearsal = -1;
            rehearsed = -1;
            step = -1;
            Temple.unsettle();
        }
    }

    /** Everyone has left: the rehearsal ends, even if the summit is no longer active. */
    static void leave(ServerLevel level, TempleData data) {
        cells();
        if (data.rehearsal >= 0 && level.getGameTime() > data.rehearsal && level.players().stream().noneMatch(p -> p.position().distanceTo(rift) < 2 * NEAR)) {
            endRehearsal(level);
        }
    }

    /** Debug: raised, ready, or what occupies its place. */
    static String status(ServerLevel level) {
        if (!level.isPositionEntityTicking(cells().keySet().iterator().next())) {
            return "far";
        }
        final TempleData data = TempleData.get(level);
        final List<String> taken = cells().entrySet().stream().filter(e -> !fits(level, e.getKey(), e.getValue()))
                .map(e -> e.getKey().toShortString() + " " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(e.getKey()).getBlock())).limit(5).toList();
        return (data.rehearsal >= 0 ? "rehearsal " : "") + (opened(data) != null ? "up" : !taken.isEmpty() ? "blocked by " + taken : data.time(Temple.SUMMIT) == null ? "summit cold" : "waiting");
    }

    static void tick(ServerLevel level, TempleData data) {
        final Map<BlockPos, BlockState> gate = cells();
        final long now = level.getGameTime();
        final Vec3 middle = rift;
        if (!level.isPositionEntityTicking(BlockPos.containing(middle))) {
            return;
        }
        if (now % 4 == 0) {
            final Long lit = data.time(Temple.SUMMIT);
            if (lit == null) {
                // reset: the state is already forgotten, the blocks remain
                step = -1;
                close(level, gate);
                return;
            }
            if (opened(data) == null && (step >= 0 || shown(level) || now >= lit + RISES && !busy(level, middle))) {
                rise(level, gate);
            }
        }
        final Long opened = opened(data);
        if (opened == null) {
            return;
        }
        if (now % 4 == 0 && level.getEntitiesOfClass(VillageRiftEntity.class, AABB.ofSize(middle, 2, 2, 2)).isEmpty()) {
            VillageRiftEntity.open(level, middle, opened);
        }
        if (now < opened + VillageRiftEntity.FORMING) {
            return;
        }
        if (now % 40 == 0 && level.players().stream().anyMatch(p -> p.position().distanceTo(middle) < NEAR)) {
            // the village loads ahead: no waiting when going through
            RiftTravel.preloadVillage(level);
        }
        for (ServerPlayer p : level.players()) {
            if (p.isAlive() && !p.isSpectator() && p.getBoundingBox().intersects(passage)) {
                RiftTravel.toVillage(p);
                return;
            }
        }
    }

    private static int step = -1;

    static void forget() {
        step = -1;
        rehearsed = -1;
    }

    /** A player has reached the plane of the gate. */
    private static boolean shown(ServerLevel level) {
        return level.players().stream().anyMatch(p -> SceneView.time(p, TempleScene.GATE) >= TempleScene.GATE_AT);
    }

    /** Someone is here but watching a scene: it waits to rise in front of them. */
    private static boolean busy(ServerLevel level, Vec3 middle) {
        return level.players().stream().anyMatch(p -> RiftVoice.frozen(p) && p.position().distanceTo(middle) < 2 * NEAR);
    }

    /** No player's block in its place, and it is not already there. */
    static boolean free(ServerLevel level) {
        return opened(TempleData.get(level)) == null && cells().entrySet().stream().allMatch(e -> fits(level, e.getKey(), e.getValue()));
    }

    private static boolean fits(ServerLevel level, BlockPos pos, BlockState want) {
        final BlockState now = level.getBlockState(pos);
        return pos.getY() < TempleLayout.get().belvedere.getY() || now.canBeReplaced() || now.is(want.getBlock()) || old.containsKey(pos) && now.is(old.get(pos).getBlock());
    }

    /** Debug: the scene shows it rising again. */
    static void close(ServerLevel level) {
        step = -1;
        rehearsed = -1;
        close(level, cells());
        Temple.stop(level, UP);
    }

    private static void rise(ServerLevel level, Map<BlockPos, BlockState> gate) {
        final int ground = TempleLayout.get().belvedere.getY() - 1;
        if (step < 0) {
            // a player has built there: it waits for the place to be free
            if (!free(level)) {
                return;
            }
            clear(level, old);
            step = 0;
        }
        step += 4;
        boolean done = true;
        for (Map.Entry<BlockPos, BlockState> e : gate.entrySet()) {
            final BlockPos pos = e.getKey();
            if (level.getBlockState(pos).is(e.getValue().getBlock())) {
                continue;
            }
            if (step < (pos.getY() - ground) * ROW || pos.getY() > ground && !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) {
                done = false;
                continue;
            }
            level.setBlock(pos, e.getValue(), Block.UPDATE_ALL);
            Temple.particles(level, ParticleContent.RIFT_DUST_PUFF.get(), Vec3.atCenterOf(pos), 4, 0.4, 0.03);
            if (level.random.nextInt(3) == 0) {
                Temple.sound(level, pos, SoundEvents.DEEPSLATE_BRICKS_PLACE, 1.2f, 0.6f);
            }
        }
        if (done && step >= OPENS) {
            step = -1;
            if (TempleData.get(level).rehearsal >= 0) {
                rehearsed = level.getGameTime();
            } else {
                Temple.start(level, UP, 0);
            }
            Temple.sound(level, BlockPos.containing(rift), SoundContent.RIFT_OPEN.get(), 2, 0.9f);
        }
    }

    /** {@code /rift temple reset}: the summit is cold again. */
    private static void close(ServerLevel level, Map<BlockPos, BlockState> gate) {
        clear(level, gate);
        clear(level, old);
        level.getEntitiesOfClass(VillageRiftEntity.class, AABB.ofSize(rift, 2, 2, 2)).forEach(Entity::discard);
    }

    private static void clear(ServerLevel level, Map<BlockPos, BlockState> gate) {
        final int ground = TempleLayout.get().belvedere.getY() - 1;
        gate.forEach((pos, state) -> {
            if (level.getBlockState(pos).is(state.getBlock())) {
                // one cell of the edge is grass
                level.setBlock(pos, pos.getY() == ground ? block(pos.equals(BlockPos.containing(rift.x + 1, ground, rift.z + 1)) ? "rift_grass_block" : "temple_stone") : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        });
    }
}

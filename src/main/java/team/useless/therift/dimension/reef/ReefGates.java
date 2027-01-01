package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Opening of a reef door (asked by the team, 29 December 2026: it disappeared all at once): it creaks, lifts off the ground then rises into the wall. What
 * is seen rising is made of display blocks; in their place, barriers close the passage and disappear from the bottom up. A barrier hides nothing: the
 * client thus draws the corridor before the door uncovers it.
 */
final class ReefGates {
    /**
     * Creaking before the rise, then the rise: {@code BASE} ticks plus {@code PER_BLOCK} per block of height, {@code LONGEST} at
     * most.
     */
    private static final int CREAK = 14, BASE = 14, PER_BLOCK = 5, LONGEST = 64;
    /** A prepared door that nothing opens becomes a real door again (ticks). */
    private static final int PATIENCE = 800;
    private static final int STILL = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    static final String TAG = "therift_gate";
    /** Inset of the free faces: in the wall, they would otherwise coincide with its own. */
    private static final float INSET = 0.0075f;

    private record Leaf(Entity shown, BlockState state, BlockPos pos, int limit) {
    }

    private static final class Rising {
        final List<Leaf> leaves = new ArrayList<>();
        final List<BlockPos> cells;
        final Set<BlockPos> all;
        final Vec3 seenFrom;
        final int bottom, height;
        int age, held;

        Rising(List<BlockPos> cells, Vec3 seenFrom, int bottom, int height) {
            this.cells = cells;
            this.all = new HashSet<>(cells);
            this.seenFrom = seenFrom;
            this.bottom = bottom;
            this.height = height;
        }

        int length() {
            return Math.min(LONGEST, BASE + PER_BLOCK * height);
        }

        double rise(double age) {
            final double u = (age - CREAK) / length();
            return u <= 0 ? 0 : u >= 1 ? height : height * u * u * (3 - 2 * u);
        }
    }

    private static final Map<String, Rising> MOVING = new HashMap<>();

    private ReefGates() {
    }

    static void register() {
        // server stopped midway: the display blocks do not come back
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (event.loadedFromDisk() && event.getEntity().getTags().contains(TAG)) {
                event.setCanceled(true);
            }
        });
    }

    static void clear() {
        MOVING.clear();
    }

    private static String key(ReefSite site, String name) {
        return site.cx() + " " + site.cz() + " " + name;
    }

    static boolean moving(ReefSite site, String name) {
        return MOVING.containsKey(key(site, name));
    }

    /** The slab sinks, the cracked wall collapses, and the drowned grate leaves water in its place: those do not rise. */
    static boolean slides(String name) {
        return !name.equals(ReefDungeon.SLAB) && !name.equals("lesson2") && !name.equals(ReefDungeon.DIVE);
    }

    static boolean held(ReefSite site, String name) {
        final Rising gate = MOVING.get(key(site, name));
        return gate != null && gate.held > 0;
    }

    /** A prepared door starts to rise. */
    static void release(ReefSite site, String name) {
        final Rising gate = MOVING.get(key(site, name));
        if (gate != null) {
            gate.held = 0;
        }
    }

    /** Starts the rise, or prepares it ({@code held}); false if nobody is there to see it. */
    static boolean open(ServerLevel level, ReefSite site, String name, List<BlockPos> cells, boolean held) {
        final BlockPos first = cells.getFirst();
        final Player near = level.getNearestPlayer(first.getX(), first.getY(), first.getZ(), 150, p -> true);
        if (near == null && !held) { // held: a scene shows it, even to a player far away
            return false;
        }
        // the lake doors are looked at from the lake, even through a scene's camera
        final Vec3 from = name.startsWith("wing") || name.equals(ReefDungeon.BOTTOM) || near == null ? Vec3.atCenterOf(site.toWorld(0, 60, 0)) : near.position();
        final int bottom = cells.stream().mapToInt(BlockPos::getY).min().orElseThrow(), top = cells.stream().mapToInt(BlockPos::getY).max().orElseThrow();
        final Rising gate = new Rising(List.copyOf(cells), from, bottom, top - bottom + 1);
        gate.held = held ? 1 : 0;
        for (BlockPos pos : cells) {
            final BlockState state = level.getBlockState(pos);
            int limit = 1;
            while (gate.all.contains(pos.above(limit))) {
                limit++;
            }
            final Entity shown = EntityType.BLOCK_DISPLAY.create(level);
            if (shown != null && !state.isAir()) {
                final Leaf leaf = new Leaf(shown, state, pos, limit);
                dress(level, gate, leaf);
                shown.addTag(TAG);
                level.addFreshEntity(shown);
                gate.leaves.add(leaf);
            }
        }
        cells.forEach(pos -> level.setBlock(pos, Blocks.BARRIER.defaultBlockState(), STILL));
        MOVING.put(key(site, name), gate);
        return true;
    }

    private static void dress(ServerLevel level, Rising gate, Leaf leaf) {
        final BlockPos pos = leaf.pos(), lit = front(level, gate, pos);
        leaf.shown().load(look(leaf.state(), gate.all, pos, level.getBrightness(LightLayer.BLOCK, lit), level.getBrightness(LightLayer.SKY, lit)));
        leaf.shown().moveTo(pos.getX(), pos.getY(), pos.getZ(), 0, 0);
    }

    /** Cell lighting the face that is seen: on the side one looks from, never that of the room behind, often much brighter. */
    private static BlockPos front(ServerLevel level, Rising gate, BlockPos pos) {
        final double dx = gate.seenFrom.x - pos.getX() - 0.5, dz = gate.seenFrom.z - pos.getZ() - 0.5;
        final Direction x = dx > 0 ? Direction.EAST : Direction.WEST, z = dz > 0 ? Direction.SOUTH : Direction.NORTH;
        for (Direction side : Math.abs(dx) > Math.abs(dz) ? List.of(x, z) : List.of(z, x)) {
            BlockPos at = pos.relative(side);
            while (gate.all.contains(at)) {
                at = at.relative(side);
            }
            if (!level.getBlockState(at).isSolidRender(level, at)) {
                return at;
            }
        }
        return pos.relative(x).relative(z);
    }

    private static CompoundTag look(BlockState state, Set<BlockPos> all, BlockPos pos, int block, int sky) {
        final float west = all.contains(pos.west()) ? 0 : INSET, east = all.contains(pos.east()) ? 0 : INSET;
        final float north = all.contains(pos.north()) ? 0 : INSET, south = all.contains(pos.south()) ? 0 : INSET;
        final CompoundTag tag = new CompoundTag(), shape = new CompoundTag(), light = new CompoundTag();
        shape.put("translation", floats(west, 0, north));
        shape.put("scale", floats(1 - west - east, 1, 1 - north - south));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        light.putInt("block", block);
        light.putInt("sky", sky);
        tag.put("block_state", NbtUtils.writeBlockState(state));
        tag.put("transformation", shape);
        tag.put("brightness", light);
        tag.putInt("teleport_duration", 2);
        tag.putFloat("view_range", 4);
        return tag;
    }

    private static ListTag floats(float... values) {
        final ListTag list = new ListTag();
        for (float value : values) {
            list.add(FloatTag.valueOf(value));
        }
        return list;
    }

    static void tick(ServerLevel level) {
        for (Iterator<Rising> it = MOVING.values().iterator(); it.hasNext(); ) {
            final Rising gate = it.next();
            if (step(level, gate)) {
                it.remove();
            }
        }
    }

    /** One more frame; true when the door has gone into the wall. */
    private static boolean step(ServerLevel level, Rising gate) {
        if (gate.held > 0) {
            if (gate.held % 10 == 0 || gate.held == 3 || gate.held == 6) {
                // the lake drops, and the room already shines through the barriers: the door follows what surrounds it
                gate.leaves.forEach(leaf -> dress(level, gate, leaf));
            }
            if (++gate.held > PATIENCE) {
                gate.leaves.forEach(leaf -> leaf.shown().discard());
                return true;
            }
            return false;
        }
        final int age = ++gate.age;
        final double before = gate.rise(age - 1), rise = gate.rise(age);
        // it strains before lifting off
        final double strain = age < CREAK && age % 4 < 2 ? 0.03 : 0;
        for (Iterator<Leaf> it = gate.leaves.iterator(); it.hasNext(); ) {
            final Leaf leaf = it.next();
            if (rise >= leaf.limit()) {
                leaf.shown().discard();
                it.remove();
            } else {
                leaf.shown().setPos(leaf.pos().getX(), leaf.pos().getY() + rise + strain, leaf.pos().getZ());
            }
        }
        for (BlockPos pos : gate.cells) {
            if (rise >= pos.getY() - gate.bottom + 1 && level.isLoaded(pos) && level.getBlockState(pos).is(Blocks.BARRIER)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), STILL);
            }
        }
        final BlockPos middle = gate.cells.get(gate.cells.size() / 2);
        if (age == 1 || age == 8) {
            sound(level, middle, SoundEvents.CHAIN_PLACE, 2.5f, 0.5f);
            dust(level, gate, 0, ParticleContent.RIFT_DUST_PUFF.get());
        } else if (age == CREAK) {
            sound(level, middle, SoundContent.DUNGEON_DOOR_OPEN.get(), 2.5f, 0.9f);
            dust(level, gate, 0, ParticleContent.RIFT_DUST_PUFF.get());
        } else if (age > CREAK && rise < gate.height) {
            if ((int) (before * 1.5) != (int) (rise * 1.5)) {
                sound(level, middle, SoundEvents.GRINDSTONE_USE, 1.6f, 0.5f);
            }
            if (age % 5 == 0) {
                dust(level, gate, rise, age % 10 == 0 ? ParticleTypes.FALLING_WATER : ParticleContent.RIFT_DUST_PUFF.get());
            }
        }
        if (rise < gate.height) {
            return false;
        }
        sound(level, middle, SoundContent.ARENA_LOCK.get(), 1.4f, 0.8f);
        return true;
    }

    /** Under the edge of the door; also sent to whoever watches it from afar, through a scene's camera. */
    private static void dust(ServerLevel level, Rising gate, double rise, ParticleOptions kind) {
        for (BlockPos pos : gate.cells) {
            if (pos.getY() != gate.bottom || level.random.nextInt(3) == 0) {
                continue;
            }
            final Vec3 at = Vec3.atBottomCenterOf(pos).add(0, rise + 0.05, 0);
            for (ServerPlayer player : level.players()) {
                level.sendParticles(player, kind, true, at.x, at.y, at.z, 2, 0.3, 0.02, 0.3, 0.02);
            }
        }
    }

    private static void sound(ServerLevel level, BlockPos at, SoundEvent what, float volume, float pitch) {
        level.playSound(null, at, what, SoundSource.BLOCKS, volume, pitch);
    }

    /** The door must close again, or the dungeon is rebuilt: nothing rises any more. */
    static void stop(ReefSite site, String name) {
        final Rising gate = MOVING.remove(key(site, name));
        if (gate != null) {
            gate.leaves.forEach(leaf -> leaf.shown().discard());
        }
    }
}

package fr.luc.therift.dimension.reef;

import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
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
 * Ouverture d'une porte des recifs (demande de Luc, 29 decembre 2026 : elle disparaissait d'un coup) : elle grince, se decolle du sol puis monte dans
 * le mur. Ce qu'on voit monter est fait de blocs affiches ; a leur place, des barrieres ferment le passage et s'effacent par le bas. Une barriere ne
 * cache rien : le client dessine ainsi le couloir avant que la porte ne le decouvre.
 */
final class ReefGates {
    /** Grincement avant la montee, puis montee : {@code BASE} ticks plus {@code PER_BLOCK} par bloc de haut, {@code LONGEST} au plus. */
    private static final int CREAK = 14, BASE = 14, PER_BLOCK = 5, LONGEST = 64;
    /** Une porte preparee que rien n'ouvre redevient une vraie porte (ticks). */
    private static final int PATIENCE = 800;
    private static final int STILL = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final String TAG = "therift_gate";
    /** Retrait des faces libres : dans le mur, elles seraient sinon confondues avec les siennes. */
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
        // serveur arrete au milieu : les blocs affiches ne reviennent pas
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

    /** La dalle s'enfonce, le mur fissure s'ecroule, et la grille noyee laisse de l'eau a sa place : eux ne montent pas. */
    static boolean slides(String name) {
        return !name.equals(ReefDungeon.SLAB) && !name.equals("lesson2") && !name.equals(ReefDungeon.DIVE);
    }

    static boolean held(ReefSite site, String name) {
        final Rising gate = MOVING.get(key(site, name));
        return gate != null && gate.held > 0;
    }

    /** Une porte preparee se met a monter. */
    static void release(ReefSite site, String name) {
        final Rising gate = MOVING.get(key(site, name));
        if (gate != null) {
            gate.held = 0;
        }
    }

    /** Lance la montee, ou la prepare ({@code held}) ; faux si personne n'est la pour la voir. */
    static boolean open(ServerLevel level, ReefSite site, String name, List<BlockPos> cells, boolean held) {
        final BlockPos first = cells.getFirst();
        final Player near = level.getNearestPlayer(first.getX(), first.getY(), first.getZ(), 150, p -> true);
        if (near == null) {
            return false;
        }
        // les portes du lac se regardent depuis le lac, meme par la camera d'une scene
        final Vec3 from = name.startsWith("wing") || name.equals(ReefDungeon.BOTTOM) ? Vec3.atCenterOf(site.toWorld(0, 60, 0)) : near.position();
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

    /** Case qui eclaire la face que l'on voit : du cote d'ou l'on regarde, jamais celle de la salle derriere, souvent bien plus claire. */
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

    /** Une image de plus ; vrai quand la porte est rentree dans le mur. */
    private static boolean step(ServerLevel level, Rising gate) {
        if (gate.held > 0) {
            if (gate.held % 10 == 0 || gate.held == 3 || gate.held == 6) {
                // le lac baisse, et la salle eclaire deja a travers les barrieres : la porte suit ce qui l'entoure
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
        // elle force avant de se decoller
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

    /** Sous le bord de la porte ; envoye aussi a qui la regarde de loin, par la camera d'une scene. */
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

    /** La porte doit se refermer, ou le donjon est refait : plus rien ne monte. */
    static void stop(ReefSite site, String name) {
        final Rising gate = MOVING.remove(key(site, name));
        if (gate != null) {
            gate.leaves.forEach(leaf -> leaf.shown().discard());
        }
    }
}

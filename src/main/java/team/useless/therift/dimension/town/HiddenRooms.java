package team.useless.therift.dimension.town;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.dungeon.CryptArena;
import team.useless.therift.dimension.dungeon.DungeonData;
import team.useless.therift.dimension.dungeon.DungeonSite;
import team.useless.therift.dimension.reef.ReefData;
import team.useless.therift.dimension.reef.ReefDungeon;
import team.useless.therift.dimension.reef.ReefSite;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/**
 * The cells hidden behind the awakened bosses (the team, 1 January 2027). Nothing of them exists until someone studies the right wall through the captain's spyglass:
 * the wall dissolves and the room is built there and then, so worlds explored long ago have them too. At the back, a cabin torn from the Albatros, behind bars that
 * sink when a living player comes in. A new dungeon is one more line in {@link #vault}.
 */
public final class HiddenRooms {
    /** What the vault of a dungeon is made of. */
    private record Style(String[] wall, String floor, String edge, String pillar, String lamp, String bars, String rubble) {
    }

    /**
     * @param cell  across, up (0 is the floor block) and deep (0 is the face of the wall) to the world
     * @param turn  the same change for a block drawn with the depth towards the south and "across" towards the east
     */
    private record Vault(String who, Style style, Function<BlockPos, BlockPos> cell, UnaryOperator<BlockState> turn, boolean beaten) {
        BlockPos at(int across, int up, int deep) {
            return cell.apply(new BlockPos(across, up, deep));
        }
    }

    private static final class Opening {
        final Vault vault;
        int age;

        Opening(Vault vault) {
            this.vault = vault;
        }
    }

    private static final Style FOREST = new Style(new String[]{"forest_dungeon_bricks", "forest_dungeon_bricks", "rooted_forest_dungeon_bricks", "cracked_forest_dungeon_bricks"},
            "forest_dungeon_tiles", "smooth_forest_dungeon_stone", "forest_dungeon_pillar", "forest_dungeon_lamp", "forest_workshop_grate", "cracked_forest_dungeon_bricks");
    private static final Style REEF = new Style(new String[]{"reef_dungeon_bricks", "reef_dungeon_bricks", "mossy_reef_dungeon_bricks", "cracked_reef_dungeon_bricks"},
            "reef_dungeon_tiles", "smooth_reef_dungeon_stone", "reef_dungeon_pillar", "reef_dungeon_lamp", "reef_grille", "mossy_reef_dungeon_bricks");

    /** Depth of the wall, then of the room; half width and height inside. */
    private static final int WALL = 5, BACK = 16, HALF = 5, HIGH = 6, BARS = 10;
    private static final int STEADY = 30, DISSOLVE = 3, SINK = 4;
    private static final double AIM = Math.cos(Math.toRadians(8)), NEAR = 40;
    private static final BlockPos STAND = new BlockPos(0, 1, 13), EXIT = new BlockPos(3, 1, 7);
    private static final List<TagKey<Block>> NATURAL = List.of(tag("carver_replaceable"), tag("terrain"), tag("biome_soil"), tag("biome_blocks"), tag("crystals_and_ores"), tag("dungeon"), tag("workshop"), tag("flora"));

    private static final Map<UUID, int[]> GAZE = new HashMap<>();
    private static final List<Opening> OPENINGS = new ArrayList<>();
    private static final Map<String, Integer> SINKING = new HashMap<>();
    private static final Map<String, BlockState> STATES = new HashMap<>();

    private HiddenRooms() {
    }

    private static TagKey<Block> tag(String name) {
        return TagKey.create(Registries.BLOCK, TheRift.id(name));
    }

    // ------------------------------------------------------------------ where

    @Nullable
    private static Vault vault(ServerLevel level, BlockPos pos) {
        final DungeonSite forest = DungeonSite.at(pos.getX(), pos.getZ());
        if (forest != null) {
            return of(level, forest);
        }
        final ReefSite reef = ReefSite.at(pos.getX(), pos.getZ());
        return reef == null ? null : of(level, reef);
    }

    private static Vault of(ServerLevel level, DungeonSite site) {
        // east of the workshop, under the gear: across runs towards the north
        return new Vault("reed", FOREST, p -> site.toWorld(CryptArena.X + CryptArena.RADIUS + p.getZ(), CryptArena.FLOOR + p.getY(), CryptArena.Z - p.getX()),
                s -> site.orient(s.rotate(Rotation.COUNTERCLOCKWISE_90)), DungeonData.get(level).of(site).rematch || DungeonData.get(level).of(site).renewal.deepOnce);
    }

    private static Vault of(ServerLevel level, ReefSite site) {
        // south of the cistern, across from its door
        return new Vault("ferren", REEF, p -> site.toWorld(p.getX(), ReefDungeon.CY + p.getY(), ReefDungeon.CR + 1 + p.getZ()),
                s -> s.rotate(site.rotation()), ReefData.get(level).of(site).deepDefeated || ReefData.get(level).of(site).renewal.deepOnce);
    }

    /** For the compass: the hidden wall of this dungeon once its boss is beaten, {@code null} before. */
    @Nullable
    public static BlockPos door(ServerLevel level, DungeonSite site) {
        final Vault vault = of(level, site);
        return vault.beaten ? vault.at(0, 1, -2) : null;
    }

    @Nullable
    public static BlockPos door(ServerLevel level, ReefSite site) {
        final Vault vault = of(level, site);
        return vault.beaten ? vault.at(0, 1, -2) : null;
    }

    // ------------------------------------------------------------------ the spyglass

    /** Every tick a player looks through the captain's spyglass. */
    static void look(ServerPlayer player) {
        final ServerLevel level = player.serverLevel();
        if (!RiftWorld.isRift(level) || player.isSpectator()) {
            return;
        }
        final Vault vault = vault(level, player.blockPosition());
        if (vault == null || !vault.beaten || !Captives.isQuestOn(level) || Captives.isFree(level, vault.who) || isOpen(level, vault)) {
            return;
        }
        final Vec3 door = Vec3.atCenterOf(vault.at(0, 2, 0)), eye = player.getEyePosition(), way = door.subtract(eye);
        final Vec3 into = Vec3.atLowerCornerOf(vault.at(0, 2, 1).subtract(vault.at(0, 2, 0)));
        if (way.length() > NEAR * 2.2 || way.dot(into) < 0) {
            return;
        }
        final BlockHitResult hit = level.clip(new ClipContext(eye, door, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getLocation().distanceTo(door) > 1.8) {
            return;
        }
        final int age = player.getTicksUsingItem();
        if (age % 3 == 0) {
            final Vec3 face = door.subtract(into.scale(0.7)), across = Vec3.atLowerCornerOf(vault.at(1, 2, 0).subtract(vault.at(0, 2, 0)));
            // forced: seen from the far side of the hall
            level.sendParticles(player, ParticleTypes.PORTAL, true, face.x, face.y, face.z, 8, Math.abs(across.x) * 0.9, 0.9, Math.abs(across.z) * 0.9, 0.2);
            level.sendParticles(player, ParticleTypes.WITCH, true, face.x, face.y, face.z, 3, Math.abs(across.x) * 0.8, 0.8, Math.abs(across.z) * 0.8, 0);
        }
        final int[] gaze = GAZE.computeIfAbsent(player.getUUID(), id -> new int[2]);
        final boolean steady = way.normalize().dot(player.getLookAngle()) > AIM;
        gaze[0] = steady && player.tickCount - gaze[1] < 4 ? gaze[0] + 1 : steady ? 1 : 0;
        gaze[1] = player.tickCount;
        if (gaze[0] >= STEADY && OPENINGS.stream().noneMatch(o -> o.vault.at(0, 0, 0).equals(vault.at(0, 0, 0)))) {
            GAZE.remove(player.getUUID());
            if (reveal(level, vault)) {
                TheRift.LOGGER.info("Hidden room of {} revealed by {} at {}", vault.who, player.getGameProfile().getName(), vault.at(0, 1, 0).toShortString());
            }
        }
    }

    /** The way in, once dissolved, is the only trace a world keeps. */
    private static boolean isOpen(ServerLevel level, Vault vault) {
        final BlockPos first = vault.at(0, 2, 0), last = vault.at(0, 2, WALL - 1);
        return RiftWorld.here(level, first) && RiftWorld.here(level, last) && level.getBlockState(first).getCollisionShape(level, first).isEmpty()
                && level.getBlockState(last).getCollisionShape(level, last).isEmpty();
    }

    // ------------------------------------------------------------------ building

    private static BlockState b(String id) {
        return STATES.computeIfAbsent(id, key -> {
            try {
                return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), key.contains(":") ? key : TheRift.MOD_ID + ":" + key, false).blockState();
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                TheRift.LOGGER.error("Hidden room: unknown block {}", key, e);
                return Blocks.AIR.defaultBlockState();
            }
        });
    }

    /** Only the rock and the walls of the dungeon: whatever a player put there stays. */
    private static void put(ServerLevel level, Vault vault, int across, int up, int deep, BlockState state) {
        final BlockPos pos = vault.at(across, up, deep);
        final BlockState old = level.getBlockState(pos);
        if (old.isAir() || !old.getFluidState().isEmpty() || NATURAL.stream().anyMatch(old::is)) {
            level.setBlock(pos, vault.turn.apply(state), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static boolean reveal(ServerLevel level, Vault vault) {
        for (int deep = -1; deep <= BACK + 1; deep += 8) {
            for (int across = -HALF - 1; across <= HALF + 1; across += HALF + 1) {
                final BlockPos pos = vault.at(across, 0, deep);
                if (!RiftWorld.settled(level, pos.getX() >> 4, pos.getZ() >> 4)) {
                    return false;
                }
            }
        }
        final Style s = vault.style;
        for (int d = WALL; d <= BACK; d++) {
            for (int a = -HALF - 1; a <= HALF + 1; a++) {
                for (int y = -1; y <= HIGH + 1; y++) {
                    put(level, vault, a, y, d, room(s, a, y, d));
                }
            }
        }
        for (int d = 1; d < WALL; d++) {
            for (int a = -2; a <= 2; a++) {
                for (int y = 0; y <= 4; y++) {
                    final boolean in = Math.abs(a) <= 1 && y >= 1 && y <= 3;
                    // the last layer before the room and the wall itself go with the dissolving
                    if (!in) {
                        put(level, vault, a, y, d, y == 0 ? b(s.floor) : Math.abs(a) == 2 && y < 4 ? b(s.pillar) : b(s.edge));
                    }
                }
            }
        }
        OPENINGS.add(new Opening(vault));
        final BlockPos door = vault.at(0, 2, 0);
        level.playSound(null, door, SoundContent.ARENA_UNLOCK.get(), SoundSource.BLOCKS, 2.5f, 0.6f);
        level.playSound(null, door, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2.5f, 0.6f);
        return true;
    }

    /** The room, block by block: the vault of the dungeon in front, the torn cabin behind the bars. */
    private static BlockState room(Style s, int a, int y, int d) {
        final BlockState air = Blocks.AIR.defaultBlockState();
        final int side = Math.abs(a), mix = Math.floorMod(a * 7 + y * 13 + d * 5 + a * d, 11);
        final boolean shell = side > HALF || y > HIGH || y < 1 || d == WALL || d == BACK;
        final boolean cabin = d > BARS;
        if (y == -1) {
            return b(s.edge);
        }
        if (d == WALL && side <= 1 && y >= 1 && y <= 3) {
            return air;
        }
        if (d == BARS && !shell) {
            return side == HALF || side == 2 ? b(s.pillar) : y <= 4 ? b(s.bars) : y == 5 ? b(s.edge) : wall(s, mix);
        }
        if (y == 0) {
            return cabin ? b(mix % 4 == 0 ? "mist_planks" : "dusk_planks") : side == 0 || d == BARS ? b(s.edge) : b(s.floor);
        }
        if (shell) {
            if (cabin && y <= 4 && (side > HALF || d == BACK)) {
                // hull of the Albatros, torn towards the bars
                if (d == BARS + 1 && y > 2 - a % 2) {
                    return b(s.rubble);
                }
                return y == 1 || side > HALF && d == BACK || y == 4 && d > BARS + 2 ? b("brass_hull_plating") : d == BACK && side % 4 == 2 && y == 3 ? b("violet_airship_canvas") : b("dusk_planks");
            }
            if (!cabin && y == 3 && side > HALF && d % 2 == 1) {
                return b(s.lamp);
            }
            return !cabin && y > HIGH && side <= 1 && d == 8 ? b(s.lamp) : side > HALF && d % 4 == 1 && y <= HIGH ? b(s.pillar) : wall(s, mix);
        }
        if (cabin) {
            if (y == 5) {
                return d < BARS + 2 + Math.floorMod(a, 2) ? air : b(Math.floorMod(a, 4) < 2 ? "violet_airship_canvas" : "airship_canvas");
            }
            if (y == 6) {
                return wall(s, mix);
            }
            return furniture(a, y, d);
        }
        if (y == 1 && side == HALF && (d == 6 || d == 9)) {
            return b(s.rubble);
        }
        return air;
    }

    private static BlockState wall(Style s, int mix) {
        return b(s.wall[mix % s.wall.length]);
    }

    private static BlockState furniture(int a, int y, int d) {
        final String key = a + " " + y + " " + d;
        return switch (key) {
            case "-4 1 15" -> b("castaway_bunk[facing=south,part=head]");
            case "-4 1 14" -> b("castaway_bunk[facing=south,part=foot]");
            case "4 1 15" -> b("castaway_table[south=false,west=true]");
            case "3 1 15" -> b("castaway_table[south=false,east=true]");
            case "4 2 15" -> b("rift_lantern");
            case "3 1 14" -> b("castaway_stool");
            case "5 1 12", "5 2 12", "-5 1 11" -> b("castaway_crate");
            case "5 1 13", "-5 1 12" -> b("castaway_barrel");
            case "-3 1 11" -> b("rope_coil");
            case "0 4 13" -> b("rift_lantern[hanging=true]");
            case "-1 1 14" -> b("canvas_rug_violet[east=true]");
            case "0 1 14" -> b("canvas_rug_violet[east=true,west=true]");
            case "1 1 14" -> b("canvas_rug_violet[west=true]");
            default -> Blocks.AIR.defaultBlockState();
        };
    }

    // ------------------------------------------------------------------ afterwards

    static void tick(ServerLevel level) {
        OPENINGS.removeIf(opening -> dissolve(level, opening));
        if (level.getGameTime() % SINK == 2) {
            SINKING.entrySet().removeIf(e -> {
                final Vault vault = level.players().stream().map(p -> vault(level, p.blockPosition())).filter(v -> v != null && v.who.equals(e.getKey())).findFirst().orElse(null);
                return vault == null || sink(level, vault, e.setValue(e.getValue() + 1));
            });
        }
        if (level.getGameTime() % 20 != 7 || !Captives.isQuestOn(level)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            final Vault vault = vault(level, player.blockPosition());
            if (vault == null || Captives.isFree(level, vault.who) || player.distanceToSqr(Vec3.atCenterOf(vault.at(0, 2, 0))) > NEAR * NEAR || !isOpen(level, vault)
                    || OPENINGS.stream().anyMatch(o -> o.vault.who.equals(vault.who))) {
                continue;
            }
            final BlockPos stand = vault.at(STAND.getX(), STAND.getY(), STAND.getZ()), front = vault.at(STAND.getX(), STAND.getY(), STAND.getZ() - 1);
            final BlockPos step = front.subtract(stand);
            final Direction facing = Direction.getNearest(step.getX(), step.getY(), step.getZ());
            if (!SINKING.containsKey(vault.who)) {
                // down since an earlier release, if the town has been reset
                for (int i = 0; i < 12; i++) {
                    final BlockPos bar = vault.at(i % 3 - 1, 1 + i / 3, BARS);
                    if (level.getBlockState(bar).isAir()) {
                        put(level, vault, i % 3 - 1, 1 + i / 3, BARS, b(vault.style.bars));
                    }
                }
            }
            Captives.hold(level, vault.who, stand, facing);
            if (player.isAlive() && !player.isSpectator() && inside(vault, player) && !SINKING.containsKey(vault.who)) {
                SINKING.put(vault.who, 0);
                Captives.release(level, vault.who, stand, facing, Vec3.atBottomCenterOf(vault.at(EXIT.getX(), EXIT.getY(), EXIT.getZ())));
            }
        }
    }

    private static boolean inside(Vault vault, ServerPlayer player) {
        final Vec3 from = Vec3.atBottomCenterOf(vault.at(0, 1, 0)), at = player.position().subtract(from);
        final Vec3 deep = Vec3.atLowerCornerOf(vault.at(0, 1, 1).subtract(vault.at(0, 1, 0))), across = Vec3.atLowerCornerOf(vault.at(1, 1, 0).subtract(vault.at(0, 1, 0)));
        return at.dot(deep) > BARS - 4 && at.dot(deep) < BACK && Math.abs(at.dot(across)) < HALF + 1 && at.y > -1.5 && at.y < HIGH;
    }

    /** From the ground up, one row at a time. */
    private static boolean dissolve(ServerLevel level, Opening opening) {
        if (opening.age++ % DISSOLVE != 0) {
            return false;
        }
        final int row = opening.age / DISSOLVE;
        final Vault vault = opening.vault;
        for (int d = 0; d < WALL; d++) {
            final int y = 1 + row - d;
            if (y < 1 || y > 3) {
                continue;
            }
            for (int a = -1; a <= 1; a++) {
                final BlockPos pos = vault.at(a, y, d);
                if (!level.getBlockState(pos).isAir()) {
                    if (d == 0) {
                        level.levelEvent(2001, pos, Block.getId(level.getBlockState(pos)));
                    }
                    put(level, vault, a, y, d, Blocks.AIR.defaultBlockState());
                }
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.03);
            }
        }
        // the frame on the face of the wall shows where it was
        if (row == 7) {
            for (int a = -2; a <= 2; a++) {
                for (int y = 1; y <= 4; y++) {
                    if (Math.abs(a) == 2 || y == 4) {
                        put(level, vault, a, y, 1, y == 4 ? b(vault.style.edge) : b(vault.style.pillar));
                    }
                }
            }
        }
        return row > 8;
    }

    /** The bars go down into the floor. */
    private static boolean sink(ServerLevel level, Vault vault, int step) {
        final int y = 4 - step;
        if (y < 1) {
            return true;
        }
        final BlockState bars = b(vault.style.bars);
        for (int a = -1; a <= 1; a++) {
            final BlockPos pos = vault.at(a, y, BARS);
            if (level.getBlockState(pos).is(bars.getBlock())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        final BlockPos at = vault.at(0, y, BARS);
        level.playSound(null, at, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1.2f, 0.7f);
        level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 8, 0.8, 0.1, 0.8, 0.02);
        return false;
    }

    static void clear() {
        GAZE.clear();
        OPENINGS.clear();
        SINKING.clear();
    }
}

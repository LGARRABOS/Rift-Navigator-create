package team.useless.therift.dimension.invasion;

import com.mojang.serialization.Codec;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.BiomeContent;
import team.useless.therift.dimension.content.InvasionContent;
import team.useless.therift.dimension.content.ReefContent;
import team.useless.therift.dimension.content.WoodContent;
import team.useless.therift.dimension.entity.MossCrab;
import team.useless.therift.dimension.entity.ReefCreatures;
import team.useless.therift.dimension.entity.RiftCreatures;
import team.useless.therift.dimension.rift.BiomeGaze;
import team.useless.therift.dimension.world.GiantIslands;
import team.useless.therift.dimension.content.ParticleContent;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Who attacks the village, wave by wave. The captive biomes want to expand: they take a quarter and make their decor grow there. The crystals are
 * those of the Queen, who is not captive: she takes nothing, she has the players hunted (the team's choice, 29 December 2026).
 */
public enum Attacker implements StringRepresentable {
    REEF(0xFFB45A, 0), FOREST(0xB48CFF, 1), CRYSTAL(0xFF6AD5, 3);

    public static final Codec<Attacker> CODEC = StringRepresentable.fromEnum(Attacker::values);

    /** A monster and the way it arrives: through the rift, or already near the goal because it does not walk. */
    record Unit(Supplier<? extends EntityType<? extends Mob>> type, boolean walks) {
    }

    private static final Unit CRAB = new Unit(ReefCreatures.MOSS_CRAB, true), JAR = new Unit(ReefCreatures.SPITTING_JAR, false),
            SENTINEL = new Unit(RiftCreatures.PETRIFIED_SENTINEL, true), LARVA = new Unit(RiftCreatures.BARK_LARVA, true),
            BRAMBLE = new Unit(RiftCreatures.CRYSTAL_BRAMBLE, false), SWARM = new Unit(RiftCreatures.SHARD_SWARM, true),
            STRIDER = new Unit(RiftCreatures.PRISMATIC_STRIDER, true), SHOOTER = new Unit(RiftCreatures.CRYSTAL_SHOOTER, true);

    static final int WAVES = 3;

    /** Its colour, seen from afar and on the maps. */
    public final int color;
    /** Last dungeon beaten ({@link Defenders#progress}) for which its waves are tuned: beyond it, they are reinforced. */
    private final int suited;

    Attacker(int color, int suited) {
        this.color = color;
        this.suited = suited;
    }

    /** Noise of its breach, and what escapes from it. */
    SoundEvent voice() {
        return switch (this) {
            case REEF -> SoundEvents.CORAL_BLOCK_BREAK;
            case FOREST -> SoundEvents.ROOTED_DIRT_BREAK;
            case CRYSTAL -> SoundEvents.AMETHYST_CLUSTER_BREAK;
        };
    }

    public SimpleParticleType spark() {
        return switch (this) {
            case REEF -> ParticleContent.SAP_GLOW_BLUE.get();
            case FOREST -> ParticleContent.SAP_GLOW.get();
            case CRYSTAL -> ParticleContent.CRYSTAL_SHARD.get();
        };
    }

    /** Its monsters seek the players, not a quarter: no graft, no captured quarter. */
    boolean hunts() {
        return this == CRYSTAL;
    }

    /** Dungeons beaten beyond those expected against it. */
    int excess(int progress) {
        return Math.max(0, progress - suited);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Who attacks when these players defend: the first biome whose boss one of them has not beaten. All beaten: peace. */
    @Nullable
    static Attacker against(List<ServerPlayer> defenders) {
        if (defenders.isEmpty()) {
            return null;
        }
        if (defenders.stream().anyMatch(p -> !BiomeGaze.hasKey(p, GiantIslands.Kind.FOREST))) {
            return REEF;
        }
        if (defenders.stream().anyMatch(p -> !BiomeGaze.hasKey(p, GiantIslands.Kind.CRYSTAL))) {
            return FOREST;
        }
        // the key to the abyss will come from the beaten Queen
        return defenders.stream().anyMatch(p -> !BiomeGaze.hasKey(p, GiantIslands.Kind.ABYSS)) ? CRYSTAL : null;
    }

    /**
     * The end-game quest (the team, January 1st, 2027): every boss is beaten, the Creature itself sends its collection to take back those who were freed. The three
     * of them in turn.
     */
    static Attacker sent(net.minecraft.util.RandomSource random) {
        return values()[random.nextInt(values().length)];
    }

    /** For a single defender; the first walker of each wave carries the graft. */
    List<Unit> wave(int number) {
        return switch (this) {
            case REEF -> switch (number) {
                case 0 -> List.of(CRAB, CRAB, JAR);
                case 1 -> List.of(CRAB, CRAB, CRAB, JAR);
                default -> List.of(CRAB, CRAB, CRAB, JAR, JAR);
            };
            case FOREST -> switch (number) {
                case 0 -> List.of(SENTINEL, LARVA, LARVA, LARVA, LARVA);
                case 1 -> List.of(SENTINEL, LARVA, LARVA, LARVA, BRAMBLE, LARVA);
                default -> List.of(SENTINEL, LARVA, LARVA, BRAMBLE, SENTINEL, LARVA, LARVA, LARVA);
            };
            case CRYSTAL -> switch (number) {
                case 0 -> List.of(SWARM, SWARM, STRIDER, SWARM);
                case 1 -> List.of(STRIDER, SWARM, SWARM, SHOOTER, SWARM);
                default -> List.of(STRIDER, SWARM, SHOOTER, SWARM, STRIDER, SWARM, SHOOTER);
            };
        };
    }

    List<Unit> guards() {
        return this == REEF ? List.of(CRAB, CRAB, CRAB, JAR) : List.of(SENTINEL, LARVA, LARVA, BRAMBLE);
    }

    /** Monster born from the graft of a captured quarter: always a walker. */
    Unit reinforcement(int number) {
        return this == REEF ? CRAB : number % 4 == 3 ? SENTINEL : LARVA;
    }

    /** It does not move: it cannot flee. */
    boolean rooted(Mob mob) {
        return mob.getType() == JAR.type.get() || mob.getType() == BRAMBLE.type.get();
    }

    /** Chief of a captured quarter, who protects the graft: larger, twice as sturdy, and outlined so that it is seen from afar. */
    void lead(Mob first) {
        if (first instanceof MossCrab crab) {
            crab.elder();
        } else if (first.getAttribute(Attributes.SCALE) != null) {
            first.getAttribute(Attributes.SCALE).setBaseValue(1.3);
        }
        first.getAttribute(Attributes.MAX_HEALTH).setBaseValue(first.getAttribute(Attributes.MAX_HEALTH).getBaseValue() * 3);
        first.setHealth(first.getMaxHealth());
        first.setGlowingTag(true);
    }

    ResourceKey<LootTable> reward(boolean freed) {
        return ResourceKey.create(Registries.LOOT_TABLE, TheRift.id("invasion/" + getSerializedName() + (freed ? "_freed" : "_repelled")));
    }

    // ------------------------------------------------------------------ scenery

    private static Set<Block> growths;

    private static BlockState pick(RandomSource random, Block... blocks) {
        return blocks[random.nextInt(blocks.length)].defaultBlockState();
    }

    /** Ground; {@code patch} from -1 to 1, continuous: one material per patch, not a random mix. */
    BlockState ground(RandomSource random, double patch) {
        if (this == REEF) {
            return (patch > 0.6 ? ReefContent.ROSE_CORAL_BLOCK : patch < -0.65 ? BiomeContent.RIFT_MOSS_BLOCK : BiomeContent.GOLDEN_MOSS_BLOCK).get().defaultBlockState();
        }
        return (patch > 0.5 ? BiomeContent.COBBLED_RIFT_SLATE : BiomeContent.RIFT_ASH).get().defaultBlockState();
    }

    BlockState wall(RandomSource random, double patch) {
        if (this == REEF) {
            return (Math.abs(patch) < 0.12 ? ReefContent.AMBER_CORAL_BLOCK : patch < -0.75 ? ReefContent.TURQUOISE_CORAL_BLOCK : ReefContent.ROSE_CORAL_BLOCK).get().defaultBlockState();
        }
        return Math.abs(patch) < 0.08 ? BiomeContent.BONE_LOG.get().defaultBlockState() : patch < -0.5 ? BiomeContent.COBBLED_RIFT_SLATE.get().defaultBlockState()
                : WoodContent.PETRIFIED.wood.get().defaultBlockState();
    }

    BlockState plant(RandomSource random) {
        return this == REEF ? pick(random, ReefContent.ROSE_CORAL.get(), ReefContent.AMBER_CORAL.get(), ReefContent.TURQUOISE_CORAL.get(), ReefContent.SEA_ANEMONE.get(),
                ReefContent.TUBE_SPONGE.get(), BiomeContent.GOLDEN_GRASS.get(), BiomeContent.GOLDEN_GRASS.get()) : pick(random, BiomeContent.RIFT_ASH_LAYER.get(),
                BiomeContent.RIFT_ASH_LAYER.get(), BiomeContent.RIFT_ASH_LAYER.get(), BiomeContent.ASH_MUSHROOM.get(), BiomeContent.DEAD_RIFT_BUSH.get());
    }

    /** This block comes from an occupation: to be replaced when the quarter is given back. */
    static boolean isGrowth(BlockState state) {
        if (growths == null) {
            growths = Set.of(BiomeContent.GOLDEN_MOSS_BLOCK.get(), BiomeContent.RIFT_MOSS_BLOCK.get(), BiomeContent.RIFT_ASH.get(), BiomeContent.MOSSY_RIFTSTONE.get(),
                    ReefContent.ROSE_CORAL_BLOCK.get(), ReefContent.TURQUOISE_CORAL_BLOCK.get(), WoodContent.PETRIFIED.wood.get(), ReefContent.ROSE_CORAL.get(),
                    ReefContent.AMBER_CORAL.get(), ReefContent.TURQUOISE_CORAL.get(), BiomeContent.GOLDEN_GRASS.get(), BiomeContent.RIFT_MOSS_CARPET.get(),
                    ReefContent.AMBER_CORAL_BLOCK.get(), ReefContent.SEA_ANEMONE.get(), ReefContent.TUBE_SPONGE.get(), BiomeContent.BONE_LOG.get(),
                    BiomeContent.COBBLED_RIFT_SLATE.get(), InvasionContent.BULB.get(),
                    BiomeContent.RIFT_ASH_LAYER.get(), BiomeContent.ASH_MUSHROOM.get(), BiomeContent.DEAD_RIFT_BUSH.get());
        }
        return growths.contains(state.getBlock());
    }
}

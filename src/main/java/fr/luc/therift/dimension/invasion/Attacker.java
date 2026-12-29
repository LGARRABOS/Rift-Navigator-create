package fr.luc.therift.dimension.invasion;

import com.mojang.serialization.Codec;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.BiomeContent;
import fr.luc.therift.dimension.content.InvasionContent;
import fr.luc.therift.dimension.content.ReefContent;
import fr.luc.therift.dimension.content.WoodContent;
import fr.luc.therift.dimension.entity.MossCrab;
import fr.luc.therift.dimension.entity.ReefCreatures;
import fr.luc.therift.dimension.entity.RiftCreatures;
import fr.luc.therift.dimension.rift.BiomeGaze;
import fr.luc.therift.dimension.world.GiantIslands;
import fr.luc.therift.dimension.content.ParticleContent;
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
 * Qui attaque le village, vague par vague. Les biomes captifs veulent s'etendre : ils prennent un quartier et y font pousser leur decor. Les cristaux
 * sont ceux de la Reine, qui n'est pas captive : elle ne prend rien, elle fait chasser les joueurs (choix de Luc, 29 decembre 2026).
 */
public enum Attacker implements StringRepresentable {
    REEF(0xFFB45A, 0), FOREST(0xB48CFF, 1), CRYSTAL(0xFF6AD5, 3);

    public static final Codec<Attacker> CODEC = StringRepresentable.fromEnum(Attacker::values);

    /** Un monstre et la facon dont il arrive : par la faille, ou deja pres du but parce qu'il ne marche pas. */
    record Unit(Supplier<? extends EntityType<? extends Mob>> type, boolean walks) {
    }

    private static final Unit CRAB = new Unit(ReefCreatures.MOSS_CRAB, true), JAR = new Unit(ReefCreatures.SPITTING_JAR, false),
            SENTINEL = new Unit(RiftCreatures.PETRIFIED_SENTINEL, true), LARVA = new Unit(RiftCreatures.BARK_LARVA, true),
            BRAMBLE = new Unit(RiftCreatures.CRYSTAL_BRAMBLE, false), SWARM = new Unit(RiftCreatures.SHARD_SWARM, true),
            STRIDER = new Unit(RiftCreatures.PRISMATIC_STRIDER, true), SHOOTER = new Unit(RiftCreatures.CRYSTAL_SHOOTER, true);

    static final int WAVES = 3;

    /** Sa couleur, vue de loin et sur les cartes. */
    public final int color;
    /** Dernier donjon battu ({@link Defenders#progress}) pour lequel ses vagues sont reglees : au-dela, elles sont renforcees. */
    private final int suited;

    Attacker(int color, int suited) {
        this.color = color;
        this.suited = suited;
    }

    /** Bruit de sa breche, et ce qui s'en echappe. */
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

    /** Ses monstres cherchent les joueurs, et non un quartier : ni greffe, ni quartier pris. */
    boolean hunts() {
        return this == CRYSTAL;
    }

    /** Donjons battus en plus de ceux attendus face a lui. */
    int excess(int progress) {
        return Math.max(0, progress - suited);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Qui attaque quand ces joueurs defendent : le premier biome dont l'un d'eux n'a pas battu le boss. Tous battus : la paix. */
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
        // la cle de l'abime viendra de la Reine battue
        return defenders.stream().anyMatch(p -> !BiomeGaze.hasKey(p, GiantIslands.Kind.ABYSS)) ? CRYSTAL : null;
    }

    /** Pour un seul defenseur ; le premier marcheur de chaque vague porte la greffe. */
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

    /** Monstre que fait naitre la greffe d'un quartier pris : toujours un marcheur. */
    Unit reinforcement(int number) {
        return this == REEF ? CRAB : number % 4 == 3 ? SENTINEL : LARVA;
    }

    /** Il ne se deplace pas : il ne peut pas fuir. */
    boolean rooted(Mob mob) {
        return mob.getType() == JAR.type.get() || mob.getType() == BRAMBLE.type.get();
    }

    /** Chef d'un quartier pris, qui protege la greffe : plus grand, deux fois plus solide, et entoure d'un trait que l'on voit de loin. */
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

    // ------------------------------------------------------------------ decor

    private static Set<Block> growths;

    private static BlockState pick(RandomSource random, Block... blocks) {
        return blocks[random.nextInt(blocks.length)].defaultBlockState();
    }

    /** Sol ; {@code patch} de -1 a 1, continu : une matiere par tache, et non un melange au hasard. */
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

    /** Ce bloc vient d'une occupation : a remplacer quand le quartier est rendu. */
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

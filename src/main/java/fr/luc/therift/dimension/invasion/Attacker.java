package fr.luc.therift.dimension.invasion;

import com.mojang.serialization.Codec;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.BiomeContent;
import fr.luc.therift.dimension.content.ReefContent;
import fr.luc.therift.dimension.content.WoodContent;
import fr.luc.therift.dimension.entity.MossCrab;
import fr.luc.therift.dimension.entity.ReefCreatures;
import fr.luc.therift.dimension.entity.RiftCreatures;
import fr.luc.therift.dimension.rift.BiomeGaze;
import fr.luc.therift.dimension.world.GiantIslands;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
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
    REEF(0xFFB45A, 0), FOREST(0xC8B4FF, 1), CRYSTAL(0xFF6AD5, 3);

    public static final Codec<Attacker> CODEC = StringRepresentable.fromEnum(Attacker::values);

    /** Un monstre et la facon dont il arrive : par la faille, ou deja pres du but parce qu'il ne marche pas. */
    record Unit(Supplier<? extends EntityType<? extends Mob>> type, boolean walks) {
    }

    private static final Unit CRAB = new Unit(ReefCreatures.MOSS_CRAB, true), JAR = new Unit(ReefCreatures.SPITTING_JAR, false),
            SENTINEL = new Unit(RiftCreatures.PETRIFIED_SENTINEL, true), LARVA = new Unit(RiftCreatures.BARK_LARVA, true),
            BRAMBLE = new Unit(RiftCreatures.CRYSTAL_BRAMBLE, false), SWARM = new Unit(RiftCreatures.SHARD_SWARM, true),
            STRIDER = new Unit(RiftCreatures.PRISMATIC_STRIDER, true), SHOOTER = new Unit(RiftCreatures.CRYSTAL_SHOOTER, true);

    static final int WAVES = 3;

    /** Couleur de ses failles. */
    final int color;
    /** Dernier donjon battu ({@link Defenders#progress}) pour lequel ses vagues sont reglees : au-dela, elles sont renforcees. */
    private final int suited;

    Attacker(int color, int suited) {
        this.color = color;
        this.suited = suited;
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

    /** Chef des gardes d'un quartier pris. */
    void lead(Mob first) {
        if (first instanceof MossCrab crab) {
            crab.elder();
        }
    }

    ResourceKey<LootTable> reward(boolean freed) {
        return ResourceKey.create(Registries.LOOT_TABLE, TheRift.id("invasion/" + getSerializedName() + (freed ? "_freed" : "_repelled")));
    }

    // ------------------------------------------------------------------ decor

    private static Set<Block> growths;

    private static BlockState pick(RandomSource random, Block... blocks) {
        return blocks[random.nextInt(blocks.length)].defaultBlockState();
    }

    BlockState ground(RandomSource random) {
        return this == REEF ? pick(random, BiomeContent.GOLDEN_MOSS_BLOCK.get(), BiomeContent.GOLDEN_MOSS_BLOCK.get(), BiomeContent.RIFT_MOSS_BLOCK.get())
                : BiomeContent.RIFT_ASH.get().defaultBlockState();
    }

    BlockState wall(RandomSource random) {
        return this == REEF ? pick(random, BiomeContent.MOSSY_RIFTSTONE.get(), BiomeContent.RIFT_MOSS_BLOCK.get(), ReefContent.ROSE_CORAL_BLOCK.get(),
                ReefContent.TURQUOISE_CORAL_BLOCK.get()) : WoodContent.PETRIFIED.wood.get().defaultBlockState();
    }

    BlockState plant(RandomSource random) {
        return this == REEF ? pick(random, ReefContent.ROSE_CORAL.get(), ReefContent.AMBER_CORAL.get(), ReefContent.TURQUOISE_CORAL.get(), BiomeContent.GOLDEN_GRASS.get(),
                BiomeContent.GOLDEN_GRASS.get(), BiomeContent.RIFT_MOSS_CARPET.get()) : pick(random, BiomeContent.RIFT_ASH_LAYER.get(), BiomeContent.RIFT_ASH_LAYER.get(),
                BiomeContent.ASH_MUSHROOM.get(), BiomeContent.DEAD_RIFT_BUSH.get());
    }

    /** Ce bloc vient d'une occupation : a remplacer quand le quartier est rendu. */
    static boolean isGrowth(BlockState state) {
        if (growths == null) {
            growths = Set.of(BiomeContent.GOLDEN_MOSS_BLOCK.get(), BiomeContent.RIFT_MOSS_BLOCK.get(), BiomeContent.RIFT_ASH.get(), BiomeContent.MOSSY_RIFTSTONE.get(),
                    ReefContent.ROSE_CORAL_BLOCK.get(), ReefContent.TURQUOISE_CORAL_BLOCK.get(), WoodContent.PETRIFIED.wood.get(), ReefContent.ROSE_CORAL.get(),
                    ReefContent.AMBER_CORAL.get(), ReefContent.TURQUOISE_CORAL.get(), BiomeContent.GOLDEN_GRASS.get(), BiomeContent.RIFT_MOSS_CARPET.get(),
                    BiomeContent.RIFT_ASH_LAYER.get(), BiomeContent.ASH_MUSHROOM.get(), BiomeContent.DEAD_RIFT_BUSH.get());
        }
        return growths.contains(state.getBlock());
    }
}

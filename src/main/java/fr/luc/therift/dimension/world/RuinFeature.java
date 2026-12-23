package fr.luc.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.luc.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Ruines anciennes de The Rift (demande de Luc du 22 decembre 2026 : « des structures en ruines, ca pourrait etre
 * sympa ») : colonnade brisee, pan de mur perce d'une arche, ou base de tour ronde (avec parfois un coffre). Murs erodes,
 * pierres tombees autour. Materiaux par biome dans la configuration ({@code wall}, {@code pillar}, {@code floor} :
 * fournisseurs d'etats ponderes, voir make_rift_world.py ; briques de donjon fissurees sur les iles a donjons, comme
 * des avant-postes ecroules). Chaque colonne posee descend jusqu'au sol (6 blocs au plus, sinon la ruine est refusee) :
 * rien ne flotte au bord d'une pente. Rayon de 8 blocs au plus, pour rester dans la zone qu'un element a le droit de
 * modifier.
 */
public final class RuinFeature extends Feature<RuinFeature.Config> {
    public record Config(BlockStateProvider wall, BlockStateProvider pillar, BlockStateProvider floor)
            implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockStateProvider.CODEC.fieldOf("wall").forGetter(Config::wall),
                BlockStateProvider.CODEC.fieldOf("pillar").forGetter(Config::pillar),
                BlockStateProvider.CODEC.fieldOf("floor").forGetter(Config::floor)
        ).apply(instance, Config::new));
    }

    private static final int MAX_FOUNDATION = 6;
    private static final ResourceKey<LootTable> LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, TheRift.id("chests/ruin"));

    public RuinFeature(Codec<Config> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        return build(context.level(), context.random(), context.origin(), context.config());
    }

    /** Construit la ruine en {@code origin} (element ou piece de structure {@link RuinStructure}). */
    public static boolean build(WorldGenLevel level, RandomSource random, BlockPos origin, Config config) {
        if (level.isEmptyBlock(origin.below()) || !level.getFluidState(origin.below()).isEmpty()) {
            return false;
        }
        final Config p = config;
        final int kind = random.nextInt(3);
        // emprise : disque de rayon 7 (colonnade, tour) ou bande le long du mur ; le sol doit etre partout assez pres
        final int reach = kind == 1 ? 7 : 6;
        if (!grounded(level, origin, reach)) {
            return false;
        }
        switch (kind) {
            case 0 -> colonnade(level, random, origin, p);
            case 1 -> wall(level, random, origin, p);
            default -> tower(level, random, origin, p);
        }
        rubble(level, random, origin, p, reach + 1);
        return true;
    }

    /** Vrai si le sol est a {@value #MAX_FOUNDATION} blocs au plus sous chaque colonne d'un disque (pas de 2). */
    private static boolean grounded(WorldGenLevel level, BlockPos origin, int radius) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                pos.set(origin.getX() + dx, origin.getY() - 1, origin.getZ() + dz);
                int d = 0;
                while (level.getBlockState(pos).canBeReplaced()) {
                    if (++d > MAX_FOUNDATION) {
                        return false;
                    }
                    pos.move(Direction.DOWN);
                }
            }
        }
        return true;
    }

    /** Pose un bloc s'il remplace de l'air ou une plante. */
    private static void put(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos).canBeReplaced()) {
            level.setBlock(pos, state, 2);
        }
    }

    /** Fondation sous (x, z) : du niveau {@code y - 1} jusqu'au sol. */
    private static void foundation(WorldGenLevel level, int x, int y, int z, BlockState state) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y - 1, z);
        for (int i = 0; i < MAX_FOUNDATION + 2 && level.getBlockState(pos).canBeReplaced(); i++) {
            level.setBlock(pos, state, 2);
            pos.move(Direction.DOWN);
        }
    }

    /** Colonne de {@code height} blocs posee sur ses fondations. */
    private static void column(WorldGenLevel level, int x, int y, int z, int height, BlockState state) {
        foundation(level, x, y, z, state);
        for (int i = 0; i < height; i++) {
            put(level, new BlockPos(x, y + i, z), state);
        }
    }

    /** Dallage abime : une dalle sur trois manque. */
    private static void floor(WorldGenLevel level, RandomSource random, BlockPos origin, double radius, Config p) {
        final int r = Mth.ceil(radius);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > radius * radius || random.nextFloat() < 0.33f) {
                    continue;
                }
                final BlockPos pos = origin.offset(dx, -1, dz);
                foundation(level, pos.getX(), pos.getY(), pos.getZ(), p.wall().getState(random, pos));
                level.setBlock(pos, p.floor().getState(random, pos), 2);
                // plante d'un tronçon voisin deja decore : le dallage ne la porte plus
                final BlockPos above = pos.above();
                final BlockState plant = level.getBlockState(above);
                if (!plant.isAir() && !plant.canSurvive(level, above)) {
                    level.setBlock(above, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    /** Colonnade : 5 a 8 colonnes en cercle, brisees a des hauteurs differentes, une colonne tombee au sol. */
    private static void colonnade(WorldGenLevel level, RandomSource random, BlockPos origin, Config p) {
        final double radius = 4 + random.nextInt(3);
        floor(level, random, origin, radius + 0.5, p);
        final int count = 5 + random.nextInt(4);
        final double phase = random.nextDouble() * Math.PI * 2;
        int fallen = random.nextInt(count);
        for (int i = 0; i < count; i++) {
            final double a = phase + i * Math.PI * 2 / count;
            final int x = origin.getX() + Mth.floor(Math.cos(a) * radius + 0.5);
            final int z = origin.getZ() + Mth.floor(Math.sin(a) * radius + 0.5);
            if (i == fallen) {
                // colonne tombee vers l'exterieur, couchee sur le sol
                final Direction dir = Direction.fromYRot(Math.toDegrees(a) - 90);
                        final BlockState stump = p.pillar().getState(random, origin);
                final BlockState lying = stump.hasProperty(RotatedPillarBlock.AXIS)
                        ? stump.setValue(RotatedPillarBlock.AXIS, dir.getAxis()) : stump;
                column(level, x, origin.getY(), z, 1, stump);
                for (int k = 2; k < 2 + 2 + random.nextInt(3); k++) {
                    final BlockPos pos = new BlockPos(x, origin.getY(), z).relative(dir, k);
                    foundation(level, pos.getX(), pos.getY(), pos.getZ(), p.wall().getState(random, pos));
                    put(level, pos, lying);
                }
                continue;
            }
            final int height = 2 + random.nextInt(6);
            column(level, x, origin.getY(), z, height, p.pillar().getState(random, origin));
            if (height >= 6 && random.nextBoolean()) {
                put(level, new BlockPos(x, origin.getY() + height, z), p.wall().getState(random, origin));
            }
        }
    }

    /** Pan de mur de 9 a 15 blocs perce d'une arche, sommet erode. */
    private static void wall(WorldGenLevel level, RandomSource random, BlockPos origin, Config p) {
        final Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        final int half = 4 + random.nextInt(4);
        final int top = 4 + random.nextInt(3);
        final int door = 1 + random.nextInt(2);
        // hauteur qui baisse vers les bouts, en dents de scie
        final int[] heights = new int[2 * half + 1];
        for (int s = -half; s <= half; s++) {
            final double edge = 1.0 - Math.abs(s) / (double) (half + 1);
            heights[s + half] = Math.max(1, (int) Math.round(top * (0.45 + 0.55 * edge)) - random.nextInt(3));
        }
        // au-dessus de l'arche, chaque colonne ne depasse pas sa voisine cote exterieur : le linteau tient toujours au
        // mur (sinon il flottait quand un cote etait ecroule plus bas)
        for (int s = door; s >= 0; s--) {
            heights[s + half] = Math.min(heights[s + half], heights[s + 1 + half]);
            heights[-s + half] = Math.min(heights[-s + half], heights[-s - 1 + half]);
        }
        for (int s = -half; s <= half; s++) {
            final BlockPos base = origin.relative(along, s);
            final int h = heights[s + half];
            for (int t = 0; t <= 1; t++) {
                final BlockPos b = base.relative(along.getClockWise(), t);
                foundation(level, b.getX(), b.getY(), b.getZ(), p.wall().getState(random, b));
                for (int y = 0; y < h; y++) {
                    // arche au milieu : ouverture de (2 x door + 1) de large, voute en demi-cercle
                    if (Math.abs(s) <= door && y < 3 + (door - Math.abs(s) >= 1 ? 1 : 0)) {
                        continue;
                    }
                    put(level, b.above(y), p.wall().getState(random, b));
                }
            }
        }
    }

    /** Base de tour ronde : murs erodes de 2 a 8 blocs, dallage, coffre une fois sur deux. */
    private static void tower(WorldGenLevel level, RandomSource random, BlockPos origin, Config p) {
        final double radius = 3 + random.nextInt(2);
        floor(level, random, origin, radius, p);
        final int r = Mth.ceil(radius) + 1;
        final double phase = random.nextDouble() * Math.PI * 2;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                final double d = Math.sqrt(dx * dx + dz * dz);
                if (d < radius - 0.5 || d > radius + 0.7) {
                    continue;
                }
                final double a = Math.atan2(dz, dx);
                // hauteur qui ondule autour de la tour : un cote s'est effondre
                final int h = Math.max(0, (int) Math.round(4.5 + 3.5 * Math.cos(a - phase)) - random.nextInt(2));
                if (h == 0) {
                    continue;
                }
                column(level, origin.getX() + dx, origin.getY(), origin.getZ() + dz, h, p.wall().getState(random, origin));
            }
        }
        if (random.nextBoolean()) {
            final BlockPos chest = origin.offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
            level.setBlock(chest, Blocks.CHEST.defaultBlockState()
                    .setValue(ChestBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)), 2);
            if (level.getBlockEntity(chest) instanceof RandomizableContainerBlockEntity container) {
                container.setLootTable(LOOT, random.nextLong());
            }
        }
    }

    /** Pierres tombees autour de la ruine, posees sur le sol. */
    private static void rubble(WorldGenLevel level, RandomSource random, BlockPos origin, Config p, int radius) {
        final int count = 6 + random.nextInt(8);
        for (int i = 0; i < count; i++) {
            final int dx = random.nextInt(2 * radius + 1) - radius, dz = random.nextInt(2 * radius + 1) - radius;
            if (dx * dx + dz * dz > radius * radius) {
                continue;
            }
            final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(origin.getX() + dx, origin.getY() + 2,
                    origin.getZ() + dz);
            for (int k = 0; k < 10 && level.getBlockState(pos.below()).canBeReplaced(); k++) {
                pos.move(Direction.DOWN);
            }
            if (!level.getBlockState(pos.below()).canBeReplaced() && level.getBlockState(pos).canBeReplaced()) {
                level.setBlock(pos, p.wall().getState(random, pos), 2);
            }
        }
    }
}

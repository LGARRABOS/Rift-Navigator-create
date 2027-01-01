package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import team.useless.therift.TheRift;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Ruins of The Rift as real structures (asked by the team on 22 December 2026: find them with {@code /locate structure}, for
 * example {@code /locate structure #therift:ruins}). One structure per type of ruin ({@code
 * worldgen/structure/ruin_<biome>_<type>}, written by make_rift_world.py, with their {@code structure_set} and the tags
 * {@code therift:ruins} and {@code therift:ruins/<biome>}). The construction stays that of the features: {@link
 * BiomeRuinFeature} (field {@code ruin}) or, for {@code ruin = "common"}, {@link RuinFeature} with the materials of the
 * biome ({@code materials}).
 * <p> Starting point at the centre of the chunk (locate offset of 8, 0, 8 in the structure_set: /locate gives the
 * centre of the ruin). It is refused as early as the search, from the terrain height computed by the generator, above
 * the void, water or too steep a slope: the ruin is then almost always placed (the block by block check of the
 * construction remains, for trees and caves). A single piece, built in full when the starting chunk is decorated, like
 * a feature (writes into neighbouring chunks allowed): nothing is cut between chunks.
 */
public final class RuinStructure extends Structure {
    public static final MapCodec<RuinStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            Codec.STRING.fieldOf("ruin").forGetter(s -> s.ruin),
            ResourceLocation.CODEC.optionalFieldOf("loot").forGetter(s -> s.loot),
            RuinFeature.Config.CODEC.optionalFieldOf("materials").forGetter(s -> s.materials)
    ).apply(instance, RuinStructure::new));

    private static final boolean LOG_RUINS = Boolean.getBoolean("therift.logRuins");

    private final String ruin;
    private final Optional<ResourceLocation> loot;
    private final Optional<RuinFeature.Config> materials;

    public RuinStructure(StructureSettings settings, String ruin, Optional<ResourceLocation> loot,
                         Optional<RuinFeature.Config> materials) {
        super(settings);
        this.ruin = ruin;
        this.loot = loot;
        this.materials = materials;
    }

    @Override
    public StructureType<?> type() {
        return RiftWorld.RUIN_STRUCTURE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        final ChunkPos chunk = context.chunkPos();
        final int x = chunk.getMiddleBlockX(), z = chunk.getMiddleBlockZ();
        final ChunkGenerator generator = context.chunkGenerator();
        final int floor = context.heightAccessor().getMinBuildHeight() + 2;
        // biome first (cheap): the terrain height is expensive and each structure_set tries all its cells
        if (!context.validBiome().test(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(100),
                QuartPos.fromBlock(z), context.randomState().sampler()))) {
            return Optional.empty();
        }
        // terrain column of the centre (a single computation): first non-empty block from the top; void or water =
        // refusal
        final net.minecraft.world.level.NoiseColumn column = generator.getBaseColumn(x, z, context.heightAccessor(),
                context.randomState());
        int y = Integer.MIN_VALUE;
        for (int h = context.heightAccessor().getMaxBuildHeight() - 1; h > floor; h--) {
            final net.minecraft.world.level.block.state.BlockState state = column.getBlock(h);
            if (!state.isAir()) {
                if (!state.getFluidState().isEmpty()) {
                    return Optional.empty();
                }
                y = h + 1;
                break;
            }
        }
        if (y == Integer.MIN_VALUE) {
            return Optional.empty();
        }
        final boolean common = ruin.equals("common");
        final int reach = common ? 7 : BiomeRuinFeature.reach(ruin);
        final int slope = (common ? 5 : BiomeRuinFeature.slope(ruin)) + 1;
        int lo = y, hi = y;
        // corners and middles of the edges of the footprint
        for (int dx = -reach; dx <= reach; dx += reach) {
            for (int dz = -reach; dz <= reach; dz += reach) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                final int h = height(context, x + dx, z + dz);
                if (h <= floor) {
                    return Optional.empty();
                }
                lo = Math.min(lo, h);
                hi = Math.max(hi, h);
            }
        }
        if (hi - lo > slope - 1) {
            return Optional.empty();
        }
        if (ruin.equals("buried_stair") && GiantTerrain.dunes(x, z) < 0.5) {
            return Optional.empty();
        }
        // reefs: the terrain noise does not show the water of the seas
        for (int dx = -reach; dx <= reach; dx += reach) {
            for (int dz = -reach; dz <= reach; dz += reach) {
                final ReefTerrain.Column c = ReefTerrain.at(x + dx, z + dz);
                if (c != null && (c.t() > -0.12 || c.stream() < 9)) {
                    return Optional.empty();
                }
            }
        }
        if (ruin.equals("broken_bridge") && !voidNear(context, x, z, floor)) {
            return Optional.empty();
        }
        if (team.useless.therift.dimension.reef.ReefSite.owns(x, z, 24)) {
            return Optional.empty();
        }
        // never against the tree of a dungeon
        final var dungeon = team.useless.therift.dimension.dungeon.DungeonSite.at(x, z);
        if (dungeon != null && dungeon.hillDistance(x, z) < 48) {
            return Optional.empty();
        }
        final BlockPos origin = new BlockPos(x, y, z);
        final long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new Piece(this, origin, seed))));
    }

    private static int height(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(),
                context.randomState());
    }

    /** True if the edge of the island (void) is at most 12 blocks away in one of the four directions. */
    private static boolean voidNear(GenerationContext context, int x, int z, int floor) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int k = 6; k <= 12; k += 3) {
                if (height(context, x + d.getStepX() * k, z + d.getStepZ() * k) <= floor) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Single piece of a ruin: type, loot, materials, origin and seed, saved with the chunk. */
    public static final class Piece extends StructurePiece {
        private final String ruin;
        private final Optional<ResourceLocation> loot;
        private final Optional<RuinFeature.Config> materials;
        private final BlockPos origin;
        private final long seed;
        private static final int[][] OFFSETS = {{0, 0}, {4, 0}, {-4, 0}, {0, 4}, {0, -4}, {4, 4}, {-4, -4}, {4, -4}, {-4, 4}};

        Piece(RuinStructure structure, BlockPos origin, long seed) {
            super(RiftWorld.RUIN_PIECE.get(), 0, new BoundingBox(origin.getX() - 12, origin.getY() - 16,
                    origin.getZ() - 12, origin.getX() + 12, origin.getY() + 24, origin.getZ() + 12));
            this.ruin = structure.ruin;
            this.loot = structure.loot;
            this.materials = structure.materials;
            this.origin = origin;
            this.seed = seed;
        }

        public Piece(CompoundTag tag) {
            super(RiftWorld.RUIN_PIECE.get(), tag);
            this.ruin = tag.getString("Ruin");
            this.loot = tag.contains("Loot") ? Optional.of(ResourceLocation.parse(tag.getString("Loot"))) : Optional.empty();
            this.materials = tag.contains("Materials")
                    ? RuinFeature.Config.CODEC.parse(NbtOps.INSTANCE, tag.get("Materials")).result() : Optional.empty();
            this.origin = new BlockPos(tag.getInt("OX"), tag.getInt("OY"), tag.getInt("OZ"));
            this.seed = tag.getLong("Seed");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putString("Ruin", ruin);
            loot.ifPresent(l -> tag.putString("Loot", l.toString()));
            materials.flatMap(m -> RuinFeature.Config.CODEC.encodeStart(NbtOps.INSTANCE, m).result())
                    .ifPresent(t -> tag.put("Materials", t));
            tag.putInt("OX", origin.getX());
            tag.putInt("OY", origin.getY());
            tag.putInt("OZ", origin.getZ());
            tag.putLong("Seed", seed);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                                RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
            // built only once, when the starting chunk is decorated (like a feature)
            if (origin.getX() < box.minX() || origin.getX() > box.maxX() || origin.getZ() < box.minZ()
                    || origin.getZ() > box.maxZ()) {
                return;
            }
            // the real terrain (lakes, caves, fine slope) may refuse the point chosen from the computed height: we try
            // around it (4 blocks at most, to stay in the neighbouring chunks), then with more slope
            BlockPos at = null;
            search:
            for (int relax = 0; relax <= 4; relax += 2) {
                for (int[] d : OFFSETS) {
                    final BlockPos pos = origin.offset(d[0], 0, d[1]);
                    final RandomSource own = RandomSource.create(seed);
                    final boolean built = ruin.equals("common")
                            ? materials.isPresent() && RuinFeature.build(level, own, pos, materials.get())
                            : BiomeRuinFeature.build(level, own, pos, new BiomeRuinFeature.Config(ruin, loot), relax);
                    if (built) {
                        at = pos;
                        break search;
                    }
                }
                if (ruin.equals("common")) {
                    break;
                }
            }
            if (LOG_RUINS) {
                final BlockPos p = at == null ? origin : at;
                TheRift.LOGGER.info("Structure de ruine {} en {} {} {} : {}", ruin, p.getX(), p.getY(), p.getZ(),
                        at != null ? "posee" : "refusee");
            }
        }
    }
}

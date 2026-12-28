package fr.luc.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.luc.therift.TheRift;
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
 * Ruines de The Rift en vraies structures (demande de Luc du 22 decembre 2026 : les retrouver avec
 * {@code /locate structure}, par exemple {@code /locate structure #therift:ruins}). Une structure par type de ruine
 * ({@code worldgen/structure/ruin_<biome>_<type>}, ecrites par make_rift_world.py, avec leurs {@code structure_set} et
 * les tags {@code therift:ruins} et {@code therift:ruins/<biome>}). La construction reste celle des elements :
 * {@link BiomeRuinFeature} (champ {@code ruin}) ou, pour {@code ruin = "common"}, {@link RuinFeature} avec les
 * materiaux du biome ({@code materials}).
 * <p>
 * Point de depart au centre du tronçon (decalage de reperage de 8, 0, 8 dans le structure_set : /locate donne le centre
 * de la ruine). Il est refuse des la recherche, d'apres la hauteur du terrain calculee par le generateur, au-dessus du
 * vide, de l'eau ou d'une pente trop forte : la ruine se pose ensuite presque toujours (le controle bloc par bloc de la
 * construction reste, pour les arbres et les grottes). Une seule piece, construite en entier quand le tronçon de depart
 * est decore, comme un element (ecritures dans les tronçons voisins permises) : rien n'est coupe entre tronçons.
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
        // biome d'abord (bon marche) : la hauteur du terrain coute cher et chaque structure_set essaie toutes ses cases
        if (!context.validBiome().test(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(100),
                QuartPos.fromBlock(z), context.randomState().sampler()))) {
            return Optional.empty();
        }
        // colonne de terrain du centre (un seul calcul) : premier bloc non vide en partant du haut ; vide ou eau = refus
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
        // coins et milieux des bords de l'emprise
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
        // recifs : le bruit du terrain ne montre pas l'eau des mers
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
        if (fr.luc.therift.dimension.reef.ReefSite.owns(x, z, 24)) {
            return Optional.empty();
        }
        // jamais contre l'arbre d'un donjon
        final var dungeon = fr.luc.therift.dimension.dungeon.DungeonSite.at(x, z);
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

    /** Vrai si le bord de l'ile (vide) est a 12 blocs au plus dans une des quatre directions. */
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

    /** Piece unique d'une ruine : type, butin, materiaux, origine et graine, sauvegardes avec le tronçon. */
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
            // construite une seule fois, quand le tronçon de depart est decore (comme un element)
            if (origin.getX() < box.minX() || origin.getX() > box.maxX() || origin.getZ() < box.minZ()
                    || origin.getZ() > box.maxZ()) {
                return;
            }
            // le terrain reel (lacs, grottes, pente fine) peut refuser le point choisi d'apres la hauteur calculee :
            // on essaie autour (4 blocs au plus, pour rester dans les tronçons voisins), puis avec plus de pente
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

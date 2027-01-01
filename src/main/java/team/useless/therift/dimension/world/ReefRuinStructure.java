package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ReefContent;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Large ruins of the dried seabed: wrecked ship ({@code ship}), whale skeleton ({@code whale}), dry harbour ({@code
 * harbour}). Larger than the ruins of {@link BiomeRuinFeature}: each chunk redraws the whole shape and places only its
 * share.
 */
public final class ReefRuinStructure extends Structure {
    public static final MapCodec<ReefRuinStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
            Codec.STRING.fieldOf("ruin").forGetter(s -> s.ruin)).apply(i, ReefRuinStructure::new));

    /** Side of a grid cell, in chunks: the same as in {@code structure_set/reef_wrecks.json}. */
    private static final int SPACING = 9;

    private final String ruin;

    public ReefRuinStructure(StructureSettings settings, String ruin) {
        super(settings);
        this.ruin = ruin;
    }

    @Override
    public StructureType<?> type() {
        return RiftWorld.REEF_RUIN_STRUCTURE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        // one kind per grid cell, in turn: each island has its ships, its whales and its harbours
        final int turn = Math.floorMod(Math.floorDiv(context.chunkPos().x, SPACING) - Math.floorDiv(context.chunkPos().z, SPACING), 3);
        if (!ruin.equals(turn == 0 ? "ship" : turn == 1 ? "whale" : "harbour")) {
            return Optional.empty();
        }
        final int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
        final GiantIslands.Island island = GiantIslands.nearest(x, z);
        if (island == null || island.kind() != GiantIslands.Kind.REEFS) {
            return Optional.empty();
        }
        for (int i = 0; i < 40; i++) {
            final Optional<GenerationStub> found = point(context, x + context.random().nextInt(49) - 24, z + context.random().nextInt(49) - 24);
            if (found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }

    private Optional<GenerationStub> point(GenerationContext context, int x, int z) {
        final ReefTerrain.Column c = ReefTerrain.at(x, z);
        if (c == null || c.v() < 0.14 || team.useless.therift.dimension.reef.ReefSite.owns(x, z, 60)) {
            return Optional.empty();
        }
        final boolean harbour = ruin.equals("harbour");
        if (harbour ? c.t() < -0.5 || c.t() > -0.3 : c.t() < -0.45 || c.t() > -0.1) {
            return Optional.empty();
        }
        // a harbour faces the sea; wrecks, anywhere
        final double gx = ReefTerrain.sea(x + 8, z) - ReefTerrain.sea(x - 8, z), gz = ReefTerrain.sea(x, z + 8) - ReefTerrain.sea(x, z - 8);
        final double angle = harbour ? Math.atan2(gz, gx) : context.random().nextDouble() * Math.PI * 2;
        if (harbour && ReefTerrain.sea(x + (int) (Math.cos(angle) * 65), z + (int) (Math.sin(angle) * 65)) < 0.05) {
            return Optional.empty(); // no harbour at the edge of a pool
        }
        // roughly flat, dry ground, far from the stream
        for (int a = 0; a < 8; a++) {
            final ReefTerrain.Column n = ReefTerrain.at(x + (int) (Math.cos(a * Math.PI / 4) * 14), z + (int) (Math.sin(a * Math.PI / 4) * 14));
            if (n == null || n.v() < 0.06 || n.stream() < 9 || Math.abs(n.ground() - c.ground()) > 6 || harbour && n.wet()) {
                return Optional.empty();
            }
        }
        final BlockPos origin = new BlockPos(x, c.ground(), z);
        final long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(origin.above(), b -> b.addPiece(new Piece(ruin, origin, angle, seed))));
    }

    /** Does a whale skeleton pass less than {@code clearance} blocks from (x, z)? Readable while a chunk is being decorated. */
    static boolean nearWhale(WorldGenLevel level, int x, int z, double clearance) {
        for (int i = (x >> 4) - 7; i <= (x >> 4) + 7; i++) {
            for (int j = (z >> 4) - 7; j <= (z >> 4) + 7; j++) {
                for (StructureStart start : level.getChunk(i, j, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values()) {
                    for (StructurePiece piece : start.getPieces()) {
                        if (piece instanceof Piece p && p.ruin.equals("whale") && p.whaleDistance(x, z) < clearance) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    public static final class Piece extends StructurePiece {
        private final String ruin;
        private final BlockPos origin;
        private final double angle;
        private final long seed;

        private WorldGenLevel level;
        private BoundingBox clip;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        Piece(String ruin, BlockPos origin, double angle, long seed) {
            super(RiftWorld.REEF_RUIN_PIECE.get(), 0, new BoundingBox(origin.getX() - 38, origin.getY() - 12, origin.getZ() - 38,
                    origin.getX() + 38, origin.getY() + 30, origin.getZ() + 38));
            this.ruin = ruin;
            this.origin = origin;
            this.angle = angle;
            this.seed = seed;
        }

        public Piece(CompoundTag tag) {
            super(RiftWorld.REEF_RUIN_PIECE.get(), tag);
            this.ruin = tag.getString("Ruin");
            this.origin = new BlockPos(tag.getInt("OX"), tag.getInt("OY"), tag.getInt("OZ"));
            this.angle = tag.getDouble("Angle");
            this.seed = tag.getLong("Seed");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putString("Ruin", ruin);
            tag.putInt("OX", origin.getX());
            tag.putInt("OY", origin.getY());
            tag.putInt("OZ", origin.getZ());
            tag.putDouble("Angle", angle);
            tag.putLong("Seed", seed);
        }

        @Override
        public synchronized void postProcess(WorldGenLevel world, StructureManager structures, ChunkGenerator generator, RandomSource random,
                                             BoundingBox box, ChunkPos chunk, BlockPos pivot) {
            level = world;
            clip = box;
            switch (ruin) {
                case "ship" -> ship();
                case "whale" -> whale();
                default -> harbour();
            }
            if (Boolean.getBoolean("therift.logRuins") && box.isInside(origin)) {
                TheRift.LOGGER.info("Ruine de recif {} en {} {} {}", ruin, origin.getX(), origin.getY(), origin.getZ());
            }
            level = null;
        }

        // ---- Tools

        private void set(double x, double y, double z, BlockState state) {
            pos.set(Math.round(x), Math.round(y), Math.round(z));
            if (clip.isInside(pos)) {
                level.setBlock(pos, state, 2);
            }
        }

        /** Frame of the ruin: u forward, w to the right, y above the ground of the origin. */
        private void local(double u, double y, double w, BlockState state) {
            final double c = Math.cos(angle), s = Math.sin(angle);
            set(origin.getX() + u * c - w * s, origin.getY() + y, origin.getZ() + u * s + w * c, state);
        }

        private int ground(double u, double w) {
            final double c = Math.cos(angle), s = Math.sin(angle);
            final ReefTerrain.Column col = ReefTerrain.at((int) Math.round(origin.getX() + u * c - w * s), (int) Math.round(origin.getZ() + u * s + w * c));
            return col == null ? -10 : col.ground() - origin.getY();
        }

        private double hash(double a, double b, int salt) {
            return GiantTerrain.hash(Math.round(a), Math.round(b), seed + salt);
        }

        private static BlockState b(String name) {
            return FallenTrunkFeature.state(name);
        }

        private static BlockState log(String name, Direction.Axis axis) {
            return b(name).setValue(RotatedPillarBlock.AXIS, axis);
        }

        private Direction.Axis along() {
            return Math.abs(Math.cos(angle)) > 0.7 ? Direction.Axis.X : Direction.Axis.Z;
        }

        private void chest(double u, double y, double w) {
            local(u, y, w, Blocks.CHEST.defaultBlockState());
            if (clip.isInside(pos) && level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest) {
                chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, TheRift.id("chests/rift_ruins/reefs")), seed);
            }
        }

        // ---- Ship of 40 blocks, lying on its side, half buried in sand and full of holes

        private double lean;

        private void hull(double u, double v, double w, BlockState state) {
            final double c = Math.cos(lean), s = Math.sin(lean);
            local(u, v * c - w * s - 1, v * s + w * c, state);
        }

        private void ship() {
            lean = 0.18 + 0.2 * hash(1, 1, 1);
            final double length = 40, step = 0.45;
            final BlockState planks = ReefContent.BARNACLED_PLANKS.get().defaultBlockState(), dusk = b("dusk_planks");
            final BlockState rib = log("bone_log", Direction.Axis.Y), mast = log("dusk_log", Direction.Axis.Y);
            for (double u = -length / 2; u <= length / 2; u += step) {
                final double f = u / length * 2, width = 5.6 * (f > 0 ? Math.pow(Math.max(0, 1 - f * f * f), 0.6) : 1 - 0.28 * f * f);
                final double keel = f > 0.72 ? (f - 0.72) * 15 : 0, top = 8 + (f > 0.5 ? (f - 0.5) * 7 : 0) + (f < -0.55 ? 4.5 : 0);
                for (double v = keel; v <= top; v += step) {
                    final double w = width * Math.pow(Math.min(1, (v - keel + 0.5) / 6), 0.45);
                    final boolean hole = Math.hypot(u - 3, (v - 4) * 1.5) < 4.5 || v > 6 && f < 0.5 && f > -0.55 && hash(u / 3, 7, 2) < 0.42;
                    for (int side = -1; side <= 1; side += 2) {
                        if (hole && side > 0 || v > 5.5 && side < 0 && f < 0.45 && f > -0.5 && hash(u / 4, 9, 3) < 0.4) {
                            if (Math.abs(u % 5) < 0.5) {
                                hull(u, v, side * w, rib);
                            }
                        } else {
                            hull(u, v, side * w, Math.abs(v - top) < 0.5 ? dusk : planks);
                        }
                    }
                }
                for (double w = -width * 0.5; w <= width * 0.5; w += step) {
                    hull(u, keel, w, planks);
                }
                if (f < 0.8) {
                    for (double w = -width + 0.6; w <= width - 0.6; w += step) {
                        final boolean stern = f < -0.55;
                        if (hash(u / 2, w / 2, 4) > (stern ? 0.12 : 0.4)) {
                            hull(u, stern ? 10.5 : 6, w, dusk);
                        }
                        if (stern) {
                            hull(u, 5, w, dusk); // floor of the cabin
                        }
                        if (stern && f > -0.6 && Math.abs(w) > 1) {
                            for (double v = 6; v < 10.5; v += step) {
                                hull(u, v, w, planks);
                            }
                        }
                    }
                }
            }
            for (double v = 1; v <= 19; v += step) {
                hull(1, v, 0, mast);
                if (v < 8) {
                    hull(-11, v, 0, mast);
                }
            }
            for (double w = -6; w <= 6; w += step) {
                hull(1, 15, w, mast);
            }
            for (double k = 0; k < 9; k += step) {
                hull(length / 2 - 1 + k, 11 + k * 0.45, 0, log("dusk_log", along()));
            }
            final double c = Math.cos(lean), s = Math.sin(lean);
            chest(-16, Math.round(5 * c - 1) + 1, 5 * s);
        }

        // ---- Whale skeleton of 46 blocks

        /**
         * Distance to the skeleton, from the tip of the snout (-36) to the tail (24), ribs included (8 blocks on each
         * side).
         */
        private double whaleDistance(int x, int z) {
            final double dx = x - origin.getX(), dz = z - origin.getZ(), c = Math.cos(angle), s = Math.sin(angle);
            final double u = dx * c + dz * s, w = dz * c - dx * s;
            return Math.max(0, Math.hypot(u - Math.max(-36, Math.min(24, u)), w) - 8);
        }

        private void whale() {
            final double length = 46;
            final BlockState spine = log("bone_log", along()), rib = log("bone_log", Direction.Axis.Y);
            for (double u = -length / 2; u <= length / 2; u += 0.5) {
                final double f = (u + length / 2) / length;
                final double y = 7.5 * Math.sin(Math.PI * Math.min(1, f * 1.15 + 0.05)) - (f > 0.8 ? (f - 0.8) * 18 : 0);
                if (!(f > 0.55 && f < 0.6)) {
                    // the tail follows the ground instead of sinking into it
                    final double at = Math.max(y, ground(u, 0) + 1);
                    local(u, at, 0, spine);
                    if (f < 0.7) {
                        local(u, at, 1, spine);
                    }
                }
                if (f > 0.12 && f < 0.68 && Math.abs(u % 4) < 0.3) {
                    final double r = 7.5 * Math.sin(Math.PI * (f - 0.02) / 0.8);
                    for (double a = 0.05; a < 2.6; a += 0.07) {
                        for (int side = -1; side <= 1; side += 2) {
                            if (side > 0 && Math.abs(u - 2) < 2.4 && a > 1.1) {
                                continue;
                            }
                            final double w = side * r * Math.sin(a) + 0.5, yy = y - r * 1.12 * (1 - Math.cos(a)) * 0.62;
                            if (yy > ground(u, w) - 1) {
                                local(u, yy, w, rib);
                            }
                        }
                    }
                }
            }
            for (double u = 0; u < 13; u += 0.5) {
                final double w = 4.2 * (1 - u / 15);
                for (double q = -w; q <= w; q += 0.5) {
                    local(-length / 2 - u, 5.2 - u * 0.32 + (Math.abs(q) < 1 ? 1 : 0), q, spine);
                }
                for (int side = -1; side <= 1; side += 2) {
                    final int g = ground(-length / 2 - u, side * w);
                    local(-length / 2 - u, g + 1, side * w, spine);
                    if (u < 3) {
                        for (int y = g + 1; y < 6; y++) {
                            local(-length / 2 - u, y, side * w, rib);
                        }
                    }
                }
            }
            for (int side = -1; side <= 1; side += 2) {
                for (double k = 0; k < 8; k += 0.5) {
                    final double u = length / 2 - 1 + k * 0.45;
                    local(u, ground(u, side * k) + 1, side * k, spine);
                }
            }
        }

        // ---- Dry harbour: stone quay, jetty on stilts above the sand, fallen crane

        private void harbour() {
            final int deck = 5;
            for (double u = -7; u <= 0; u += 0.5) {
                for (double w = -10; w <= 10; w += 0.5) {
                    if (hash(u, w, 11) < 0.1 && u > -2) {
                        continue;
                    }
                    final int g = Math.min(ground(u, w), deck);
                    for (int y = g; y <= deck; y++) {
                        local(u, y, w, y == deck ? b(hash(u, w, 12) < 0.3 ? "cobbled_riftstone" : "polished_riftstone")
                                : b(hash(u + w * 31, y, 13) < 0.35 ? "mossy_riftstone" : "riftstone_bricks"));
                    }
                }
            }
            final int reach = 20;
            for (double u = 0; u <= reach; u += 0.5) {
                for (double w = -2; w <= 2; w += 0.5) {
                    if (hash(u, w, 14) > 0.12 + 0.35 * u / reach) {
                        local(u, deck, w, b(hash(u, w, 15) < 0.4 ? "barnacled_planks" : "dusk_planks"));
                    }
                }
            }
            for (int u = 1; u <= reach; u += 5) {
                for (int side = -1; side <= 1; side += 2) {
                    final int top = deck + (u % 2 == 1 && hash(u, side, 16) < 0.6 ? 2 : 0);
                    for (int y = ground(u, side * 2.4); y <= top; y++) {
                        local(u, y, side * 2.4, log("dusk_log", Direction.Axis.Y));
                    }
                }
                for (double w = -2; w <= 2; w += 0.5) {
                    local(u, deck - 1, w, log("dusk_log", along() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X));
                }
            }
            // crane: mast on the quay, arm leaning towards the jetty
            for (int y = deck + 1; y <= deck + 9; y++) {
                local(-3, y, 6, log("dusk_log", Direction.Axis.Y));
            }
            for (double k = 0; k <= 8; k += 0.4) {
                local(-3 + k, deck + 9 - k * 0.35, 6, log("dusk_log", along()));
            }
            chest(-5, deck + 1, -7);
        }
    }
}

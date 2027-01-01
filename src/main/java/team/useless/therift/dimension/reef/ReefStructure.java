package team.useless.therift.dimension.reef;

import com.mojang.serialization.MapCodec;
import team.useless.therift.dimension.content.DecoContent;
import team.useless.therift.dimension.dungeon.CreatureGeneratorBlockEntity;
import team.useless.therift.dimension.world.GiantIslands;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Reef dungeon as a structure ({@code /locate structure therift:reef_dungeon}): each chunk copies its share of {@link ReefDungeon#plan}. */
public final class ReefStructure extends Structure {
    public static final MapCodec<ReefStructure> CODEC = simpleCodec(ReefStructure::new);

    public ReefStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public StructureType<?> type() {
        return RiftWorld.REEF_DUNGEON.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        final ChunkPos chunk = context.chunkPos();
        final ReefSite site = ReefSite.of(GiantIslands.nearest(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ()));
        if (site == null || !site.chunk().equals(chunk)) {
            return Optional.empty();
        }
        return Optional.of(new GenerationStub(site.toWorld(ReefSite.MIDDLE, ReefDungeon.SURFACE + 1, ReefSite.MIDDLE), builder -> builder.addPiece(new Piece(site))));
    }

    public static final class Piece extends StructurePiece {
        private final ReefSite site;

        Piece(ReefSite site) {
            super(RiftWorld.REEF_DUNGEON_PIECE.get(), 0, new BoundingBox(site.cx() - ReefSite.REACH, ReefPlan.MIN_Y, site.cz() - ReefSite.REACH,
                    site.cx() + ReefSite.REACH, ReefPlan.MIN_Y + ReefPlan.SIZE_Y - 1, site.cz() + ReefSite.REACH));
            this.site = site;
        }

        public Piece(CompoundTag tag) {
            super(RiftWorld.REEF_DUNGEON_PIECE.get(), tag);
            this.site = new ReefSite(tag.getInt("CX"), tag.getInt("CZ"), tag.getInt("Turn"), tag.getLong("Seed"));
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putInt("CX", site.cx());
            tag.putInt("CZ", site.cz());
            tag.putInt("Turn", site.turn());
            tag.putLong("Seed", site.seed());
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                                RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
            paste(level, site, box, Block.UPDATE_CLIENTS);
        }
    }

    /** Copies the share of the plan contained in {@code box}. */
    static void paste(WorldGenLevel level, ReefSite site, BoundingBox box, int flags) {
        final ReefPlan plan = ReefDungeon.plan(site);
        final BlockState[] states = new BlockState[plan.paletteSize()];
        for (short i = 0; i < states.length; i++) {
            states[i] = i == ReefPlan.LAKE ? ReefDungeon.water() : site.orient(plan.state(i));
        }
        final boolean[] soft = new boolean[states.length];
        for (short i = 0; i < states.length; i++) {
            soft[i] = plan.isSoft(i);
        }
        final BlockState rock = DecoContent.RIFTSTONE.get().defaultBlockState();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                final int lx = site.localX(x, z), lz = site.localZ(x, z);
                for (int y = ReefPlan.MIN_Y; y < ReefPlan.MIN_Y + ReefPlan.SIZE_Y; y++) {
                    final short code = plan.code(lx, y, lz);
                    if (code == ReefPlan.NOTHING) {
                        continue;
                    }
                    final BlockState old = level.getBlockState(pos.set(x, y, z));
                    if (soft[code]) {
                        if (old.isAir() || old.canBeReplaced() || !old.getFluidState().isEmpty()) {
                            level.setBlock(pos, code == ReefPlan.ROCK ? rock : states[code], flags);
                        }
                    } else if (states[code] != old) {
                        level.setBlock(pos, states[code], flags);
                    }
                }
            }
        }
        plan.generators.forEach((at, type) -> {
            final BlockPos p = site.toWorld(at);
            if (box.isInside(p) && level.getBlockEntity(p) instanceof CreatureGeneratorBlockEntity cage) {
                cage.setCreature(type, 16);
            }
        });
        plan.chests.forEach((at, table) -> {
            final BlockPos p = site.toWorld(at);
            if (box.isInside(p)) {
                RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(site.seed() ^ at.asLong()), p, ResourceKey.create(Registries.LOOT_TABLE, table));
            }
        });
    }
}

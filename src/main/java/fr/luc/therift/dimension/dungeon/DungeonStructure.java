package fr.luc.therift.dimension.dungeon;

import com.mojang.serialization.MapCodec;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.GiantIslands;
import fr.luc.therift.dimension.world.GiantTerrain;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Donjon de la foret petrifiee en structure ({@code /locate structure therift:forest_dungeon}) : une seule piece, dont
 * chaque tronçon recopie sa part du plan en memoire ({@link ForestDungeon#plan}).
 */
public final class DungeonStructure extends Structure {
    public static final MapCodec<DungeonStructure> CODEC = simpleCodec(DungeonStructure::new);

    public DungeonStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public StructureType<?> type() {
        return RiftWorld.DUNGEON_STRUCTURE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        final ChunkPos chunk = context.chunkPos();
        final DungeonSite site = DungeonSite.of(GiantIslands.nearest(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ()));
        if (site == null || !site.chunk().equals(chunk)) {
            return Optional.empty();
        }
        return Optional.of(new GenerationStub(site.toWorld(ForestDungeon.TREE, ForestDungeon.SURFACE + 1, ForestDungeon.TREE),
                builder -> builder.addPiece(new Piece(site))));
    }

    public static final class Piece extends StructurePiece {
        private final DungeonSite site;

        Piece(DungeonSite site) {
            super(RiftWorld.DUNGEON_PIECE.get(), 0, new BoundingBox(site.cx() - DungeonSite.REACH, 4, site.cz() - DungeonSite.REACH,
                    site.cx() + DungeonSite.REACH, DungeonSite.BASE + DungeonPlan.MIN_Y + DungeonPlan.SIZE_Y, site.cz() + DungeonSite.REACH));
            this.site = site;
        }

        public Piece(CompoundTag tag) {
            super(RiftWorld.DUNGEON_PIECE.get(), tag);
            this.site = new DungeonSite(tag.getInt("CX"), tag.getInt("CZ"), tag.getInt("Orientation"), tag.getLong("Seed"));
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putInt("CX", site.cx());
            tag.putInt("CZ", site.cz());
            tag.putInt("Orientation", site.orientation());
            tag.putLong("Seed", site.seed());
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                                RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
            paste(level, site, box, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Des grottes naturelles s'ouvraient dans la butte, au pied de l'arbre, en trous beants (capture de Luc du 25 decembre 2026) : chaque
     * colonne creuse sous la surface voulue est rebouchee jusqu'au premier bloc de terrain. Entree et salles du plan ne sont pas touchees.
     */
    private static void closeMouths(WorldGenLevel level, DungeonSite site, DungeonPlan plan, BoundingBox box, int flags) {
        final BlockState rock = BuiltInRegistries.BLOCK.get(TheRift.id("rift_slate")).defaultBlockState(), ash = BuiltInRegistries.BLOCK.get(TheRift.id("rift_ash")).defaultBlockState();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), site.cx() - DungeonSite.REACH); x <= Math.min(box.maxX(), site.cx() + DungeonSite.REACH); x++) {
            for (int z = Math.max(box.minZ(), site.cz() - DungeonSite.REACH); z <= Math.min(box.maxZ(), site.cz() + DungeonSite.REACH); z++) {
                final int lx = site.localX(x, z), lz = site.localZ(x, z);
                final int top = (int) Math.floor(GiantTerrain.calmForest(x, z));
                int y = top;
                while (y > DungeonSite.BASE && plan.code(lx, y - DungeonSite.BASE, lz) == DungeonPlan.NOTHING && !level.getBlockState(pos.set(x, y, z)).is(DungeonRebuild.TERRAIN)) {
                    y--;
                }
                // une marche d'un bloc est le relief normal ; une mare se garde
                if (top - y < 2 || !level.getBlockState(pos.set(x, top, z)).getFluidState().isEmpty() || !level.getBlockState(pos.set(x, top - 1, z)).getFluidState().isEmpty()) {
                    continue;
                }
                for (int h = y + 1; h <= top; h++) {
                    final BlockState old = level.getBlockState(pos.set(x, h, z));
                    if (old.isAir() || old.canBeReplaced() || !old.getFluidState().isEmpty() || !old.isSolid()) {
                        level.setBlock(pos, h > top - 2 ? ash : rock, flags);
                    }
                }
            }
        }
    }

    /** Recopie la part du plan comprise dans {@code box} : a la generation, ou pour refaire un donjon sur place. */
    static void paste(WorldGenLevel level, DungeonSite site, BoundingBox box, int flags) {
        final DungeonPlan plan = ForestDungeon.plan(site);
        final BlockState[] states = new BlockState[plan.paletteSize()];
        for (short i = 0; i < states.length; i++) {
            states[i] = site.orient(plan.state(i));
        }
        final BlockState rock = BuiltInRegistries.BLOCK.get(TheRift.id("rift_slate")).defaultBlockState();
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                final int lx = site.localX(x, z), lz = site.localZ(x, z);
                for (int y = DungeonPlan.MIN_Y; y < DungeonPlan.MIN_Y + DungeonPlan.SIZE_Y; y++) {
                    final short code = plan.code(lx, y, lz);
                    if (code == DungeonPlan.NOTHING) {
                        continue;
                    }
                    pos.set(x, DungeonSite.BASE + y, z);
                    final BlockState old = level.getBlockState(pos);
                    if (code == DungeonPlan.SHELL) {
                        if (old.isAir() || old.canBeReplaced() || !old.getFluidState().isEmpty()) {
                            level.setBlock(pos, rock, flags);
                        }
                        continue;
                    }
                    final BlockState state = states[code];
                    if (state != old) {
                        level.setBlock(pos, state, flags);
                    }
                    if (state.getBlock() instanceof WallBlock || state.getBlock() instanceof PipeBlock
                            || state.getBlock() instanceof CrossCollisionBlock) {
                        level.getChunk(pos).markPosForPostprocessing(pos);
                    }
                }
            }
        }
        closeMouths(level, site, plan, box, flags);
        plan.chests.forEach((at, table) -> {
            final BlockPos p = site.toWorld(at);
            if (box.isInside(p)) {
                RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(site.seed() ^ at.asLong()), p,
                        ResourceKey.create(Registries.LOOT_TABLE, table));
            }
        });
        for (var entry : plan.generators.entrySet()) {
            final BlockPos p = site.toWorld(entry.getKey());
            if (box.isInside(p) && level.getBlockEntity(p) instanceof CreatureGeneratorBlockEntity cage) {
                cage.setCreature(entry.getValue(), entry.getKey().getX() < 95 && entry.getKey().getZ() < 95 ? 30 : 14);
            }
        }
    }
}

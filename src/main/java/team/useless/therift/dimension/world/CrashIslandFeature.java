package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.TerrainContent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.Fluids;

/**
 * Feature {@code therift:crash_island} (only in the biome {@code therift:crash_island}): places, when each chunk of the
 * footprint is generated, the share of the island tile that falls in that chunk. Origin of the island: {@link
 * RiftWorld#ISLAND_ORIGIN} (multiple of 16: one chunk = a single tile). The markers (DATA structure blocks) are
 * replaced as in {@link CrashIsland#place} and recorded in {@link RiftWorldData}.
 */
public final class CrashIslandFeature extends Feature<NoneFeatureConfiguration> {

    public CrashIslandFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        final WorldGenLevel level = context.level();
        final int minX = context.origin().getX() & ~15;
        final int minZ = context.origin().getZ() & ~15;
        final int lx = minX - RiftWorld.ISLAND_ORIGIN.getX();
        final int lz = minZ - RiftWorld.ISLAND_ORIGIN.getZ();
        if (lx < 0 || lz < 0 || lx >= RiftWorld.ISLAND_SX || lz >= RiftWorld.ISLAND_SZ) {
            return false;
        }
        final int i = lx / CrashIsland.TILE, j = lz / CrashIsland.TILE;
        final StructureTemplate tile = CrashIsland.tileForGeneration(level.getLevel().getStructureManager(), i, j);
        if (tile == null) {
            return false;
        }
        final BlockPos at = RiftWorld.ISLAND_ORIGIN.offset(i * CrashIsland.TILE, 0, j * CrashIsland.TILE);
        final BoundingBox box = new BoundingBox(minX, level.getMinBuildHeight(), minZ, minX + 15,
                level.getMaxBuildHeight() - 1, minZ + 15);
        final StructurePlaceSettings settings = new StructurePlaceSettings().setBoundingBox(box).setIgnoreEntities(false);
        tile.placeInWorld(level, at, at, settings, context.random(), Block.UPDATE_CLIENTS);
        for (StructureTemplate.StructureBlockInfo info : tile.filterBlocks(at, settings, Blocks.WATER)) {
            if (box.isInside(info.pos())) {
                level.scheduleTick(info.pos(), Fluids.WATER, 1);
            }
        }
        for (StructureTemplate.StructureBlockInfo info : tile.filterBlocks(at, settings, TerrainContent.RIFT_WATER_BLOCK.get())) {
            if (box.isInside(info.pos())) {
                level.scheduleTick(info.pos(), TerrainContent.RIFT_WATER.get(), 1);
            }
        }
        for (StructureTemplate.StructureBlockInfo info : tile.filterBlocks(at, settings, Blocks.STRUCTURE_BLOCK)) {
            if (box.isInside(info.pos()) && info.nbt() != null
                    && info.nbt().getString("metadata").startsWith(TheRift.MOD_ID + ":")) {
                final String id = info.nbt().getString("metadata");
                level.setBlock(info.pos(), CrashIsland.replacement(id), Block.UPDATE_CLIENTS);
                RiftWorldData.markLater(id, info.pos().immutable());
            }
        }
        CrashIsland.chunkDone(i, j);
        return true;
    }
}

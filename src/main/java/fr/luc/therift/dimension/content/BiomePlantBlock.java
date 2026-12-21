package fr.luc.therift.dimension.content;

import com.mojang.serialization.MapCodec;
import fr.luc.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Plante des biomes de The Rift (fleurs, herbe doree, buisson mort, fougere, bulbe, champignon de cendre, pousses de
 * cristal) : posee sur les sols des biomes (tag {@code therift:biome_soil}, qui contient {@code therift:rift_soil}).
 */
public class BiomePlantBlock extends BushBlock {
    public static final TagKey<Block> BIOME_SOIL = TagKey.create(Registries.BLOCK, TheRift.id("biome_soil"));
    public static final VoxelShape FLOWER = box(5, 0, 5, 11, 10, 11);
    public static final VoxelShape GRASS = box(2, 0, 2, 14, 13, 14);
    public static final VoxelShape SMALL = box(4, 0, 4, 12, 8, 12);
    public static final MapCodec<BiomePlantBlock> CODEC = simpleCodec(p -> new BiomePlantBlock(p, GRASS));

    private final VoxelShape shape;

    public BiomePlantBlock(Properties properties, VoxelShape shape) {
        super(properties);
        this.shape = shape;
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BIOME_SOIL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Vec3 offset = state.getOffset(level, pos);
        return shape.move(offset.x, offset.y, offset.z);
    }
}

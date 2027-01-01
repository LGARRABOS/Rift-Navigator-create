package fr.luc.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Couchette de naufrage : un lit de Minecraft (sommeil, reapparition, habitants) dessine par un modele. Son entite de bloc est vide :
 * celle des lits refuse les blocs des mods, et sans aucune, Minecraft signale chaque couchette d'une structure au journal.
 */
public class BunkBlock extends BedBlock {
    public BunkBlock(DyeColor color, Properties properties) {
        super(color, properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BlockEntity(RiggingContent.BUNK.get(), pos, state) {
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}

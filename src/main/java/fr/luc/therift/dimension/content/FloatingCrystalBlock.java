package fr.luc.therift.dimension.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Cristal flottant : mine par un joueur, ce qu'il donne s'envole lentement au lieu de tomber (objets sans gravite,
 * pousses vers le haut, freines par l'air) ; il faut les rattraper. Casse autrement (explosion, piston), il donne
 * son butin normalement.
 */
public class FloatingCrystalBlock extends Block {

    public FloatingCrystalBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity,
                              ItemStack tool) {
        if (!(level instanceof ServerLevel server)) {
            super.playerDestroy(level, player, pos, state, blockEntity, tool);
            return;
        }
        player.awardStat(Stats.BLOCK_MINED.get(this));
        player.causeFoodExhaustion(0.005f);
        for (ItemStack drop : getDrops(state, server, pos, blockEntity, player, tool)) {
            ItemEntity item = new ItemEntity(server, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop,
                    (server.random.nextDouble() - 0.5) * 0.04, 0.12, (server.random.nextDouble() - 0.5) * 0.04);
            item.setNoGravity(true);
            item.setDefaultPickUpDelay();
            server.addFreshEntity(item);
        }
        state.spawnAfterBreak(server, pos, tool, true);
        server.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12,
                0.3, 0.3, 0.3, 0.02);
    }
}

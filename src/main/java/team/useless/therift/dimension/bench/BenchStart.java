package team.useless.therift.dimension.bench;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.RiggingContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** The first workbench has no recipe to look for: an ordinary crafting table, clicked with a crystal shard, rift dust or a brass ingot, becomes one. */
public final class BenchStart {
    private static final TagKey<Item> SPARKS = TagKey.create(Registries.ITEM, TheRift.id("bench_sparks"));

    private BenchStart() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BenchStart::onUse);
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        final Level level = event.getLevel();
        final BlockPos pos = event.getPos();
        final Player player = event.getEntity();
        final ItemStack spark = event.getItemStack();
        if (!spark.is(SPARKS) || !level.getBlockState(pos).is(Blocks.CRAFTING_TABLE) || player.isSecondaryUseActive() || player.isSpectator()
                || !player.mayUseItemAt(pos, event.getFace() == null ? Direction.UP : event.getFace(), spark) || !level.mayInteract(player, pos)) {
            return;
        }
        if (level instanceof ServerLevel server && !turn(server, pos, player, spark)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }

    private static boolean turn(ServerLevel level, BlockPos pos, Player player, ItemStack spark) {
        final BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlock(pos, RiggingContent.WORKBENCH.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, player.getDirection().getOpposite()),
                Block.UPDATE_ALL);
        // claims, spawn and the starting island decide, as for a block that is placed
        if (EventHooks.onBlockPlace(player, before, Direction.UP)) {
            before.restore(Block.UPDATE_ALL);
            return false;
        }
        spark.consume(1, player);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 0.9f);
        level.playSound(null, pos, SoundEvents.VILLAGER_WORK_FLETCHER, SoundSource.BLOCKS, 0.8f, 1);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 14, 0.35, 0.15, 0.35, 0.03);
        return true;
    }
}

package team.useless.therift.dimension.dungeon;

import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Tomb of the crypts, in the first room of the quarter: after the victory, touching the effigy opens the staircase going down to the forgotten
 * workshop, where the rematch awaits ({@link CryptArena}). Nothing leads to it and it does not open by itself (the team's choice, 26 December 2026):
 * the room is what signals it ({@link ForestRooms}).
 */
public final class DungeonTomb {
    private DungeonTomb() {
    }

    /** A cell of the effigy (5 x 3, three blocks high). */
    static boolean isTomb(DungeonPlan plan, BlockPos local) {
        if (plan.tomb == null) {
            return false;
        }
        final BlockPos d = local.subtract(plan.tomb);
        // it lies one way or the other: what does not belong to it is empty in the plan
        return Math.abs(d.getY()) <= 1 && Math.abs(d.getX()) <= 2 && Math.abs(d.getZ()) <= 2
                && plan.code(local.getX(), local.getY(), local.getZ()) > DungeonPlan.AIR;
    }

    static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !RiftWorld.isRift(level) || event.isCanceled()) {
            return;
        }
        final DungeonSite site = DungeonSite.at(event.getPos().getX(), event.getPos().getZ());
        if (site == null) {
            return;
        }
        final DungeonPlan plan = ForestDungeon.plan(site);
        final BlockPos local = site.toLocal(event.getPos());
        final DungeonData.State state = DungeonData.get(level).of(site);
        if (state.tomb || !isTomb(plan, local) || !DungeonRules.same(level, event.getPos(), plan, local)) {
            return;
        }
        DungeonHeart.stop(event);
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!state.defeated) {
            NoticePayload.show(event.getEntity(), Component.translatable("message.therift.tomb_sealed"));
            return;
        }
        open(level, site);
    }

    /** The effigy vanishes and uncovers the staircase. */
    static void open(ServerLevel level, DungeonSite site) {
        final DungeonPlan plan = ForestDungeon.plan(site);
        final DungeonData data = DungeonData.get(level);
        data.of(site).tomb = true;
        data.setDirty();
        for (BlockPos p : BlockPos.betweenClosed(plan.tomb.offset(-2, -1, -2), plan.tomb.offset(2, 1, 2))) {
            final BlockPos pos = site.toWorld(p);
            if (isTomb(plan, p) && DungeonRules.same(level, pos, plan, p)) {
                level.levelEvent(2001, pos, Block.getId(level.getBlockState(pos)));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        CryptArena.openStairs(level, site);
        final BlockPos tomb = site.toWorld(plan.tomb);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, tomb.getX() + 0.5, tomb.getY(), tomb.getZ() + 0.5, 60, 1.5, 0.8, 1.5, 0.1);
        level.playSound(null, tomb, SoundContent.PUZZLE_SOLVED.get(), SoundSource.BLOCKS, 2f, 0.6f);
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(tomb, 40)) {
                NoticePayload.show(player, Component.translatable("message.therift.tomb_open"));
            }
        }
        TheRift.LOGGER.info("Escalier des cryptes ouvert dans le donjon en {} {}", site.cx(), site.cz());
    }
}

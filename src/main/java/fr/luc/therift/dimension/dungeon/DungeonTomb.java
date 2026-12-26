package fr.luc.therift.dimension.dungeon;

import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * Tombeau des cryptes, dans la premiere salle du quartier : apres la victoire, toucher le gisant ouvre l'escalier qui descend
 * a l'atelier oublie, ou attend le match retour ({@link CryptArena}). Rien n'y mene et il ne s'ouvre pas seul (choix de Luc, 26 decembre 2026) :
 * c'est la salle qui le signale ({@link ForestRooms}).
 */
public final class DungeonTomb {
    private DungeonTomb() {
    }

    /** Une case du gisant (5 x 3, trois blocs de haut). */
    static boolean isTomb(DungeonPlan plan, BlockPos local) {
        if (plan.tomb == null) {
            return false;
        }
        final BlockPos d = local.subtract(plan.tomb);
        // il est couche dans un sens ou dans l'autre : ce qui n'est pas a lui est vide dans le plan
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

    /** Le gisant s'efface et decouvre l'escalier. */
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

package fr.luc.therift.dimension.dungeon;

import fr.luc.therift.dimension.content.DungeonContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.content.DungeonMechanismBlock;
import fr.luc.therift.dimension.content.DungeonMechanismBlock.State;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Coeur du temple ({@link DungeonHeart}) : montre l'avancement et defait la grande porte. Pose ailleurs, il ne fait rien. */
public final class DungeonMechanismBlockEntity extends BlockEntity {
    public DungeonMechanismBlockEntity(BlockPos pos, BlockState state) {
        super(DungeonContent.DUNGEON_MECHANISM_BE.get(), pos, state);
    }

    /** Distance au sceau ou la grande porte est deja defaite. */
    private double opened;

    private static BlockPos door(DungeonSite site) {
        return site.toWorld(127, ForestDungeon.H2 + 5, 127);
    }

    public void tick() {
        final long time = level.getGameTime();
        if (time % 2 != 0 || !(level instanceof ServerLevel server) || !RiftWorld.isRift(level)) {
            return;
        }
        final DungeonSite site = DungeonSite.at(worldPosition.getX(), worldPosition.getZ());
        if (site == null || !site.toLocal(worldPosition).equals(ForestDungeon.MECHANISM)) {
            return;
        }
        final DungeonData.State state = DungeonData.get(server).of(site);
        if (state.open && opened < 12) {
            openDoor(server, site);
        } else if (!state.open) {
            opened = 0;
        }
        if (time % 10 == 0 && !state.defeated && level.hasNearbyAlivePlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 48)) {
            DungeonHeart.refresh(server, site, state);
            DungeonHeart.sparks(server, site, state);
        }
    }

    /** La grande porte se defait en anneaux, du sceau vers les bords. Reprend apres un redemarrage. */
    private void openDoor(ServerLevel server, DungeonSite site) {
        final double from = opened;
        opened += 0.25;
        final DungeonPlan plan = ForestDungeon.plan(site);
        boolean any = false;
        for (var cell : ForestDungeon.DOOR.entrySet()) {
            final BlockPos local = cell.getKey();
            if (cell.getValue() < from || cell.getValue() >= opened) {
                continue;
            }
            final BlockPos pos = site.toWorld(local);
            final BlockState state = level.getBlockState(pos);
            final short code = plan.code(local.getX(), local.getY(), local.getZ());
            if (code > DungeonPlan.AIR && state.is(plan.state(code).getBlock())) {
                any = true;
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5,
                        pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.05);
                server.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.08);
            }
        }
        if (any && level.getGameTime() % 8 == 0) {
            level.playSound(null, door(site), SoundContent.DUNGEON_MECHANISM_REPAIRED.get(), SoundSource.BLOCKS, 1.5f, 0.5f + (float) opened * 0.06f);
        }
    }
}

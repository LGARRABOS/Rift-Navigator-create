package team.useless.therift.navigation.rift;

import team.useless.therift.TheRift;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.navigation.jump.JumpService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Passage of a lone entity (outside a ship) through an open departure rift: it comes out above the target anchor, at
 * the same place in the plane of the rift, with its speed. Same dimension or not.
 */
public final class EntityTransit {

    private EntityTransit() {
    }

    /**
     * @param offset offset from the centre of the rift, in its plane
     * @param side   direction of crossing along the normal (sign)
     */
    static void send(ServerLevel from, Entity entity, RiftEntity rift, Vec3 offset, double side) {
        final MinecraftServer server = from.getServer();
        final AnchorRecord anchor = rift.anchorId() == null ? null : AnchorRegistry.get(server).get(rift.anchorId());
        final ServerLevel target = anchor == null ? null : server.getLevel(anchor.dimension);
        final Vec3 arrival = anchor == null ? null : JumpService.arrivalPoint(server, anchor);
        if (target == null || arrival == null) {
            return;
        }
        final Vec3 n = rift.normal().scale(Math.signum(side == 0 ? 1 : side));
        final Vec3 dest = arrival.add(offset).add(n.scale(1.5)).subtract(0, entity.getBbHeight() / 2, 0);
        final BlockPos pos = BlockPos.containing(dest);
        target.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(pos), 1, pos);
        target.getChunk(pos);

        from.sendParticles(ParticleTypes.REVERSE_PORTAL, entity.getX(), entity.getY() + entity.getBbHeight() / 2,
                entity.getZ(), 20, 0.3, 0.3, 0.3, 0.05);
        // Player going through on foot (or riding): vortex instead of the loading screen.
        final int distance = (int) entity.position().distanceTo(dest);
        if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
            team.useless.therift.navigation.jump.Passage.announce(player, distance, target != from);
        }
        for (Entity passenger : entity.getIndirectPassengers()) {
            if (passenger instanceof net.minecraft.server.level.ServerPlayer player) {
                team.useless.therift.navigation.jump.Passage.announce(player, distance, target != from);
            }
        }
        final Entity moved = entity.changeDimension(new DimensionTransition(target, dest, entity.getDeltaMovement(),
                entity.getYRot(), entity.getXRot(), DimensionTransition.DO_NOTHING));
        if (moved == null) {
            TheRift.LOGGER.warn("{} n'a pas pu traverser la faille", entity.getName().getString());
            return;
        }
        moved.resetFallDistance();
        target.sendParticles(ParticleTypes.REVERSE_PORTAL, dest.x, dest.y + moved.getBbHeight() / 2, dest.z,
                30, 0.4, 0.4, 0.4, 0.08);
        target.playSound(null, dest.x, dest.y, dest.z, team.useless.therift.navigation.content.RiftSounds.RIFT_TRANSIT.get(),
                SoundSource.NEUTRAL, 1.0f, 1.0f);
    }
}

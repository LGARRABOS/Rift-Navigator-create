package fr.luc.therift.navigation.rift;

import fr.luc.therift.TheRift;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import fr.luc.therift.navigation.jump.JumpService;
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
 * Passage d'une entite isolee (hors vaisseau) par une faille de depart ouverte : elle ressort au-dessus de l'ancre
 * visee, au meme endroit du plan de la faille, avec sa vitesse. Meme dimension ou non.
 */
public final class EntityTransit {

    private EntityTransit() {
    }

    /**
     * @param offset ecart au centre de la faille, dans son plan
     * @param side   sens de traversee le long de la normale (signe)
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
        // Joueur qui traverse a pied (ou monte) : vortex au lieu de l'ecran de chargement.
        final int distance = (int) entity.position().distanceTo(dest);
        if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
            fr.luc.therift.navigation.jump.Passage.announce(player, distance, target != from);
        }
        for (Entity passenger : entity.getIndirectPassengers()) {
            if (passenger instanceof net.minecraft.server.level.ServerPlayer player) {
                fr.luc.therift.navigation.jump.Passage.announce(player, distance, target != from);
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
        target.playSound(null, dest.x, dest.y, dest.z, fr.luc.therift.navigation.content.RiftSounds.RIFT_TRANSIT.get(),
                SoundSource.NEUTRAL, 1.0f, 1.0f);
    }
}

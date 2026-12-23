package fr.luc.therift.navigation.anchor;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Ancres embarquees (vaisseau-mere, ancre connecteur sur un vaisseau) : recopie dans la fiche la position du bloc
 * dans le monde, le haut du vaisseau et son identifiant Sable. Les sauts lisent la fiche au moment du saut : l'arrivee
 * suit donc le vaisseau. Sans mise a jour (vaisseau decharge ou desassemble), l'ancre devient
 * indisponible apres {@link AnchorRules#MOTHERSHIP_STALE_TICKS}.
 */
public final class MobileAnchors {

    private MobileAnchors() {
    }

    /** Ancre connecteur au sol : si son vaisseau vient d'etre desassemble, elle redevient une ancre fixe, a cet endroit. */
    public static void landed(ServerLevel level, BlockPos pos, @Nullable AnchorRecord record) {
        if (record == null || !record.mobile && record.mothership == null && record.pos.equals(pos)
                && record.dimension == level.dimension()) {
            return;
        }
        record.mobile = false;
        record.mothership = null;
        record.dimension = level.dimension();
        record.pos = pos.immutable();
        record.blockPos = pos.immutable();
        AnchorRegistry.get(level.getServer()).setDirty();
    }

    /** A appeler deux fois par seconde cote serveur pour un bloc d'ancre embarquee. */
    public static void track(ServerLevel level, BlockPos blockPos, @Nullable AnchorRecord record) {
        if (record == null || !(Sable.HELPER.getContaining(level, blockPos) instanceof ServerSubLevel ship)
                || ship.isRemoved()) {
            return;
        }
        final Vec3 world = Sable.HELPER.projectOutOfSubLevel(level, Vec3.atCenterOf(blockPos));
        final BlockPos pos = BlockPos.containing(world);
        final boolean moved = record.dimension != level.dimension() || !record.pos.equals(pos)
                || !ship.getUniqueId().equals(record.mothership) || !blockPos.equals(record.blockPos);
        record.dimension = level.dimension();
        record.pos = pos;
        record.blockPos = blockPos.immutable();
        record.mothership = ship.getUniqueId();
        record.topY = ship.boundingBox().maxY();
        record.lastSeen = level.getServer().overworld().getGameTime();
        if (moved) {
            AnchorRegistry.get(level.getServer()).setDirty();
        }
    }
}

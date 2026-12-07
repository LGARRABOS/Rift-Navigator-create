package fr.luc.riftnavigator.warp;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelData;
import dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelSerializer;
import fr.luc.riftnavigator.RiftNavigator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/**
 * Lecture et ecriture d'un sous-niveau Sable complet (pose, blocs, entites de bloc, donnees physiques) en NBT, pour les
 * instantanes de secours ({@link ShipSnapshots}). Seul endroit qui depend du format de sauvegarde de Sable.
 * <p>
 * On appelle le serialiseur de Sable ({@code SubLevelSerializer}), celui de ses propres sauvegardes : l'etiquette
 * contient l'UUID, le plot (sections de blocs, entites de bloc, coordonnees du plot), la pose, la boite englobante, le
 * nom et les donnees utilisateur. A la lecture, Sable reprend le meme plot ({@code plot_x}, {@code plot_z}) : la
 * restauration echoue (et renvoie faux) si ce plot est encore occupe, c'est-a-dire si le vaisseau existe encore.
 */
final class SableSnapshotIO {

    private SableSnapshotIO() {
    }

    /** Serialise un sous-niveau, avec sa pose dans le monde. */
    static CompoundTag write(ServerSubLevel subLevel) {
        final SubLevelData data = SubLevelSerializer.toData(subLevel, List.of());
        return data.fullTag().copy();
    }

    /** Recree un sous-niveau a partir de {@link #write}, a la pose enregistree, immobile. */
    static boolean read(ServerLevel level, CompoundTag data) {
        final CompoundTag tag = data.copy();
        // Une restauration remet le vaisseau a l'arret.
        tag.remove("linear_velocity");
        tag.remove("angular_velocity");
        final ServerSubLevel subLevel = SubLevelSerializer.fullyLoad(level, SubLevelSerializer.fromData(tag));
        if (subLevel == null) {
            RiftNavigator.LOGGER.error("Sous-niveau {} non recree (plot occupe ou donnees invalides)",
                    tag.hasUUID("uuid") ? tag.getUUID("uuid") : "?");
            return false;
        }
        return true;
    }
}

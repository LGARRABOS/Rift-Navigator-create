package fr.luc.riftnavigator.network;

import fr.luc.riftnavigator.RiftNavigator;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Serveur vers client : resultat du scan d'un emplacement d'ancre (voir {@link fr.luc.riftnavigator.anchor.AnchorScan}).
 *
 * @param pos          position ou l'ancre serait posee
 * @param arrivalY     altitude du centre du portail, a la hauteur par defaut
 * @param width        cote du portail maximal du tier
 * @param depth        hauteur du volume controle
 * @param space        {@link #SPACE_FREE}, {@link #SPACE_BLOCKED} ou {@link #SPACE_UNKNOWN}
 * @param obstacle     premier bloc genant, si l'espace est bloque
 * @param limits       cle de traduction du probleme de plafond / dimension, ou vide
 * @param neighbor     nom et code de l'ancre trop proche, ou vide
 * @param neighborDist distance a cette ancre
 * @param spacing      espacement minimal entre ancres
 * @param loaded       vrai si tous les chunks du volume sont charges
 */
public record AnchorScanPayload(BlockPos pos, int tier, int arrivalY, int width, int depth, int space, BlockPos obstacle,
                                String limits, String neighbor, int neighborDist, int spacing, boolean loaded)
        implements CustomPacketPayload {

    public static final int SPACE_FREE = 0;
    public static final int SPACE_BLOCKED = 1;
    public static final int SPACE_UNKNOWN = 2;

    public static final Type<AnchorScanPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RiftNavigator.MOD_ID, "anchor_scan"));

    public static final StreamCodec<FriendlyByteBuf, AnchorScanPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBlockPos(p.pos());
                buf.writeVarInt(p.tier());
                buf.writeVarInt(p.arrivalY());
                buf.writeVarInt(p.width());
                buf.writeVarInt(p.depth());
                buf.writeVarInt(p.space());
                buf.writeBlockPos(p.obstacle());
                buf.writeUtf(p.limits());
                buf.writeUtf(p.neighbor());
                buf.writeVarInt(p.neighborDist());
                buf.writeVarInt(p.spacing());
                buf.writeBoolean(p.loaded());
            },
            buf -> new AnchorScanPayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt(), buf.readBlockPos(), buf.readUtf(), buf.readUtf(),
                    buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));

    public boolean spaceOk() {
        return space == SPACE_FREE;
    }

    public boolean limitsOk() {
        return limits.isEmpty();
    }

    public boolean neighborsOk() {
        return neighbor.isEmpty();
    }

    public boolean allOk() {
        return spaceOk() && limitsOk() && neighborsOk() && loaded;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package team.useless.therift.navigation.network;

import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server to client: result of the scan of an anchor spot (see {@link team.useless.therift.navigation.anchor.AnchorScan}).
 * @param pos          position where the anchor would be placed
 * @param arrivalY     altitude of the portal's centre, at the default height
 * @param width        side of the tier's maximum portal
 * @param depth        height of the checked volume
 * @param space        {@link #SPACE_FREE}, {@link #SPACE_BLOCKED} or {@link #SPACE_UNKNOWN}
 * @param obstacle     first block in the way, if the space is blocked
 * @param limits       translation key of the ceiling / dimension problem, or empty
 * @param neighbor     name and code of the anchor that is too close, or empty
 * @param neighborDist distance to that anchor
 * @param spacing      minimum spacing between anchors
 * @param loaded       true if all the chunks of the volume are loaded
 */
public record AnchorScanPayload(BlockPos pos, int tier, int arrivalY, int width, int depth, int space, BlockPos obstacle,
                                String limits, String neighbor, int neighborDist, int spacing, boolean loaded)
        implements CustomPacketPayload {

    public static final int SPACE_FREE = 0;
    public static final int SPACE_BLOCKED = 1;
    public static final int SPACE_UNKNOWN = 2;

    public static final Type<AnchorScanPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, "anchor_scan"));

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

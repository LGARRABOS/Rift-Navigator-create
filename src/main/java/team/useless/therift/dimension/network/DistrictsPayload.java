package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/** Server to client, on entering The Rift: where the quarters of the village are. Their state follows in {@link DistrictStatePayload}, in the same order. */
public record DistrictsPayload(List<Shape> shapes) implements CustomPacketPayload {
    /** @param mask one row per z, {@code #} inside; empty = the whole box */
    public record Shape(String id, String service, BoundingBox box, List<String> mask, BlockPos heart, int color, List<BlockPos> useful) {
    }

    public static final Type<DistrictsPayload> TYPE = new Type<>(TheRift.id("districts"));

    public static final StreamCodec<FriendlyByteBuf, DistrictsPayload> CODEC = StreamCodec.of((buf, p) -> buf.writeCollection(p.shapes, (out, shape) -> {
        out.writeUtf(shape.id);
        out.writeUtf(shape.service);
        out.writeBlockPos(new BlockPos(shape.box.minX(), shape.box.minY(), shape.box.minZ()));
        out.writeBlockPos(new BlockPos(shape.box.maxX(), shape.box.maxY(), shape.box.maxZ()));
        out.writeCollection(shape.mask, FriendlyByteBuf::writeUtf);
        out.writeBlockPos(shape.heart);
        out.writeInt(shape.color);
        out.writeCollection(shape.useful, (buffer, pos) -> buffer.writeBlockPos(pos));
    }), buf -> new DistrictsPayload(buf.readCollection(ArrayList::new, in -> new Shape(in.readUtf(), in.readUtf(), BoundingBox.fromCorners(in.readBlockPos(), in.readBlockPos()),
            in.readCollection(ArrayList::new, FriendlyByteBuf::readUtf), in.readBlockPos(), in.readInt(), in.readCollection(ArrayList::new, buffer -> buffer.readBlockPos())))));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

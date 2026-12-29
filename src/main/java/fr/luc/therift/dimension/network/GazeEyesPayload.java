package fr.luc.therift.dimension.network;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.GiantIslands;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Serveur vers client : yeux qui gardent les iles fermees autour du joueur ({@code rift/BiomeGaze}). Le contour de chaque ile est donne en
 * clair ; sa graine, qui trahirait celle du monde, reste au serveur.
 *
 * @param freed biome qui vient de s'ouvrir (la scene de l'oeil qui se ferme), ou une chaine vide
 */
public record GazeEyesPayload(List<Eye> eyes, String freed) implements CustomPacketPayload {
    public static final Type<GazeEyesPayload> TYPE = new Type<>(TheRift.id("gaze_eyes"));

    /** Une ile : centre, rayon, contour. */
    public record Eye(int x, int z, double radius, GiantIslands.Shape shape) {
        public static Eye of(GiantIslands.Island island) {
            return new Eye(island.x(), island.z(), island.radius(), island.shape());
        }

        /** Blocs depuis la limite du biome, negatif dehors. */
        public double depth(double px, double pz) {
            return (GiantIslands.contour(px - x, pz - z, radius, shape) - GiantIslands.BORDER) * radius;
        }
    }

    public static final StreamCodec<FriendlyByteBuf, GazeEyesPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeCollection(p.eyes(), (b, e) -> {
                    b.writeInt(e.x());
                    b.writeInt(e.z());
                    final GiantIslands.Shape s = e.shape();
                    for (double v : new double[]{e.radius(), s.a2(), s.p2(), s.a3(), s.p3(), s.a5(), s.p5(), s.a9(), s.p9(), s.a17(), s.p17()}) {
                        b.writeDouble(v);
                    }
                });
                buf.writeUtf(p.freed());
            },
            buf -> new GazeEyesPayload(buf.readList(b -> new Eye(b.readInt(), b.readInt(), b.readDouble(), new GiantIslands.Shape(b.readDouble(), b.readDouble(),
                    b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble()))), buf.readUtf()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package fr.luc.therift.dimension.respawn;

import fr.luc.therift.TheRift;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Serveur vers client : pierres d'eveil connues du joueur dans son monde. {@code open} : ouvrir la carte, sinon seulement la mettre a jour. */
public record WakingMapPayload(boolean open, List<Stone> stones) implements CustomPacketPayload {
    public static final Type<WakingMapPayload> TYPE = new Type<>(TheRift.id("waking_map"));

    /**
     * @param name  nom donne par le joueur, vide sans nom
     * @param owner nom de qui l'a posee, vide pour une pierre du jeu
     * @param mine  posee par ce joueur
     * @param home  il y reapparait
     */
    public record Stone(String key, BlockPos pos, String name, String owner, boolean mine, boolean home) {
        static final StreamCodec<ByteBuf, Stone> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Stone::key, BlockPos.STREAM_CODEC, Stone::pos,
                ByteBufCodecs.STRING_UTF8, Stone::name, ByteBufCodecs.STRING_UTF8, Stone::owner, ByteBufCodecs.BOOL, Stone::mine, ByteBufCodecs.BOOL, Stone::home, Stone::new);
    }

    public static final StreamCodec<ByteBuf, WakingMapPayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, WakingMapPayload::open,
            Stone.CODEC.apply(ByteBufCodecs.list()), WakingMapPayload::stones, WakingMapPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

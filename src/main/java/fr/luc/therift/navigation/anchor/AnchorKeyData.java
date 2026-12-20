package fr.luc.therift.navigation.anchor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.UUID;

/**
 * Contenu d'une cle d'ancre gravee (data component). Seul l'identifiant compte ; le code, le nom et le tier
 * servent a l'infobulle et peuvent etre perimes si l'ancre a ete renommee.
 */
public record AnchorKeyData(UUID anchor, String code, String name, int tier) {

    public static final Codec<AnchorKeyData> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("anchor").forGetter(AnchorKeyData::anchor),
            Codec.STRING.fieldOf("code").forGetter(AnchorKeyData::code),
            Codec.STRING.fieldOf("name").forGetter(AnchorKeyData::name),
            Codec.INT.fieldOf("tier").forGetter(AnchorKeyData::tier)
    ).apply(i, AnchorKeyData::new));

    public static final StreamCodec<ByteBuf, AnchorKeyData> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, AnchorKeyData::anchor,
            ByteBufCodecs.STRING_UTF8, AnchorKeyData::code,
            ByteBufCodecs.STRING_UTF8, AnchorKeyData::name,
            ByteBufCodecs.VAR_INT, AnchorKeyData::tier,
            AnchorKeyData::new);

    public static AnchorKeyData of(AnchorRecord record) {
        return new AnchorKeyData(record.id, record.code, record.name, record.tier);
    }
}

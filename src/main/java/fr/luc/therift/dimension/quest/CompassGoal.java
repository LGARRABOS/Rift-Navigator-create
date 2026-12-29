package fr.luc.therift.dimension.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Ce que montre une boussole de faille : l'etape ({@code message.therift.compass.<name>}) et son entree, dans The Rift. */
public record CompassGoal(String name, BlockPos pos) {
    public static final Codec<CompassGoal> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(CompassGoal::name), BlockPos.CODEC.fieldOf("pos").forGetter(CompassGoal::pos)).apply(i, CompassGoal::new));
    public static final StreamCodec<ByteBuf, CompassGoal> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, CompassGoal::name, BlockPos.STREAM_CODEC, CompassGoal::pos, CompassGoal::new);

    public Component title() {
        return Component.translatable("message.therift.compass." + name);
    }
}

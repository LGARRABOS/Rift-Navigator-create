package team.useless.therift.dimension.bench;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * Specialised benches that replace the crafting table for the items of the mod (asked by the team, 1 January 2027), with the tabs of their screen. Same names in
 * {@code tools/bench.py}.
 */
public enum Bench implements StringRepresentable {
    CASTAWAY("wood", "blocks", "canvas", "furniture", "supplies"),
    FORGE("materials", "tools", "armor"),
    NAVIGATION("travel", "ship"),
    MECHANIC("machines", "parts");

    public static final Codec<Bench> CODEC = StringRepresentable.fromEnum(Bench::values);
    public static final StreamCodec<ByteBuf, Bench> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Bench::ordinal);

    public final List<String> tabs;

    Bench(String... tabs) {
        this.tabs = List.of(tabs);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}

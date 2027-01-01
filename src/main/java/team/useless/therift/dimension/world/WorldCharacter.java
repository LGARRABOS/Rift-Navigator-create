package team.useless.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Density function {@code therift:world_character}: character of the ordinary islands (asked by the team on 29 December 2026: do not see the same
 * world twice). One part comes from the whole world, one part from the region (about a thousand blocks). Field {@code field}:
 * <ul>
 * <li>{@code land}: more or less land, from scattered islets to large joined islands; little less, so that trips by glider and grapple stay
 * possible;</li>
 * <li>{@code narrow} and {@code broad}: mix of two layouts, small tight islands or large, more widely spaced islands;</li>
 * <li>{@code height}: higher or lower islands, in blocks;</li>
 * <li>{@code relief}: factor of the hills and peaks, from plains to mountains.</li>
 * </ul> No effect (no land, no height, tight layout alone, relief 1) in a world from before: its already explored islands join up.
 */
public final class WorldCharacter implements DensityFunction.SimpleFunction {
    public enum Field { LAND, NARROW, BROAD, HEIGHT, RELIEF }

    public static final MapCodec<WorldCharacter> MAP_CODEC = Codec.STRING.fieldOf("field").xmap(
            s -> new WorldCharacter(Field.valueOf(s.toUpperCase(Locale.ROOT))), f -> f.field.name().toLowerCase(Locale.ROOT));
    public static final KeyDispatchDataCodec<WorldCharacter> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);

    private final Field field;

    public WorldCharacter(Field field) {
        this.field = field;
    }

    @Override
    public double compute(FunctionContext context) {
        if (!GiantIslands.isFree()) {
            return field == Field.RELIEF || field == Field.NARROW ? 1.0 : 0.0;
        }
        return switch (field) {
            case LAND -> mix(context, 1100, 801, -0.03, 0.17);
            case NARROW -> Math.sqrt(1 - breadth(context) * breadth(context));
            case BROAD -> breadth(context);
            case HEIGHT -> mix(context, 900, 802, -14, 16);
            case RELIEF -> mix(context, 700, 803, 0.35, 1.8);
        };
    }

    /** 0: the earlier layout; 0.9: large islands. The sum of the squares of the two amounts is 1, to keep as much land. */
    private static double breadth(FunctionContext context) {
        final double t = Math.clamp((mix(context, 1300, 804, 0, 1) - 0.3) / 0.4, 0.0, 1.0);
        return 0.9 * t * t * (3 - 2 * t);
    }

    /** From {@code lo} to {@code hi}: 40% for the world, 60% for the region. */
    private static double mix(FunctionContext context, double scale, long salt, double lo, double hi) {
        final double region = Math.clamp(0.5 + 0.7 * GiantTerrain.noise(context.blockX(), context.blockZ(), scale, salt), 0.0, 1.0);
        return lo + (hi - lo) * (0.4 * GiantTerrain.hash(0, 0, salt + 10) + 0.6 * region);
    }

    @Override
    public double minValue() {
        return field == Field.HEIGHT ? -14 : field == Field.LAND ? -0.03 : 0.0;
    }

    @Override
    public double maxValue() {
        return field == Field.HEIGHT ? 16 : field == Field.LAND ? 0.17 : 1.8;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}

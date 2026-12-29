package fr.luc.therift.dimension.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Fonction de densite {@code therift:world_character} : caractere des iles ordinaires (demande de Luc du 29 decembre 2026 : ne pas voir deux
 * fois le meme monde). Une part vient du monde entier, une part de la region (un millier de blocs). Champ {@code field} :
 * <ul>
 * <li>{@code land} : terre en plus ou en moins, des ilots epars aux grandes iles soudees ; peu de moins, pour que les trajets au planeur et
 * au grappin restent possibles ;</li>
 * <li>{@code narrow} et {@code broad} : dosage de deux plans, petites iles serrees ou grandes iles plus espacees ;</li>
 * <li>{@code height} : iles plus hautes ou plus basses, en blocs ;</li>
 * <li>{@code relief} : facteur des collines et des pitons, de la plaine aux montagnes.</li>
 * </ul>
 * Sans effet (ni terre, ni hauteur, plan serre seul, relief 1) dans un monde d'avant : ses iles deja explorees se raccordent.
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

    /** 0 : le plan d'avant ; 0,9 : grandes iles. La somme des carres des deux dosages vaut 1, pour garder autant de terre. */
    private static double breadth(FunctionContext context) {
        final double t = Math.clamp((mix(context, 1300, 804, 0, 1) - 0.3) / 0.4, 0.0, 1.0);
        return 0.9 * t * t * (3 - 2 * t);
    }

    /** De {@code lo} a {@code hi} : 40 % pour le monde, 60 % pour la region. */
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

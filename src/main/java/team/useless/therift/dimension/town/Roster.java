package team.useless.therift.dimension.town;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The people of the Albatros, scattered by the Creature, in the order they come back: Varga and the quarter chiefs when the town needs them, then the others
 * one by one, as long as there is a bed left and enough to eat. Names, lines, textures and portraits: {@code tools/make_town.py}; outfit: {@code
 * client/ResidentClient}.
 */
public final class Roster {
    /** @param gift trade in which they work better than the others */
    public record Person(String id, Job gift) {
    }

    static final String CAPTAIN = "varga", LUMBER = "holt", INN = "mira", GARDENS = "ferren", COURIER = "vale";

    public static final List<Person> ALL = List.of(
            new Person(CAPTAIN, Job.NONE), new Person(LUMBER, Job.LUMBER), new Person(INN, Job.INN), new Person(GARDENS, Job.GARDENS),
            new Person(COURIER, Job.COURIER), new Person("reed", Job.BUILD), new Person("brant", Job.GARDENS), new Person("sorel", Job.LUMBER),
            new Person("lowe", Job.WAREHOUSE), new Person("winter", Job.INN), new Person("ashe", Job.GARDENS), new Person("harrow", Job.BUILD),
            new Person("pike", Job.LUMBER), new Person("crane", Job.GARDENS));

    /** Crew members the Creature keeps locked up, in the order they join the town once they are free ({@link Captives}); the others find their own way. */
    public static final List<String> CAPTIVES = List.of(CAPTAIN, LUMBER, INN, GARDENS, COURIER, "reed", "lowe", "winter", "sorel");

    private Roster() {
    }

    @Nullable
    public static Person get(String id) {
        return ALL.stream().filter(p -> p.id.equals(id)).findFirst().orElse(null);
    }

    /** Who must be there before this district can be repaired, when the town is earned and not opened by a command. */
    static String keeper(String quarter) {
        return switch (quarter) {
            case "lumber" -> LUMBER;
            case "inn" -> INN;
            case "gardens" -> GARDENS;
            case "artisans", "quarry" -> "reed";
            case "market", "observatory" -> "lowe";
            case "watch", "chapel" -> "winter";
            case "port" -> "sorel";
            default -> CAPTAIN;
        };
    }

    public static boolean chief(String id) {
        return ALL.indexOf(get(id)) < 4;
    }
}

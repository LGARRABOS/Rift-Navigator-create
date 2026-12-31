package fr.luc.therift.dimension.town;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Les gens de l'Albatros, disperses par la Creature, dans l'ordre ou ils reviennent : Varga et les chefs de quartier quand la ville a besoin
 * d'eux, puis les autres un par un, tant qu'il reste un lit et de quoi manger. Noms, repliques, textures et portraits : {@code tools/make_town.py} ; tenue :
 * {@code client/ResidentClient}.
 */
public final class Roster {
    /** @param gift metier ou il travaille mieux que les autres */
    public record Person(String id, Job gift) {
    }

    static final String CAPTAIN = "varga", LUMBER = "holt", INN = "mira", GARDENS = "ferren", COURIER = "vale";

    public static final List<Person> ALL = List.of(
            new Person(CAPTAIN, Job.NONE), new Person(LUMBER, Job.LUMBER), new Person(INN, Job.INN), new Person(GARDENS, Job.GARDENS),
            new Person(COURIER, Job.COURIER), new Person("reed", Job.BUILD), new Person("brant", Job.GARDENS), new Person("sorel", Job.LUMBER),
            new Person("lowe", Job.WAREHOUSE), new Person("winter", Job.INN), new Person("ashe", Job.GARDENS), new Person("harrow", Job.BUILD),
            new Person("pike", Job.LUMBER), new Person("crane", Job.GARDENS));

    private Roster() {
    }

    @Nullable
    public static Person get(String id) {
        return ALL.stream().filter(p -> p.id.equals(id)).findFirst().orElse(null);
    }

    public static boolean chief(String id) {
        return ALL.indexOf(get(id)) < 4;
    }
}

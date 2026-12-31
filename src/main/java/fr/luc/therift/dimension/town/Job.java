package fr.luc.therift.dimension.town;

import javax.annotation.Nullable;
import java.util.Locale;

/** Metier d'un habitant. L'ordre sert a l'ecran ; la sauvegarde garde les noms. */
public enum Job {
    NONE(null), LUMBER("lumber"), INN("inn"), GARDENS("gardens"), WAREHOUSE("warehouse"), COURIER(null), BUILD(null);

    /** Quartier ou il travaille, et qu'il defend ; {@code null} : aucun en propre. */
    @Nullable
    public final String quarter;

    Job(@Nullable String quarter) {
        this.quarter = quarter;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}

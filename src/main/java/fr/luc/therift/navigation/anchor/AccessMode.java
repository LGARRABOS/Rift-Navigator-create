package fr.luc.therift.navigation.anchor;

/** Qui peut sauter vers une ancre. */
public enum AccessMode {
    /** Tout vaisseau qui a appris l'ancre (avec sa clé). */
    PUBLIC,
    /** Seulement les vaisseaux du proprietaire et ceux qu'il a coches. */
    PRIVATE;

    public static AccessMode byOrdinal(int ordinal) {
        return ordinal == PRIVATE.ordinal() ? PRIVATE : PUBLIC;
    }
}

package team.useless.therift.navigation.anchor;

/** Who can jump to an anchor. */
public enum AccessMode {
    /** Any ship that has learnt the anchor (with its key). */
    PUBLIC,
    /** Only the owner's ships and those they have ticked. */
    PRIVATE;

    public static AccessMode byOrdinal(int ordinal) {
        return ordinal == PRIVATE.ordinal() ? PRIVATE : PUBLIC;
    }
}

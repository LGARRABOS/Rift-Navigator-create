package team.useless.therift.dimension.town;

import javax.annotation.Nullable;
import java.util.Locale;

/** Trade of a resident. The order is used by the screen; the save keeps the names. */
public enum Job {
    NONE(null), LUMBER("lumber"), INN("inn"), GARDENS("gardens"), WAREHOUSE("warehouse"), COURIER(null), BUILD(null);

    /** Quarter where they work, and which they defend; {@code null}: none of their own. */
    @Nullable
    public final String quarter;

    Job(@Nullable String quarter) {
        this.quarter = quarter;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}

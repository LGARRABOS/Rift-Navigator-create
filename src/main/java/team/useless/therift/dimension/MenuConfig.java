package team.useless.therift.dimension;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Client settings: The Rift's title screen and advancement screen. The button at the top right of those screens changes the same value.
 */
public final class MenuConfig {
    public static final String FILE = "therift-client.toml";
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue TITLE_SCREEN, ADVANCEMENTS, NIGHT_MAP, COMPASS;

    static {
        final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("menu");
        TITLE_SCREEN = builder.comment("Show The Rift's title screen instead of Minecraft's.").define("riftTitleScreen", true);
        ADVANCEMENTS = builder.comment("Show The Rift's map of the journey instead of Minecraft's advancement screen, once the journey has begun.")
                .define("riftAdvancements", true);
        NIGHT_MAP = builder.comment("Draw the waking map in light on a night sky instead of ink on canvas.").define("nightWakingMap", false);
        COMPASS = builder.comment("Show the waking map as a round compass in the top right corner while you carry it.").define("wakingCompass", true);
        builder.pop();
        SPEC = builder.build();
    }

    private MenuConfig() {
    }

    public static boolean titleScreen() {
        return !SPEC.isLoaded() || TITLE_SCREEN.get();
    }

    public static void setTitleScreen(boolean rift) {
        if (SPEC.isLoaded()) {
            TITLE_SCREEN.set(rift);
            SPEC.save();
        }
    }

    public static boolean advancements() {
        return !SPEC.isLoaded() || ADVANCEMENTS.get();
    }

    public static void setAdvancements(boolean rift) {
        if (SPEC.isLoaded()) {
            ADVANCEMENTS.set(rift);
            SPEC.save();
        }
    }

    public static boolean nightMap() {
        return SPEC.isLoaded() && NIGHT_MAP.get();
    }

    public static boolean compass() {
        return !SPEC.isLoaded() || COMPASS.get();
    }

    public static void setCompass(boolean shown) {
        if (SPEC.isLoaded()) {
            COMPASS.set(shown);
            SPEC.save();
        }
    }

    public static void setNightMap(boolean night) {
        if (SPEC.isLoaded()) {
            NIGHT_MAP.set(night);
            SPEC.save();
        }
    }
}

package fr.luc.therift.dimension;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Reglages du client : l'ecran titre et l'ecran des succes de The Rift. Le bouton en haut a droite de ces ecrans change la meme valeur. */
public final class MenuConfig {
    public static final String FILE = "therift-client.toml";
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue TITLE_SCREEN, ADVANCEMENTS, NIGHT_MAP;

    static {
        final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("menu");
        TITLE_SCREEN = builder.comment("Show The Rift's title screen instead of Minecraft's.").define("riftTitleScreen", true);
        ADVANCEMENTS = builder.comment("Show The Rift's map of the journey instead of Minecraft's advancement screen, once the journey has begun.")
                .define("riftAdvancements", true);
        NIGHT_MAP = builder.comment("Draw the waking map in light on a night sky instead of ink on canvas.").define("nightWakingMap", false);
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

    public static void setNightMap(boolean night) {
        if (SPEC.isLoaded()) {
            NIGHT_MAP.set(night);
            SPEC.save();
        }
    }
}

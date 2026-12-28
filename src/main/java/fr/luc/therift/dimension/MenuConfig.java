package fr.luc.therift.dimension;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Reglages du client : l'ecran titre de The Rift. Le bouton en haut a droite des deux ecrans titres change la meme valeur. */
public final class MenuConfig {
    public static final String FILE = "therift-client.toml";
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue TITLE_SCREEN;

    static {
        final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("menu");
        TITLE_SCREEN = builder.comment("Show The Rift's title screen instead of Minecraft's.").define("riftTitleScreen", true);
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
}

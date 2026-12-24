package fr.luc.therift.navigation;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * Configuration serveur (fichier {@code config/therift-server.toml}, synchronise avec les clients).
 * Un serveur peut rendre le mod plus genereux ou plus exigeant sans toucher au code.
 */
public final class RiftConfig {

    public static final ModConfigSpec SPEC;

    /** Propriete systeme posee par les lancements de developpement (build.gradle) : commandes de test actives. */
    private static final boolean DEV_COMMANDS = Boolean.getBoolean("therift.testCommands");

    /** Commandes de test permises : propriete de developpement ou option {@code debug.testCommands}. */
    public static boolean testCommands() {
        if (DEV_COMMANDS) {
            return true;
        }
        try {
            return SPEC.isLoaded() && DEBUG_TEST_COMMANDS.get();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    // Ancres et sauts
    public static final ModConfigSpec.IntValue RANGE_LIMIT;
    public static final ModConfigSpec.IntValue COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue ANCHOR_SPACING;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ALLOWED_DIMENSIONS;
    public static final ModConfigSpec.IntValue END_DRAGON_RADIUS;

    // Cout en cellules : C = min(maxCost, (base + D' / blocksPerUnit) x (1 + N / shipSizeDivisor) x crossDimension)
    public static final ModConfigSpec.DoubleValue COST_BASE;
    public static final ModConfigSpec.DoubleValue COST_BLOCKS_PER_UNIT;
    public static final ModConfigSpec.IntValue COST_FULL_PRICE_DISTANCE;
    public static final ModConfigSpec.IntValue COST_MAX;
    public static final ModConfigSpec.DoubleValue COST_SHIP_SIZE_DIVISOR;
    public static final ModConfigSpec.DoubleValue COST_CROSS_DIMENSION;
    public static final ModConfigSpec.DoubleValue COST_CONNECTOR;

    // Charge en rotation : E = energyBase x (1 + N / energyShipDivisor) kSU.s, a chargeStress SU
    public static final ModConfigSpec.IntValue CHARGE_STRESS;
    public static final ModConfigSpec.DoubleValue ENERGY_BASE;
    public static final ModConfigSpec.DoubleValue ENERGY_SHIP_DIVISOR;

    // Failles
    public static final ModConfigSpec.IntValue RIFT_OPEN_SECONDS;
    public static final ModConfigSpec.DoubleValue RIFT_PULL_SPEED;
    public static final ModConfigSpec.DoubleValue RIFT_SIZE_SCALE;
    public static final ModConfigSpec.ConfigValue<String> RIFT_DEFAULT_COLOR;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> RIFT_DIMENSION_COLORS;
    public static final ModConfigSpec.BooleanValue LETHAL_RIFT;

    // Passage (vortex pendant le saut)
    public static final ModConfigSpec.DoubleValue PASSAGE_MIN_SECONDS;
    public static final ModConfigSpec.DoubleValue PASSAGE_SECONDS_PER_1000;
    public static final ModConfigSpec.DoubleValue PASSAGE_MAX_SECONDS;

    // Naufrages
    public static final ModConfigSpec.BooleanValue SHIPWRECK_ENABLED;
    public static final ModConfigSpec.BooleanValue GROUND_SHIPS;
    public static final ModConfigSpec.BooleanValue DRIFTING_ISLANDS;
    public static final ModConfigSpec.DoubleValue DRIFT_SPEED;
    public static final ModConfigSpec.DoubleValue SHIPWRECK_BASE;
    public static final ModConfigSpec.DoubleValue SHIPWRECK_STEP;
    public static final ModConfigSpec.DoubleValue SHIPWRECK_MAX;
    public static final ModConfigSpec.DoubleValue SHIPWRECK_OFFLINE_DAYS;

    // Volants d'inertie
    public static final ModConfigSpec.DoubleValue FLYWHEEL_STORAGE_PER_MASS;
    public static final ModConfigSpec.IntValue FLYWHEEL_OUTPUT_PER_MASS;
    public static final ModConfigSpec.IntValue FLYWHEEL_MAX_MASSES;

    // Chargeur de cellules
    public static final ModConfigSpec.IntValue CHARGER_UNITS_PER_DUST;
    public static final ModConfigSpec.DoubleValue CHARGER_SECONDS_PER_UNIT;
    public static final ModConfigSpec.DoubleValue CHARGER_STRESS;

    // Zones protegees
    public static final ModConfigSpec.BooleanValue PROTECTION_RESPECT_CLAIMS;
    public static final ModConfigSpec.BooleanValue PROTECTION_SPAWN;
    public static final ModConfigSpec.BooleanValue PROTECTION_OPS_BYPASS;

    // Debogage
    public static final ModConfigSpec.BooleanValue DEBUG_TEST_COMMANDS;

    static {
        final ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Ancres et sauts").push("jumps");
        // Remplace "maxRange" (100 000 par defaut) : nouveau nom, pour que les fichiers deja crees perdent l'ancienne limite.
        RANGE_LIMIT = b.comment("Portee maximale d'un saut, en blocs equivalent Overworld (0 = aucune limite)")
                .defineInRange("rangeLimit", 0, 0, Integer.MAX_VALUE);
        COOLDOWN_SECONDS = b.comment("Temps de recharge d'un vaisseau apres un saut, en secondes")
                .defineInRange("cooldownSeconds", 60, 0, 3600);
        ANCHOR_SPACING = b.comment("Distance minimale entre deux ancres d'une meme dimension")
                .defineInRange("anchorSpacing", 64, 0, 1024);
        ALLOWED_DIMENSIONS = b.comment("Dimensions ouvertes aux sauts (ajouter ici les dimensions moddees)")
                .defineListAllowEmpty("allowedDimensions",
                        List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"),
                        () -> "minecraft:overworld", o -> o instanceof String);
        END_DRAGON_RADIUS = b.comment("Dans l'End, une ancre a moins de cette distance du centre reste inactive tant que le",
                        "dragon est vivant (0 = jamais)")
                .defineInRange("endDragonRadius", 1000, 0, 100_000);
        b.pop();

        b.comment("Cout en cellules d'energie (unites de charge, UC)").push("cost");
        COST_BASE = b.defineInRange("base", 4.0, 0.0, 1000.0);
        COST_BLOCKS_PER_UNIT = b.comment("Blocs parcourus par UC")
                .defineInRange("blocksPerUnit", 250.0, 1.0, 1_000_000.0);
        COST_FULL_PRICE_DISTANCE = b.comment("Distance (blocs) payee au plein tarif ; au-dela, le cout augmente de moins en moins vite")
                .defineInRange("fullPriceDistance", 2000, 1, Integer.MAX_VALUE);
        COST_MAX = b.comment("Cout maximal d'un saut, tous multiplicateurs compris (96 = 12 cellules de 8 UC : un generateur plein)")
                .defineInRange("maxCost", 96, 8, 1_000_000);
        COST_SHIP_SIZE_DIVISOR = b.comment("Le cout est multiplie par (1 + blocs du vaisseau / cette valeur)")
                .defineInRange("shipSizeDivisor", 1000.0, 1.0, 1_000_000.0);
        COST_CROSS_DIMENSION = b.comment("Multiplicateur d'un saut qui change de dimension")
                .defineInRange("crossDimension", 1.5, 1.0, 100.0);
        COST_CONNECTOR = b.comment("Multiplicateur pour un saut vers une ancre connecteur (amarrage)")
                .defineInRange("connector", 1.25, 1.0, 100.0);
        b.pop();

        b.comment("Charge en rotation du generateur").push("charge");
        CHARGE_STRESS = b.comment("Charge de stress imposee pendant la charge, en SU")
                .defineInRange("stress", 16_384, 1, 1_000_000);
        ENERGY_BASE = b.comment("Energie de charge de base, en kSU.s")
                .defineInRange("energyBase", 128.0, 0.0, 1_000_000.0);
        ENERGY_SHIP_DIVISOR = b.comment("L'energie est multipliee par (1 + blocs du vaisseau / cette valeur)")
                .defineInRange("energyShipDivisor", 500.0, 1.0, 1_000_000.0);
        b.pop();

        b.comment("Failles").push("rifts");
        RIFT_OPEN_SECONDS = b.comment("Duree d'ouverture de la faille de depart : le vaisseau doit la traverser avant")
                .defineInRange("openSeconds", 20, 3, 600);
        RIFT_PULL_SPEED = b.comment("Vitesse (blocs/s) a laquelle la faille formee aspire le vaisseau ; 0 = le pilote doit",
                        "la traverser par ses propres moyens")
                .defineInRange("pullSpeed", 10.0, 0.0, 60.0);
        RIFT_SIZE_SCALE = b.comment("Multiplicateur de la taille des failles (largeur et hauteur), toujours plafonnee par le tier")
                .defineInRange("sizeScale", 1.0, 0.5, 3.0);
        RIFT_DEFAULT_COLOR = b.comment("Couleur des failles (#RRGGBB), pour les dimensions absentes de la liste")
                .define("defaultColor", "#B44CFF", o -> o instanceof String str && parseColor(str) >= 0);
        RIFT_DIMENSION_COLORS = b.comment("Couleur par dimension de destination, \"dimension=#RRGGBB\"")
                .defineListAllowEmpty("dimensionColors",
                        List.of("minecraft:the_nether=#FF4A2A", "minecraft:the_end=#B8F0C0"),
                        () -> "minecraft:overworld=#B44CFF", o -> o instanceof String);
        LETHAL_RIFT = b.comment("La faille tue tout etre vivant qui la traverse sans etre assis dans un siege du vaisseau",
                        "(sauf Creatif, Spectateur et tag therift:rift_immune). false = tout le monde passe vivant")
                .define("lethalRift", true);
        b.pop();

        b.comment("Passage de la faille : vortex affiche aux joueurs a bord pendant le saut").push("passage");
        PASSAGE_MIN_SECONDS = b.comment("Duree minimale du vortex, en secondes (plus si le monde d'arrivee charge)")
                .defineInRange("minimumSeconds", 3.0, 0.3, 300.0);
        PASSAGE_SECONDS_PER_1000 = b.comment("Secondes de vortex en plus par tranche de 1 000 blocs")
                .defineInRange("secondsPerThousandBlocks", 1.0, 0.0, 300.0);
        PASSAGE_MAX_SECONDS = b.comment("Duree maximale imposee au vortex, en secondes")
                .defineInRange("maximumSeconds", 300.0, 0.3, 600.0);
        b.pop();

        b.comment("Naufrages : apres la mort du dragon de l'End, un saut peut etre devie et finir sur l'ile de crash de The Rift",
                "(jamais un vaisseau sans joueur vivant a bord, un seul naufrage a la fois)").push("shipwreck");
        SHIPWRECK_ENABLED = b.comment("Active les naufrages")
                .define("enabled", true);
        SHIPWRECK_BASE = b.comment("Chance de depart, commune a tout le serveur (0.02 = 2 %)")
                .defineInRange("baseChance", 0.02, 0.0, 1.0);
        SHIPWRECK_STEP = b.comment("Chance ajoutee par chaque saut reussi, de n'importe quel vaisseau")
                .defineInRange("chancePerJump", 0.01, 0.0, 1.0);
        SHIPWRECK_MAX = b.comment("Chance maximale")
                .defineInRange("maxChance", 0.5, 0.0, 1.0);
        SHIPWRECK_OFFLINE_DAYS = b.comment("Un naufrage deconnecte dans The Rift retient l'expedition pendant au plus ce nombre de jours reels")
                .defineInRange("offlineDays", 7.0, 0.0, 3650.0);
        b.pop();

        b.comment("Vaisseaux dans The Rift").push("theRift");
        GROUND_SHIPS = b.comment("Aucun vaisseau n'y vole : portance et poussee annulees (les vehicules a roues roulent toujours)")
                .define("groundShips", true);
        DRIFTING_ISLANDS = b.comment("Certains ilots derivent lentement quand un joueur approche").define("driftingIslands", true);
        DRIFT_SPEED = b.comment("Leur vitesse au milieu du trajet, en blocs par seconde").defineInRange("driftBlocksPerSecond", 1.5, 0.05, 2.5);
        b.pop();

        b.comment("Volants d'inertie").push("flywheel");
        FLYWHEEL_STORAGE_PER_MASS = b.comment("Stockage par masse, en kSU.s")
                .defineInRange("storagePerMass", 32.0, 0.0, 1_000_000.0);
        FLYWHEEL_OUTPUT_PER_MASS = b.comment("Puissance de sortie par masse, en SU")
                .defineInRange("outputPerMass", 1024, 0, 1_000_000);
        FLYWHEEL_MAX_MASSES = b.comment("Nombre maximal de masses comptees autour d'un palier")
                .defineInRange("maxMasses", 64, 1, 80);
        b.pop();

        b.comment("Chargeur de cellules").push("charger");
        CHARGER_UNITS_PER_DUST = b.comment("Unites de charge (UC) apportees par une poussiere de faille")
                .defineInRange("unitsPerDust", 4, 1, 64);
        CHARGER_SECONDS_PER_UNIT = b.comment("Secondes par UC a 128 tr/min (proportionnel a la vitesse)")
                .defineInRange("secondsPerUnit", 1.25, 0.05, 600.0);
        CHARGER_STRESS = b.comment("Impact de stress, en SU par tr/min")
                .defineInRange("stressPerRpm", 8.0, 0.0, 1024.0);
        b.pop();

        b.comment("Zones protegees : un vaisseau ne peut pas arriver la ou son proprietaire (et le joueur qui lance le "
                + "saut) n'a pas le droit de construire").push("protection");
        PROTECTION_RESPECT_CLAIMS = b.comment("Respecter les zones revendiquees (Open Parties and Claims, FTB Chunks et "
                        + "tout mod qui annule la pose de blocs)")
                .define("respectClaims", true);
        PROTECTION_SPAWN = b.comment("Respecter la protection du point d'apparition (spawn-protection du serveur)")
                .define("checkSpawnProtection", true);
        PROTECTION_OPS_BYPASS = b.comment("Les operateurs (niveau 2 ou plus) ne sont pas bloques par les protections")
                .define("opsBypass", true);
        b.pop();

        b.comment("Outils de developpement").push("debug");
        DEBUG_TEST_COMMANDS = b.comment("Active les commandes de test (/rift warp, jump, charge, push, level, velocity, "
                        + "test, wreck), reservees aux operateurs de niveau 4. A laisser a false sur un vrai serveur.")
                .define("testCommands", false);
        b.pop();

        SPEC = b.build();
    }

    private RiftConfig() {
    }

    /** Couleur (0xRRGGBB) des failles qui menent a cette dimension. */
    public static int riftColor(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {
        final String id = dimension.location().toString();
        for (String entry : RIFT_DIMENSION_COLORS.get()) {
            final int eq = entry.indexOf('=');
            if (eq > 0 && entry.substring(0, eq).trim().equals(id)) {
                final int color = parseColor(entry.substring(eq + 1));
                if (color >= 0) {
                    return color;
                }
            }
        }
        final int color = parseColor(RIFT_DEFAULT_COLOR.get());
        return color >= 0 ? color : 0xB44CFF;
    }

    /** {@code #RRGGBB} en entier, ou -1 si le texte n'est pas une couleur. */
    static int parseColor(String text) {
        final String hex = text.trim().startsWith("#") ? text.trim().substring(1) : text.trim();
        if (hex.length() != 6) {
            return -1;
        }
        try {
            return Integer.parseInt(hex, 16);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}

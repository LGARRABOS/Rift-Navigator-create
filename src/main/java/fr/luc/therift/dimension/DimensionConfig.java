package fr.luc.therift.dimension;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server configuration of the dimension ({@code config/therift-dimension-server.toml}), separate from the navigation's
 * ({@code therift-server.toml}).
 */
public final class DimensionConfig {
    public static final String FILE = "therift-dimension-server.toml";
    public static final ModConfigSpec SPEC;

    /** Disabled by default (Luc's decision: you come by airship). */
    public static final ModConfigSpec.BooleanValue NATURAL_ENABLED;
    public static final ModConfigSpec.BooleanValue NATURAL_REQUIRE_DRAGON;
    public static final ModConfigSpec.DoubleValue NATURAL_AVERAGE_MINUTES;
    public static final ModConfigSpec.IntValue NATURAL_MIN_SPAWN_DISTANCE;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> NATURAL_DIMENSIONS;
    public static final ModConfigSpec.IntValue NATURAL_LIFETIME;
    public static final ModConfigSpec.IntValue NATURAL_PULL_RADIUS;
    /** Machines: CU per second unless stated otherwise. */
    public static final ModConfigSpec.DoubleValue CONDENSER_AMBIENT;
    public static final ModConfigSpec.DoubleValue CONDENSER_CRYSTAL_FACTOR;
    public static final ModConfigSpec.DoubleValue CONDENSER_BURN;
    private static final List<ModConfigSpec.DoubleValue> CONDUITS = new java.util.ArrayList<>();
    public static final ModConfigSpec.DoubleValue DRILL_BASE;
    public static final ModConfigSpec.DoubleValue DRILL_HARDNESS;
    public static final ModConfigSpec.DoubleValue CREATE_ENERGY;
    public static final ModConfigSpec.IntValue CONVERTER_SU_SECONDS;
    public static final ModConfigSpec.DoubleValue CONVERTER_LOSS;
    public static final ModConfigSpec.DoubleValue MONSTER_HEALTH;
    public static final ModConfigSpec.DoubleValue MONSTER_DAMAGE;
    public static final ModConfigSpec.IntValue MONSTER_CROWD;
    public static final ModConfigSpec.DoubleValue WHALE_MINUTES;
    public static final ModConfigSpec.DoubleValue STORM_AVERAGE_MINUTES;
    public static final ModConfigSpec.IntValue STORM_MIN_SECONDS;
    public static final ModConfigSpec.IntValue STORM_MAX_SECONDS;
    public static final ModConfigSpec.DoubleValue STORM_STRIKE_SECONDS;
    public static final ModConfigSpec.DoubleValue STORM_DAMAGE;
    public static final ModConfigSpec.BooleanValue STORM_RECHARGE;
    public static final ModConfigSpec.BooleanValue TOWN_ENABLED;
    public static final ModConfigSpec.BooleanValue INVASION_ENABLED;
    public static final ModConfigSpec.DoubleValue INVASION_MINUTES;
    public static final ModConfigSpec.DoubleValue INVASION_CHANCE;
    public static final ModConfigSpec.DoubleValue INVASION_IDLE;
    public static final ModConfigSpec.BooleanValue NO_PLAYER_FLIGHT;
    public static final ModConfigSpec.DoubleValue VANILLA_WEAR;
    public static final ModConfigSpec.DoubleValue CRYSTAL_MEND_SECONDS;
    public static final ModConfigSpec.BooleanValue NO_FLYING_MOUNTS;
    /** Hours after which a beaten dungeon resets; 0: never. */
    public static final ModConfigSpec.DoubleValue DUNGEON_RESET_HOURS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> CLOSED_BIOMES;

    static {
        final ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Failles naturelles : elles s'ouvrent pres des joueurs et les aspirent vers The Rift",
                "Natural rifts: they open near players and pull them into The Rift").push("naturalRifts");
        NATURAL_ENABLED = b.comment("Les activer (desactivees par defaut)", "Enable them (off by default)").define("enabled", false);
        NATURAL_REQUIRE_DRAGON = b.comment("Le dragon de l'End doit avoir ete vaincu au moins une fois",
                "The Ender Dragon must have been defeated at least once").define("requireDragon", true);
        NATURAL_AVERAGE_MINUTES = b.comment("Temps moyen entre deux failles pour un joueur, en minutes",
                "Average time between two rifts for one player, in minutes").defineInRange("averageMinutes", 60.0, 0.1, 10000.0);
        NATURAL_MIN_SPAWN_DISTANCE = b.comment("Distance minimale au point d'apparition du monde, en blocs",
                "Minimum distance from the world spawn, in blocks").defineInRange("minDistanceFromSpawn", 500, 0, 1_000_000);
        NATURAL_DIMENSIONS = b.comment("Dimensions ou elles s'ouvrent (en surface, a ciel ouvert)",
                "Dimensions where they open (on the surface, under the open sky)")
                .defineList("dimensions", List.of("minecraft:overworld"), () -> "minecraft:overworld",
                        o -> o instanceof String s && ResourceLocation.tryParse(s) != null);
        NATURAL_LIFETIME = b.comment("Duree d'ouverture, en secondes", "How long a rift stays open, in seconds")
                .defineInRange("lifetimeSeconds", 90, 10, 3600);
        NATURAL_PULL_RADIUS = b.comment("Rayon d'attraction, en blocs (0 : aucune attraction)",
                "Pull radius, in blocks (0: no pull)").defineInRange("pullRadius", 10, 0, 32);
        b.pop();
        b.comment("Machines de faille ; energie en UC, la charge des cellules",
                "Rift machines; energy in UC, the charge of the cells").push("machines");
        CONDENSER_AMBIENT = b.comment("Flux gratuit du condensateur dans The Rift, en UC par minute",
                "Free condenser flow in The Rift, in UC per minute").defineInRange("condenserAmbientPerMinute", 1.0, 0.0, 1000.0);
        CONDENSER_CRYSTAL_FACTOR = b.comment("Multiplicateur de ce flux dans les champs de cristaux",
                "Multiplier of this flow in the crystal fields").defineInRange("condenserCrystalFieldsFactor", 3.0, 0.0, 100.0);
        CONDENSER_BURN = b.comment("Flux d'un combustible, en UC par seconde", "Flow of a burning fuel, in UC per second")
                .defineInRange("condenserBurnPerSecond", 0.4, 0.02, 100.0);
        for (int tier = 1; tier <= 3; tier++) {
            CONDUITS.add(b.comment("Debit d'un reseau en conduits de niveau " + tier + ", en UC par seconde",
                    "Throughput of a tier " + tier + " conduit network, in UC per second")
                    .defineInRange("conduitTier" + tier + "PerSecond", 0.1 * Math.pow(4, tier), 0.02, 1000.0));
        }
        DRILL_BASE = b.comment("Foreuse : UC par bloc", "Drill: UC per block").defineInRange("drillBase", 0.05, 0.001, 100.0);
        DRILL_HARDNESS = b.comment("Foreuse : UC en plus par point de durete du bloc", "Drill: extra UC per point of block hardness")
                .defineInRange("drillPerHardness", 0.05, 0.0, 100.0);
        CREATE_ENERGY = b.comment("Multiplicateur du cout des recettes de Create dans les machines de faille",
                "Energy cost multiplier of Create recipes in rift machines").defineInRange("createRecipeEnergy", 1.0, 0.1, 100.0);
        CONVERTER_SU_SECONDS = b.comment("Convertisseurs : 1 UC vaut ce nombre de SU pendant une seconde, avant la perte",
                "Converters: 1 UC is worth this many SU for one second, before the loss").defineInRange("converterSuSeconds", 1280, 1, 1_000_000);
        CONVERTER_LOSS = b.comment("Convertisseurs : part perdue dans chaque sens", "Converters: share lost each way")
                .defineInRange("converterLoss", 0.25, 0.0, 0.95);
        b.pop();
        b.comment("Creatures hostiles de The Rift", "Hostile creatures of The Rift").push("monsters");
        MONSTER_HEALTH = b.comment("Multiplicateur de leur vie", "Health multiplier").defineInRange("healthFactor", 1.0, 0.1, 20.0);
        MONSTER_DAMAGE = b.comment("Multiplicateur de leurs degats", "Damage multiplier").defineInRange("damageFactor", 1.0, 0.0, 20.0);
        MONSTER_CROWD = b.comment("Pendant la phase sombre, aucune n'apparait la ou il y en a deja autant a 64 blocs a la ronde ; trois fois plus au total autour du joueur ; moitie moins sinon (0 : aucune)",
                "In the dark phase, none spawns where this many already are within 64 blocks, or three times as many around the player; half as many otherwise (0: none)").defineInRange("maxNearby", 12, 0, 200);
        b.pop();
        b.comment("Baleines des nues", "Sky Whales").push("whales");
        WHALE_MINUTES = b.comment("Minutes, en moyenne, avant que la suivante passe pres d'un joueur (0 : aucune)",
                "Average minutes before the next one passes near a player (0: none)").defineInRange("averageMinutes", 3.0, 0.0, 600.0);
        b.pop();
        b.comment("Tempetes de faille : brouillard, eclairs qui blessent et rechargent les cellules laissees a l'air libre",
                "Rift storms: fog, lightning that hurts and recharges cells left in the open").push("storms");
        STORM_AVERAGE_MINUTES = b.comment("Minutes, en moyenne, entre deux tempetes quand un joueur est dans The Rift (0 : aucune)",
                "Average minutes between two storms while a player is in The Rift (0: none)").defineInRange("averageMinutes", 45.0, 0.0, 10000.0);
        STORM_MIN_SECONDS = b.comment("Duree minimale, en secondes", "Minimum length, in seconds").defineInRange("minSeconds", 150, 10, 3600);
        STORM_MAX_SECONDS = b.comment("Duree maximale, en secondes", "Maximum length, in seconds").defineInRange("maxSeconds", 330, 10, 3600);
        STORM_STRIKE_SECONDS = b.comment("Secondes, en moyenne, entre deux eclairs pres d'un joueur",
                "Average seconds between two lightning strikes near a player").defineInRange("strikeSeconds", 6.0, 1.0, 600.0);
        STORM_DAMAGE = b.comment("Degats d'un eclair (points de vie) a 3 blocs", "Damage of a strike within 3 blocks (health points)")
                .defineInRange("strikeDamage", 5.0, 0.0, 100.0);
        STORM_RECHARGE = b.comment("Un eclair remplit les cellules de faille a 4 blocs (au sol, ou dans un coffre a ciel ouvert)",
                "A strike fills rift cells within 4 blocks (on the ground, or in a container under the open sky)").define("rechargeCells", true);
        b.pop();
        b.comment("Village management: residents, rebuilding and the end-game quest").push("town");
        TOWN_ENABLED = b.comment("Enable it. false: the village always stays in ruins, without residents, prisoners or invasions, even after the abyss or /rift town open; progress is kept for when it is turned on again. Applied without a restart").define("enabled", true);
        b.pop();
        b.comment("Invasions du village, une fois la forge rallumee, quand un joueur y est",
                "Village invasions, once the forge is lit, while a player is there").push("invasions");
        INVASION_ENABLED = b.comment("Les activer. false : plus aucune attaque, celle en cours s'arrete et les quartiers deja pris sont rendus. Pris en compte sans redemarrer",
                "Enable them. false: no more attacks, a running one stops and quarters already taken are given back. Applied without a restart").define("enabled", true);
        INVASION_MINUTES = b.comment("Minutes, au moins, entre deux attaques", "Minimum minutes between two attacks").defineInRange("minMinutes", 60.0, 1.0, 10000.0);
        INVASION_CHANCE = b.comment("Chance d'une attaque a chaque phase sombre ou elle est possible",
                "Chance of an attack at each dark phase when one is possible").defineInRange("chance", 0.6, 0.0, 1.0);
        INVASION_IDLE = b.comment("Minutes sans rien faire au bout desquelles un joueur ne compte plus : pas d'attaque s'il n'y a que lui",
                "Minutes without doing anything after which a player no longer counts: no attack if nobody else is there").defineInRange("idleMinutes", 5.0, 0.5, 1000.0);
        b.pop();
        b.comment("Personne ne vole dans The Rift (Creatif et Spectateur exceptes)",
                "Nobody flies in The Rift (Creative and Spectator aside)").push("noFlight");
        NO_PLAYER_FLIGHT = b.comment("Bloquer les elytres, le vol donne par un mod et les objets du tag therift:no_flight",
                "Block elytra, flight granted by a mod and the items of the therift:no_flight tag").define("players", true);
        NO_FLYING_MOUNTS = b.comment("Refuser de monter sur les entites du tag therift:grounded_mounts",
                "Refuse riding the entities of the therift:grounded_mounts tag").define("mounts", true);
        b.pop();
        b.comment("Outils et armures", "Tools and armour").push("gear");
        VANILLA_WEAR = b.comment("Usure des outils de Minecraft dans The Rift (tag therift:worn_by_the_rift), 1 : normale",
                "Wear of Minecraft tools in The Rift (tag therift:worn_by_the_rift), 1: normal").defineInRange("vanillaToolWear", 2.0, 1.0, 20.0);
        CRYSTAL_MEND_SECONDS = b.comment("Secondes pour que les pieces en cristal de faille regagnent un point dans The Rift, quatre fois moins pendant une tempete (0 : jamais)",
                "Seconds for rift crystal gear to regain one point in The Rift, four times fewer during a storm (0: never)").defineInRange("crystalMendSeconds", 10.0, 0.0, 3600.0);
        b.pop();
        b.comment("Le regard : un oeil garde les grandes iles dont le joueur n'a pas encore battu le boss precedent",
                "The gaze: an eye guards the giant islands until the player has beaten the previous boss").push("gaze");
        CLOSED_BIOMES = b.comment("Biomes fermes au depart : forest, crystal, abyss (liste vide : tout est ouvert)",
                "Biomes closed at first: forest, crystal, abyss (empty list: everything is open)")
                .defineListAllowEmpty("closed", List.of("forest", "crystal", "abyss"), () -> "forest",
                        o -> o instanceof String s && List.of("forest", "crystal", "abyss").contains(s));
        b.pop();
        b.comment("Dungeons").push("dungeons");
        DUNGEON_RESET_HOURS = b.comment("Hours after which a dungeon resets by itself once its first boss is beaten; 0: never",
                "Only the time during which the world is running counts, and the reset waits until no player is in or near the dungeon",
                "Everything players placed or left inside the dungeon is lost").defineInRange("resetHours", 0.0, 0.0, 100_000.0);
        b.pop();
        SPEC = b.build();
    }

    private DimensionConfig() {
    }

    /** CU per second to mCU per tick, at least 1. */
    public static int perTick(ModConfigSpec.DoubleValue ucPerSecond) {
        return Math.max(1, (int) Math.round(ucPerSecond.get() * 50));
    }

    /** Throughput of a level 1 to 3 conduit, in mCU per tick. */
    public static int conduitRate(int tier) {
        return perTick(CONDUITS.get(tier - 1));
    }

    public static List<? extends String> closedBiomes() {
        return CLOSED_BIOMES.get();
    }

    /** Are natural rifts allowed by the config, whatever the other conditions? */
    public static boolean naturalRifts() {
        return NATURAL_ENABLED.get();
    }

    public static boolean naturalRiftsIn(Level level) {
        return NATURAL_DIMENSIONS.get().contains(level.dimension().location().toString());
    }
}

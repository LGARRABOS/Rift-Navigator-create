package team.useless.therift.navigation;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * Server configuration (file {@code config/therift-server.toml}, synchronised with clients). A server can make the mod
 * more generous or more demanding without touching the code.
 */
public final class RiftConfig {

    public static final ModConfigSpec SPEC;

    /** System property set by the development launches (build.gradle): test commands enabled. */
    private static final boolean DEV_COMMANDS = Boolean.getBoolean("therift.testCommands");

    /** Test commands allowed: development property or option {@code debug.testCommands}. */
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

    // Anchors and jumps
    public static final ModConfigSpec.IntValue RANGE_LIMIT;
    public static final ModConfigSpec.IntValue COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue ANCHOR_SPACING;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ALLOWED_DIMENSIONS;
    public static final ModConfigSpec.IntValue END_DRAGON_RADIUS;

    // Cost in cells: C = min(maxCost, (base + D' / blocksPerUnit) x (1 + N / shipSizeDivisor) x crossDimension)
    public static final ModConfigSpec.DoubleValue COST_BASE;
    public static final ModConfigSpec.DoubleValue COST_BLOCKS_PER_UNIT;
    public static final ModConfigSpec.IntValue COST_FULL_PRICE_DISTANCE;
    public static final ModConfigSpec.IntValue COST_MAX;
    public static final ModConfigSpec.DoubleValue COST_SHIP_SIZE_DIVISOR;
    public static final ModConfigSpec.DoubleValue COST_CROSS_DIMENSION;
    public static final ModConfigSpec.DoubleValue COST_CONNECTOR;

    // Charging by rotation: E = energyBase x (1 + N / energyShipDivisor) x distance factor, in kSU.s (JumpCost)
    public static final ModConfigSpec.IntValue CHARGE_STRESS;
    public static final ModConfigSpec.DoubleValue ENERGY_BASE;
    public static final ModConfigSpec.DoubleValue ENERGY_SHIP_DIVISOR;
    public static final ModConfigSpec.DoubleValue ENERGY_SHORT_JUMP;
    public static final ModConfigSpec.DoubleValue ENERGY_LONG_JUMP;
    public static final ModConfigSpec.DoubleValue CHARGE_MIN_SECONDS;

    // Rifts
    public static final ModConfigSpec.IntValue RIFT_OPEN_SECONDS;
    public static final ModConfigSpec.DoubleValue RIFT_PULL_SPEED;
    public static final ModConfigSpec.DoubleValue RIFT_SIZE_SCALE;
    public static final ModConfigSpec.ConfigValue<String> RIFT_DEFAULT_COLOR;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> RIFT_DIMENSION_COLORS;
    public static final ModConfigSpec.BooleanValue LETHAL_RIFT;

    // Passage (vortex during the jump)
    public static final ModConfigSpec.DoubleValue PASSAGE_MIN_SECONDS;
    public static final ModConfigSpec.DoubleValue PASSAGE_SECONDS_PER_1000;
    public static final ModConfigSpec.DoubleValue PASSAGE_MAX_SECONDS;

    // Shipwrecks
    public static final ModConfigSpec.BooleanValue SHIPWRECK_ENABLED;
    public static final ModConfigSpec.BooleanValue GROUND_SHIPS;
    public static final ModConfigSpec.BooleanValue DRIFTING_ISLANDS;
    public static final ModConfigSpec.DoubleValue DRIFT_SPEED;
    public static final ModConfigSpec.DoubleValue SHIPWRECK_BASE;
    public static final ModConfigSpec.DoubleValue SHIPWRECK_STEP;
    public static final ModConfigSpec.DoubleValue SHIPWRECK_MAX;
    public static final ModConfigSpec.DoubleValue SHIPWRECK_OFFLINE_DAYS;

    // Flywheels
    public static final ModConfigSpec.DoubleValue FLYWHEEL_STORAGE_PER_MASS;
    public static final ModConfigSpec.IntValue FLYWHEEL_OUTPUT_PER_MASS;
    public static final ModConfigSpec.IntValue FLYWHEEL_MAX_MASSES;

    // Cell charger
    public static final ModConfigSpec.IntValue CHARGER_UNITS_PER_DUST;
    public static final ModConfigSpec.DoubleValue CHARGER_SECONDS_PER_UNIT;
    public static final ModConfigSpec.DoubleValue CHARGER_STRESS;

    // Protected zones
    public static final ModConfigSpec.BooleanValue PROTECTION_RESPECT_CLAIMS;
    public static final ModConfigSpec.BooleanValue PROTECTION_SPAWN;
    public static final ModConfigSpec.BooleanValue PROTECTION_OPS_BYPASS;

    // Debugging
    public static final ModConfigSpec.BooleanValue DEBUG_TEST_COMMANDS;

    static {
        final ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Anchors and jumps").push("jumps");
        // Replaces "maxRange" (100,000 by default): new name, so that files already created lose the old limit.
        RANGE_LIMIT = b.comment("Maximum range of a jump, in Overworld blocks (0: no limit)")
                .defineInRange("rangeLimit", 0, 0, Integer.MAX_VALUE);
        COOLDOWN_SECONDS = b.comment("Cooldown of a ship after a jump, in seconds")
                .defineInRange("cooldownSeconds", 60, 0, 3600);
        ANCHOR_SPACING = b.comment("Minimum distance between two anchors of the same dimension, in blocks")
                .defineInRange("anchorSpacing", 64, 0, 1024);
        ALLOWED_DIMENSIONS = b.comment("Dimensions open to jumps (add modded dimensions here)")
                .defineListAllowEmpty("allowedDimensions",
                        List.of("minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"),
                        () -> "minecraft:overworld", o -> o instanceof String);
        END_DRAGON_RADIUS = b.comment("In the End, an anchor closer than this to the centre stays inactive while the dragon is",
                        "alive (0: never)")
                .defineInRange("endDragonRadius", 1000, 0, 100_000);
        b.pop();

        b.comment("Cost in energy cells (charge units, CU)").push("cost");
        COST_BASE = b.comment("CU paid by every jump, whatever the distance").defineInRange("base", 4.0, 0.0, 1000.0);
        COST_BLOCKS_PER_UNIT = b.comment("Blocks travelled per CU")
                .defineInRange("blocksPerUnit", 250.0, 1.0, 1_000_000.0);
        COST_FULL_PRICE_DISTANCE = b.comment("Distance (blocks) paid at full price; beyond it, the cost grows more and more slowly")
                .defineInRange("fullPriceDistance", 2000, 1, Integer.MAX_VALUE);
        COST_MAX = b.comment("Maximum cost of a jump, all multipliers included (96 = 12 cells of 8 CU: one full generator)")
                .defineInRange("maxCost", 96, 8, 1_000_000);
        COST_SHIP_SIZE_DIVISOR = b.comment("The cost is multiplied by (1 + blocks of the ship / this value)")
                .defineInRange("shipSizeDivisor", 1000.0, 1.0, 1_000_000.0);
        COST_CROSS_DIMENSION = b.comment("Multiplier of a jump that changes dimension")
                .defineInRange("crossDimension", 1.5, 1.0, 100.0);
        COST_CONNECTOR = b.comment("Multiplier of a jump to a connector anchor (docking)")
                .defineInRange("connector", 1.25, 1.0, 100.0);
        b.pop();

        b.comment("Charging the generator by rotation").push("charge");
        CHARGE_STRESS = b.comment("Least stress load applied while charging, in SU. The generator takes more when the network has more to spare")
                .defineInRange("stress", 16_384, 1, 1_000_000);
        ENERGY_BASE = b.comment("Base charging energy, in kSU.s, for a jump of cost.fullPriceDistance blocks")
                .defineInRange("energyBase", 128.0, 0.0, 1_000_000.0);
        ENERGY_SHIP_DIVISOR = b.comment("The energy is multiplied by (1 + blocks of the ship / this value)")
                .defineInRange("energyShipDivisor", 500.0, 1.0, 1_000_000.0);
        ENERGY_SHORT_JUMP = b.comment("Share of the base energy asked by a jump of a few blocks")
                .defineInRange("shortJump", 0.25, 0.0, 1.0);
        ENERGY_LONG_JUMP = b.comment("Maximum of the distance multiplier, for the longest jumps")
                .defineInRange("longJump", 3.0, 1.0, 1000.0);
        CHARGE_MIN_SECONDS = b.comment("Shortest charge, in seconds, whatever the power supplied (time to sit down)")
                .defineInRange("minSeconds", 10.0, 0.05, 600.0);
        b.pop();

        b.comment("Rifts").push("rifts");
        RIFT_OPEN_SECONDS = b.comment("How long the departure rift stays open, in seconds: the ship must cross it before it closes")
                .defineInRange("openSeconds", 20, 3, 600);
        RIFT_PULL_SPEED = b.comment("Speed (blocks/s) at which the formed rift pulls the ship in; 0: the pilot has to cross it",
                        "under the ship's own power")
                .defineInRange("pullSpeed", 10.0, 0.0, 60.0);
        RIFT_SIZE_SCALE = b.comment("Multiplier of the size of rifts (width and height), still capped by the tier")
                .defineInRange("sizeScale", 1.0, 0.5, 3.0);
        RIFT_DEFAULT_COLOR = b.comment("Colour of rifts (#RRGGBB), for dimensions missing from the list")
                .define("defaultColor", "#B44CFF", o -> o instanceof String str && parseColor(str) >= 0);
        RIFT_DIMENSION_COLORS = b.comment("Colour per destination dimension, \"dimension=#RRGGBB\"")
                .defineListAllowEmpty("dimensionColors",
                        List.of("minecraft:the_nether=#FF4A2A", "minecraft:the_end=#B8F0C0"),
                        () -> "minecraft:overworld=#B44CFF", o -> o instanceof String);
        LETHAL_RIFT = b.comment("The rift kills every living being that crosses it without sitting in a seat of the ship",
                        "(except Creative, Spectator and the therift:rift_immune tag). false: everyone gets through alive")
                .define("lethalRift", true);
        b.pop();

        b.comment("Crossing the rift: vortex shown to the players on board during the jump").push("passage");
        PASSAGE_MIN_SECONDS = b.comment("Minimum length of the vortex, in seconds (longer if the arrival world is still loading)")
                .defineInRange("minimumSeconds", 3.0, 0.3, 300.0);
        PASSAGE_SECONDS_PER_1000 = b.comment("Extra seconds of vortex per 1,000 blocks")
                .defineInRange("secondsPerThousandBlocks", 1.0, 0.0, 300.0);
        PASSAGE_MAX_SECONDS = b.comment("Maximum length of the vortex, in seconds")
                .defineInRange("maximumSeconds", 300.0, 0.3, 600.0);
        b.pop();

        b.comment("Shipwrecks: once the Ender Dragon is dead, a jump can be diverted and end on the crash island of The Rift",
                "(never a ship without a living player on board, one shipwreck at a time)").push("shipwreck");
        SHIPWRECK_ENABLED = b.comment("Enable shipwrecks")
                .define("enabled", true);
        SHIPWRECK_BASE = b.comment("Starting chance, shared by the whole server (0.02 = 2%)")
                .defineInRange("baseChance", 0.02, 0.0, 1.0);
        SHIPWRECK_STEP = b.comment("Chance added by each successful jump, by any ship")
                .defineInRange("chancePerJump", 0.01, 0.0, 1.0);
        SHIPWRECK_MAX = b.comment("Maximum chance")
                .defineInRange("maxChance", 0.5, 0.0, 1.0);
        SHIPWRECK_OFFLINE_DAYS = b.comment("A castaway who logged out in The Rift holds the expedition for at most this many real days")
                .defineInRange("offlineDays", 7.0, 0.0, 3650.0);
        b.pop();

        b.comment("Ships in The Rift").push("theRift");
        GROUND_SHIPS = b.comment("No ship flies there: lift and thrust are cancelled (wheeled vehicles still drive)")
                .define("groundShips", true);
        DRIFTING_ISLANDS = b.comment("Some islets drift slowly when a player comes near").define("driftingIslands", true);
        DRIFT_SPEED = b.comment("Their speed in the middle of the journey, in blocks per second").defineInRange("driftBlocksPerSecond", 1.5, 0.05, 2.5);
        b.pop();

        b.comment("Flywheels").push("flywheel");
        FLYWHEEL_STORAGE_PER_MASS = b.comment("Storage per mass, in kSU.s")
                .defineInRange("storagePerMass", 32.0, 0.0, 1_000_000.0);
        FLYWHEEL_OUTPUT_PER_MASS = b.comment("Output per mass, in SU")
                .defineInRange("outputPerMass", 1024, 0, 1_000_000);
        FLYWHEEL_MAX_MASSES = b.comment("Maximum number of masses counted around a bearing")
                .defineInRange("maxMasses", 64, 1, 80);
        b.pop();

        b.comment("Cell charger").push("charger");
        CHARGER_UNITS_PER_DUST = b.comment("Charge units (CU) given by one rift dust")
                .defineInRange("unitsPerDust", 4, 1, 64);
        CHARGER_SECONDS_PER_UNIT = b.comment("Seconds per CU at 128 rpm (proportional to the speed)")
                .defineInRange("secondsPerUnit", 1.25, 0.05, 600.0);
        CHARGER_STRESS = b.comment("Stress impact, in SU per rpm")
                .defineInRange("stressPerRpm", 8.0, 0.0, 1024.0);
        b.pop();

        b.comment("Protected areas: a ship cannot arrive where its owner (and the player who starts the jump) "
                + "is not allowed to build").push("protection");
        PROTECTION_RESPECT_CLAIMS = b.comment("Respect claimed areas (Open Parties and Claims, FTB Chunks and any mod "
                        + "that cancels block placement)")
                .define("respectClaims", true);
        PROTECTION_SPAWN = b.comment("Respect spawn protection (the server's spawn-protection)")
                .define("checkSpawnProtection", true);
        PROTECTION_OPS_BYPASS = b.comment("Operators (level 2 or above) are not blocked by protections")
                .define("opsBypass", true);
        b.pop();

        b.comment("Development tools").push("debug");
        DEBUG_TEST_COMMANDS = b.comment("Enable the test commands (/rift warp, jump, charge, push, level, velocity, test, "
                        + "wreck), for level 4 operators only. Leave it false on a real server.")
                .define("testCommands", false);
        b.pop();

        SPEC = b.build();
    }

    private RiftConfig() {
    }

    /** Colour (0xRRGGBB) of the rifts leading to this dimension. */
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

    /** {@code #RRGGBB} as an integer, or -1 if the text is not a colour. */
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

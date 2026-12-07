package fr.luc.riftnavigator.anchor;

import fr.luc.riftnavigator.RiftConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;


/**
 * Regles de jeu des ancres. Les reglages d'equilibrage sont dans {@link RiftConfig} ; les limites
 * geometriques (hauteurs, plafond) sont fixes.
 */
public final class AnchorRules {

    public static final int MIN_HEIGHT = 20;
    public static final int MAX_HEIGHT = 150;
    public static final int DEFAULT_HEIGHT = 100;
    /** Plafond d'ouverture dans une dimension a plafond de bedrock (Nether). */
    public static final int CEILING_DIMENSION_MAX_Y = 120;
    /** Marge sous la hauteur maximale du monde. */
    public static final int WORLD_TOP_MARGIN = 16;
    public static final int MAX_NAME_LENGTH = 32;

    private AnchorRules() {
    }

    /** Dimension de la liste blanche de la config ? */
    public static boolean dimensionAllowed(ResourceKey<Level> dimension) {
        return RiftConfig.ALLOWED_DIMENSIONS.get().contains(dimension.location().toString());
    }

    /** Distance minimale entre deux ancres d'une meme dimension. */
    public static int minSpacing() {
        return RiftConfig.ANCHOR_SPACING.get();
    }

    /** Portee maximale absolue d'un saut, en blocs equivalent Overworld. */
    public static int maxRange() {
        return RiftConfig.MAX_RANGE.get();
    }

    /** Temps de recharge apres un saut, en ticks. */
    public static int cooldownTicks() {
        return RiftConfig.COOLDOWN_SECONDS.get() * 20;
    }

    /** Altitude maximale du centre du portail d'arrivee dans ce monde. */
    public static int maxArrivalY(ServerLevel level) {
        if (level.dimensionType().hasCeiling()) {
            return CEILING_DIMENSION_MAX_Y;
        }
        return level.getMaxBuildHeight() - WORLD_TOP_MARGIN;
    }

    /** Hauteur maximale reglable pour une ancre (peut etre inferieure a MIN_HEIGHT : ancre inutilisable). */
    public static int maxHeight(MinecraftServer server, AnchorRecord record) {
        final ServerLevel level = server.getLevel(record.dimension);
        if (level == null) {
            return MAX_HEIGHT;
        }
        return Math.min(MAX_HEIGHT, maxArrivalY(level) - record.pos.getY());
    }

    /** Hauteur effective, ramenee dans les limites ; -1 si l'ancre est trop haute pour ouvrir un portail. */
    public static int effectiveHeight(MinecraftServer server, AnchorRecord record) {
        final int max = maxHeight(server, record);
        if (max < MIN_HEIGHT) {
            return -1;
        }
        return Math.max(MIN_HEIGHT, Math.min(record.height, max));
    }

    public static String cleanName(String name) {
        String clean = name.replaceAll("\\p{Cntrl}", "").strip();
        if (clean.length() > MAX_NAME_LENGTH) {
            clean = clean.substring(0, MAX_NAME_LENGTH);
        }
        return clean;
    }
}

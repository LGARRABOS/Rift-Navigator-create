package fr.luc.therift.navigation.anchor;

import fr.luc.therift.navigation.RiftConfig;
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
    /** Hauteur minimale au-dessus de la boite englobante d'un vaisseau-mere (evite la collision a l'arrivee). */
    public static final int MOTHERSHIP_MIN_HEIGHT = 30;
    /** Sans nouvelle d'une ancre de vaisseau-mere depuis ce delai (ticks), elle est consideree absente. */
    public static final int MOTHERSHIP_STALE_TICKS = 100;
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

    /** Portee maximale d'un saut, en blocs equivalent Overworld ({@code Integer.MAX_VALUE} sans limite). */
    public static int maxRange() {
        final int limit = RiftConfig.RANGE_LIMIT.get();
        return limit == 0 ? Integer.MAX_VALUE : limit;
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
        return Math.min(MAX_HEIGHT, maxArrivalY(level) - record.baseY());
    }

    /** Hauteur minimale reglable : 30 au-dessus d'un vaisseau-mere, 20 sinon. */
    public static int minHeight(AnchorRecord record) {
        return record.isMothership() ? MOTHERSHIP_MIN_HEIGHT : MIN_HEIGHT;
    }

    /** Ancre de vaisseau-mere sans nouvelle recente : vaisseau decharge, desassemble ou detruit. */
    public static boolean mothershipMissing(MinecraftServer server, AnchorRecord record) {
        return record.isMothership() && (record.lastSeen < 0
                || server.overworld().getGameTime() - record.lastSeen > MOTHERSHIP_STALE_TICKS);
    }

    /** Hauteur effective, ramenee dans les limites ; -1 si l'ancre est trop haute pour ouvrir un portail. */
    public static int effectiveHeight(MinecraftServer server, AnchorRecord record) {
        final int max = maxHeight(server, record);
        final int min = minHeight(record);
        if (max < min) {
            return -1;
        }
        return Math.max(min, Math.min(record.height, max));
    }

    public static String cleanName(String name) {
        String clean = name.replaceAll("\\p{Cntrl}", "").strip();
        if (clean.length() > MAX_NAME_LENGTH) {
            clean = clean.substring(0, MAX_NAME_LENGTH);
        }
        return clean;
    }
}

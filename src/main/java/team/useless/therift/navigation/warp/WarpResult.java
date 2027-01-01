package team.useless.therift.navigation.warp;

import java.util.UUID;

/**
 * Result of a jump.
 * @param success   true if the ship was moved
 * @param subLevels number of Sable sub-levels moved (the ship and what is attached to it)
 * @param shipId    Sable identifier of the ship, to be used to find it again after an inter-dimension jump (the Java
 * object changes, the identifier stays)
 * @param error     reason of the failure, or null
 */
public record WarpResult(boolean success, int subLevels, UUID shipId, String error) {

    public static WarpResult ok(int subLevels, UUID shipId) {
        return new WarpResult(true, subLevels, shipId, null);
    }

    public static WarpResult fail(UUID shipId, String error) {
        return new WarpResult(false, 0, shipId, error);
    }
}

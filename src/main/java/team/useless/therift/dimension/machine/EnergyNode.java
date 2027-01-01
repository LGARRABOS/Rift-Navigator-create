package team.useless.therift.dimension.machine;

/**
 * Point of a conduit network ({@link RiftNetworks}). Energy in thousandths of a charge unit (mCU), always whole: nothing
 * is lost in rounding. To be implemented by a block entity, which notifies the network when it arrives and leaves
 * ({@link RiftNetworks#changed}).
 */
public interface EnergyNode {
    /** mCU this point can give right away. */
    int supply();

    /** mCU this point can take right away. */
    int demand();

    /** Reserve (battery): it fills only with the surplus and drains only if the sources are not enough. */
    default boolean isStore() {
        return false;
    }

    /** Removes {@code amount} mCU ({@code amount <= supply()}). */
    void take(int amount);

    /** Adds {@code amount} mCU ({@code amount <= demand()}). */
    void give(int amount);
}

package team.useless.therift.navigation.jump;

import team.useless.therift.navigation.RiftConfig;

/**
 * Price of a jump. The coefficients are in {@link RiftConfig}.
 * <ul>
 * <li>Cells (distance): {@code C = min(96, (4 + D' / 250) x (1 + N / 1000) x k_dim)} charge units (CU), D' billed
 * distance ({@link #billedDistance}), N blocks of the ship, k_dim = 1.5 between two dimensions. The cap is a generator
 * full of plain cells (asked by the team, 23 December 2026).</li>
 * <li>Rotation (charge): {@code E = 128 x (1 + N / 500) x min(3, 0.25 + 0.75 x D' / 2,000)} kSU.s, drawn as fast as the
 * network can supply it (asked by the team, 1 January 2027), at least 16,384 SU and at least 10 s.</li>
 * </ul>
 */
public final class JumpCost {

    private JumpCost() {
    }

    /**
     * Cost in charge units, rounded up to the next multiple of 8 (a whole cell): a jump is always paid in full cells
     * (asked by the team, 7 December 2026).
     */
    public static int cost(int distance, int shipBlocks, boolean crossDimension) {
        return cost(distance, shipBlocks, crossDimension, false);
    }

    /** @param connector jump to a connector anchor (alignment and locking: x {@code cost.connector}) */
    public static int cost(int distance, int shipBlocks, boolean crossDimension, boolean connector) {
        final double c = (RiftConfig.COST_BASE.get() + billedDistance(distance) / RiftConfig.COST_BLOCKS_PER_UNIT.get())
                * (1.0 + shipBlocks / RiftConfig.COST_SHIP_SIZE_DIVISOR.get())
                * (crossDimension ? RiftConfig.COST_CROSS_DIMENSION.get() : 1.0)
                * (connector ? RiftConfig.COST_CONNECTOR.get() : 1.0);
        final int units = (int) Math.ceil(Math.max(1.0, Math.min(RiftConfig.COST_MAX.get(), c - 1e-9)));
        final int cell = team.useless.therift.dimension.content.RiftCellItem.CAPACITY;
        return (units + cell - 1) / cell * cell;
    }

    /**
     * Billed distance: the real distance up to {@code cost.fullPriceDistance}, then square root growth (joined without
     * a jump or a kink) so that long trips cost less and less per block.
     */
    private static double billedDistance(int distance) {
        final double full = RiftConfig.COST_FULL_PRICE_DISTANCE.get();
        return distance <= full ? distance : full * (2.0 * Math.sqrt(distance / full) - 1.0);
    }

    /** Rotation energy to accumulate before opening the rift, in SU.s: size of the ship and distance. */
    public static double energy(int distance, int shipBlocks) {
        final double start = RiftConfig.ENERGY_SHORT_JUMP.get();
        final double factor = Math.min(RiftConfig.ENERGY_LONG_JUMP.get(),
                start + (1.0 - start) * billedDistance(distance) / RiftConfig.COST_FULL_PRICE_DISTANCE.get());
        return RiftConfig.ENERGY_BASE.get() * 1000.0 * (1.0 + shipBlocks / RiftConfig.ENERGY_SHIP_DIVISOR.get()) * factor;
    }

    /**
     * Stress load of the charging generator, in SU: what the network can spare, never less than {@code charge.stress}
     * (a weaker network is overstressed and the charge pauses), nor more than what the shortest charge needs.
     * @param spare free capacity of the network without the generator, in SU
     */
    public static double draw(double required, double spare) {
        return Math.min(required / RiftConfig.CHARGE_MIN_SECONDS.get(), Math.max(RiftConfig.CHARGE_STRESS.get(), spare * 0.95));
    }
}

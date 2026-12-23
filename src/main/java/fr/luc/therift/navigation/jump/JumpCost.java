package fr.luc.therift.navigation.jump;

import fr.luc.therift.navigation.RiftConfig;

/**
 * Prix d'un saut. Les coefficients sont dans {@link RiftConfig}.
 * <ul>
 *     <li>Cellules (distance) : {@code C = min(96, (4 + D' / 250) x (1 + N / 1000) x k_dim)} unites de charge (UC),
 *     D' distance facturee ({@link #billedDistance}), N blocs du vaisseau, k_dim = 1,5 entre deux dimensions. Le plafond
 *     est un generateur plein de cellules simples (demande de Luc, 23 decembre 2026).</li>
 *     <li>Rotation (charge) : {@code E = 128 x (1 + N / 500)} kSU.s, aspires a 16 384 SU.</li>
 * </ul>
 */
public final class JumpCost {

    private JumpCost() {
    }

    /**
     * Cout en unites de charge, arrondi au multiple de 8 superieur (une cellule entiere) : un saut se paie toujours en
     * cellules pleines (demande de Luc, 7 decembre 2026).
     */
    public static int cost(int distance, int shipBlocks, boolean crossDimension) {
        return cost(distance, shipBlocks, crossDimension, false);
    }

    /** @param connector saut vers une ancre connecteur (alignement et verrouillage : x {@code cost.connector}) */
    public static int cost(int distance, int shipBlocks, boolean crossDimension, boolean connector) {
        final double c = (RiftConfig.COST_BASE.get() + billedDistance(distance) / RiftConfig.COST_BLOCKS_PER_UNIT.get())
                * (1.0 + shipBlocks / RiftConfig.COST_SHIP_SIZE_DIVISOR.get())
                * (crossDimension ? RiftConfig.COST_CROSS_DIMENSION.get() : 1.0)
                * (connector ? RiftConfig.COST_CONNECTOR.get() : 1.0);
        final int units = (int) Math.ceil(Math.max(1.0, Math.min(RiftConfig.COST_MAX.get(), c - 1e-9)));
        final int cell = fr.luc.therift.dimension.content.RiftCellItem.CAPACITY;
        return (units + cell - 1) / cell * cell;
    }

    /**
     * Distance facturee : la distance reelle jusqu'a {@code cost.fullPriceDistance}, puis une croissance en racine
     * carree (raccordee sans saut ni cassure) pour que les longs trajets coutent de moins en moins par bloc.
     */
    private static double billedDistance(int distance) {
        final double full = RiftConfig.COST_FULL_PRICE_DISTANCE.get();
        return distance <= full ? distance : full * (2.0 * Math.sqrt(distance / full) - 1.0);
    }

    /** Energie de rotation a accumuler avant d'ouvrir la faille, en SU.s. */
    public static double energy(int shipBlocks) {
        return RiftConfig.ENERGY_BASE.get() * 1000.0 * (1.0 + shipBlocks / RiftConfig.ENERGY_SHIP_DIVISOR.get());
    }

    /** Charge de stress du generateur pendant la charge, en SU. */
    public static float chargeStress() {
        return RiftConfig.CHARGE_STRESS.get();
    }
}

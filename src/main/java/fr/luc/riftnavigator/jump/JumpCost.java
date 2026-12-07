package fr.luc.riftnavigator.jump;

import fr.luc.riftnavigator.RiftConfig;

/**
 * Prix d'un saut. Les coefficients sont dans {@link RiftConfig}.
 * <ul>
 *     <li>Cellules (distance) : {@code C = ceil((4 + D / 250) x (1 + N / 1000) x k_dim)} unites de charge (UC),
 *     D distance horizontale en equivalent Overworld, N blocs du vaisseau, k_dim = 1,5 entre deux dimensions.</li>
 *     <li>Rotation (charge) : {@code E = 128 x (1 + N / 500)} kSU.s, aspires a 16 384 SU.</li>
 * </ul>
 */
public final class JumpCost {

    private JumpCost() {
    }

    /** Cout en unites de charge. */
    public static int cost(int distance, int shipBlocks, boolean crossDimension) {
        final double c = (RiftConfig.COST_BASE.get() + distance / RiftConfig.COST_BLOCKS_PER_UNIT.get())
                * (1.0 + shipBlocks / RiftConfig.COST_SHIP_SIZE_DIVISOR.get())
                * (crossDimension ? RiftConfig.COST_CROSS_DIMENSION.get() : 1.0);
        return (int) Math.ceil(c - 1e-9);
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

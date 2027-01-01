package team.useless.therift.navigation.compat.jei;

import team.useless.therift.dimension.content.EnergyContent;
import team.useless.therift.dimension.content.CrystalContent;

import team.useless.therift.navigation.RiftConfig;
import team.useless.therift.dimension.content.RiftCellItem;
import team.useless.therift.navigation.content.RiftContent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Recipe shown by JEI for the cell charger: an empty cell + the dust needed give a full cell. It is not a real recipe
 * of the game; the values come from the config {@code charger} when JEI loads its recipes.
 * @param seconds  time of a complete charge at 128 rpm
 * @param stress   stress imposed at 128 rpm, in SU
 */
public record CellChargingRecipe(ItemStack emptyCell, ItemStack dust, ItemStack fullCell, int units,
                                 double seconds, double stress) {

    /** Reference speed of the config ({@code charger.secondsPerUnit} is given at 128 rpm). */
    public static final int REFERENCE_RPM = 128;

    public static List<CellChargingRecipe> all() {
        return List.of(of(EnergyContent.RIFT_CELL.get()), of(EnergyContent.RIFT_CELL_REINFORCED.get()));
    }

    private static CellChargingRecipe of(RiftCellItem cell) {
        final int units = cell.capacity();
        final int perDust = Math.max(1, configOr(() -> RiftConfig.CHARGER_UNITS_PER_DUST.get(), 4));
        final double secondsPerUnit = configOr(() -> RiftConfig.CHARGER_SECONDS_PER_UNIT.get(), 1.25);
        final double stressPerRpm = configOr(() -> RiftConfig.CHARGER_STRESS.get(), 8.0);
        final int dust = (units + perDust - 1) / perDust;
        return new CellChargingRecipe(new ItemStack(cell), new ItemStack(CrystalContent.RIFT_DUST.get(), dust),
                RiftCellItem.full(cell), units, units * secondsPerUnit, stressPerRpm * REFERENCE_RPM);
    }

    /**
     * SERVER config: loaded in single player and synchronised by a remote server before JEI reads the recipes; default
     * value if it is not loaded yet.
     */
    private static <T> T configOr(java.util.function.Supplier<T> value, T fallback) {
        try {
            return value.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }
}

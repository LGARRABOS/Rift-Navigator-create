package fr.luc.therift.navigation.compat.jei;

import fr.luc.therift.dimension.content.EnergyContent;
import fr.luc.therift.dimension.content.CrystalContent;

import fr.luc.therift.navigation.RiftConfig;
import fr.luc.therift.dimension.content.RiftCellItem;
import fr.luc.therift.navigation.content.RiftContent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Recette affichee par JEI pour le chargeur de cellules : une cellule vide + la poussiere necessaire donnent une
 * cellule pleine. Ce n'est pas une vraie recette du jeu ; les valeurs viennent de la config {@code charger} au moment
 * ou JEI charge ses recettes.
 *
 * @param seconds  duree de la charge complete a 128 tr/min
 * @param stress   stress impose a 128 tr/min, en SU
 */
public record CellChargingRecipe(ItemStack emptyCell, ItemStack dust, ItemStack fullCell, int units,
                                 double seconds, double stress) {

    /** Vitesse de reference de la config ({@code charger.secondsPerUnit} est donne a 128 tr/min). */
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
     * Config SERVER : chargee en solo et synchronisee par un serveur distant avant que JEI ne lise les recettes ;
     * valeur par defaut si elle ne l'est pas encore.
     */
    private static <T> T configOr(java.util.function.Supplier<T> value, T fallback) {
        try {
            return value.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }
}

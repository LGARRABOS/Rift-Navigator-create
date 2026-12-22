package fr.luc.therift.dimension.machine;

import fr.luc.therift.TheRift;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Ce que fait une machine, affiche dans son ecran et par Jade. */
public enum MachineStatus {
    IDLE, WORKING, NO_ENERGY, OUTPUT_FULL, NO_RECIPE, BLOCKED, FULL, AMBIENT, NO_FLOW, BROKEN;

    public Component text() {
        return Component.translatable("machine." + TheRift.MOD_ID + ".status." + name().toLowerCase(Locale.ROOT));
    }

    public static MachineStatus of(int ordinal) {
        return values()[Math.floorMod(ordinal, values().length)];
    }
}

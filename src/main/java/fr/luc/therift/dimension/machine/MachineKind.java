package fr.luc.therift.dimension.machine;

/** Machines a ecran : nombre et place de leurs emplacements (entrees d'abord, sorties ensuite), dans la fenetre. */
public enum MachineKind {
    CONDENSER(1, 0, 1, 80, 36, 0, 0, 0, 0),
    BATTERY(8, 0, 4, 53, 27, 0, 0, 0, 0),
    CRUSHER(1, 4, 1, 48, 36, 2, 106, 27, 74),
    PRESS(1, 2, 1, 48, 36, 1, 116, 27, 82),
    MIXER(6, 3, 3, 26, 27, 1, 146, 18, 115),
    DRILL(0, 9, 1, 0, 0, 3, 62, 18, 0),
    WORKSHOP(12, 2, 4, 26, 18, 1, 140, 27, 108);

    public final int inputs;
    public final int outputs;
    private final int inColumns;
    private final int inX;
    private final int inY;
    private final int outColumns;
    private final int outX;
    private final int outY;
    /** Fleche d'avancement, 0 : aucune. */
    public final int arrowX;

    MachineKind(int inputs, int outputs, int inColumns, int inX, int inY, int outColumns, int outX, int outY, int arrowX) {
        this.inputs = inputs;
        this.outputs = outputs;
        this.inColumns = inColumns;
        this.inX = inX;
        this.inY = inY;
        this.outColumns = outColumns;
        this.outX = outX;
        this.outY = outY;
        this.arrowX = arrowX;
    }

    public int slots() {
        return inputs + outputs;
    }

    public int slotX(int slot) {
        return slot < inputs ? inX + slot % inColumns * 18 : outX + (slot - inputs) % outColumns * 18;
    }

    public int slotY(int slot) {
        return slot < inputs ? inY + slot / inColumns * 18 : outY + (slot - inputs) / outColumns * 18;
    }

    public boolean hasRecipes() {
        return this == CRUSHER || this == PRESS || this == MIXER || this == WORKSHOP;
    }
}

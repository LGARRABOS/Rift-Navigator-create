package fr.luc.therift.dimension.entity;

/** FICHIER GENERE par tools/make_guardian.py depuis les clips Blockbench. */
public final class ProwlerGait {
    /** Cible sur sol plat ordinaire, a la cadence de lecture du clip. */
    public static final double WALK_BLOCKS_PER_SECOND = 0.69205517;
    public static final double WALK_MOVEMENT_SPEED = 0.12661065;
    public static final double RUN_BLOCKS_PER_SECOND = 5.21041229;
    public static final double RUN_NAVIGATION_MULTIPLIER = 2.74388361;
    /** Marqueur impact et duree du clip attack, a 20 ticks/s. */
    public static final int ATTACK_IMPACT_TICKS = 7;
    public static final int ATTACK_DURATION_TICKS = 10;

    private ProwlerGait() { }
}

package team.useless.therift.dimension.abyss;

/** Runs the drawing of the dungeon in order: the island, the well, the rooms, then the light. Pure Java. */
final class AbyssDraw {
    final AbyssBuild build;
    final AbyssWell well;
    AbyssFinish finish;

    AbyssDraw(AbyssCells cells, long seed) {
        build = new AbyssBuild(cells, seed);
        well = new AbyssWell(build);
    }

    void run() {
        final AbyssQuarters quarters = new AbyssQuarters(build);
        final AbyssWorlds worlds = new AbyssWorlds(build);
        build.stop("approach", "Le sentier et les cils", "The Path and the Lashes", 13, 0, 150, 0, 90);
        build.stop("well", "Le bord du puits", "Rim of the Well", 0, 0, 92, 0, 0);
        build.stop("gate_rifts", "Porte des failles jumelles", "Gate of the Twin Rifts", -112, 114, 0, -130, 0);
        build.stop("gate_gaze", "Porte du regard", "Gate of the Gaze", 98, 103, 0, 120, 0);
        build.stop("gate_beam", "Porte du rayon", "Gate of the Beam", -80, 92, 0, -100, 0);
        build.stop("hands", "Le fond du puits, arène des Deux Mains", "Floor of the Well, the Two Hands", 0, 81, 34, 0, 0);
        quarters.declare();
        worlds.declare();
        new AbyssFactory(build).declare();
        new AbyssPrison(build).declare();
        well.terrain();
        well.carve();
        build.build();
        worlds.nerves();
        well.furnish();
        well.surface();
        finish = new AbyssFinish(build);
        finish.run();
        // the visiting points settle on the real floor
        final AbyssCells c = build.c;
        c.spots.replaceAll(s -> {
            final int from = s.y() == 0 ? 170 : s.y() + 3;
            final int y = build.ground(s.x(), from, s.z());
            return new AbyssCells.Spot(s.id(), s.fr(), s.en(), s.x(), y < 0 ? s.y() : y, s.z(), s.yaw());
        });
    }
}

package team.useless.therift.dimension.abyss;

import static team.useless.therift.dimension.abyss.AbyssStyle.ABYSS;

import team.useless.therift.dimension.abyss.AbyssBuild.Decor;
import team.useless.therift.dimension.abyss.AbyssBuild.Path;
import team.useless.therift.dimension.abyss.AbyssBuild.Room;
import team.useless.therift.dimension.abyss.AbyssBuild.Shape;

/**
 * Act 1: four quarters of eight rooms around the well, one per tier. Structure only: room is made for each trial, nothing moves yet. To
 * the west the twin rifts and, below, the beam; to the east the gaze and, below, the seen paths.
 */
final class AbyssQuarters {
    private static final int W = 5;
    private static final int H = 6;
    private final AbyssBuild b;

    AbyssQuarters(AbyssBuild build) {
        b = build;
    }

    private Room room(String id, String fr, String en, int x, int y, int z, int rx, int rz, int h, Shape shape, double ex, double ez, Decor decor) {
        final Room r = new Room(id, fr, en, x, y, z, rx, rz, h, ABYSS, shape, decor);
        r.ex = ex;
        r.ez = ez;
        b.rooms.add(r);
        return r;
    }

    private void chain(Room... rooms) {
        for (int i = 0; i + 1 < rooms.length; i++) {
            b.link(rooms[i], rooms[i + 1], W, H, ABYSS);
        }
    }

    void declare() {
        rifts();
        gaze();
        beam();
        seenPaths();
    }

    // ------------------------------------------------------------------ the twin rifts (first tier, west)
    private void rifts() {
        final int y = 108;
        final Room a = room("rift_fold", "Couloir plié", "Folded Hall", -146, y, 0, 15, 13, 11, Shape.OCTAGON, 1, 0, this::fold);
        final Room d = room("rift_plunge", "Grand plongeon", "The Plunge", -146, y, -44, 16, 16, 13, Shape.ROUND, 0, 1, this::plunge);
        final Room e = room("rift_choice", "Le tri", "The Sorting", -146, y, -88, 16, 15, 11, Shape.OCTAGON, 0, 1, this::choice);
        final Room f = room("rift_boulder", "Le caillou", "The Boulder", -190, y, -88, 17, 13, 11, Shape.HALL, 1, 0, this::boulder);
        final Room g = room("rift_stairs", "Escalier sans fin", "Endless Stairs", -190, y - 4, -44, 14, 14, 18, Shape.ROUND, 0, -1, this::endless);
        final Room h = room("rift_leap", "Saut double", "Double Leap", -190, y, 0, 15, 17, 12, Shape.HALL, 0, -1, this::leap);
        final Room k = room("rift_shadow", "Grande ombre", "The Great Shade", -190, y, 50, 20, 20, 15, Shape.ROUND, 0, -1, this::shade).low(6).ribs(12);
        final Room s = room("rift_secret", "Chambre du plafond", "Ceiling Chamber", -146, y + 2, 30, 7, 7, 7, Shape.CAVE, 0, -1, this::ceilingChamber).low(3).rough(1);
        b.enter(a, 7, 8, ABYSS, -119, 113, 0, -122, 113, 0);
        b.linkFrom(a, 9, d, W, H, ABYSS);
        chain(d, e, f, g, h, k);
        b.path(W, H, ABYSS, k.x + 18, y, 54, -150, y, 60, -124, y + 3, 52, -92, 113, 34, -88, 113, 28);
        b.path(3, 4, ABYSS, s.x - 5, y + 2, 32, -156, y + 1.5, 38, -164, y, 52, -168, y, 56);
    }

    private void fold(Room r) {
        // two halves of a corridor separated by a solid wall: the rifts are the only way through
        b.screen(r, 1, 2, 99, 0, 0);
        b.wallRift(r, b.angle(r, 128), 1, 2.2, 6);
        final int[] p = b.at(r, 6, 7);
        b.rift(p[0], r.y + 1, p[1], r.ex, r.ez, 2.2, 6, ABYSS);
        for (int s = -8; s <= 8; s += 8) {
            final int[] q = b.at(r, -4, s == 0 ? 20 : s);
            b.column(q[0], r.y + 1, q[1], r.y + 6, ABYSS);
        }
        // a window in the wall: you see what comes next before understanding how to get there
        for (int s = -2; s <= 2; s++) {
            for (int t = 1; t <= 2; t++) {
                final int[] q = b.at(r, t, s);
                b.set(q[0], r.y + 3, q[1], "rift_glass");
                b.set(q[0], r.y + 4, q[1], "rift_glass");
            }
        }
    }

    private void plunge(Room r) {
        b.pit(r, 9, "abyss_dungeon_tiles", (x, z) -> Math.hypot(x, z) < 6.3);
        b.floorRift(r.x, r.y - 8, r.z, 4);
        b.ring(r.x, r.y, r.z, 6.4, 8.2, "abyss_dungeon_tiles");
        for (int i = 0; i < 12; i++) {
            final double t = Math.toRadians(i * 30 + 15);
            b.put((int) Math.round(r.x + 7.4 * Math.cos(t)), r.y + 1, (int) Math.round(r.z + 7.4 * Math.sin(t)), i % 3 == 0 ? "abyss_dungeon_brick_wall" : null);
        }
        b.wallRift(r, b.angle(r, 40), 6, 1.8, 5);
        // ledge to reach with the momentum of the fall
        for (int s = -5; s <= 5; s++) {
            for (int f = 11; f <= 16; f++) {
                final int[] q = b.at(r, f, s - 10);
                if (b.inside(r, q[0], r.y + 5, q[1])) {
                    b.set(q[0], r.y + 5, q[1], "smooth_abyss_dungeon_stone");
                    b.set(q[0], r.y + 4, q[1], "abyss_dungeon_bricks");
                    if (f > 12) {
                        b.set(q[0], r.y + 3, q[1], "abyss_stone");
                    }
                }
            }
        }
    }

    private void choice(Room r) {
        final String[] mark = {"rift_crystal_block", "cyan_crystal_block", "magenta_crystal_block", "ember_crystal_ore"};
        for (int i = 0; i < 4; i++) {
            final double a = Math.toRadians(45 + i * 90);
            final double dx = Math.cos(a);
            final double dz = Math.sin(a);
            b.rift(r.x + dx * 9.5, r.y + 1, r.z + dz * 9.5, dx, dz, 1.8, 6, ABYSS);
            b.pedestal((int) Math.round(r.x + dx * 6 + dz * 3), r.y + 1, (int) Math.round(r.z + dz * 6 - dx * 3), ABYSS, mark[i]);
        }
        b.disc(r.x, r.y, r.z, 3.4, "abyss_dungeon_tiles");
        for (int i = 0; i < 4; i++) {
            final double a = Math.toRadians(45 + i * 90);
            for (double t = 0; t < 8; t += 0.5) {
                b.set((int) Math.round(r.x + Math.cos(a) * t), r.y, (int) Math.round(r.z + Math.sin(a) * t), "smooth_abyss_dungeon_stone");
            }
        }
        b.set(r.x, r.y, r.z, "chiseled_abyss_dungeon_bricks");
    }

    private void boulder(Room r) {
        // ramp where the boulder gathers speed, rift at the end, wall to break on the other side
        for (int f = -12; f <= 4; f++) {
            final int up = f < -8 ? 4 : Math.max(0, 4 - (f + 8) / 2);
            for (int s = -10; s <= -5; s++) {
                final int[] q = b.at(r, f, s);
                for (int k = 1; k <= up; k++) {
                    if (b.inside(r, q[0], r.y + k, q[1])) {
                        b.set(q[0], r.y + k, q[1], k == up ? s == -10 || s == -5 ? "abyss_dungeon_tiles" : "smooth_abyss_dungeon_stone" : "abyss_dungeon_bricks");
                    }
                }
            }
        }
        final int[] rock = b.at(r, -10, -7);
        b.blob(rock[0], r.y + 7, rock[1], 2.4, 2.4, 2.4, "abyss_stone", "cobbled_abyss_stone");
        final int[] q = b.at(r, 7, -7);
        b.rift(q[0], r.y + 1, q[1], r.ex, r.ez, 2.4, 6, ABYSS);
        final int[] p = b.at(r, 2, 7);
        b.rift(p[0], r.y + 1, p[1], r.ex, r.ez, 2.4, 6, ABYSS);
        // cracked wall and its niche
        for (int s = 3; s <= 11; s++) {
            for (int k = 1; k <= 7; k++) {
                final int[] w = b.at(r, 11, s);
                if (b.inside(r, w[0], r.y + k, w[1])) {
                    b.set(w[0], r.y + k, w[1], Math.abs(s - 7) < 3 && k < 5 ? "cracked_abyss_dungeon_bricks" : b.wallOf(ABYSS, w[0], r.y + k, w[1], 0.3));
                }
            }
        }
    }

    private void endless(Room r) {
        // spiral around a core: a rift at the bottom, a rift at the top, same step
        b.bigColumn(r.x, r.y + 1, r.z, r.y + 17, 2.3, ABYSS);
        final double start = Math.atan2(r.ez, r.ex) + 0.6;
        for (int i = 0; i < 150; i++) {
            final double a = start + i * 0.075;
            final double up = i * 0.085;
            for (double t = 3; t <= 7.4; t += 0.4) {
                final int x = (int) Math.round(r.x + Math.cos(a) * t);
                final int z = (int) Math.round(r.z + Math.sin(a) * t);
                final int y = r.y + 1 + (int) up;
                if (b.c.air(x, y, z)) {
                    b.set(x, y, z, up - (int) up < 0.5 ? "smooth_abyss_dungeon_stone_slab[type=bottom]" : "smooth_abyss_dungeon_stone");
                    if (up > 1 && b.c.air(x, y - 1, z) && t < 6) {
                        b.set(x, y - 1, z, "abyss_dungeon_bricks");
                    }
                }
            }
        }
        final double end = start + 150 * 0.075;
        b.rift(r.x + Math.cos(end + 0.2) * 5.3, r.y + 14, r.z + Math.sin(end + 0.2) * 5.3, -Math.sin(end), Math.cos(end), 1.3, 4, null);
        b.rift(r.x + Math.cos(start - 0.25) * 5.5, r.y + 1, r.z + Math.sin(start - 0.25) * 5.5, -Math.sin(start), Math.cos(start), 1.6, 5, null);
    }

    private void leap(Room r) {
        b.pit(r, 6, "abyss_eye_pupil", (x, z) -> {
            final int f = (int) Math.round(-x * r.ex - z * r.ez);
            return f > -8 && f < 9;
        });
        for (int s = -6; s <= 6; s += 12) {
            final int[] q = b.at(r, 0, s);
            for (int y = r.y - 5; y <= r.y; y++) {
                b.disc(q[0], y, q[1], y == r.y ? 2.6 : 1.8, y == r.y ? "smooth_abyss_dungeon_stone" : "abyss_stone");
            }
            b.rift(q[0], r.y + 1, q[1], r.ex, r.ez, 1.5, 5, null);
        }
        b.wallRift(r, b.angle(r, 75), 4, 1.6, 5);
        b.wallRift(r, b.angle(r, -75), 4, 1.6, 5);
    }

    private void shade(Room r) {
        for (int i = 0; i < 8; i++) {
            final double a = Math.toRadians(i * 45 + 22);
            final int x = (int) Math.round(r.x + Math.cos(a) * 12.5);
            final int z = (int) Math.round(r.z + Math.sin(a) * 12.5);
            if (i % 3 == 2) {
                final int h = 2 + (int) (b.rnd(x, 0, z) * 4);
                for (int k = 0; k < h; k++) {
                    b.disc(x, r.y + 1 + k, z, 1.3, k == h - 1 ? "cracked_abyss_dungeon_bricks" : "abyss_dungeon_pillar");
                }
            } else {
                b.bigColumn(x, r.y + 1, z, r.y + 13, 1.3, ABYSS);
            }
        }
        b.ring(r.x, r.y, r.z, 7, 8.2, "smooth_abyss_dungeon_stone");
        b.disc(r.x, r.y, r.z, 3, "abyss_eye_pupil");
        b.ring(r.x, r.y, r.z, 3, 4.2, "chiseled_abyss_dungeon_bricks");
        b.wallRift(r, b.angle(r, 0), 1, 3, 9);
        b.chandelier(r.x, r.y + 1, r.z, 7, ABYSS);
        b.stop("rift_shadow", "Failles jumelles : la grande ombre", "Twin Rifts: the Great Shade", r.x, r.y + 1, r.z - 14, r.x, r.z);
    }

    private void ceilingChamber(Room r) {
        cache(r, "abyss_secret_rifts");
        b.floorRift(r.x, r.y, r.z - 3, 2);
    }

    /** Small cave: a chest, crystals, a little moss. */
    private void cache(Room r, String loot) {
        b.patches(r, 0.45, 61, "veined_abyss_moss");
        final int[] q = b.at(r, 3, 0);
        b.set(q[0], r.y, q[1], "chiseled_abyss_dungeon_bricks");
        b.chest(q[0], r.y + 1, q[1], AbyssBuild.toward(r.ex, r.ez), loot);
        for (int s = -1; s <= 1; s += 2) {
            final int[] p = b.at(r, 3, s * 3);
            b.crystal(p[0], r.y + 1, p[1], 0.95, 4, s, 0.5, s < 0 ? "magenta_crystal_block" : "rift_crystal_block");
        }
        b.scatter(r, 0.12, 62, "black_fern", "red_bulb");
    }

    // ------------------------------------------------------------------ the gaze (second tier, east)
    private void gaze() {
        final int y = 97;
        final Room a = room("gaze_lid", "Paupière lente", "Slow Eyelid", 146, y, 0, 15, 14, 13, Shape.ROUND, -1, 0, this::slowLid);
        final Room d = room("gaze_columns", "Galerie des colonnes", "Gallery of Columns", 146, y, -44, 13, 17, 12, Shape.HALL, 0, 1, this::gallery);
        final Room e = room("gaze_three", "Les trois yeux", "The Three Eyes", 146, y, -88, 17, 15, 13, Shape.OCTAGON, 0, 1, this::threeEyes);
        final Room f = room("gaze_floor", "Sol fragile", "Brittle Floor", 190, y, -88, 16, 13, 12, Shape.HALL, -1, 0, this::brittle);
        final Room g = room("gaze_statue", "Statue vivante", "The Living Statue", 190, y, -44, 15, 15, 16, Shape.ROUND, 0, -1, this::statue);
        final Room h = room("gaze_shield", "Bouclier de pierre", "Stone Shield", 190, y, 0, 13, 17, 12, Shape.HALL, 0, -1, this::shield);
        final Room k = room("gaze_prowler", "Le grand rôdeur", "The Great Prowler", 190, y, 50, 20, 20, 16, Shape.OCTAGON, 0, -1, this::prowler).low(6).ribs(12);
        final Room s = room("gaze_secret", "L'angle mort", "The Blind Spot", 168, y, -22, 7, 6, 7, Shape.CAVE, -1, 0, r -> cache(r, "abyss_secret_gaze")).low(3).rough(1);
        b.enter(a, 7, 8, ABYSS, 103, 102, 0, 107, 102, 0);
        chain(a, d, e, f, g, h, k);
        b.path(W, H, ABYSS, k.x - 18, y, 54, 150, y, 58, 116, y + 2, 48, 84, 102, 32, 78, 102, 26);
        b.path(3, 4, ABYSS, s.x - 5, y, -24, 160, y, -30, 156, y, -34);
    }

    private void slowLid(Room r) {
        b.wallEye(r, b.angle(r, 0), 6, 4.2, 0.62);
        for (int i = 0; i < 5; i++) {
            final int f = -8 + i * 4;
            final int s = i % 2 == 0 ? -5 : 4;
            shelter(r, f, s - 2, s + 2, 3);
        }
    }

    /** Low shelter wall: you hide behind it from a gaze coming from the back. */
    private void shelter(Room r, int f, int s0, int s1, int height) {
        for (int s = s0; s <= s1; s++) {
            final int[] q = b.at(r, f, s);
            for (int k = 1; k <= height; k++) {
                if (b.inside(r, q[0], r.y + k, q[1])) {
                    b.set(q[0], r.y + k, q[1], k == height ? "smooth_abyss_dungeon_stone" : s == s0 || s == s1 ? "abyss_dungeon_pillar" : b.wallOf(ABYSS, q[0], r.y + k, q[1], 0.2));
                }
            }
        }
    }

    private void gallery(Room r) {
        for (int f = -11; f <= 9; f += 5) {
            for (int s = -6; s <= 6; s += 4) {
                final int[] q = b.at(r, f, s + ((f + 11) / 5 % 2 == 0 ? 0 : 2) - 1);
                if (!(f == -11 && Math.abs(s + 1) < 3) && b.inside(r, q[0], r.y + 2, q[1])) {
                    b.bigColumn(q[0], r.y + 1, q[1], r.y + (int) b.vault(r, b.dist(r, q[0], q[1], 0), q[0], q[1]), 0.8, ABYSS);
                }
            }
        }
        b.wallEye(r, b.angle(r, 18), 7, 3.6, 0.9);
    }

    private void threeEyes(Room r) {
        b.wallEye(r, b.angle(r, 0), 7, 3.6, 0.9);
        b.wallEye(r, b.angle(r, 65), 6, 3, 0.5);
        b.wallEye(r, b.angle(r, 137), 6, 3, 0.9);
        for (int[] q : new int[][] {{-6, -7}, {-3, 3}, {2, -4}, {5, 6}, {0, 9}, {7, -8}}) {
            final int[] p = b.at(r, q[0], q[1]);
            b.box(p[0] - 1, r.y + 1, p[1] - 1, p[0] + 1, r.y + 3, p[1] + 1, "abyss_dungeon_bricks");
            b.box(p[0] - 1, r.y + 4, p[1] - 1, p[0] + 1, r.y + 4, p[1] + 1, "abyss_dungeon_tiles");
            b.set(p[0], r.y + 4, p[1], "chiseled_abyss_dungeon_bricks");
        }
    }

    private void brittle(Room r) {
        b.pit(r, 7, "abyss_stone", (x, z) -> {
            final int f = (int) Math.round(-x * r.ex - z * r.ez);
            return f > -11 && x * r.ez - z * r.ex < 9;
        });
        // cracked tiles carried by thin columns
        for (int f = -9; f <= 8; f += 4) {
            for (int s = -9; s <= 9; s += 4) {
                if (b.rnd(f, 5, s) < 0.16) {
                    continue;
                }
                final int[] q = b.at(r, f, s);
                if (b.dist(r, q[0], q[1], 0) > 0.93) {
                    continue;
                }
                b.box(q[0] - 1, r.y, q[1] - 1, q[0] + 1, r.y, q[1] + 1, b.rnd(q[0], 1, q[1]) < 0.5 ? "cracked_abyss_dungeon_bricks" : "abyss_dungeon_tiles");
                b.box(q[0], r.y - 6, q[1], q[0], r.y - 1, q[1], "abyss_dungeon_pillar");
            }
        }
        b.wallEye(r, b.angle(r, 35), 6, 3, 0.8);
    }

    private void statue(Room r) {
        // seated colossus, an eye in place of its face
        final int f = 8;
        b.box(r, f - 4, -5, 1, f + 5, 5, 2, "smooth_abyss_dungeon_stone");
        b.box(r, f - 1, -3, 3, f + 4, 3, 5, "abyss_dungeon_tiles");
        b.box(r, f - 4, -3, 3, f - 1, -2, 5, "abyss_dungeon_bricks");
        b.box(r, f - 4, 2, 3, f - 1, 3, 5, "abyss_dungeon_bricks");
        b.box(r, f + 1, -3, 6, f + 4, 3, 10, "abyss_dungeon_bricks");
        b.box(r, f, -5, 6, f + 2, -4, 10, "abyss_dungeon_tiles");
        b.box(r, f, 4, 6, f + 2, 5, 10, "abyss_dungeon_tiles");
        b.box(r, f - 3, -5, 6, f, -4, 6, "abyss_dungeon_tiles");
        b.box(r, f - 3, 4, 6, f, 5, 6, "abyss_dungeon_tiles");
        b.box(r, f + 1, -2, 11, f + 4, 2, 14, "smooth_abyss_dungeon_stone");
        final int[] face = b.at(r, f + 0.4, 0);
        b.eye(face[0], r.y + 12.5, face[1], r.ex, r.ez, 1.7, 0.9);
        for (int[] q : new int[][] {{-7, -8}, {-7, 8}, {1, -10}, {1, 10}}) {
            final int[] p = b.at(r, q[0], q[1]);
            b.pedestal(p[0], r.y + 1, p[1], ABYSS, "abyss_dungeon_pillar");
            b.set(p[0], r.y + 4, p[1], "chiseled_abyss_dungeon_bricks");
        }
    }

    private void shield(Room r) {
        // aisle with a rail dug in it: the block to push shields you from the gaze
        for (int f = -13; f <= 13; f++) {
            for (int s = -2; s <= 2; s++) {
                final int[] q = b.at(r, f, s);
                if (b.dist(r, q[0], q[1], 0) < 0.97) {
                    b.set(q[0], r.y, q[1], Math.abs(s) == 2 ? "smooth_abyss_dungeon_stone" : "abyss_dungeon_tiles");
                }
            }
        }
        for (int f = -8; f <= 8; f += 4) {
            for (int s = -5; s <= 5; s += 10) {
                final int[] q = b.at(r, f, s);
                b.column(q[0], r.y + 1, q[1], r.y + 5, ABYSS);
                b.set(q[0], r.y + 6, q[1], "abyss_dungeon_tiles");
            }
        }
        for (int f = -8; f <= 8; f++) {
            for (int s = -5; s <= 5; s += 10) {
                final int[] q = b.at(r, f, s);
                b.set(q[0], r.y + 6, q[1], "abyss_dungeon_tiles");
            }
        }
        b.box(r, -7, -1, 1, -5, 1, 3, "abyss_dungeon_bricks");
        b.box(r, -6, 0, 3, -6, 0, 3, "chiseled_abyss_dungeon_bricks");
        b.wallEye(r, b.angle(r, 0), 8, 3.4, 0.9);
    }

    private void prowler(Room r) {
        for (int i = 0; i < 6; i++) {
            final double a = Math.toRadians(i * 60);
            final int x = (int) Math.round(r.x + Math.cos(a) * 11);
            final int z = (int) Math.round(r.z + Math.sin(a) * 11);
            if (i % 2 == 0) {
                b.bigColumn(x, r.y + 1, z, r.y + 14, 1.5, ABYSS);
            } else {
                b.box(x - 2, r.y + 1, z - 1, x + 2, r.y + 2, z + 1, "abyss_dungeon_bricks");
                b.box(x - 1, r.y + 3, z - 1, x + 1, r.y + 3 + i / 2, z, "cracked_abyss_dungeon_bricks");
            }
        }
        // claw marks on the floor
        for (int i = 0; i < 5; i++) {
            final int[] o = b.at(r, -6 + i * 3, -3 + i % 3 * 3);
            for (int s = 0; s < 3; s++) {
                for (int t = 0; t < 4; t++) {
                    b.swap(o[0] + t, r.y, o[1] + s * 2 + t / 2, "abyss_eye_pupil");
                }
            }
        }
        b.wallEye(r, b.angle(r, 0), 9, 4.5, 0.35);
        b.chandelier(r.x, r.y + 1, r.z, 7, ABYSS);
        b.stop("gaze_prowler", "Regard : le grand rôdeur", "The Gaze: the Great Prowler", r.x, r.y + 1, r.z - 14, r.x, r.z);
    }

    // ------------------------------------------------------------------ the beam (third tier, west)
    private void beam() {
        final int y = 84;
        final Room a = room("beam_crust", "Première croûte", "First Crust", -118, y, 0, 14, 13, 11, Shape.OCTAGON, 1, 0, this::firstCrust);
        final Room d = room("beam_pillars", "Piliers à garder", "Pillars to Spare", -118, y, -44, 15, 15, 12, Shape.ROUND, 0, 1, this::pillars);
        final Room e = room("beam_regrow", "Croûte qui repousse", "Growing Crust", -118, y, -88, 13, 16, 11, Shape.HALL, 0, 1, this::regrow);
        final Room f = room("beam_light", "Puits de lumière", "Well of Light", -162, y, -88, 16, 15, 14, Shape.ROUND, 1, 0, this::lightWell);
        final Room g = room("beam_two", "Deux yeux", "Two Eyes", -162, y, -44, 16, 15, 10, Shape.OCTAGON, 0, -1, this::twoEyes);
        final Room h = room("beam_ceiling", "Le plafond", "The Ceiling", -162, y, 0, 15, 15, 16, Shape.HALL, 0, -1, this::highTiers);
        final Room k = room("beam_jelly", "La grande méduse", "The Great Jelly", -162, y, 50, 20, 19, 16, Shape.ROUND, 0, -1, this::jelly).low(6).ribs(12);
        final Room s = room("beam_secret", "Le mur trop noir", "The Too Dark Wall", -140, y, -66, 7, 6, 7, Shape.CAVE, 1, 0, r -> cache(r, "abyss_secret_beam")).low(3).rough(1);
        b.enter(a, 7, 7, ABYSS, -85, 91, 0, -91, 90.5, 0);
        b.linkFrom(a, 10, d, W, H, ABYSS);
        chain(d, e);
        b.linkFrom(e, 12, f, W, H, ABYSS);
        chain(f, g, h, k);
        b.path(W, H, ABYSS, k.x + 18, y, 54, -124, y, 56, -92, y + 4, 42, -66, 91, 26, -60, 91, 21);
        final Path p = b.path(3, 4, ABYSS, s.x + 5, y, -68, -130, y, -74, -126, y, -78);
        p.points.size();
    }

    private void crust(Room r, int f, int s0, int s1, int height) {
        for (int s = s0; s <= s1; s++) {
            for (int k = 1; k <= height; k++) {
                final int[] q = b.at(r, f, s);
                if (b.inside(r, q[0], r.y + k, q[1])) {
                    b.set(q[0], r.y + k, q[1], "black_crust");
                }
            }
        }
    }

    private void firstCrust(Room r) {
        b.screen(r, 5, 2, 0, 5, 6);
        crust(r, 5, -2, 2, 6);
        crust(r, 6, -1, 1, 5);
        b.wallEye(r, b.angle(r, 110), 5, 2.6, 0.9);
        final int[] q = b.at(r, -3, -7);
        b.pedestal(q[0], r.y + 1, q[1], ABYSS, "chiseled_abyss_dungeon_bricks");
        blackPatch(r, 63);
    }

    private void blackPatch(Room r, int salt) {
        b.patches(r, 0.72, salt, "black_crust");
    }

    private void pillars(Room r) {
        for (int i = 0; i < 10; i++) {
            final double a = Math.toRadians(i * 36 + 10);
            final double t = i % 2 == 0 ? 9.5 : 5.5;
            final int x = (int) Math.round(r.x + Math.cos(a) * t);
            final int z = (int) Math.round(r.z + Math.sin(a) * t);
            final int top = r.y + (int) b.vault(r, b.dist(r, x, z, 0), x, z);
            if (i % 3 == 0) {
                for (int y = r.y + 1; y <= top; y++) {
                    b.disc(x, y, z, 1.2, "black_crust");
                }
            } else {
                b.bigColumn(x, r.y + 1, z, top, 1.2, ABYSS);
            }
        }
        b.wallEye(r, b.angle(r, 20), 6, 3, 0.9);
    }

    private void regrow(Room r) {
        for (int f = -6; f <= 8; f += 7) {
            b.screen(r, f, 1, 0, 5, 6);
            crust(r, f, -2, 2, 6);
        }
        b.wallEye(r, b.angle(r, 28), 7, 2.4, 0.9);
        for (int f = -3; f <= 11; f += 7) {
            for (int s = -1; s <= 1; s += 2) {
                final int[] q = b.at(r, f, s * 8);
                b.pedestal(q[0], r.y + 1, q[1], ABYSS, "abyss_dungeon_lamp");
            }
        }
    }

    private void lightWell(Room r) {
        // the eye in the middle looks at four hearths
        for (int k = 1; k <= 3; k++) {
            b.disc(r.x, r.y + k, r.z, 4.6 - k, k == 3 ? "smooth_abyss_dungeon_stone" : "abyss_dungeon_tiles");
        }
        b.blob(r.x, r.y + 6, r.z, 2.7, 2.7, 2.7, "abyss_eyelid");
        for (int i = 0; i < 4; i++) {
            final double a = Math.toRadians(45 + 90 * i);
            b.eye(r.x + Math.cos(a) * 2.2, r.y + 6, r.z + Math.sin(a) * 2.2, Math.cos(a), Math.sin(a), 1.7, 0.9);
            final int x = (int) Math.round(r.x + Math.cos(a) * 11);
            final int z = (int) Math.round(r.z + Math.sin(a) * 11);
            b.disc(x, r.y + 1, z, 1.6, "smooth_abyss_dungeon_stone");
            b.pedestal(x, r.y + 2, z, ABYSS, i % 2 == 0 ? "rift_glass" : "black_crust");
            for (double t = 5; t < 9; t += 0.5) {
                b.swap((int) Math.round(r.x + Math.cos(a) * t), r.y, (int) Math.round(r.z + Math.sin(a) * t), "abyss_dungeon_tiles");
            }
        }
    }

    private void twoEyes(Room r) {
        b.wallEye(r, b.angle(r, 55), 5, 2.8, 0.9);
        b.wallEye(r, b.angle(r, -55), 5, 2.8, 0.9);
        b.box(r, -1, -10, 1, 0, -5, 5, "abyss_dungeon_bricks");
        b.box(r, -1, 5, 1, 0, 10, 5, "abyss_dungeon_bricks");
        b.screen(r, 6, 1, 0, 7, 7);
        crust(r, 6, -3, 3, 7);
        for (int s = -3; s <= 3; s += 6) {
            final int[] q = b.at(r, -7, s);
            b.column(q[0], r.y + 1, q[1], r.y + 5, ABYSS);
        }
    }

    private void highTiers(Room r) {
        // two levels of ledges, a staircase, the crust on the ceiling
        for (int up = 5; up <= 10; up += 5) {
            for (int x = r.x - r.rx; x <= r.x + r.rx; x++) {
                for (int z = r.z - r.rz; z <= r.z + r.rz; z++) {
                    final double d = b.dist(r, x, z, 0);
                    final double f = -(x - r.x) * r.ex - (z - r.z) * r.ez;
                    if (d > (up == 5 ? 0.66 : 0.76) && d < 1.01 && b.inside(r, x, r.y + up, z) && f > -r.rz + (up == 5 ? 5 : 11)) {
                        b.set(x, r.y + up, z, d < (up == 5 ? 0.74 : 0.84) ? "smooth_abyss_dungeon_stone" : "abyss_dungeon_paving");
                        if (d > 0.88) {
                            b.set(x, r.y + up - 1, z, "abyss_dungeon_bricks");
                        }
                    }
                }
            }
        }
        for (int i = 0; i < 5; i++) {
            for (int s = 11; s <= 13; s++) {
                final int[] q = b.at(r, -13 + i, s);
                for (int k = 1; k <= i + 1; k++) {
                    b.set(q[0], r.y + k, q[1], k == i + 1 ? "smooth_abyss_dungeon_stone" : "abyss_dungeon_bricks");
                }
                final int[] p = b.at(r, -7 + i, -s);
                for (int k = 6; k <= i + 6; k++) {
                    b.set(p[0], r.y + k, p[1], k == i + 6 ? "smooth_abyss_dungeon_stone" : "abyss_dungeon_bricks");
                }
            }
        }
        for (int x = r.x - 6; x <= r.x + 6; x++) {
            for (int z = r.z - 6; z <= r.z + 6; z++) {
                if (Math.hypot(x - r.x, z - r.z) < 5.5 + b.noise(x, 1, z, 3, 64)) {
                    final int top = r.y + (int) b.vault(r, b.dist(r, x, z, 0), x, z);
                    b.set(x, top, z, "black_crust");
                    b.set(x, top + 1, z, "black_crust");
                }
            }
        }
        b.wallEye(r, b.angle(r, 0), 12, 2.4, 0.9);
    }

    private void jelly(Room r) {
        b.pit(r, 3, "abyss_dungeon_tiles", (x, z) -> Math.hypot(x, z) < 8.4);
        b.disc(r.x, r.y - 3, r.z, 2, "chiseled_abyss_dungeon_bricks");
        for (int i = 0; i < 8; i++) {
            final double a = Math.toRadians(i * 45 + 22);
            final int x = (int) Math.round(r.x + Math.cos(a) * 9.6);
            final int z = (int) Math.round(r.z + Math.sin(a) * 9.6);
            b.pedestal(x, r.y + 1, z, ABYSS, i % 2 == 0 ? "abyss_dungeon_lamp" : "abyss_dungeon_brick_wall");
        }
        // steps to climb back out of the pool
        for (int i = 0; i < 4; i++) {
            final double a = Math.toRadians(i * 90);
            for (int k = 0; k < 2; k++) {
                for (int s = -1; s <= 1; s++) {
                    final int x = (int) Math.round(r.x + Math.cos(a) * (7.6 - k) - Math.sin(a) * s);
                    final int z = (int) Math.round(r.z + Math.sin(a) * (7.6 - k) + Math.cos(a) * s);
                    b.box(x, r.y - 2, z, x, r.y - 1 - k, z, "abyss_dungeon_bricks");
                }
            }
        }
        for (int i = 0; i < 60; i++) {
            final double a = b.random.nextDouble(Math.PI * 2);
            final double t = 9 + b.random.nextDouble(8);
            b.hang((int) (r.x + Math.cos(a) * t), r.y + 4, (int) (r.z + Math.sin(a) * t), 2 + b.random.nextInt(4), "abyss_tendrils_plant", "abyss_tendrils");
        }
        crust(r, 16, -4, 4, 8);
        b.stop("beam_jelly", "Rayon : la grande méduse", "The Beam: the Great Jelly", r.x, r.y + 1, r.z - 14, r.x, r.z);
    }

    // ------------------------------------------------------------------ the seen paths (bottom of the well, east)
    private void seenPaths() {
        final int y = 77;
        final Room a = room("path_small", "Petit pont", "Small Bridge", 104, y, 0, 14, 13, 11, Shape.ROUND, -1, 0, this::smallBridge);
        final Room d = room("path_bent", "Pont coudé", "Bent Bridge", 104, y, -44, 15, 16, 12, Shape.HALL, 0, 1, this::bentBridge);
        final Room e = room("path_back", "À reculons", "Backwards", 104, y, -88, 12, 17, 11, Shape.HALL, 0, 1, this::backwards);
        final Room f = room("path_lifts", "Les ascenseurs", "The Lifts", 148, y, -88, 15, 15, 15, Shape.OCTAGON, -1, 0, this::lifts);
        final Room g = room("path_forest", "Forêt de piliers", "Forest of Pillars", 148, y, -44, 16, 16, 14, Shape.ROUND, 0, -1, this::pillarForest);
        final Room h = room("path_carnations", "Les œillets", "The Little Eyes", 148, y, 0, 15, 15, 13, Shape.OCTAGON, 0, -1, this::littleEyes);
        final Room k = room("path_mother", "Mère des œillets", "Mother of Eyes", 148, y, 50, 20, 20, 16, Shape.ROUND, 0, -1, this::mother).low(6).ribs(12);
        final Room s = room("path_secret", "Pont invisible", "The Unseen Bridge", 126, y, -22, 7, 6, 7, Shape.CAVE, -1, 0, r -> cache(r, "abyss_secret_paths")).low(3).rough(1);
        b.enter(a, 7, 7, ABYSS, 68, 80, 0, 76, 80, 0);
        b.linkFrom(a, 9, d, W, H, ABYSS);
        chain(d, e);
        b.linkFrom(e, 14, f, W, H, ABYSS);
        chain(f, g, h, k);
        b.path(W, H, ABYSS, k.x - 18, y, 54, 112, y, 56, 82, y + 1, 44, 56, 80, 28, 50, 80, 23);
        b.path(3, 4, ABYSS, s.x - 5, y, -24, 118, y, -28, 113, y, -34);
    }

    /** Pit across the whole width between two banks. */
    private void chasm(Room r, int from, int to, int depth) {
        b.pit(r, depth, "abyss_eye_pupil", (x, z) -> {
            final double f = -x * r.ex - z * r.ez;
            return f > from && f < to;
        });
    }

    private void walkway(Room r, int f0, int s0, int f1, int s1, int up) {
        b.box(r, f0, s0, up, f1, s1, up, "gaze_walkway");
    }

    private void bridgeHead(Room r, int f, int s) {
        for (int o = -3; o <= 3; o += 6) {
            final int[] q = b.at(r, f, s + o);
            if (b.inside(r, q[0], r.y + 1, q[1])) {
                b.pedestal(q[0], r.y + 1, q[1], ABYSS, "abyss_dungeon_lamp");
            }
        }
    }

    private void smallBridge(Room r) {
        chasm(r, -6, 6, 3);
        walkway(r, -5, -1, 5, 1, 0);
        bridgeHead(r, -7, 0);
        bridgeHead(r, 7, 0);
    }

    private void bentBridge(Room r) {
        chasm(r, -10, 10, 9);
        walkway(r, -9, -8, 0, -6, 0);
        walkway(r, -1, -8, 1, 7, 0);
        walkway(r, 0, 5, 9, 7, 0);
        bridgeHead(r, -11, -7);
        bridgeHead(r, 11, 6);
        for (int[] q : new int[][] {{0, -7}, {0, 6}}) {
            final int[] p = b.at(r, q[0], q[1]);
            b.box(p[0], r.y - 8, p[1], p[0], r.y - 1, p[1], "abyss_dungeon_pillar");
        }
    }

    private void backwards(Room r) {
        chasm(r, -12, 12, 9);
        walkway(r, -11, -1, 11, 1, 0);
        bridgeHead(r, -13, 0);
        // the eye in your back: the entrance wall is watching
        b.wallEye(r, b.angle(r, 152), 7, 2.6, 0.9);
        b.wallEye(r, b.angle(r, 0), 7, 3, 0);
    }

    private void lifts(Room r) {
        b.pit(r, 9, "abyss_eye_pupil", (x, z) -> -x * r.ex - z * r.ez > -10 && x * r.ez - z * r.ex < 9);
        final int[][] slabs = {{-7, 0, 0}, {-3, 5, 2}, {3, 6, 4}, {7, 1, 5}, {4, -5, 3}, {-2, -6, 1}, {0, 0, 6}};
        for (int[] q : slabs) {
            final int[] p = b.at(r, q[0], q[1]);
            b.box(p[0] - 1, r.y + q[2], p[1] - 1, p[0] + 1, r.y + q[2], p[1] + 1, "gaze_walkway");
            b.box(p[0], r.y - 8, p[1], p[0], r.y + q[2] - 1, p[1], "abyss_dungeon_brick_wall");
        }
    }

    private void pillarForest(Room r) {
        b.pit(r, 9, "abyss_eye_pupil", (x, z) -> Math.hypot(x, z) < 12.5);
        for (int i = 0; i < 260; i++) {
            final int x = r.x + b.random.nextInt(-11, 12);
            final int z = r.z + b.random.nextInt(-11, 12);
            if (Math.hypot(x - r.x, z - r.z) > 11 || !free(x, r.y, z, 3)) {
                continue;
            }
            final int up = b.random.nextInt(-2, 4);
            for (int y = r.y - 8; y <= r.y + up; y++) {
                b.disc(x, y, z, y == r.y + up ? 1.5 : 1, y == r.y + up ? "smooth_abyss_dungeon_stone" : "abyss_dungeon_pillar");
            }
            if (i % 4 == 0) {
                b.set(x, r.y + up, z, "gaze_walkway");
            }
        }
        b.wallEye(r, b.angle(r, 40), 8, 3, 0.9);
    }

    private boolean free(int x, int y, int z, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -3; dy <= 3; dy += 3) {
                    if (!b.c.air(x + dx, y + dy, z + dz) && Math.hypot(dx, dz) <= radius && dy < 0) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private void littleEyes(Room r) {
        chasm(r, -8, 8, 9);
        walkway(r, -7, -1, 7, 1, 0);
        bridgeHead(r, -9, 0);
        bridgeHead(r, 9, 0);
        for (int a = -140; a <= 140; a += 40) {
            if (Math.abs(a) > 30 && Math.abs(a) != 100) {
                b.wallEye(r, b.angle(r, a), a % 80 == 20 ? 8 : 5, 1.6, 0.9);
            }
        }
    }

    private void mother(Room r) {
        b.pit(r, 9, "abyss_eye_pupil", (x, z) -> {
            final double d = Math.hypot(x, z);
            return d > 5.5 && d < 14;
        });
        for (int s = 0; s < 4; s++) {
            final double a = Math.toRadians(s * 90 + 45);
            for (double t = 5; t < 14.6; t += 0.4) {
                for (double w = -1; w <= 1; w += 0.5) {
                    final int x = (int) Math.round(r.x + Math.cos(a) * t - Math.sin(a) * w);
                    final int z = (int) Math.round(r.z + Math.sin(a) * t + Math.cos(a) * w);
                    b.put(x, r.y, z, "gaze_walkway");
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            final double a = Math.toRadians(i * 90 + 20);
            b.pedestal((int) Math.round(r.x + Math.cos(a) * 4), r.y + 1, (int) Math.round(r.z + Math.sin(a) * 4), ABYSS, "abyss_dungeon_lamp");
        }
        b.disc(r.x, r.y, r.z, 1.5, "chiseled_abyss_dungeon_bricks");
        b.wallEye(r, b.angle(r, 0), 9, 4.5, 0.9);
        for (int a = -120; a <= 120; a += 48) {
            b.wallEye(r, b.angle(r, a + 24), 8, 1.6, 0.8);
        }
        b.stop("path_mother", "Chemins vus : la mère des œillets", "The Seen Paths: the Mother of Eyes", r.x, r.y + 1, r.z - 16, r.x, r.z);
    }
}

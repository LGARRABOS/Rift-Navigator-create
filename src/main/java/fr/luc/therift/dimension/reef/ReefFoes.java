package fr.luc.therift.dimension.reef;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.entity.MossCrab;
import fr.luc.therift.dimension.entity.RiftMoray;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Monstres du donjon (Luc, 30 decembre 2026 : « manque de creatures hostiles ») : places partout ou un joueur peut marcher, ils reviennent
 * quand personne n'est passe depuis {@link #RETURN}. Deux fois moins nombreux depuis le 31 decembre 2026 (Luc : « y en a trop maintenant »). Tires de la graine du site, sans toucher aux blocs : un donjon deja bati en profite.
 */
final class ReefFoes {
    static final ResourceLocation CRAB = TheRift.id("moss_crab"), JAR = TheRift.id("spitting_jar"), MORAY = TheRift.id("rift_moray"),
            SPEAR = TheRift.id("spear_fish"), URCHIN = TheRift.id("rolling_urchin");
    private static final String HOME = "therift_reef_home";
    /** Ticks sans joueur a proximite avant qu'une place vide soit reprise. */
    private static final int RETURN = 24000, NEAR = 28, AWAY = 48;

    private ReefFoes() {
    }

    // --- Places, sur le plan ---

    private enum Zone { VILLAGE, GARDENS, CANALS, WHEELS, DROWNED, LEDGES, LAKE }

    /** Nids de crabes, jarres et murenes de plus dans chaque zone, distance entre deux rencontres, groupes d'oursins, poissons-lances. */
    private static final int[][] SHARE = {{7, 8, 0, 20, 4, 0}, {3, 3, 0, 15, 2, 0}, {1, 2, 3, 12, 2, 0}, {1, 2, 3, 12, 2, 0}, {2, 0, 5, 10, 2, 6},
            {0, 4, 0, 18, 2, 0}, {3, 4, 0, 14, 2, 0}};
    /** Poissons-lances du grand lac, tant qu'il en reste. */
    private static final int LAKE_SPEARS = 7;

    static void place(ReefPlan plan, ReefWall fence, long seed) {
        final Map<Zone, List<BlockPos>> floors = new HashMap<>();
        final Set<BlockPos> reached = walk(plan);
        final Set<BlockPos> keep = new HashSet<>(plan.dynamic);
        keep.addAll(plan.chests.keySet());
        for (BlockPos p : reached) {
            final Zone zone = zone(plan, fence, p);
            if (zone != null && flat(reached, plan, p) && clear(plan, p)) {
                floors.computeIfAbsent(zone, k -> new ArrayList<>()).add(p);
            }
        }
        final Random random = new Random(seed ^ 0xF0E5L);
        final List<BlockPos> used = new ArrayList<>(plan.mobs.keySet());
        for (Zone zone : Zone.values()) {
            final int[] share = SHARE[zone.ordinal()];
            final List<BlockPos> free = floors.getOrDefault(zone, new ArrayList<>());
            Collections.sort(free);
            Collections.shuffle(free, random);
            int nests = share[0], jars = share[1], urchins = share[4];
            for (BlockPos p : free) {
                if (nests + jars + urchins == 0) {
                    break;
                }
                if (!apart(used, p, share[3]) || !apart(keep, p, 4)) {
                    continue;
                }
                used.add(p);
                final int pick = random.nextInt(nests + jars + urchins);
                if (pick < jars) {
                    jars--;
                    plan.mobs.put(p, JAR);
                } else {
                    final boolean rolls = pick < jars + urchins;
                    if (rolls) {
                        urchins--;
                    } else {
                        nests--;
                    }
                    int left = rolls ? 1 : 1 + random.nextInt(3);
                    for (int[] o : new int[][]{{0, 0}, {2, 1}, {-1, 2}, {-2, -1}, {1, -2}}) {
                        final BlockPos q = p.offset(o[0], 0, o[1]);
                        if (left > 0 && reached.contains(q)) {
                            plan.mobs.put(q, rolls ? URCHIN : CRAB);
                            left--;
                        }
                    }
                }
            }
            if (share[2] > 0) {
                morays(plan, zone, random, share[2], used);
            }
            if (share[5] > 0) {
                final var box = plan.wings[zone.ordinal() - 1];
                spears(plan, random, share[5], 7, used, BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()));
            }
        }
        final int r = ReefDungeon.R - 4;
        spears(plan, random, LAKE_SPEARS, 14, used, BlockPos.betweenClosed(-r, ReefDungeon.FLOOR + 4, -r, r, ReefDungeon.WATER[0] - 3, r));
    }

    /** En pleine eau, avec de quoi prendre son elan. */
    private static void spears(ReefPlan plan, Random random, int count, int far, List<BlockPos> used, Iterable<BlockPos> cells) {
        final List<BlockPos> free = new ArrayList<>();
        for (BlockPos p : cells) {
            if (random.nextInt(12) == 0 && clear(plan, p) && deep(plan, p)) {
                free.add(p.immutable());
            }
        }
        Collections.shuffle(free, random);
        for (BlockPos p : free) {
            if (count > 0 && apart(used, p, far)) {
                used.add(p);
                plan.mobs.put(p, SPEAR);
                count--;
            }
        }
    }

    private static boolean deep(ReefPlan plan, BlockPos p) {
        for (int x = -2; x <= 2; x += 2) {
            for (int z = -2; z <= 2; z += 2) {
                for (int y = -1; y <= 1; y++) {
                    final BlockPos q = p.offset(x, y, z);
                    if (plan.code(q) != ReefPlan.LAKE && !wet(plan, q)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    @javax.annotation.Nullable
    private static Zone zone(ReefPlan plan, ReefWall fence, BlockPos p) {
        final double r = Math.hypot(p.getX(), p.getZ());
        if (Math.hypot(p.getX() - ReefDungeon.AX, p.getZ() - ReefDungeon.AZ) < ReefDungeon.AR + 8 && p.getY() < ReefDungeon.SURFACE) {
            return null;
        }
        final int wing = plan.wingOf(p);
        if (wing > 0) {
            return wing == 1 ? Zone.CANALS : wing == 2 ? Zone.WHEELS : Zone.DROWNED;
        }
        if (r < ReefDungeon.R) {
            // ni le temple du milieu, ni les passages : le fond du lac et les corniches
            return p.getY() == ReefDungeon.FLOOR + 1 && r > ReefDungeon.HALL + 6 ? Zone.LAKE
                    : p.getY() > ReefDungeon.FLOOR + 9 && p.getY() < ReefDungeon.SURFACE - 8 && r > ReefDungeon.R - 8 ? Zone.LEDGES : null;
        }
        if (p.getY() < ReefDungeon.SURFACE - 4 || ReefDungeon.isLock(p)) {
            return null;
        }
        return ReefRelief.gardens(p.getX(), p.getZ()) <= 0 ? Zone.GARDENS : fence.at(p.getX(), p.getZ()) < -6 && r > ReefDungeon.R + 9 && p.getY() <= plan.ground(p.getX(), p.getZ()) + 1 ? Zone.VILLAGE : null;
    }

    /** Hors des salles d'apprentissage, de leur porte et du puits de l'escalier. */
    private static boolean clear(ReefPlan plan, BlockPos p) {
        for (ReefPlan.Lesson l : plan.lessons) {
            if (l != null && (new AABB(Vec3.atLowerCornerOf(l.min()), Vec3.atLowerCornerOf(l.max())).inflate(5, 3, 5).contains(Vec3.atCenterOf(p)) || l.back().distSqr(p) < 49)) {
                return false;
            }
        }
        return Math.abs(p.getX() - 54) > 8 || Math.abs(p.getZ()) > 8;
    }

    private static boolean apart(Collection<BlockPos> all, BlockPos p, int far) {
        for (BlockPos o : all) {
            if (o.distSqr(p) < far * far) {
                return false;
            }
        }
        return true;
    }

    /** Trois blocs sur trois de plain-pied, et de quoi se tenir debout. */
    private static boolean flat(Set<BlockPos> reached, ReefPlan plan, BlockPos p) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (!reached.contains(p.offset(x, 0, z)) || !open(plan, p.offset(x, 2, z)) || !firm(plan, p.offset(x, -1, z))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean wet(ReefPlan plan, BlockPos p) {
        final short c = plan.code(p);
        return c > ReefPlan.LAKE && !plan.state(c).getFluidState().isEmpty();
    }

    private static boolean open(ReefPlan plan, BlockPos p) {
        final short c = plan.code(p);
        return c == ReefPlan.AIR || c == ReefPlan.LAKE || c > ReefPlan.LAKE && (plan.dynamic.contains(p) || plan.state(c).getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty());
    }

    private static boolean firm(ReefPlan plan, BlockPos p) {
        final short c = plan.code(p);
        return c > ReefPlan.LAKE && plan.state(c).isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    /** Toutes les cases ou l'on se tient en partant du village, portes ouvertes ; on nage dans l'eau. */
    private static Set<BlockPos> walk(ReefPlan plan) {
        final Set<BlockPos> seen = new HashSet<>();
        final ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        for (int i = 0; i < 360; i += 15) {
            final int x = (int) (Math.cos(Math.toRadians(i)) * (ReefDungeon.R + 5)), z = (int) (Math.sin(Math.toRadians(i)) * (ReefDungeon.R + 5));
            if (plan.ground(x, z) > 0) {
                todo.add(new BlockPos(x, plan.ground(x, z) + 1, z));
            }
        }
        while (!todo.isEmpty()) {
            final BlockPos p = todo.poll();
            if (!seen.add(p)) {
                continue;
            }
            for (Direction d : Direction.values()) {
                if (d.getAxis().isVertical()) {
                    if (wet(plan, p) && stands(plan, p.relative(d))) {
                        todo.add(p.relative(d));
                    }
                    continue;
                }
                for (int y = 1; y >= -3; y--) {
                    final BlockPos q = p.relative(d).above(y);
                    if (stands(plan, q) && (y < 1 || open(plan, p.above(2)))) {
                        if (!seen.contains(q)) {
                            todo.add(q);
                        }
                        break;
                    }
                }
            }
        }
        return seen;
    }

    /** Pieds dans une case libre ou une marche basse, tete libre, appui dessous. */
    private static boolean stands(ReefPlan plan, BlockPos p) {
        if (!open(plan, p.above())) {
            return false;
        }
        if (!open(plan, p)) {
            final short c = plan.code(p);
            return c > ReefPlan.LAKE && plan.state(c).getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(Direction.Axis.Y) <= 0.5;
        }
        return wet(plan, p) || plan.code(p.below()) > ReefPlan.LAKE && !open(plan, p.below());
    }

    /** Dans les parois des bassins : trois blocs de roche derriere, deux d'eau devant (voir {@link RiftMoray#hole}). */
    private static void morays(ReefPlan plan, Zone zone, Random random, int count, List<BlockPos> used) {
        final var box = plan.wings[zone.ordinal() - 1];
        final List<BlockPos> holes = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(box.minX() + 1, box.minY(), box.minZ() + 1, box.maxX() - 1, Math.min(box.maxY(), box.minY() + 7), box.maxZ() - 1)) {
            if (!wet(plan, p) || plan.dynamic.contains(p) || !clear(plan, p)) {
                continue;
            }
            for (Direction out : Direction.Plane.HORIZONTAL) {
                if (wet(plan, p.relative(out)) && firm(plan, p.relative(out, -1)) && dense(plan, p.relative(out, -2)) && dense(plan, p.relative(out, -3))) {
                    holes.add(p.immutable());
                    break;
                }
            }
        }
        Collections.shuffle(holes, random);
        for (BlockPos p : holes) {
            if (count > 0 && apart(used, p, 6)) {
                used.add(p);
                plan.mobs.put(p, MORAY);
                count--;
            }
        }
    }

    private static boolean dense(ReefPlan plan, BlockPos p) {
        return plan.code(p) == ReefPlan.ROCK || firm(plan, p);
    }

    // --- En jeu ---

    static void tick(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State state) {
        if (state.defeated || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        final List<Vec3> players = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.isAlive()) {
                players.add(site.local(player.position()));
            }
        }
        final long now = level.getGameTime();
        // places retirees du plan depuis : leurs occupants s'en vont, meme dans un donjon deja bati
        for (Vec3 p : players) {
            final Vec3 at = Vec3.atCenterOf(site.toWorld(BlockPos.containing(p)));
            level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(at, at).inflate(AWAY),
                    m -> m.getPersistentData().contains(HOME) && !plan.mobs.containsKey(BlockPos.of(m.getPersistentData().getLong(HOME)))).forEach(Entity::discard);
        }
        plan.mobs.forEach((at, type) -> {
            double near = 1e9;
            boolean close = false;
            for (Vec3 p : players) {
                final double d = Math.hypot(p.x - at.getX(), p.z - at.getZ());
                near = Math.min(near, d);
                close |= d < NEAR && Math.abs(p.y - at.getY()) < 12;
            }
            if (near > AWAY) {
                return;
            }
            final long key = at.asLong();
            final Long last = state.spawned.get(key);
            if (last != null && now - last < RETURN) {
                state.spawned.put(key, now);
                ReefData.get(level).setDirty();
                return;
            }
            if (!close || !ReefWorks.isWingOpen(state, plan.wingOf(at))) {
                return;
            }
            final BlockPos pos = site.toWorld(at);
            if (!level.isLoaded(pos) || !fits(level, pos, type)) {
                return;
            }
            state.spawned.put(key, now);
            ReefData.get(level).setDirty();
            if (last != null && !level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(pos).inflate(AWAY),
                    m -> m.isAlive() && m.getPersistentData().contains(HOME) && m.getPersistentData().getLong(HOME) == key).isEmpty()) {
                return; // le precedent est toujours la
            }
            final Entity made = ReefWorks.spawn(level, type, pos);
            if (made == null) {
                return;
            }
            made.getPersistentData().putLong(HOME, key);
            if (made instanceof MossCrab crab && Math.floorMod(at.hashCode() * 31 >> 3, 6) == 0) {
                crab.elder();
            }
        });
    }

    /** Pas dans un mur bati depuis, ni sous le lac encore plein ; la murene, seulement dans l'eau. */
    private static boolean fits(ServerLevel level, BlockPos pos, ResourceLocation type) {
        final BlockState at = level.getBlockState(pos);
        if (type.equals(MORAY)) {
            return RiftMoray.hole(level, pos) != null;
        }
        if (type.equals(SPEAR)) {
            return !at.getFluidState().isEmpty() && !level.getFluidState(pos.above()).isEmpty();
        }
        final ReefSite site = ReefSite.at(pos.getX(), pos.getZ());
        final boolean lake = site != null && Math.hypot(site.localX(pos.getX(), pos.getZ()), site.localZ(pos.getX(), pos.getZ())) < ReefDungeon.R;
        return at.getCollisionShape(level, pos).isEmpty() && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty() && !(lake && !at.getFluidState().isEmpty());
    }
}

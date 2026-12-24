package fr.luc.therift.navigation.drift;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.neoforge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.DriftCoreBlock;
import fr.luc.therift.dimension.content.MechanicsContent;
import fr.luc.therift.navigation.RiftConfig;
import fr.luc.therift.navigation.warp.ShipStabilizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Iles derivantes : un ilot de The Rift qui porte un coeur de derive naturel devient un sous-niveau Sable des qu'un joueur
 * approche, puis suit lentement un trajet libre tire au sort, en portant ce qui s'y trouve : aller-retour a plat, en montant
 * et descendant, en pente, ou boucle (a plat, penchee, debout comme une grande roue).
 * <p>
 * Le trajet est ecrit dans les donnees libres du sous-niveau ({@code user_data}, sauvegardees par Sable). A chaque pas de
 * physique, la vitesse est imposee vers le point voulu : pas de corps « teleporte », donc le sol porte les joueurs comme le
 * pont d'un vaisseau. L'ile s'arrete tant qu'un vaisseau est tout pres et fait demi-tour si quelque chose la bloque. Si on
 * retire son coeur, elle s'enfonce lentement.
 */
public final class DriftingIslands {
    private static final String KEY = "therift_drift";

    private static final int MAX_BLOCKS = 2500;
    /** Distance d'un joueur qui met l'ilot en mouvement. */
    private static final double WAKE = 128;
    /** Trajet : ecart garde avec les blocs voisins, distance maximale au depart de chaque cote, longueur totale minimale. */
    private static final int MARGIN = 3, REACH = 24, MIN_PATH = 10;
    /** Hauteurs entre lesquelles une ile reste : au-dessus de la mer de nuages, sous la couche du haut. */
    private static final int LOWEST = 30, HIGHEST = 225;
    /** Un vaisseau plus pres que cela arrete l'ile. */
    private static final double SHIP_GAP = 6;
    private static final double GAIN = 4, MAX_SPEED = 3, SINK_SPEED = 0.6;
    /** Ecart au point voulu au-dela duquel l'ile est bloquee, et temps avant qu'elle fasse demi-tour (secondes). */
    private static final double STUCK_GAP = 1.0, STUCK_SECONDS = 4;
    /** Recul (blocs) a chaque essai pour se degager, et nombre d'essais avant de changer de sens. */
    private static final double RETREAT = 2.5;
    private static final int RETREATS = 5;

    /** Trainee lumineuse sous le coeur, visible de loin : on reconnait une ile qui derive. */
    private static final int TRAIL_TICKS = 4;
    private static final double TRAIL_SEEN = 160;

    private static final Map<UUID, Drift> DRIFTS = new HashMap<>();

    private enum Shape {
        LEVEL, UPRIGHT, SLOPE, LOOP
    }

    /** Trajet d'une ile : son coeur est en {@code origin + center + a * sin(phase) + b * cos(phase)} ; b est nul pour un aller-retour. */
    private static final class Drift {
        BlockPos core = BlockPos.ZERO;
        final Vector3d origin = new Vector3d(), center = new Vector3d(), a = new Vector3d(), b = new Vector3d();
        double phase;
        /** Sens du parcours : 1 ou -1. */
        int way = 1;
        boolean sinking;
        // pas sauvegardes
        boolean held;
        /** Ile partie avec une version ou tous les trajets etaient a plat : elle en tire un nouveau. */
        boolean renew;
        double stuck, sinceCheck, lastY;
        /** Essais de suite pour se degager. */
        int tries;
        /** Haut de l'ile au-dessus du coeur, connu au depart (la boite du sous-niveau n'est juste qu'au tick suivant). */
        double rise;
        AABB path;

        /** Point du trajet, par rapport a l'origine. */
        Vector3d offset(double phase) {
            return new Vector3d(center).fma(Math.sin(phase), a).fma(Math.cos(phase), b);
        }

        /** Phase par seconde pour aller au plus a cette vitesse (a et b sont perpendiculaires). */
        double rate(double speed) {
            return way * speed / Math.max(a.length(), b.length());
        }

        void curve(Drift other) {
            center.set(other.center);
            a.set(other.a);
            b.set(other.b);
            phase = other.phase;
            way = other.way;
            path = other.path;
        }

        /** Volume balaye par une ile dont la boite est {@code start} quand son coeur est a l'origine. */
        AABB sweep(AABB start) {
            final double x = Math.hypot(a.x, b.x), y = Math.hypot(a.y, b.y), z = Math.hypot(a.z, b.z);
            return start.move(center.x, center.y, center.z).inflate(x, y, z);
        }

        /**
         * Demi-tour : le point voulu revient un peu derriere l'ile. Tant qu'elle reste coincee (un coin accroche a un mur, par
         * exemple), il recule encore, et change de sens apres plusieurs essais.
         */
        void turnBack(Vector3d at) {
            final double back = RETREAT / Math.max(a.length(), b.length());
            if (tries++ % RETREATS != 0) {
                phase += way * back;
                return;
            }
            final Vector3d here = new Vector3d(at).sub(origin);
            way = -way;
            double best = Double.MAX_VALUE, found = phase;
            for (int i = 0; i <= 64; i++) {
                final double tried = phase + way * Math.PI * i / 64;
                final double gap = offset(tried).distanceSquared(here);
                if (gap < best) {
                    best = gap;
                    found = tried;
                }
            }
            phase = found + way * back;
        }

        String describe() {
            return String.format(java.util.Locale.ROOT, "%s de %.0f x %.0f, hauteur %.0f", b.lengthSquared() > 0 ? "boucle" : "aller-retour",
                    2 * a.length(), 2 * b.length(), 2 * Math.hypot(a.y, b.y));
        }

        CompoundTag save() {
            final CompoundTag tag = new CompoundTag();
            tag.putLong("core", core.asLong());
            put(tag, "origin", origin);
            put(tag, "center", center);
            put(tag, "a", a);
            put(tag, "b", b);
            tag.putDouble("phase", phase);
            tag.putInt("way", way);
            tag.putBoolean("sinking", sinking);
            return tag;
        }

        static Drift load(CompoundTag tag) {
            final Drift d = new Drift();
            d.core = BlockPos.of(tag.getLong("core"));
            d.phase = tag.getDouble("phase");
            d.sinking = tag.getBoolean("sinking");
            if (tag.contains("a", Tag.TAG_COMPOUND)) {
                d.way = tag.getInt("way") < 0 ? -1 : 1;
                get(tag, "origin", d.origin);
                get(tag, "center", d.center);
                get(tag, "a", d.a);
                get(tag, "b", d.b);
            } else {
                final Vector3d dir = new Vector3d(tag.getDouble("dx"), 0, tag.getDouble("dz"));
                final double from = tag.getDouble("from"), to = tag.getDouble("to");
                d.origin.set(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
                d.center.set(dir).mul((from + to) / 2);
                d.a.set(dir).mul((to - from) / 2);
                d.renew = true;
            }
            return d;
        }

        private static void put(CompoundTag tag, String key, Vector3d v) {
            final CompoundTag out = new CompoundTag();
            out.putDouble("x", v.x);
            out.putDouble("y", v.y);
            out.putDouble("z", v.z);
            tag.put(key, out);
        }

        private static void get(CompoundTag tag, String key, Vector3d v) {
            final CompoundTag in = tag.getCompound(key);
            v.set(in.getDouble("x"), in.getDouble("y"), in.getDouble("z"));
        }
    }

    /** Blocs autour d'un ilot, sommes a l'avance : savoir si une boite est vide ne coute que huit lectures. */
    private static final class Surroundings {
        final int x0, y0, z0, nx, ny, nz;
        final int[] sums;

        Surroundings(ServerLevel level, AABB start) {
            final AABB zone = start.inflate(REACH + MARGIN + 1);
            final AABB own = start.inflate(0.01);
            x0 = (int) Math.floor(zone.minX);
            y0 = (int) Math.floor(zone.minY);
            z0 = (int) Math.floor(zone.minZ);
            nx = (int) Math.ceil(zone.maxX) - x0 + 1;
            ny = (int) Math.ceil(zone.maxY) - y0 + 1;
            nz = (int) Math.ceil(zone.maxZ) - z0 + 1;
            sums = new int[nx * ny * nz];
            final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = 1; x < nx; x++) {
                for (int z = 1; z < nz; z++) {
                    final int bx = x0 + x - 1, bz = z0 + z - 1;
                    final LevelChunk chunk = level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
                    int column = 0;
                    for (int y = 1; y < ny; y++) {
                        final int by = y0 + y - 1;
                        final boolean taken = by < LOWEST || by >= HIGHEST || chunk == null
                                || !chunk.getBlockState(pos.set(bx, by, bz)).isAir() && !own.contains(bx + 0.5, by + 0.5, bz + 0.5);
                        column += taken ? 1 : 0;
                        sums[at(x, y, z)] = column + sums[at(x - 1, y, z)] + sums[at(x, y, z - 1)] - sums[at(x - 1, y, z - 1)];
                    }
                }
            }
        }

        private int at(int x, int y, int z) {
            return (x * nz + z) * ny + y;
        }

        boolean free(AABB box) {
            final int ax = (int) Math.floor(box.minX) - x0, ay = (int) Math.floor(box.minY) - y0, az = (int) Math.floor(box.minZ) - z0;
            final int bx = (int) Math.ceil(box.maxX) - x0, by = (int) Math.ceil(box.maxY) - y0, bz = (int) Math.ceil(box.maxZ) - z0;
            if (ax < 0 || ay < 0 || az < 0 || bx >= nx || by >= ny || bz >= nz) {
                return false;
            }
            return sums[at(bx, by, bz)] - sums[at(ax, by, bz)] - sums[at(bx, ay, bz)] - sums[at(bx, by, az)]
                    + sums[at(ax, ay, bz)] + sums[at(ax, by, az)] + sums[at(bx, ay, az)] - sums[at(ax, ay, az)] == 0;
        }
    }

    private DriftingIslands() {
    }

    public static void register() {
        TheRift.drift = DriftingIslands::wake;
        TheRift.worldPosition = (level, pos) -> Sable.HELPER.projectOutOfSubLevel(level, pos);
        NeoForge.EVENT_BUS.addListener(DriftingIslands::beforePhysics);
        NeoForge.EVENT_BUS.addListener(DriftingIslands::trails);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> DRIFTS.clear());
    }

    /** Ce sous-niveau est-il une ile derivante ? */
    public static boolean isDrifting(SubLevel subLevel) {
        return subLevel instanceof ServerSubLevel ship && ship.getUserDataTag() != null
                && ship.getUserDataTag().contains(KEY, Tag.TAG_COMPOUND);
    }

    // ---- Depart

    /** Tick d'un coeur naturel encore pose dans le monde. Renvoie vrai s'il faut revenir voir plus tard. */
    private static boolean wake(ServerLevel level, BlockPos core) {
        if (!RiftConfig.DRIFTING_ISLANDS.get()
                || !level.hasNearbyAlivePlayer(core.getX(), core.getY(), core.getZ(), WAKE)) {
            return true;
        }
        final BlockPos pos = core.immutable();
        // hors du tick des blocs : assembler retire des blocs du monde
        level.getServer().tell(new TickTask(level.getServer().getTickCount(), () -> start(level, pos)));
        return false;
    }

    /** Detache l'ilot et le met en route. Renvoie un compte rendu, pour la commande de test. */
    public static String start(ServerLevel level, BlockPos core) {
        if (!level.getBlockState(core).is(MechanicsContent.DRIFT_CORE.get()) || Sable.HELPER.getContaining(level, core) != null) {
            return "pas de coeur de derive pose dans le monde a cet endroit";
        }
        // quoi qu'il arrive, ce coeur n'est plus « naturel » : un ilot qui ne peut pas partir reste un ilot ordinaire
        level.setBlock(core, MechanicsContent.DRIFT_CORE.get().defaultBlockState().setValue(DriftCoreBlock.NATURAL, false),
                Block.UPDATE_CLIENTS);
        final SubLevelAssemblyHelper.GatherResult island =
                SubLevelAssemblyHelper.gatherConnectedBlocks(core, level, MAX_BLOCKS, null);
        if (island.blocks() == null || island.boundingBox() == null) {
            return "ilot trop grand ou relie a une ile (" + MAX_BLOCKS + " blocs au plus)";
        }
        final BoundingBox3ic box = island.boundingBox();
        final Drift drift = path(level, new AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1));
        if (drift == null) {
            return "aucun trajet libre autour de l'ilot";
        }
        final ServerSubLevel ship = SubLevelAssemblyHelper.assembleBlocks(level, core, island.blocks(), box);
        drift.core = ship.getPlot().getCenterBlock();
        final Vector3d at = corePosition(ship, drift);
        drift.origin.set(at);
        drift.rise = box.maxY() + 1 - (core.getY() + 0.5);
        save(ship, drift);
        DRIFTS.put(ship.getUniqueId(), drift);
        final String report = String.format(java.util.Locale.ROOT, "ile derivante %s : %d blocs, %s", ship.getUniqueId(),
                island.blocks().size(), drift.describe());
        TheRift.LOGGER.debug(report);
        return report;
    }

    /** Trajet libre tire au sort, qui passe par la position actuelle, ou null s'il n'y a pas la place. */
    @Nullable
    private static Drift path(ServerLevel level, AABB start) {
        final RandomSource random = level.getRandom();
        final Surroundings around = new Surroundings(level, start);
        final List<Shape> shapes = new ArrayList<>(List.of(Shape.values()));
        Util.shuffle(shapes, random);
        for (Shape shape : shapes) {
            final Drift found = switch (shape) {
                case LEVEL -> line(around, start, random, 0);
                case UPRIGHT -> line(around, start, random, 90);
                case SLOPE -> line(around, start, random, 20 + random.nextInt(36));
                case LOOP -> loop(around, start, random);
            };
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /** Aller-retour incline de {@code slope} degres : une des directions qui laissent une longueur proche de la meilleure. */
    @Nullable
    private static Drift line(Surroundings around, AABB start, RandomSource random, double slope) {
        final int turns = slope == 90 ? 1 : 8;
        final double first = random.nextDouble() * Math.PI * 2;
        final List<Drift> found = new ArrayList<>();
        double longest = 0;
        for (int i = 0; i < turns; i++) {
            final double angle = first + Math.PI * 2 * i / turns, flat = Math.cos(Math.toRadians(slope));
            final Vector3d dir = new Vector3d(Math.cos(angle) * flat, Math.sin(Math.toRadians(slope)), Math.sin(angle) * flat);
            final int ahead = free(around, start, dir, 1), behind = free(around, start, dir, -1);
            if (ahead + behind < MIN_PATH) {
                continue;
            }
            final Drift drift = new Drift();
            drift.center.set(dir).mul((ahead - behind) / 2.0);
            drift.a.set(dir).mul((ahead + behind) / 2.0);
            // part de l'endroit ou il se trouve : offset = 0
            drift.phase = Math.asin(Math.clamp((double) (behind - ahead) / (ahead + behind), -1, 1));
            drift.way = random.nextBoolean() ? 1 : -1;
            drift.path = drift.sweep(start);
            found.add(drift);
            longest = Math.max(longest, drift.a.length());
        }
        final double enough = longest * 0.6;
        found.removeIf(drift -> drift.a.length() < enough);
        return found.isEmpty() ? null : found.get(random.nextInt(found.size()));
    }

    /** Nombre de blocs que l'ilot peut parcourir dans cette direction sans rien approcher. */
    private static int free(Surroundings around, AABB start, Vector3d dir, int way) {
        for (int step = 1; step <= REACH; step++) {
            if (!clear(around, start, dir.x * step * way, dir.y * step * way, dir.z * step * way)) {
                return step - 1;
            }
        }
        return REACH;
    }

    /** Boucle a plat, penchee ou debout, la plus grande possible. */
    @Nullable
    private static Drift loop(Surroundings around, AABB start, RandomSource random) {
        final int tilt = switch (random.nextInt(3)) {
            case 0 -> 0;
            case 1 -> 15 + random.nextInt(26);
            default -> 90;
        };
        final double round = 0.55 + random.nextDouble() * 0.45, first = random.nextDouble() * Math.PI * 2;
        final int way = random.nextBoolean() ? 1 : -1;
        for (int radius = REACH / 2; radius >= MIN_PATH / 2; radius -= 1) {
            for (int i = 0; i < 8; i++) {
                final double angle = first + Math.PI * i / 4, flat = Math.cos(Math.toRadians(tilt));
                final Drift drift = new Drift();
                drift.a.set(-Math.sin(angle), 0, Math.cos(angle)).mul(radius * round);
                // l'ilot part du bord de la boucle : center + b = 0
                drift.b.set(Math.cos(angle) * flat, Math.sin(Math.toRadians(tilt)) * (i % 2 == 0 ? 1 : -1), Math.sin(angle) * flat)
                        .mul(radius);
                drift.center.set(drift.b).negate();
                drift.way = way;
                if (clear(around, start, drift)) {
                    drift.path = drift.sweep(start);
                    return drift;
                }
            }
        }
        return null;
    }

    private static boolean clear(Surroundings around, AABB start, Drift drift) {
        final int points = (int) Math.ceil(2 * Math.PI * Math.max(drift.a.length(), drift.b.length()));
        for (int i = 0; i < points; i++) {
            final Vector3d at = drift.offset(2 * Math.PI * i / points);
            if (!clear(around, start, at.x, at.y, at.z)) {
                return false;
            }
        }
        return true;
    }

    private static boolean clear(Surroundings around, AABB start, double x, double y, double z) {
        final AABB there = start.move(x, y, z).inflate(MARGIN);
        for (Drift other : DRIFTS.values()) {
            if (other.path != null && other.path.intersects(there)) {
                return false;
            }
        }
        return around.free(there);
    }

    // ---- Mouvement

    private static void beforePhysics(ForgeSablePrePhysicsTickEvent event) {
        final ServerLevel level = event.getPhysicsSystem().getLevel();
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return;
        }
        List<ServerSubLevel> lost = null;
        for (ServerSubLevel ship : container.getAllSubLevels()) {
            if (ship.isRemoved() || !isDrifting(ship)) {
                continue;
            }
            final Drift drift = DRIFTS.computeIfAbsent(ship.getUniqueId(), id -> Drift.load(ship.getUserDataTag().getCompound(KEY)));
            if (step(event.getPhysicsSystem().getPipeline(), container, ship, drift, event.getTimeStep())) {
                (lost == null ? lost = new ArrayList<>() : lost).add(ship);
            }
        }
        if (lost != null) {
            final List<ServerSubLevel> gone = lost;
            level.getServer().tell(new TickTask(level.getServer().getTickCount(), () -> gone.forEach(ship -> {
                if (!ship.isRemoved()) {
                    container.removeSubLevel(ship, SubLevelRemovalReason.REMOVED);
                }
            })));
        }
    }

    /** Un pas de physique. Renvoie vrai si l'ile est tombee hors du monde. */
    private static boolean step(PhysicsPipeline pipeline, ServerSubLevelContainer container, ServerSubLevel ship, Drift drift,
                                double seconds) {
        final Vector3d at = corePosition(ship, drift);
        drift.sinceCheck += seconds;
        if (drift.sinceCheck >= 1) {
            drift.sinceCheck = 0;
            check(container, ship, drift, at);
            if (!isDrifting(ship)) {
                return false;
            }
        }
        final Vector3d velocity = new Vector3d();
        if (drift.sinking) {
            velocity.y = -SINK_SPEED;
        } else {
            final double rate = drift.held ? 0 : drift.rate(RiftConfig.DRIFT_SPEED.get());
            final Vector3d error = new Vector3d(drift.origin).add(drift.offset(drift.phase)).sub(at);
            if (error.length() > STUCK_GAP) {
                // bloquee : le point voulu l'attend, puis repart dans l'autre sens
                drift.stuck += seconds;
                if (drift.stuck > STUCK_SECONDS) {
                    drift.stuck = 0;
                    drift.turnBack(at);
                }
            } else {
                drift.stuck = 0;
                drift.tries = 0;
                drift.phase = (drift.phase + rate * seconds) % (2 * Math.PI);
                velocity.fma(rate * Math.cos(drift.phase), drift.a).fma(-rate * Math.sin(drift.phase), drift.b);
            }
            velocity.add(error.mul(GAIN));
            if (velocity.length() > MAX_SPEED) {
                velocity.normalize(MAX_SPEED);
            }
        }
        pipeline.resetVelocity(ship);
        pipeline.addLinearAndAngularVelocity(ship, velocity,
                ShipStabilizer.correction(ship.logicalPose().orientation(), new Quaterniond()));
        pipeline.wakeUp(ship);
        return drift.sinking && ship.boundingBox().maxY() < ship.getLevel().getMinBuildHeight();
    }

    private static void trails(LevelTickEvent.Post event) {
        if (DRIFTS.isEmpty() || !(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % TRAIL_TICKS != 0) {
            return;
        }
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null || level.players().isEmpty()) {
            return;
        }
        for (ServerSubLevel ship : container.getAllSubLevels()) {
            final Drift drift = DRIFTS.get(ship.getUniqueId());
            if (drift == null || drift.held || ship.isRemoved()) {
                continue;
            }
            final Vector3d at = corePosition(ship, drift);
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(at.x, at.y, at.z) < TRAIL_SEEN * TRAIL_SEEN) {
                    level.sendParticles(player, ParticleTypes.END_ROD, true, at.x, at.y - 0.9, at.z, 2, 0.35, 0.2, 0.35, 0.01);
                }
            }
        }
    }

    /** Une fois par seconde : coeur toujours la, vaisseaux proches, sauvegarde du trajet. */
    private static void check(ServerSubLevelContainer container, ServerSubLevel ship, Drift drift, Vector3d at) {
        if (!drift.sinking && !ship.getLevel().getBlockState(drift.core).is(MechanicsContent.DRIFT_CORE.get())) {
            drift.sinking = true;
            drift.path = null;
            drift.lastY = Double.MAX_VALUE;
        }
        if (drift.sinking) {
            if (drift.lastY - at.y < SINK_SPEED / 10) {
                // posee sur une ile plus basse : elle redevient un debris ordinaire
                final CompoundTag data = ship.getUserDataTag().copy();
                data.remove(KEY);
                ship.setUserDataTag(data);
                DRIFTS.remove(ship.getUniqueId());
                return;
            }
            drift.lastY = at.y;
        } else {
            drift.held = shipNear(container, ship);
            final BoundingBox3dc box = ship.boundingBox();
            final AABB here = new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
            if (drift.renew) {
                drift.renew = false;
                final Drift other = path(ship.getLevel(), here);
                if (other != null) {
                    drift.origin.set(at);
                    drift.curve(other);
                }
            }
            if (drift.path == null) {
                // apres un redemarrage : les autres iles doivent connaitre ce trajet
                drift.path = drift.sweep(here.move(drift.origin.x - at.x, drift.origin.y - at.y, drift.origin.z - at.z));
            }
        }
        save(ship, drift);
    }

    private static boolean shipNear(ServerSubLevelContainer container, ServerSubLevel island) {
        final BoundingBox3dc box = island.boundingBox();
        for (ServerSubLevel ship : container.getAllSubLevels()) {
            if (ship == island || ship.isRemoved() || isDrifting(ship)) {
                continue;
            }
            final BoundingBox3dc other = ship.boundingBox();
            if (other.minX() < box.maxX() + SHIP_GAP && other.maxX() > box.minX() - SHIP_GAP
                    && other.minY() < box.maxY() + SHIP_GAP && other.maxY() > box.minY() - SHIP_GAP
                    && other.minZ() < box.maxZ() + SHIP_GAP && other.maxZ() > box.minZ() - SHIP_GAP) {
                return true;
            }
        }
        return false;
    }

    private static Vector3d corePosition(ServerSubLevel ship, Drift drift) {
        return ship.logicalPose().transformPosition(
                new Vector3d(drift.core.getX() + 0.5, drift.core.getY() + 0.5, drift.core.getZ() + 0.5));
    }

    private static void save(ServerSubLevel ship, Drift drift) {
        final CompoundTag data = ship.getUserDataTag() == null ? new CompoundTag() : ship.getUserDataTag().copy();
        data.put(KEY, drift.save());
        ship.setUserDataTag(data);
    }

    // ---- Debug

    /** L'ile derivante la plus proche de ce point : le dessus de l'ile, ou null. Met en route un ilot endormi si aucune ne bouge. */
    @Nullable
    public static Vec3 nearest(ServerLevel level, Vec3 from) {
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return null;
        }
        final Vec3 moving = top(container, from);
        if (moving != null) {
            return moving;
        }
        final List<BlockPos> cores = new ArrayList<>();
        final ChunkPos center = new ChunkPos(BlockPos.containing(from));
        ChunkPos.rangeClosed(center, 12).forEach(chunk -> {
            final LevelChunk loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
            if (loaded != null) {
                loaded.findBlocks(state -> state.is(MechanicsContent.DRIFT_CORE.get()) && state.getValue(DriftCoreBlock.NATURAL),
                        (pos, state) -> cores.add(pos.immutable()));
            }
        });
        cores.sort(Comparator.comparingDouble(core -> core.distToCenterSqr(from)));
        for (BlockPos core : cores) {
            start(level, core);
            final Vec3 started = top(container, from);
            if (started != null) {
                return started;
            }
        }
        return null;
    }

    @Nullable
    private static Vec3 top(ServerSubLevelContainer container, Vec3 from) {
        Vec3 best = null;
        for (ServerSubLevel ship : container.getAllSubLevels()) {
            final Drift drift = DRIFTS.get(ship.getUniqueId());
            if (drift == null || drift.sinking || ship.isRemoved()) {
                continue;
            }
            final Vector3d at = corePosition(ship, drift);
            final Vec3 top = new Vec3(at.x, (drift.rise > 0 ? at.y + drift.rise : ship.boundingBox().maxY()) + 0.5, at.z);
            if (best == null || top.distanceToSqr(from) < best.distanceToSqr(from)) {
                best = top;
            }
        }
        return best;
    }

    /** Iles en mouvement dans ce monde, une par ligne. */
    public static List<String> status(ServerLevel level) {
        final List<String> lines = new ArrayList<>();
        final ServerSubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) {
            return lines;
        }
        final Iterator<ServerSubLevel> ships = container.getAllSubLevels().iterator();
        while (ships.hasNext()) {
            final ServerSubLevel ship = ships.next();
            final Drift drift = DRIFTS.get(ship.getUniqueId());
            if (drift != null && !ship.isRemoved()) {
                final Vector3d at = corePosition(ship, drift);
                final Vector3d up = ship.logicalPose().orientation().transform(new Vector3d(0, 1, 0));
                lines.add(String.format(java.util.Locale.ROOT, "%s %.3f %.3f %.3f %s penche %.2f%s%s plot %s",
                        ship.getUniqueId(), at.x, at.y, at.z, drift.describe(),
                        Math.toDegrees(Math.acos(Math.min(1, up.y))), drift.held ? " arretee" : "",
                        drift.sinking ? " coule" : "", drift.core.toShortString()));
            }
        }
        return lines;
    }
}

package fr.luc.therift.dimension.temple;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.MachineContent;
import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.content.TempleContent;
import fr.luc.therift.dimension.entity.RiftCreatures;
import fr.luc.therift.dimension.entity.StoneWatcher;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.network.ZonePayload;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Temple cache de l'ile de crash (demandes de Luc, 27 decembre 2026) : quatre ailes, une vasque a rallumer au bout de chacune ; la descente
 * s'ouvre, le coeur de braise se prend, le sommet s'embrase, et la forge du village se rallume pour tout le monde. Ni texte d'aide ni temps limite.
 * <p>
 * Tout ce qui change dans le decor est une {@link Cell} : son etat se deduit de l'heure d'un evenement ({@link TempleData#events}). Un troncon
 * charge plus tard se met donc a jour tout seul.
 */
public final class Temple {
    private static final String NAVE = "nave", SUMMIT = "summit", FORGE = "forge";
    private static final int STILL = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Souffle : repos, avertissement, flammes (ticks). */
    private static final int REST = 70, WARNING = 50, FLAMES = 16;
    private static final int CALM = 300;

    /** Bloc qui depend d'un evenement. */
    private record Cell(BlockPos pos, String event, int delay, BlockState on, BlockState off) {
    }

    private static final Map<Long, List<Cell>> CELLS = new HashMap<>();
    /** Troncons a jour jusqu'a cette heure. */
    private static final Map<Long, Long> SETTLED = new HashMap<>();
    private static final Set<Long> PIPES_SHOWN = new HashSet<>();
    private static final StoneWatcher[] STATUES = new StoneWatcher[64];
    /** Salles en plein combat : statues eveillees ; ticks sans personne. */
    private static final Map<String, List<StoneWatcher>> FIGHTS = new HashMap<>();
    private static final Map<String, Integer> EMPTY = new HashMap<>();
    private static final Set<ServerPlayer> BURNT = new HashSet<>();

    private Temple() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, Temple::onUse);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Temple::onPlace);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Temple::onBroken);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && RiftWorld.isRift(level)) {
                tick(level);
            }
        });
        NeoForge.EVENT_BUS.addListener((ChunkEvent.Unload event) -> {
            if (event.getLevel() instanceof ServerLevel level && RiftWorld.isRift(level)) {
                SETTLED.remove(event.getChunk().getPos().toLong());
                PIPES_SHOWN.clear();
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> forget());
    }

    private static void forget() {
        CELLS.clear();
        SETTLED.clear();
        PIPES_SHOWN.clear();
        FIGHTS.clear();
        EMPTY.clear();
        BURNT.clear();
        java.util.Arrays.fill(STATUES, null);
    }

    // ------------------------------------------------------------------ regles

    /** Dans une salle du temple, tant que la forge est froide : le grappin n'y marche pas. */
    public static boolean isInside(ServerLevel level, BlockPos pos) {
        return TempleLayout.get().rooms.has(pos) && active(TempleData.get(level));
    }

    /** Murs et decor, incassables tant que la forge est froide ; coffres et blocs des joueurs se cassent. */
    public static boolean isProtected(ServerLevel level, BlockPos pos) {
        if (!TempleLayout.get().walls.has(pos)) {
            return false;
        }
        final TempleData data = TempleData.get(level);
        return active(data) && !data.placed.contains(pos.asLong()) && !(level.getBlockState(pos).getBlock() instanceof AbstractChestBlock);
    }

    /** Bloc du temple que le clic gauche peut actionner. */
    public static boolean isNear(ServerLevel level, BlockPos pos) {
        return TempleData.get(level).built && (TempleLayout.get().walls.has(pos) || TempleLayout.get().summit.contains(pos));
    }

    private static boolean active(TempleData data) {
        return data.built && !data.has(FORGE);
    }

    private static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && RiftWorld.isRift(level) && TempleLayout.get().walls.has(event.getPos())) {
            final TempleData data = TempleData.get(level);
            if (active(data) && data.placed.add(event.getPos().asLong())) {
                data.setDirty();
            }
        }
    }

    private static void onBroken(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && RiftWorld.isRift(level) && TempleData.get(level).placed.remove(event.getPos().asLong())) {
            TempleData.get(level).setDirty();
        }
    }

    // ------------------------------------------------------------------ decor

    private static void add(BlockPos pos, String event, int delay, BlockState on, BlockState off) {
        CELLS.computeIfAbsent(ChunkPos.asLong(pos), k -> new ArrayList<>()).add(new Cell(pos, event, delay, on, off));
    }

    private static void light(BlockPos pos, String event, int delay, Block block) {
        final BlockState off = block.defaultBlockState();
        add(pos, event, delay, off.setValue(TempleContent.LIT, true), off);
    }

    private static void prepare(TempleLayout plan) {
        final Block channel = TempleContent.EMBER_CHANNEL.get(), brazier = TempleContent.EMBER_BRAZIER.get();
        final BlockState air = Blocks.AIR.defaultBlockState();
        plan.gates.forEach((name, gate) -> {
            final BlockPos first = gate.cells().getFirst(), last = gate.cells().getLast();
            final Vec3 middle = Vec3.atCenterOf(first).add(Vec3.atCenterOf(last)).scale(0.5);
            for (BlockPos p : gate.cells()) {
                final BlockState block = gate.block().defaultBlockState();
                // elle se defait du milieu vers les bords
                add(p, name, (int) (Vec3.atCenterOf(p).distanceTo(middle) * 4), gate.bridge() ? block : air, gate.bridge() ? air : block);
            }
        });
        final Vec3 heart = Vec3.atCenterOf(plan.hearth.get(plan.hearth.size() / 2));
        for (int i = 0; i < plan.bowls.size(); i++) {
            light(plan.bowls.get(i), "bowl_" + i, 0, brazier);
            final double far = plan.channels.get(i).stream().mapToDouble(p -> heart.distanceTo(Vec3.atCenterOf(p))).max().orElse(0);
            for (BlockPos p : plan.channels.get(i)) {
                light(p, "bowl_" + i, 20 + (int) ((far - heart.distanceTo(Vec3.atCenterOf(p))) * 3), channel);
            }
        }
        plan.hearth.forEach(p -> light(p, NAVE, (int) (heart.distanceTo(Vec3.atCenterOf(p)) * 5), channel));
        final int top = plan.shaft.stream().mapToInt(BlockPos::getY).max().orElse(0);
        plan.shaft.forEach(p -> light(p, SUMMIT, 10 + top - p.getY(), channel));
        plan.summit.forEach(p -> light(p, SUMMIT, 0, channel));
        final Set<BlockPos> eyes = new HashSet<>(plan.eyes);
        for (TempleLayout.Light l : plan.road) {
            // le visage ouvre les yeux, puis le feu court dans la gorge et le long de la voie
            add(l.pos(), SUMMIT, eyes.contains(l.pos()) ? TempleScene.EYES : TempleScene.FACE + l.rank(), channel.defaultBlockState(), brazier.defaultBlockState());
        }
        plan.forgeLights.forEach(p -> add(p, FORGE, 10, channel.defaultBlockState(), brazier.defaultBlockState()));
        add(plan.forge, FORGE, 0, TempleContent.EMBER_FORGE.get().defaultBlockState(), TempleContent.EMBER_FORGE.get().defaultBlockState());
    }

    private static void decor(ServerLevel level, TempleData data) {
        if (CELLS.isEmpty()) {
            prepare(TempleLayout.get());
        }
        final long now = level.getGameTime();
        CELLS.forEach((chunk, cells) -> {
            if (SETTLED.getOrDefault(chunk, 0L) > now || level.getChunkSource().getChunkNow(ChunkPos.getX(chunk), ChunkPos.getZ(chunk)) == null) {
                return;
            }
            long next = Long.MAX_VALUE;
            for (Cell cell : cells) {
                final Long since = data.events.get(cell.event());
                final boolean on = since != null && now >= since + cell.delay();
                if (since != null && !on) {
                    next = Math.min(next, since + cell.delay());
                }
                if (!show(level, cell, on)) {
                    next = Math.min(next, now + 10);
                }
            }
            SETTLED.put(chunk, next);
        });
    }

    /** Faux s'il faut reessayer plus tard. */
    private static boolean show(ServerLevel level, Cell cell, boolean on) {
        final BlockState now = level.getBlockState(cell.pos());
        if (now.hasProperty(TempleContent.LIT) && (now.getBlock() instanceof TempleContent.LitBlock || now.getBlock() instanceof TempleContent.ForgeBlock)) {
            if (now.getValue(TempleContent.LIT) != on) {
                level.setBlock(cell.pos(), now.setValue(TempleContent.LIT, on), STILL);
                if (on && level.random.nextInt(3) == 0) {
                    final Vec3 at = Vec3.atCenterOf(cell.pos());
                    particles(level, ParticleTypes.FLAME, at.add(0, 0.7, 0), 3, 0.3, 0.02);
                    level.playSound(null, cell.pos(), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.25f, 0.7f + level.random.nextFloat() * 0.4f);
                }
            }
            return true;
        }
        final BlockState want = on ? cell.on() : cell.off();
        if (now.is(want.getBlock()) || want.getBlock() instanceof TempleContent.LitBlock || want.getBlock() instanceof TempleContent.ForgeBlock) {
            return true;
        }
        final BlockState other = on ? cell.off() : cell.on();
        // bloc pose la par un joueur, ou quelqu'un dans le passage
        if (!now.is(other.getBlock()) || !want.isAir() && !level.getEntitiesOfClass(Player.class, new AABB(cell.pos())).isEmpty()) {
            return !now.is(other.getBlock());
        }
        level.setBlock(cell.pos(), want, STILL);
        particles(level, ParticleContent.RIFT_DUST_PUFF.get(), Vec3.atCenterOf(cell.pos()), 2, 0.3, 0.02);
        return true;
    }

    /** Un evenement arrive dans {@code delay} ticks ; sans effet s'il est deja arrive. */
    private static boolean start(ServerLevel level, String event, int delay) {
        final TempleData data = TempleData.get(level);
        if (data.has(event)) {
            return false;
        }
        data.events.put(event, level.getGameTime() + delay);
        data.setDirty();
        SETTLED.clear();
        return true;
    }

    private static void stop(ServerLevel level, String event) {
        final TempleData data = TempleData.get(level);
        if (data.events.remove(event) != null) {
            data.setDirty();
            SETTLED.clear();
        }
    }

    static void particles(ServerLevel level, ParticleOptions what, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(what, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    static void sound(ServerLevel level, BlockPos at, SoundEvent what, float volume, float pitch) {
        level.playSound(null, at, what, SoundSource.BLOCKS, volume, pitch);
    }

    // ------------------------------------------------------------------ deroulement

    private static List<ServerPlayer> players(ServerLevel level, Predicate<ServerPlayer> where) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && where.test(p)).toList();
    }

    private static void tick(ServerLevel level) {
        final TempleData data = TempleData.get(level);
        final TempleLayout plan = TempleLayout.get();
        final long now = level.getGameTime();
        if (!data.built) {
            if (now % 40 == 0 && level.getChunkSource().getChunkNow(plan.plinth.getX() >> 4, plan.plinth.getZ() >> 4) != null
                    && level.getBlockState(plan.plinth).is(TempleContent.HEART_PLINTH.get())) {
                data.built = true;
                data.setDirty();
                TheRift.LOGGER.info("Temple cache present dans ce monde");
            } else {
                return;
            }
        }
        if (now % 2 == 0) {
            decor(level, data);
        }
        if (now % 10 == 0) {
            smoke(level, data, plan);
        }
        if (level.players().stream().noneMatch(p -> p.blockPosition().closerThan(plan.nave, 180))) {
            return;
        }
        if (now % 20 == 0) {
            pipes(level, data, false);
            statues(level, data);
            plinth(level, data);
        }
        if (now % 5 == 0) {
            watch(level, data);
            if (!data.has(SUMMIT)) {
                players(level, p -> p.position().distanceTo(Vec3.atCenterOf(plan.summit.get(4))) < 4.5 && hasHeart(p)).stream().findFirst().ifPresent(p -> summit(level));
            }
        }
        plan.breaths.forEach(b -> breath(level, data, b));
    }

    /** La cheminee de l'atelier fume quand la forge brule. */
    private static void smoke(ServerLevel level, TempleData data, TempleLayout plan) {
        if (data.has(FORGE) && level.isLoaded(plan.chimney)) {
            final Vec3 at = Vec3.atCenterOf(plan.chimney).add(0, 0.8, 0);
            for (ServerPlayer p : level.players()) {
                if (p.position().distanceTo(at) < 200) {
                    level.sendParticles(p, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, at.x, at.y, at.z, 0, 0, 0.07, 0, 1);
                }
            }
        }
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        use(event);
    }

    /** Vasques, conduits, socle et sommet ; appele aussi pour le clic gauche. */
    public static void use(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof ServerPlayer player) || !RiftWorld.isRift(level) || player.isSpectator()
                || event.isCanceled() || !isNear(level, event.getPos())) {
            return;
        }
        final TempleLayout plan = TempleLayout.get();
        final TempleData data = TempleData.get(level);
        final BlockPos pos = event.getPos();
        final int bowl = plan.bowls.indexOf(pos);
        boolean done = true;
        if (bowl >= 0) {
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                bowl(level, data, bowl);
            }
        } else if (pos.equals(plan.plinth)) {
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                take(level, data, player);
            }
        } else if (plan.summit.contains(pos) && !data.has(SUMMIT) && hasHeart(player)) {
            summit(level);
        } else {
            done = event.getHand() == InteractionHand.MAIN_HAND ? turn(level, data, pos) : isPipe(plan, pos);
        }
        if (done) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** Une vasque se rallume a la main, une fois l'epreuve de son aile passee. */
    private static void bowl(ServerLevel level, TempleData data, int i) {
        final BlockPos pos = TempleLayout.get().bowls.get(i);
        if (data.has("bowl_" + i)) {
            return;
        }
        if (i == 1 && !data.has("flame") || i == 2 && !data.has("won_veilleurs_2")) {
            particles(level, ParticleTypes.SMOKE, Vec3.atCenterOf(pos).add(0, 0.3, 0), 8, 0.2, 0.01);
            sound(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.7f, 0.9f);
            return;
        }
        start(level, "bowl_" + i, 0);
        start(level, "sortie_" + i, 30);
        sound(level, pos, SoundContent.BRAZIER_LIGHT.get(), 1.5f, 1f);
        particles(level, ParticleTypes.FLAME, Vec3.atCenterOf(pos).add(0, 0.6, 0), 30, 0.3, 0.05);
        for (int k = 0; k < 4; k++) {
            if (!data.has("bowl_" + k)) {
                return;
            }
        }
        // le quatrieme feu atteint le foyer : la descente s'ouvre
        start(level, NAVE, 110);
        start(level, "descente", 170);
        fr.luc.therift.dimension.rift.Cinematic.later(level, 170, () -> {
            sound(level, TempleLayout.get().nave, SoundContent.DUNGEON_DOOR_OPEN.get(), 3f, 0.8f);
        });
    }

    // ------------------------------------------------------------------ conduits

    private static boolean isPipe(TempleLayout plan, BlockPos pos) {
        return plan.panels.stream().anyMatch(p -> index(p, pos) >= 0);
    }

    private static int index(TempleLayout.Panel panel, BlockPos pos) {
        for (int c = 0; c < panel.width() * panel.height(); c++) {
            if (panel.cell(c).equals(pos)) {
                return c;
            }
        }
        return -1;
    }

    private static boolean turn(ServerLevel level, TempleData data, BlockPos pos) {
        for (TempleLayout.Panel panel : TempleLayout.get().panels) {
            final int c = index(panel, pos);
            if (c < 0) {
                continue;
            }
            if (!data.has("solved_" + panel.name())) {
                final int[] arms = data.arms.get(panel.name());
                arms[c] = TemplePipes.turn(arms[c]);
                data.setDirty();
                sound(level, pos, SoundContent.PUZZLE_TURN.get(), 0.8f, 1f);
                pipes(level, data, true);
            }
            return true;
        }
        return false;
    }

    /** Pose les conduits et leur lueur, et ouvre ce qu'ils alimentent. */
    private static void pipes(ServerLevel level, TempleData data, boolean turned) {
        for (TempleLayout.Panel panel : TempleLayout.get().panels) {
            final long chunk = ChunkPos.asLong(panel.origin());
            if (!ready(level, panel) || !turned && !PIPES_SHOWN.add(chunk ^ panel.name().hashCode())) {
                continue;
            }
            final int w = panel.width(), h = panel.height();
            final int[] arms = data.arms.computeIfAbsent(panel.name(), n -> {
                data.setDirty();
                return TemplePipes.make(w, h, panel.in(), panel.outs(), w > 3 ? 14 : 5, level.random);
            });
            final boolean[] lit = TemplePipes.flow(w, h, panel.in(), arms);
            for (int c = 0; c < arms.length; c++) {
                pipe(level, panel, panel.cell(c), arms[c], lit[c]);
            }
            panel.source().forEach(p -> pipe(level, panel, p, 0b0101, true));
            boolean all = true;
            for (int i = 0; i < panel.outs().length; i++) {
                final boolean on = TemplePipes.reaches(w, panel.outs()[i], arms, lit);
                all &= on;
                panel.lines().get(i).forEach(p -> pipe(level, panel, p, 0b0101, on));
                // petit panneau : une grille ; grand : le feu, la grille du fond, le pont
                final String fed = panel.outs().length == 1 ? "conduits_1" : new String[]{"flame", "grille", "pont"}[i];
                if (on) {
                    if (start(level, fed, 0)) {
                        sound(level, panel.lines().get(i).getLast(), SoundContent.DUNGEON_MECHANISM_REPAIRED.get(), 1.2f, 1f + i * 0.1f);
                    }
                } else {
                    stop(level, fed);
                }
            }
            if (all && start(level, "solved_" + panel.name(), 0)) {
                sound(level, panel.origin(), SoundContent.PUZZLE_SOLVED.get(), 1.5f, 1f);
            }
        }
    }

    /** Tous les troncons du panneau et de ses lignes sont charges : poser un conduit ailleurs figerait le serveur. */
    private static boolean ready(ServerLevel level, TempleLayout.Panel panel) {
        return level.isLoaded(panel.cell(0)) && level.isLoaded(panel.cell(panel.width() * panel.height() - 1))
                && panel.source().stream().allMatch(level::isLoaded) && panel.lines().stream().allMatch(line -> line.stream().allMatch(level::isLoaded));
    }

    private static void pipe(ServerLevel level, TempleLayout.Panel panel, BlockPos pos, int arms, boolean lit) {
        level.setBlock(pos, TemplePipes.pipe(MachineContent.RIFT_CONDUIT_T2.get().defaultBlockState(), arms, panel.along()), STILL);
        level.setBlock(pos.relative(panel.back()), TempleContent.EMBER_CHANNEL.get().defaultBlockState().setValue(TempleContent.LIT, lit), STILL);
    }

    // ------------------------------------------------------------------ veilleurs

    /** Remet chaque statue endormie sur son socle ; celles d'une salle gagnee ne reviennent pas, sauf si elles n'ont pas combattu. */
    private static void statues(ServerLevel level, TempleData data) {
        final List<TempleLayout.Watcher> all = TempleLayout.get().watchers;
        for (int i = 0; i < all.size(); i++) {
            final TempleLayout.Watcher slot = all.get(i);
            if (STATUES[i] != null && STATUES[i].isRemoved() && !FIGHTS.containsKey(slot.room())) {
                STATUES[i] = null;
            }
            if (STATUES[i] != null || FIGHTS.containsKey(slot.room()) || data.has("won_" + slot.room()) || !level.isPositionEntityTicking(slot.pos())
                    || level.getBlockState(slot.pos().below()).isAir()) {
                continue;
            }
            final StoneWatcher statue = RiftCreatures.STONE_WATCHER.get().create(level);
            if (statue == null) {
                continue;
            }
            statue.moveTo(slot.pos().getX() + 0.5, slot.pos().getY(), slot.pos().getZ() + 0.5, slot.yaw(), 0);
            statue.sleep(slot.yaw());
            STATUES[i] = statue;
            level.addFreshEntity(statue);
        }
    }

    private static List<StoneWatcher> asleep(String room) {
        final List<StoneWatcher> out = new ArrayList<>();
        final List<TempleLayout.Watcher> all = TempleLayout.get().watchers;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).room().equals(room) && STATUES[i] != null && !STATUES[i].isRemoved() && STATUES[i].isAsleep()) {
                out.add(STATUES[i]);
            }
        }
        return out;
    }

    private static Vec3 middle(String room) {
        final List<TempleLayout.Watcher> of = TempleLayout.get().watchers.stream().filter(w -> w.room().equals(room)).toList();
        Vec3 sum = Vec3.ZERO;
        for (TempleLayout.Watcher w : of) {
            sum = sum.add(Vec3.atBottomCenterOf(w.pos()));
        }
        return sum.scale(1.0 / of.size());
    }

    private static List<ServerPlayer> around(ServerLevel level, String room, double radius) {
        final Vec3 at = middle(room);
        return players(level, p -> Math.abs(p.getY() - at.y) < 6 && p.position().multiply(1, 0, 1).distanceTo(at.multiply(1, 0, 1)) < radius);
    }

    private static void watch(ServerLevel level, TempleData data) {
        room(level, data, "veilleurs_1", 9, 1, 1, "veilleurs_1");
        room(level, data, "veilleurs_2", 8, 2, 4, null);
        room(level, data, "descente", 13, 2, 2, "coeur");
        if (data.taken) {
            room(level, data, "coeur", 11, 2, 4, "cheminee");
        }
    }

    /**
     * Une salle de statues : {@code first} s'eveillent quand un joueur approche, une de plus par joueur en plus.
     *
     * @param gate porte que leur chute ouvre
     */
    private static void room(ServerLevel level, TempleData data, String room, double near, int first, int most, String gate) {
        if (data.has("won_" + room)) {
            return;
        }
        final List<StoneWatcher> fight = FIGHTS.get(room);
        if (fight == null) {
            final List<ServerPlayer> close = around(level, room, near);
            final List<StoneWatcher> statues = asleep(room);
            if (close.isEmpty() || statues.isEmpty()) {
                return;
            }
            final ServerPlayer prey = close.getFirst();
            statues.sort(java.util.Comparator.comparingDouble(s -> s.distanceToSqr(prey)));
            final int count = Math.min(Math.min(most, statues.size()), first + around(level, room, 24).size() - 1);
            final List<StoneWatcher> woken = new ArrayList<>(statues.subList(0, count));
            FIGHTS.put(room, woken);
            EMPTY.put(room, 0);
            for (int i = 0; i < woken.size(); i++) {
                woken.get(i).wake(i * 12);
            }
            return;
        }
        if (fight.stream().allMatch(w -> w.isDeadOrDying())) {
            FIGHTS.remove(room);
            start(level, "won_" + room, 0);
            sound(level, BlockPos.containing(middle(room)), SoundContent.PUZZLE_SOLVED.get(), 2f, 0.8f);
            if (gate != null) {
                start(level, gate, 20);
                sound(level, TempleLayout.get().gates.get(gate).cells().getFirst(), SoundContent.DUNGEON_DOOR_OPEN.get(), 2f, 1f);
            } else {
                particles(level, ParticleTypes.FLAME, Vec3.atCenterOf(TempleLayout.get().bowls.get(2)).add(0, 0.4, 0), 12, 0.2, 0.02);
            }
            return;
        }
        // tout le monde est parti ou mort : les statues retournent dormir ; de meme si leur troncon s'est decharge
        final boolean gone = fight.stream().anyMatch(w -> w.isRemoved() && !w.isDeadOrDying());
        final int empty = around(level, room, 34).isEmpty() ? EMPTY.merge(room, 5, Integer::sum) : 0;
        EMPTY.put(room, empty);
        if (gone || empty > CALM) {
            fight.forEach(StoneWatcher::goHome);
            FIGHTS.remove(room);
        }
    }

    // ------------------------------------------------------------------ souffle

    private static boolean silent(TempleData data, String name) {
        return data.has(name.equals("descente") ? "won_descente" : "bowl_3");
    }

    private static void breath(ServerLevel level, TempleData data, TempleLayout.Breath b) {
        if (silent(data, b.name()) || !level.isLoaded(b.mouth())) {
            return;
        }
        final double cx = (b.x0() + b.x1() + 1) / 2.0, cz = (b.z0() + b.z1() + 1) / 2.0;
        final List<ServerPlayer> close = level.players().stream().filter(p -> Math.abs(p.getX() - cx) < 30 && Math.abs(p.getZ() - cz) < 34
                && Math.abs(p.getY() - b.floor()) < 14).toList();
        if (close.isEmpty()) {
            return;
        }
        final int t = (int) ((level.getGameTime() + b.name().hashCode()) % (REST + WARNING + FLAMES) + REST + WARNING + FLAMES) % (REST + WARNING + FLAMES);
        final Vec3 mouth = Vec3.atCenterOf(b.mouth());
        if (t == REST) {
            final double r = Math.hypot(b.x1() - b.x0() + 1, b.z1() - b.z0() + 1) / 2 + 1;
            final ZonePayload zone = new ZonePayload(ZonePayload.Shape.CIRCLE, ZonePayload.Tint.DANGER, 0, false, 0, cx, b.floor(), cz, 0, (float) r, 0, WARNING, WARNING,
                    cx, cz, (float) r, safe(b, cx, cz, r));
            close.forEach(p -> PacketDistributor.sendToPlayer(p, zone));
            sound(level, b.mouth(), SoundContent.GUARDIAN_AMBIENT.get(), 1.5f, 1.3f);
            BURNT.clear();
        }
        if (t >= REST && t < REST + WARNING && t % 3 == 0) {
            particles(level, ParticleTypes.SMALL_FLAME, mouth, 3, 0.7, 0.02);
        }
        if (t < REST + WARNING) {
            return;
        }
        if (t == REST + WARNING) {
            sound(level, b.mouth(), SoundEvents.BLAZE_SHOOT, 2f, 0.5f);
            sound(level, b.mouth(), SoundContent.GUARDIAN_ROAR.get(), 1f, 1.4f);
        }
        for (int k = 0; k < 14; k++) {
            final Vec3 to = new Vec3(b.x0() + level.random.nextDouble() * (b.x1() + 1 - b.x0()), b.floor() + 0.3 + level.random.nextDouble() * 2.5,
                    b.z0() + level.random.nextDouble() * (b.z1() + 1 - b.z0()));
            if (exposed(b, to)) {
                final Vec3 way = to.subtract(mouth);
                level.sendParticles(ParticleTypes.FLAME, mouth.x, mouth.y, mouth.z, 0, way.x, way.y, way.z, 0.09);
                particles(level, ParticleTypes.FLAME, to, 2, 0.3, 0.02);
            }
        }
        for (ServerPlayer p : close) {
            if (!p.isCreative() && !p.isSpectator() && p.isAlive() && !BURNT.contains(p) && exposed(b, p.position())
                    && p.getY() < b.floor() + b.height() && p.getY() > b.floor() - 1.5) {
                BURNT.add(p);
                if (p.hurt(level.damageSources().inFire(), b.name().equals("petit") ? 3 : 6)) {
                    p.igniteForSeconds(2);
                }
            }
        }
    }

    /** Dans la zone et sans pilier entre la bouche et ce point. */
    static boolean exposed(TempleLayout.Breath b, Vec3 at) {
        if (at.x < b.x0() || at.z < b.z0() || at.x > b.x1() + 1 || at.z > b.z1() + 1) {
            return false;
        }
        final double mx = b.mouth().getX() + 0.5, mz = b.mouth().getZ() + 0.5, dx = at.x - mx, dz = at.z - mz;
        for (int[] p : b.pillars()) {
            // coupe du segment par le rectangle
            double from = 0, to = 1;
            final double[][] sides = {{mx, dx, p[0], p[2] + 1}, {mz, dz, p[1], p[3] + 1}};
            for (double[] s : sides) {
                if (Math.abs(s[1]) < 1e-9) {
                    if (s[0] < s[2] || s[0] > s[3]) {
                        to = -1;
                    }
                    continue;
                }
                final double a = (s[2] - s[0]) / s[1], c = (s[3] - s[0]) / s[1];
                from = Math.max(from, Math.min(a, c));
                to = Math.min(to, Math.max(a, c));
            }
            if (from < to) {
                return false;
            }
        }
        return true;
    }

    private static byte[] safe(TempleLayout.Breath b, double cx, double cz, double r) {
        final int n = ZonePayload.cells(r), half = n / 4;
        final byte[] bits = new byte[(n * n + 7) / 8];
        for (int k = 0; k < n * n; k++) {
            final double x = cx - half + (k % n) / 2.0, z = cz - half + (k / n) / 2.0;
            // rouge des qu'un coin est touche : jamais de degats hors du rouge
            boolean hit = false;
            for (int c = 0; c < 5; c++) {
                hit |= exposed(b, c == 4 ? new Vec3(x + 0.25, 0, z + 0.25) : new Vec3(x + (c & 1) * 0.5, 0, z + (c >> 1) * 0.5));
            }
            if (!hit) {
                bits[k >> 3] |= (byte) (1 << (k & 7));
            }
        }
        return bits;
    }

    // ------------------------------------------------------------------ coeur, sommet, forge

    static boolean hasHeart(Player player) {
        return player.getInventory().contains(s -> s.is(TempleContent.EMBER_HEART.get()));
    }

    private static boolean offers(ServerLevel level, TempleData data) {
        return !data.has(FORGE) && (!data.taken || data.has("won_coeur") && level.getGameTime() >= data.regrows);
    }

    private static void plinth(ServerLevel level, TempleData data) {
        final BlockPos pos = TempleLayout.get().plinth;
        final BlockState state = level.isLoaded(pos) ? level.getBlockState(pos) : Blocks.AIR.defaultBlockState();
        if (state.is(TempleContent.HEART_PLINTH.get()) && state.getValue(TempleContent.HEART) != offers(level, data)) {
            level.setBlock(pos, state.setValue(TempleContent.HEART, offers(level, data)), STILL);
        }
    }

    private static void take(ServerLevel level, TempleData data, ServerPlayer player) {
        if (!offers(level, data) || hasHeart(player)) {
            return;
        }
        final BlockPos pos = TempleLayout.get().plinth;
        data.taken = true;
        data.regrows = level.getGameTime() + 200;
        data.setDirty();
        plinth(level, data);
        player.getInventory().placeItemBackInInventory(new ItemStack(TempleContent.EMBER_HEART.get()));
        sound(level, pos, SoundContent.PUZZLE_NOTE_1.get(), 1.5f, 0.6f);
        sound(level, pos, SoundContent.ARENA_WARNING.get(), 1.2f, 0.8f);
        particles(level, ParticleTypes.LAVA, Vec3.atCenterOf(pos).add(0, 1, 0), 14, 0.3, 0.1);
    }

    private static void summit(ServerLevel level) {
        if (!start(level, SUMMIT, TempleScene.SUMMIT_AT)) {
            return;
        }
        final BlockPos pos = TempleLayout.get().summit.get(4);
        fr.luc.therift.dimension.rift.Cinematic.later(level, TempleScene.SUMMIT_AT, () -> {
            sound(level, pos, SoundContent.BRAZIER_LIGHT.get(), 4f, 0.7f);
            particles(level, ParticleTypes.FLAME, Vec3.atCenterOf(pos).add(0, 1, 0), 80, 0.8, 0.12);
        });
        TempleScene.summit(level);
    }

    /** Clic sur une forge de braise. */
    public static void useForge(ServerPlayer player, BlockState state, BlockPos pos) {
        final ServerLevel level = player.serverLevel();
        if (state.getValue(TempleContent.LIT)) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new EmberForgeMenu(id, inventory, pos), Component.translatable("screen.therift.forge")),
                    buf -> buf.writeBlockPos(pos));
            return;
        }
        final Inventory inventory = player.getInventory();
        if (!hasHeart(player)) {
            particles(level, ParticleTypes.SMOKE, Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(state.getValue(TempleContent.ForgeBlock.FACING).getNormal()).scale(0.6)), 6, 0.2, 0.01);
            sound(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.6f, 0.7f);
            NoticePayload.show(player, "forge_cold");
            return;
        }
        inventory.clearOrCountMatchingItems(s -> s.is(TempleContent.EMBER_HEART.get()), 1, player.inventoryMenu.getCraftSlots());
        sound(level, pos, SoundContent.BRAZIER_LIGHT.get(), 3f, 0.8f);
        particles(level, ParticleTypes.LAVA, Vec3.atCenterOf(pos).add(0, 0.8, 0), 20, 0.5, 0.1);
        if (RiftWorld.isRift(level) && pos.equals(TempleLayout.get().forge)) {
            start(level, FORGE, TempleScene.FORGE_AT);
            start(level, SUMMIT, 0);
            NoticePayload.show(player, "forge_lit");
            TempleScene.forge(level);
        } else {
            level.setBlock(pos, state.setValue(TempleContent.LIT, true), Block.UPDATE_ALL);
        }
    }

    // ------------------------------------------------------------------ debug

    /** Tout recommence, comme dans un monde neuf (les coffres ne se remplissent pas). */
    static void reset(ServerLevel level) {
        final TempleData data = TempleData.get(level);
        FIGHTS.values().forEach(f -> f.forEach(StoneWatcher::discard));
        for (StoneWatcher statue : STATUES) {
            if (statue != null) {
                statue.discard();
            }
        }
        forget();
        data.events.clear();
        data.arms.clear();
        data.taken = false;
        data.regrows = 0;
        data.setDirty();
    }

    static String status(ServerLevel level) {
        final TempleData data = TempleData.get(level);
        return "built=" + data.built + " taken=" + data.taken + " offers=" + offers(level, data) + " fights=" + FIGHTS.keySet() + " placed=" + data.placed.size()
                + " events=" + new java.util.TreeSet<>(data.events.keySet());
    }
}

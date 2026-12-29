package fr.luc.therift.dimension.temple;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.content.TempleContent;
import fr.luc.therift.dimension.entity.RiftCreatures;
import fr.luc.therift.dimension.entity.StoneWatcher;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.network.ZonePayload;
import fr.luc.therift.dimension.quest.CompassGoal;
import fr.luc.therift.dimension.respawn.WakingShrine;
import fr.luc.therift.dimension.respawn.WakingStones;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
    static final String NAVE = "nave", SUMMIT = "summit", FORGE = "forge", BRIDGES = "ponts", BRIDGES_BACK = "ponts_rendus", STEPS = "marches", STEPS_SOUTH = "marches_sud";
    private static final int STILL = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Souffle : repos, avertissement, flammes (ticks). */
    private static final int REST = 70, WARNING = 50, FLAMES = 16;
    /** Le masque de la salle du bas souffle plus souvent. */
    private static final int REST_LOW = 44, WARNING_LOW = 40;
    private static final int CALM = 300;

    /** Bloc qui depend d'un evenement. */
    private record Cell(BlockPos pos, String event, int delay, BlockState on, BlockState off) {
    }

    private static final Map<Long, List<Cell>> CELLS = new HashMap<>();
    /** Troncons a jour jusqu'a cette heure. */
    private static final Map<Long, Long> SETTLED = new HashMap<>();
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
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> forget());
    }

    private static void forget() {
        CELLS.clear();
        SETTLED.clear();
        TempleFlame.forget();
        TempleTrials.forget();
        TempleOrdeal.forget();
        TempleDoor.forget();
        TempleClimb.forget();
        TempleReturn.forget();
        FIGHTS.clear();
        EMPTY.clear();
        BURNT.clear();
        BACK.clear();
        alone = 0;
        TempleGates.forget();
        java.util.Arrays.fill(STATUES, null);
    }

    // ------------------------------------------------------------------ regles

    /** Etape de l'aventure ({@code quest/Guide}) : la forge du village si le joueur porte le coeur, sinon le temple ; {@code null} une fois la forge rallumee, ou sans temple. */
    @Nullable
    public static CompassGoal goal(ServerLevel level, Player player) {
        final TempleLayout plan = TempleLayout.get();
        // une ile qui n'est pas encore generee aura son temple
        final TempleData data = TempleData.get(level);
        if (data.has(FORGE) || !data.built && RiftWorld.here(level, plan.plinth)) {
            return null;
        }
        return hasHeart(player) ? new CompassGoal("forge", plan.forge) : new CompassGoal("temple", plan.entrance);
    }

    /** La forge du village est rallumee : les invasions peuvent commencer. */
    public static boolean isForgeLit(ServerLevel level) {
        return TempleData.get(level).has(FORGE);
    }

    /** Dans une salle du temple, tant que la forge est froide : le grappin n'y marche pas. */
    public static boolean isInside(ServerLevel level, BlockPos pos) {
        return TempleLayout.get().rooms.has(pos) && active(TempleData.get(level));
    }

    /** Dans le temple, murs compris, forge rallumee ou non. */
    public static boolean holds(ServerLevel level, BlockPos pos) {
        return TempleData.get(level).built && (TempleLayout.get().walls.has(pos) || TempleLayout.get().rooms.has(pos));
    }

    /** Dans une salle du temple, forge rallumee ou non. */
    public static boolean isVisited(ServerLevel level, BlockPos pos) {
        return TempleData.get(level).built && TempleLayout.get().rooms.has(pos);
    }

    /** Sur l'ilot de la petite tete, a l'ouest. */
    public static boolean isOnIslet(BlockPos pos) {
        final BlockPos fire = TempleLayout.get().islet;
        return Math.abs(pos.getY() - fire.getY()) < 24 && Math.hypot(pos.getX() - fire.getX(), pos.getZ() - fire.getZ()) < 18;
    }

    /** Le flambeau ne sort pas du temple. */
    public static boolean lends(ServerLevel level, BlockPos pos) {
        return RiftWorld.isRift(level) && TempleLayout.get().walls.has(pos) && active(TempleData.get(level));
    }

    /** Murs et decor, incassables tant que la forge est froide ; coffres et blocs des joueurs se cassent. */
    public static boolean isProtected(ServerLevel level, BlockPos pos) {
        final TempleData data = TempleData.get(level);
        // la lanterne du coeur reste fermee pour toujours (demande de Luc, 27 decembre 2026)
        if (data.built && TempleLayout.get().shell.has(pos) && !TempleLayout.get().rooms.has(pos)) {
            return true;
        }
        if (data.built && TempleReturn.holds(level, pos)) {
            return true;
        }
        if (!TempleLayout.get().walls.has(pos)) {
            return false;
        }
        return active(data) && !data.placed.contains(pos.asLong()) && !(level.getBlockState(pos).getBlock() instanceof AbstractChestBlock);
    }

    /** Bloc du temple que le clic gauche peut actionner. */
    public static boolean isNear(ServerLevel level, BlockPos pos) {
        return TempleData.get(level).built && (TempleLayout.get().walls.has(pos) || TempleLayout.get().summit.contains(pos));
    }

    /**
     * Pierres de reapparition ({@code respawn/WakingStones}) : au bord de la premiere salle, hors de l'axe de la porte et de sa scene, et
     * devant la coupole, contre le mur en face de sa porte.
     */
    public static List<WakingStones.Place> wakingPlaces(ServerLevel level) {
        return TempleData.get(level).built ? List.of(waking("entrance", 190, 122, 184, new BlockPos(188, 122, 175), Direction.NORTH),
                waking("heart", 196, 63, 174, new BlockPos(196, 63, 177), Direction.SOUTH)) : List.of();
    }

    /**
     * En coordonnees de {@code tools/temple} : {@code niche}, bas du muret d'une niche a panneaux, ou la pierre a sa place ; a defaut (x, y, z),
     * dont elle s'ecarte de trois blocs au plus.
     */
    private static WakingStones.Place waking(String id, int x, int y, int z, BlockPos niche, Direction back) {
        final BlockPos at = RiftWorld.ISLAND_ORIGIN.offset(x, y, z);
        return new WakingStones.Place("temple_" + id, at, pos -> pos.getY() == at.getY() && pos.distSqr(at) <= 9,
                WakingShrine.temple(RiftWorld.ISLAND_ORIGIN.offset(niche), back));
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

    /** Une flamme brule vraiment au bout du flambeau de ce joueur. */
    public static boolean burns(ServerPlayer player) {
        return TempleFlame.carries(player);
    }

    /** Direction du bord, pour qui se tient sur l'ile du coeur ; null ailleurs. */
    @org.jetbrains.annotations.Nullable
    public static Vec3 fromHeart(Vec3 at) {
        final Vec3 out = at.subtract(Vec3.atCenterOf(TempleLayout.get().plinth)).multiply(1, 0, 1), up = at.subtract(Vec3.atCenterOf(TempleLayout.get().plinth));
        return Math.abs(up.y) < 6 && out.length() < 14 && out.length() > 0.5 ? out.normalize() : null;
    }

    private static void prepare(TempleLayout plan) {
        final Block channel = TempleContent.EMBER_CHANNEL.get(), brazier = TempleContent.EMBER_BRAZIER.get();
        final BlockState air = Blocks.AIR.defaultBlockState();
        // les portes se tiennent a part : TempleGates
        plan.gates.forEach((name, gate) -> {
            if (gate.bridge()) {
                gate.cells().forEach((p, block) -> add(p, name, (int) (Vec3.atCenterOf(p).distanceTo(Vec3.atCenterOf(gate.middle())) * 4), block, air));
            }
        });
        final Vec3 island = Vec3.atCenterOf(plan.plinth);
        plan.bridges.forEach((p, block) -> add(p, BRIDGES, (int) ((Vec3.atCenterOf(p).multiply(1, 0, 1).distanceTo(island.multiply(1, 0, 1)) - 11) * 5), air, block));
        final BlockState cloud = fr.luc.therift.dimension.content.MechanicsContent.RIFT_CLOUD.get().defaultBlockState();
        plan.steps.forEach(p -> add(p, STEPS, 0, cloud, air));
        plan.stepsSouth.forEach(p -> add(p, STEPS_SOUTH, 0, cloud, air));
        final String[] trials = {"nuage_", "relais_", "sceau_", "braise_"};
        for (int i = 0; i < trials.length; i++) {
            for (int k = 0; k < plan.witnesses.get(i).size(); k++) {
                light(plan.witnesses.get(i).get(k), trials[i] + k, 12, channel);
            }
        }
        final Vec3 heart = Vec3.atCenterOf(plan.hearth.get(plan.hearth.size() / 2));
        for (int i = 0; i < plan.bowls.size(); i++) {
            light(plan.bowls.get(i), "bowl_" + i, 0, brazier);
            final double far = plan.channels.get(i).stream().mapToDouble(p -> heart.distanceTo(Vec3.atCenterOf(p))).max().orElse(0);
            for (BlockPos p : plan.channels.get(i)) {
                light(p, "bowl_" + i, 20 + (int) ((far - heart.distanceTo(Vec3.atCenterOf(p))) * 3), channel);
            }
        }
        for (int i = 0; i < plan.relays.size(); i++) {
            light(plan.relays.get(i), "relais_" + i, 0, brazier);
        }
        for (int i = 0; i < plan.cloudFires.size(); i++) {
            light(plan.cloudFires.get(i), "nuage_" + i, 0, brazier);
        }
        for (int i = 0; i < plan.breathFires.size(); i++) {
            light(plan.breathFires.get(i), "braise_" + i, 0, brazier);
        }
        for (int i = 0; i < plan.seals.size(); i++) {
            final List<BlockPos> ring = plan.seals.get(i);
            for (int k = 0; k < ring.size(); k++) {
                light(ring.get(k), "sceau_" + i, 2 * k, channel);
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
        final Long back = data.events.get(BRIDGES_BACK);
        CELLS.forEach((chunk, cells) -> {
            if (SETTLED.getOrDefault(chunk, 0L) > now || !RiftWorld.settled(level, ChunkPos.getX(chunk), ChunkPos.getZ(chunk))) {
                return;
            }
            long next = Long.MAX_VALUE;
            for (Cell cell : cells) {
                final Long since = data.time(cell.event());
                boolean on = since != null && now >= since + cell.delay();
                if (since != null && !on) {
                    next = Math.min(next, since + cell.delay());
                }
                if (on && back != null && cell.event().equals(BRIDGES)) {
                    // les ponts se reforment, depuis l'ile
                    on = now < back + cell.delay();
                    next = on ? Math.min(next, back + cell.delay()) : next;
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
                    particles(level, ParticleContent.TEMPLE_FLAME.get(), at.add(0, 0.7, 0), 3, 0.3, 0.02);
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
        if (on && cell.event().equals(BRIDGES)) {
            crumble(level, cell.pos(), other);
        } else if (cell.event().equals(BRIDGES) && level.random.nextInt(4) == 0) {
            sound(level, cell.pos(), SoundEvents.DEEPSLATE_BRICKS_PLACE, 1.4f, 0.6f + level.random.nextFloat() * 0.2f);
        }
        particles(level, ParticleContent.RIFT_DUST_PUFF.get(), Vec3.atCenterOf(cell.pos()), 2, 0.3, 0.02);
        return true;
    }

    /** Un bloc du pont sur trois tombe pour de bon ; il se brise en touchant les nuages. */
    private static void crumble(ServerLevel level, BlockPos pos, BlockState state) {
        if (Math.floorMod(pos.getX() + pos.getY() * 2 + pos.getZ(), 3) == 0) {
            final net.minecraft.world.entity.item.FallingBlockEntity block = net.minecraft.world.entity.item.FallingBlockEntity.fall(level, pos, state);
            block.disableDrop();
            block.dropItem = false;
        }
        if (level.random.nextInt(4) == 0) {
            sound(level, pos, SoundEvents.DEEPSLATE_BRICKS_BREAK, 1.4f, 0.6f + level.random.nextFloat() * 0.2f);
        }
    }

    /** Un evenement arrive dans {@code delay} ticks ; sans effet s'il est deja arrive. */
    static boolean start(ServerLevel level, String event, int delay) {
        final TempleData data = TempleData.get(level);
        if (data.has(event)) {
            return false;
        }
        data.events.put(event, level.getGameTime() + delay);
        data.setDirty();
        SETTLED.clear();
        return true;
    }

    /** Oublie un evenement : son decor s'eteint. */
    static void stop(ServerLevel level, String event) {
        final TempleData data = TempleData.get(level);
        if (data.events.remove(event) != null) {
            data.setDirty();
            SETTLED.clear();
        }
    }

    /** Le decor se remet d'accord avec l'etat du temple. */
    static void unsettle() {
        SETTLED.clear();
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
            TempleGates.tick(level, data);
        }
        if (now % 10 == 0) {
            TempleReturn.leave(level, data);
            smoke(level, data, plan);
        }
        if (level.players().stream().noneMatch(p -> p.blockPosition().closerThan(plan.nave, 180))) {
            return;
        }
        if (now % 20 == 0) {
            statues(level, data);
            plinth(level, data);
            glint(level, data);
            bridges(level, data);
        }
        if (now % 5 == 0) {
            watch(level, data);
        }
        TempleDoor.tick(level, data);
        TempleClimb.tick(level);
        TempleReturn.tick(level, data);
        TempleTrials.tick(level, data);
        TempleGuide.tick(level, data);
        TempleFlame.tick(level, data);
        plan.breaths.forEach(b -> breath(level, data, b));
        TempleOrdeal.tick(level, FIGHTS.get("descente"));
    }

    /** La cheminee de l'atelier fume quand la forge brule. */
    private static void smoke(ServerLevel level, TempleData data, TempleLayout plan) {
        if (data.has(FORGE) && RiftWorld.here(level, plan.chimney)) {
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

    /** Vasques, braises, socle et sommet ; appele aussi pour le clic gauche. */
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
                bowl(level, data, player, bowl);
            }
        } else if (pos.equals(plan.plinth)) {
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                take(level, data, player);
            }
        } else if (plan.summit.contains(pos) && !data.has(SUMMIT) && hasHeart(player)) {
            summit(level);
        } else {
            done = event.getHand() == InteractionHand.MAIN_HAND ? TempleFlame.use(level, data, player, pos) : TempleFlame.isFire(pos);
        }
        if (done) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** Une vasque se rallume au flambeau, une fois l'epreuve de son aile passee. */
    private static void bowl(ServerLevel level, TempleData data, ServerPlayer player, int i) {
        final BlockPos pos = TempleLayout.get().bowls.get(i);
        if (data.has("bowl_" + i)) {
            return;
        }
        final boolean won = TempleTrials.done(level, data, i);
        if (!won || !TempleFlame.ready(level, player)) {
            if (won) {
                TempleFlame.hint(level, player);
            } else {
                TempleTrials.hint(level, data, i);
            }
            particles(level, ParticleTypes.SMOKE, Vec3.atCenterOf(pos).add(0, 0.3, 0), 8, 0.2, 0.01);
            sound(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.7f, 0.9f);
            return;
        }
        start(level, "bowl_" + i, 0);
        if (i == 0) {
            start(level, "retour", 30);
        }
        // l'enigme finit ici, au fond de l'aile (Luc, 28 decembre 2026), pas aux feux du chemin
        sound(level, pos, SoundContent.PUZZLE_SOLVED.get(), 2f, 0.8f);
        sound(level, pos, SoundContent.BRAZIER_LIGHT.get(), 1.5f, 1f);
        particles(level, ParticleContent.TEMPLE_FLAME.get(), Vec3.atCenterOf(pos).add(0, 0.6, 0), 30, 0.3, 0.05);
        for (int k = 0; k < 4; k++) {
            if (!data.has("bowl_" + k)) {
                return;
            }
        }
        // le quatrieme feu atteint le foyer : la descente s'ouvre
        hearth(level);
        fr.luc.therift.dimension.rift.Cinematic.later(level, 120, () -> level.players().forEach(TempleFlame::give));
    }

    static void hearth(ServerLevel level) {
        start(level, NAVE, TempleScene.HEARTH_AT);
        start(level, "descente", TempleScene.DOWN_AT);
        TempleScene.hearth(level);
    }

    /** Les ponts de la coupole se reforment a la victoire (Luc, 29 decembre 2026), ou quand il n'y a plus personne dans la lanterne depuis trente secondes. */
    private static void bridges(ServerLevel level, TempleData data) {
        if (!data.has(BRIDGES)) {
            return;
        }
        if (data.has("won_coeur")) {
            final Long back = data.events.get(BRIDGES_BACK);
            if (back == null) {
                start(level, BRIDGES_BACK, 20);
                sound(level, TempleLayout.get().plinth, SoundEvents.GRINDSTONE_USE, 2f, 0.5f);
            } else if (level.getGameTime() > back + 100) {
                stop(level, BRIDGES);
                stop(level, BRIDGES_BACK);
            }
            return;
        }
        final Vec3 at = Vec3.atCenterOf(TempleLayout.get().plinth);
        final boolean someone = level.players().stream().anyMatch(p -> p.isAlive() && !p.isSpectator() && Math.hypot(p.getX() - at.x, p.getZ() - at.z) < 27
                && Math.abs(p.getY() - at.y) < 34);
        alone = someone ? 0 : alone + 20;
        if (alone >= 600) {
            alone = 0;
            stop(level, BRIDGES);
            stop(level, STEPS);
            stop(level, STEPS_SOUTH);
        }
    }

    private static int alone;

    // ------------------------------------------------------------------ veilleurs

    /** Remet chaque statue endormie sur son socle ; celles d'une salle gagnee ne reviennent pas, sauf si elles n'ont pas combattu. */
    private static void statues(ServerLevel level, TempleData data) {
        final List<TempleLayout.Watcher> all = TempleLayout.get().watchers;
        for (int i = 0; i < all.size(); i++) {
            final TempleLayout.Watcher slot = all.get(i);
            // un veilleur battu ne revient pas pendant le combat (Luc, 29 decembre 2026)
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
            particles(level, ParticleContent.RIFT_DUST_PUFF.get(), statue.position().add(0, 1.2, 0), 16, 0.6, 0.03);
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

    /** @param high ecart de hauteur admis : dans la coupole, un joueur tombe dans les nuages combat encore */
    private static List<ServerPlayer> around(ServerLevel level, String room, double radius, double high) {
        final Vec3 at = middle(room);
        return players(level, p -> Math.abs(p.getY() - at.y) < high && p.position().multiply(1, 0, 1).distanceTo(at.multiply(1, 0, 1)) < radius);
    }

    private static void watch(ServerLevel level, TempleData data) {
        room(level, data, "veilleurs_1", 9, 1, 1, "veilleurs_1");
        room(level, data, "veilleurs_2", 8, 2, 4, null);
        room(level, data, "descente", 14, 2, 4, "coeur");
        if (data.taken) {
            room(level, data, "coeur", 11, 2, 4, "cheminee");
        }
        steps(level, data, STEPS, -1);
        steps(level, data, STEPS_SOUTH, 1);
    }

    /** Veilleurs debout ensemble : un de plus par joueur en plus ; dans la coupole, tous des que l'on est deux (Luc, 28 decembre 2026). */
    private static int together(String room, int first, int most, int players) {
        return players > 1 && room.equals("coeur") ? most : Math.min(most, first + Math.max(1, players) - 1);
    }

    /**
     * Nuages entre un balcon et l'ile du coeur, tant que les ponts sont tombes : seulement quand un joueur est sur ce balcon, et jusqu'a ce qu'il
     * soit passe (Luc, 28 decembre 2026 : « pourquoi y a des nuages pendant le fight ? »). Au nord on remonte apres une chute, au sud on revient
     * apres une mort ; que le combat dure encore ou non, sinon l'ile restait hors d'atteinte (Luc, 29 decembre 2026).
     *
     * @param side -1 au nord, 1 au sud
     */
    private static void steps(ServerLevel level, TempleData data, String event, int side) {
        final TempleLayout plan = TempleLayout.get();
        final Vec3 heart = Vec3.atBottomCenterOf(plan.plinth);
        final double far = Math.abs(plan.balcony.getZ() - plan.plinth.getZ()) + 4;
        // il faut etre au balcon pour les faire venir, puis y etre encore dessus : au bord de l'ile, repousse par un veilleur, on ne compte pas
        final double from = data.has(event) ? 11.6 : 18;
        final boolean wanted = data.has(BRIDGES) && !players(level, p -> {
            final double out = (p.getZ() - heart.z) * side;
            return Math.abs(p.getX() - heart.x) < 8 && Math.abs(p.getY() - plan.balcony.getY()) < 7 && out > from && out < far;
        }).isEmpty();
        if (wanted) {
            start(level, event, 0);
            BACK.put(event, 0);
            for (BlockPos p : side < 0 ? plan.steps : plan.stepsSouth) {
                if (level.random.nextInt(6) == 0) {
                    particles(level, ParticleContent.TEMPLE_SPARK.get(), Vec3.atCenterOf(p).add(0, 0.8, 0), 1, 0.3, 0.01);
                }
            }
        } else if (data.has(event) && BACK.merge(event, 5, Integer::sum) >= 40) {
            stop(level, event);
        }
    }

    private static final Map<String, Integer> BACK = new HashMap<>();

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
            final List<ServerPlayer> close = around(level, room, near, 6);
            final List<StoneWatcher> statues = asleep(room);
            if (close.isEmpty() || statues.isEmpty()) {
                return;
            }
            final ServerPlayer prey = close.getFirst();
            statues.sort(java.util.Comparator.comparingDouble(s -> s.distanceToSqr(prey)));
            final int count = Math.min(statues.size(), together(room, first, most, around(level, room, 24, room.equals("coeur") ? 28 : 6).size()));
            final List<StoneWatcher> woken = new ArrayList<>(statues.subList(0, count));
            FIGHTS.put(room, woken);
            if (room.equals("descente")) {
                TempleOrdeal.begin(woken);
            }
            EMPTY.put(room, 0);
            for (int i = 0; i < woken.size(); i++) {
                woken.get(i).wake(i * 12);
            }
            if (room.equals("veilleurs_2")) {
                TempleTrials.lesson(level, data, woken.getFirst());
            } else if (room.equals("coeur")) {
                // les ponts tombent, trois ticks de repit pour quitter celui du sud
                start(level, BRIDGES, 30);
            }
            return;
        }
        if (room.equals("coeur") || room.equals("veilleurs_2")) {
            // par vagues : un veilleur tombe, le suivant se leve ; aucune statue ne regarde le combat (Luc, 28 decembre 2026)
            final List<ServerPlayer> here = around(level, room, 24, room.equals("coeur") ? 28 : 6);
            final List<StoneWatcher> waiting = asleep(room);
            waiting.removeAll(fight);
            if (!waiting.isEmpty()) {
                if (!here.isEmpty() && fight.stream().filter(w -> !w.isDeadOrDying()).count() < together(room, first, most, here.size())) {
                    waiting.sort(java.util.Comparator.comparingDouble(s -> s.distanceToSqr(here.getFirst())));
                    waiting.getFirst().wake(16);
                    fight.add(waiting.getFirst());
                    return;
                }
                if (fight.stream().allMatch(w -> w.isDeadOrDying())) {
                    // plus personne dans la salle : la suite attend
                    if (EMPTY.merge(room, 5, Integer::sum) > CALM) {
                        FIGHTS.remove(room);
                    }
                    return;
                }
            }
        }
        if (room.equals("descente")) {
            // salle du bas : un veilleur tombe, un autre se leve, jusqu'au dernier (Luc, 28 decembre 2026 : plus dure)
            final List<ServerPlayer> here = around(level, room, 24, 6);
            final List<StoneWatcher> waiting = asleep(room);
            waiting.removeAll(fight);
            if (TempleOrdeal.next(level, fight, waiting, here)) {
                return;
            }
            if (!waiting.isEmpty() && fight.stream().allMatch(w -> w.isDeadOrDying())) {
                // plus personne dans la salle : la suite attend
                if (EMPTY.merge(room, 5, Integer::sum) > CALM) {
                    FIGHTS.remove(room);
                }
                return;
            }
        }
        if (fight.stream().allMatch(w -> w.isDeadOrDying())) {
            FIGHTS.remove(room);
            // seulement si le dernier est tombe autrement que sous les coups (/kill) : voir lastHammer
            if (room.equals("veilleurs_2") && !TempleTrials.sealed(level, data)) {
                TempleTrials.hint(level, data, 2);
                return;
            }
            start(level, "won_" + room, 0);
            sound(level, BlockPos.containing(middle(room)), SoundContent.PUZZLE_SOLVED.get(), 2f, 0.8f);
            if (gate != null) {
                start(level, gate, 20);
                sound(level, TempleLayout.get().gates.get(gate).middle(), SoundContent.PUZZLE_SOLVED.get(), 1f, 1.2f);
            } else {
                particles(level, ParticleContent.TEMPLE_FLAME.get(), Vec3.atCenterOf(TempleLayout.get().bowls.get(2)).add(0, 0.4, 0), 12, 0.2, 0.02);
            }
            return;
        }
        // tout le monde est parti ou mort : les statues retournent dormir ; de meme si leur troncon s'est decharge
        final boolean gone = fight.stream().anyMatch(w -> w.isRemoved() && !w.isDeadOrDying());
        final int empty = around(level, room, 34, room.equals("coeur") ? 28 : 6).isEmpty() ? EMPTY.merge(room, 5, Integer::sum) : 0;
        EMPTY.put(room, empty);
        if (gone || empty > CALM) {
            fight.forEach(StoneWatcher::goHome);
            FIGHTS.remove(room);
        }
    }

    /**
     * Le dernier veilleur debout de la seconde salle, tant qu'un sceau est eteint : il faut encore son marteau, aucun coup ne l'abat. Avant, toute
     * la salle se relevait (Luc, 29 decembre 2026 : « les mobs respawn sans raison »).
     */
    public static boolean lastHammer(ServerLevel level, StoneWatcher watcher) {
        final List<StoneWatcher> fight = FIGHTS.get("veilleurs_2");
        return fight != null && fight.contains(watcher) && fight.stream().allMatch(w -> w == watcher || w.isDeadOrDying())
                && asleep("veilleurs_2").stream().allMatch(fight::contains) && !TempleTrials.sealed(level, TempleData.get(level));
    }

    /** Les trois sceaux brulent : les veilleurs encore debout tombent en morceaux, l'epreuve est finie. */
    static void release(String room) {
        final List<StoneWatcher> fight = FIGHTS.get(room);
        if (fight != null) {
            fight.stream().filter(w -> w.isAlive() && !w.isRemoved()).forEach(StoneWatcher::kill);
            asleep(room).forEach(StoneWatcher::kill);
        }
    }

    // ------------------------------------------------------------------ souffle

    private static boolean silent(TempleData data, String name) {
        return data.has(name.equals("descente") ? "won_descente" : "bowl_3");
    }

    /** Ou en est le masque de la salle du bas : repos, puis avertissement a {@link #REST_LOW}, puis flammes. */
    static int lowBreath(ServerLevel level) {
        return Math.floorMod(level.getGameTime() + "descente".hashCode(), REST_LOW + WARNING_LOW + FLAMES);
    }

    private static void breath(ServerLevel level, TempleData data, TempleLayout.Breath b) {
        if (silent(data, b.name()) || !RiftWorld.here(level, b.mouth())) {
            return;
        }
        final double cx = (b.x0() + b.x1() + 1) / 2.0, cz = (b.z0() + b.z1() + 1) / 2.0;
        final List<ServerPlayer> close = level.players().stream().filter(p -> Math.abs(p.getX() - cx) < 30 && Math.abs(p.getZ() - cz) < 34
                && Math.abs(p.getY() - b.floor()) < 14).toList();
        if (close.isEmpty()) {
            return;
        }
        final boolean low = b.name().equals("descente");
        final int rest = low ? REST_LOW : REST, warning = low ? WARNING_LOW : WARNING, t = low ? lowBreath(level) : Math.floorMod(level.getGameTime() + b.name().hashCode(), rest + warning + FLAMES);
        final Vec3 mouth = Vec3.atCenterOf(b.mouth());
        if (t == rest) {
            // le rouge part de la gueule et gagne la salle, comme les flammes (Luc, 28 decembre 2026)
            final double r = Math.hypot(Math.max(mouth.x - b.x0(), b.x1() + 1 - mouth.x), Math.max(mouth.z - b.z0(), b.z1() + 1 - mouth.z)) + 0.5;
            final ZonePayload zone = new ZonePayload(ZonePayload.Shape.CIRCLE, ZonePayload.Tint.DANGER, 0, false, 0, mouth.x, b.floor(), mouth.z, 0, (float) r, 0, warning, warning,
                    mouth.x, mouth.z, (float) r, safe(b, mouth.x, mouth.z, r));
            close.forEach(p -> PacketDistributor.sendToPlayer(p, zone));
            sound(level, b.mouth(), SoundContent.GUARDIAN_AMBIENT.get(), 1.5f, 1.3f);
            BURNT.clear();
        }
        if (t == rest + warning && b.name().equals("grand")) {
            TempleTrials.breathed(level, data);
        }
        if (t >= rest && t < rest + warning && t % 2 == 0) {
            // les braises de la salle sont aspirees dans la gueule, de plus en plus fort
            for (int k = 0; k < 2 + (t - rest) / 8; k++) {
                final Vec3 out = new Vec3(level.random.nextDouble() - 0.5, level.random.nextDouble() * 0.8 - 0.2, level.random.nextDouble() - 0.5).normalize().scale(3.5);
                final Vec3 toRoom = new Vec3(cx - mouth.x, 0, cz - mouth.z).normalize().scale(3);
                final Vec3 from = mouth.add(out).add(toRoom);
                level.sendParticles(ParticleContent.TEMPLE_SPARK.get(), from.x, from.y, from.z, 0, mouth.x - from.x, mouth.y - from.y, mouth.z - from.z, 0.075);
            }
            particles(level, ParticleContent.TEMPLE_FLAME.get(), mouth, 1 + (t - rest) / 12, 0.6, 0.01);
        }
        if (t < rest + warning) {
            return;
        }
        if (t == rest + warning) {
            sound(level, b.mouth(), SoundEvents.BLAZE_SHOOT, 2f, 0.5f);
            sound(level, b.mouth(), SoundContent.GUARDIAN_ROAR.get(), 1f, 1.4f);
        }
        for (int k = 0; k < 22; k++) {
            final Vec3 to = new Vec3(b.x0() + level.random.nextDouble() * (b.x1() + 1 - b.x0()), b.floor() + 0.5 + level.random.nextDouble() * 3,
                    b.z0() + level.random.nextDouble() * (b.z1() + 1 - b.z0()));
            if (exposed(b, to)) {
                final Vec3 way = to.subtract(mouth);
                level.sendParticles(ParticleContent.TEMPLE_BLAZE.get(), mouth.x, mouth.y, mouth.z, 0, way.x, way.y, way.z, 0.085);
                particles(level, k % 3 == 0 ? ParticleContent.TEMPLE_BLAZE.get() : ParticleContent.TEMPLE_FLAME.get(), to, 1, 0.3, 0.02);
                if (k % 2 == 0) {
                    particles(level, ParticleContent.TEMPLE_EMBER.get(), to, 3, 0.4, 0.12);
                }
            }
        }
        for (ServerPlayer p : close) {
            if (!p.isCreative() && !p.isSpectator() && p.isAlive() && !BURNT.contains(p) && exposed(b, p.position())
                    && p.getY() < b.floor() + b.height() && p.getY() > b.floor() - 1.5) {
                BURNT.add(p);
                if (p.hurt(level.damageSources().inFire(), 6)) {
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

    static boolean offers(ServerLevel level, TempleData data) {
        return !data.has(FORGE) && (!data.taken || data.has("won_coeur") && level.getGameTime() >= data.regrows && !held(level));
    }

    /** Quelqu'un a le coeur, ou il traine par terre : le socle reste vide (Luc, 28 decembre 2026). Perdu pour de bon, il y revient. */
    private static boolean held(ServerLevel level) {
        return level.getServer().getPlayerList().getPlayers().stream().anyMatch(Temple::hasHeart)
                || !level.getEntities(net.minecraft.world.entity.EntityType.ITEM, i -> i.getItem().is(TempleContent.EMBER_HEART.get())).isEmpty();
    }

    /** Le coeur qui a rallume le sommet brille. */
    private static void glint(ServerLevel level, TempleData data) {
        if (data.has(SUMMIT) && !data.has(FORGE)) {
            for (ServerPlayer p : level.players()) {
                p.getInventory().items.stream().filter(s -> s.is(TempleContent.EMBER_HEART.get()) && !s.hasFoil())
                        .forEach(s -> s.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));
            }
        }
    }

    private static void plinth(ServerLevel level, TempleData data) {
        final BlockPos pos = TempleLayout.get().plinth;
        final BlockState state = RiftWorld.here(level, pos) ? level.getBlockState(pos) : Blocks.AIR.defaultBlockState();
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
        particles(level, ParticleContent.TEMPLE_EMBER.get(), Vec3.atCenterOf(pos).add(0, 1, 0), 14, 0.3, 0.1);
    }

    private static void summit(ServerLevel level) {
        if (TempleData.get(level).has(SUMMIT)) {
            return;
        }
        if (TempleData.get(level).rehearsal >= 0) {
            TempleReturn.endRehearsal(level);
            TempleReturn.close(level);
        }
        start(level, SUMMIT, TempleScene.SUMMIT_AT);
        final BlockPos pos = TempleLayout.get().summit.get(4);
        fr.luc.therift.dimension.rift.Cinematic.later(level, TempleScene.SUMMIT_AT, () -> {
            sound(level, pos, SoundContent.BRAZIER_LIGHT.get(), 4f, 0.7f);
            particles(level, ParticleContent.TEMPLE_BLAZE.get(), Vec3.atCenterOf(pos).add(0, 1, 0), 50, 1.2, 0.16);
            particles(level, ParticleContent.TEMPLE_EMBER.get(), Vec3.atCenterOf(pos).add(0, 1.5, 0), 80, 0.8, 0.5);
            glint(level, TempleData.get(level));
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
        particles(level, ParticleContent.TEMPLE_EMBER.get(), Vec3.atCenterOf(pos).add(0, 0.8, 0), 20, 0.5, 0.1);
        if (RiftWorld.isRift(level) && pos.equals(TempleLayout.get().forge)) {
            start(level, FORGE, TempleScene.FORGE_AT);
            TempleReturn.endRehearsal(level);
            start(level, SUMMIT, 0);
            NoticePayload.show(player, "forge_lit");
            fr.luc.therift.dimension.progress.Milestones.award(player, "adventure/forge");
            fr.luc.therift.dimension.progress.Milestones.awardAround(level, Vec3.atCenterOf(pos), 48, "adventure/forge");
            TempleScene.forge(level);
        } else {
            level.setBlock(pos, state.setValue(TempleContent.LIT, true), Block.UPDATE_ALL);
        }
    }

    // ------------------------------------------------------------------ debug

    /** Les murs viennent d'etre poses : statues, feux et portes se remettent d'accord avec l'etat du temple. */
    static void rebuilt() {
        FIGHTS.values().forEach(f -> f.forEach(StoneWatcher::discard));
        for (StoneWatcher statue : STATUES) {
            if (statue != null) {
                statue.discard();
            }
        }
        forget();
    }

    /** Tout recommence, comme dans un monde neuf (les coffres ne se remplissent pas). */
    static void reset(ServerLevel level) {
        final TempleData data = TempleData.get(level);
        rebuilt();
        TempleReturn.endRehearsal(level);
        data.events.clear();
        data.taken = false;
        data.regrows = 0;
        data.setDirty();
        // les scenes du temple se rejouent aussi
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            TempleScene.IDS.forEach(id -> fr.luc.therift.dimension.rift.Cinematic.mark(p, id, false));
        }
    }

    static String status(ServerLevel level) {
        final TempleData data = TempleData.get(level);
        return "built=" + data.built + " taken=" + data.taken + " offers=" + offers(level, data) + " fights=" + FIGHTS.keySet() + " placed=" + data.placed.size()
                + " events=" + new java.util.TreeSet<>(data.events.keySet()) + " gate=" + TempleReturn.status(level);
    }
}

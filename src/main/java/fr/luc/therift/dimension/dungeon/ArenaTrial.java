package fr.luc.therift.dimension.dungeon;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.entity.BarkGolem;
import fr.luc.therift.dimension.entity.RiftCreatures;
import fr.luc.therift.dimension.entity.SylvanGuardian;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Enigme d'une salle laterale de l'arene (demande de Luc du 24 decembre 2026) : tant qu'elle n'est pas resolue, le Gardien
 * est immortel et leve des mini golems. Trois enigmes, une par salle, jamais deux fois la meme dans un combat :
 * cristaux qui chantent (rejouer cinq notes), conduit brise (relier deux cristaux sur un panneau de vingt morceaux, {@link PipeGrid}), steles (recopier la fresque,
 * chacune celle qui lui fait face ; une stele entraine la suivante). Durcies a sa demande. Sans reponse au bout de 30 s, la suite est montree par des etincelles.
 * Le temps est compte ({@link #LIMIT_TICKS}, affiche par une barre) : passe ce delai, la salle rejette ses occupants dans l'arene et
 * se referme ; le Gardien reprend de la vie et le combat, une enigme l'attendra de nouveau au meme seuil.
 */
public final class ArenaTrial {
    private static final Map<DungeonSite, ArenaTrial> RUNNING = new HashMap<>();
    /** Salles deja servies pendant le combat en cours. */
    private static final Map<DungeonSite, Integer> USED = new HashMap<>();
    private static final int HINT_TICKS = 600, LIMIT_TICKS = 900, HURRY_TICKS = 200;
    /** Temps entre deux golems, seul puis a quatre et plus ; il repart de zero quand l'un d'eux tombe. */
    private static final int GOLEM_ALONE = 320, GOLEM_TEAM = 200;

    public enum Outcome {
        RUNNING, SOLVED, FAILED
    }

    private static final List<Holder<SoundEvent>> NOTES = List.of(SoundContent.PUZZLE_NOTE_1, SoundContent.PUZZLE_NOTE_2,
            SoundContent.PUZZLE_NOTE_3, SoundContent.PUZZLE_NOTE_4);

    /** Places des elements dans le repere d'une salle : u en largeur, v en profondeur, h en hauteur. */
    static final int[] CRYSTALS = {-5, -2, 2, 5};
    static final int CRYSTAL_V = 8, STELE_V = 6, FRESCO_V = 12;
    static final int[] STELES = {-4, 0, 4};
    /** Panneau du conduit, dresse contre le mur du fond : largeur, hauteur, profondeur ; entree en haut, sortie en bas. */
    static final int PANEL_W = 5, PANEL_H = 4, PANEL_V = 12, PANEL_LEAST = 11;
    private static final String[] SYMBOLS = {"cyan_crystal_block", "magenta_crystal_block", "bone_log", "forest_dungeon_lamp"};

    private final DungeonSite site;
    private final ForestDungeon.Side side;
    private final int kind;
    /** Cinq notes parmi quatre cristaux, jamais deux fois de suite la meme. */
    private final int[] order = new int[5];
    /** Conduit : la grille et les bras actuels. */
    private PipeGrid grid;
    private int[] arms;
    /** Steles : symbole voulu et montre. */
    private final int[] symbols = new int[3], shown = new int[3];
    private int age, step, nextGolem = 40, golemsLeft;
    /** Temps passe, a part de {@link #age}, que les cristaux recalent sur leur chant. */
    private int spent;
    private boolean solved;
    private final ServerBossEvent clock = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);

    private ArenaTrial(DungeonSite site, int kind) {
        this.site = site;
        this.kind = kind;
        this.side = ForestDungeon.SIDES[kind];
    }

    public static ArenaTrial start(ServerLevel level, DungeonSite site, RandomSource random) {
        final int used = USED.getOrDefault(site, 0);
        int kind = random.nextInt(3);
        while ((used >> kind & 1) != 0 && used != 7) {
            kind = (kind + 1) % 3;
        }
        USED.put(site, used | 1 << kind);
        final ArenaTrial trial = new ArenaTrial(site, kind);
        RUNNING.put(site, trial);
        trial.set(level, random);
        ForestArena.door(level, site, trial.side, false);
        final Vec3 door = Vec3.atCenterOf(trial.world(0, 2, -4));
        level.playSound(null, door.x, door.y, door.z, SoundContent.ARENA_UNLOCK.get(), SoundSource.BLOCKS, 3f, 1f);
        TheRift.LOGGER.info("Enigme {} de l'arene en {} {}", kind, site.cx(), site.cz());
        return trial;
    }

    /** Fin du combat : plus d'enigme, salles refermees. */
    static void forget(DungeonSite site) {
        final ArenaTrial trial = RUNNING.remove(site);
        if (trial != null) {
            trial.clock.removeAllPlayers();
        }
        USED.remove(site);
    }

    /** Monde ferme. */
    static void clear() {
        RUNNING.clear();
        USED.clear();
    }

    static boolean running(DungeonSite site, ForestDungeon.Side side) {
        final ArenaTrial trial = RUNNING.get(site);
        return trial != null && trial.side == side;
    }

    private BlockPos world(int u, int h, int v) {
        return site.toWorld(side.at(u, h, v));
    }

    private static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.get(TheRift.id(id)).defaultBlockState();
    }

    private void set(ServerLevel level, RandomSource random) {
        order[0] = random.nextInt(CRYSTALS.length);
        for (int i = 1; i < order.length; i++) {
            order[i] = (order[i - 1] + 1 + random.nextInt(CRYSTALS.length - 1)) % CRYSTALS.length;
        }
        if (kind == 1) {
            grid = PipeGrid.make(PANEL_W, PANEL_H, 0, PANEL_H - 1, PANEL_LEAST, random);
            arms = grid.start.clone();
            panel(level);
        } else if (kind == 2) {
            final List<Integer> pool = new ArrayList<>(List.of(0, 1, 2, 3));
            for (int i = 3; i > 0; i--) {
                Collections.swap(pool, i, random.nextInt(i + 1));
            }
            for (int i = 0; i < 3; i++) {
                symbols[i] = pool.get(i);
                shown[i] = (symbols[i] + 1 + random.nextInt(3)) % 4;
                level.setBlock(world(STELES[i], 2, STELE_V), block(SYMBOLS[shown[i]]), Block.UPDATE_ALL);
                level.setBlock(world(STELES[i], 3, STELE_V), candles(i + 1), Block.UPDATE_ALL);
                // la fresque montre le symbole voulu juste derriere sa stele
                level.setBlock(world(STELES[i], 3, FRESCO_V), block(SYMBOLS[symbols[i]]), Block.UPDATE_ALL);
                level.setBlock(world(STELES[i], 4, FRESCO_V), candles(i + 1), Block.UPDATE_ALL);
            }
        }
    }

    static BlockState symbol(int i) {
        return block(SYMBOLS[i]);
    }

    static SoundEvent note(int i) {
        return NOTES.get(i).value();
    }

    private static BlockState candles(int count) {
        return Blocks.MAGENTA_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, count).setValue(CandleBlock.LIT, true);
    }

    // --- Conduit ---

    /** Case du panneau, dans le repere de la salle ; {@code v} : le conduit, ou la lampe derriere lui. */
    static int panelU(int c) {
        return c % PANEL_W - PANEL_W / 2;
    }

    static int panelH(int c) {
        return PANEL_H - c / PANEL_W;
    }

    private BlockPos cell(int c) {
        return world(panelU(c), panelH(c), PANEL_V);
    }

    private void panel(ServerLevel level) {
        final BlockPos a = cell(0), b = cell(1);
        final Direction along = Direction.getNearest(b.getX() - a.getX(), 0, b.getZ() - a.getZ());
        final boolean[] flow = grid.flow(arms);
        final int still = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int c = 0; c < arms.length; c++) {
            // sans prevenir les voisins : un conduit se relierait tout seul
            level.setBlock(cell(c), PipeGrid.pipe(block("rift_conduit_t2"), arms[c], along, Direction.DOWN), still);
            level.setBlock(world(panelU(c), panelH(c), PANEL_V + 1), block(flow[c] ? "crystal_dungeon_lamp" : "chiseled_forest_dungeon_bricks"), still);
        }
        level.setBlock(world(PANEL_W / 2 + 1, 1, PANEL_V), block(grid.solved(arms) ? "magenta_crystal_block" : "geode_shell"), still);
    }

    // --- Deroulement ---

    /** Un tick d'enigme. */
    public Outcome tick(ServerLevel level, SylvanGuardian guardian, List<Player> players, int crowd) {
        age++;
        spent++;
        if (solved || spent >= LIMIT_TICKS) {
            RUNNING.remove(site, this);
            clock.removeAllPlayers();
            level.getEntitiesOfClass(BarkGolem.class, guardian.getBoundingBox().inflate(70, 20, 70)).forEach(BarkGolem::crumble);
            if (!solved) {
                expel(level);
                // elle pourra revenir
                USED.computeIfPresent(site, (s, used) -> used & ~(1 << kind));
            }
            return solved ? Outcome.SOLVED : Outcome.FAILED;
        }
        count(level, players);
        final int living = level.getEntitiesOfClass(BarkGolem.class, guardian.getBoundingBox().inflate(70, 20, 70)).size();
        if (living < golemsLeft) {
            nextGolem = age + SylvanGuardian.pace(GOLEM_ALONE, GOLEM_TEAM, crowd);
        }
        golemsLeft = living;
        if (age >= nextGolem) {
            nextGolem = age + SylvanGuardian.pace(GOLEM_ALONE, GOLEM_TEAM, crowd);
            golem(level, guardian, players, Math.min(6, 2 + crowd));
        }
        if (age % 20 == 0) {
            // la salle ouverte se voit de loin
            final Vec3 door = Vec3.atBottomCenterOf(world(0, 1, -4));
            for (int h = 0; h < 6; h++) {
                level.sendParticles(ParticleTypes.END_ROD, door.x, door.y + h, door.z, 3, 0.9, 0.3, 0.9, 0.01);
            }
        }
        final boolean hint = spent > HINT_TICKS;
        if (kind == 0) {
            // les cinq notes, une par demi-seconde, toutes les huit secondes
            final int beat = age % 160 - 20;
            if (beat >= 0 && beat < 12 * order.length && beat % 12 == 0 && step == 0) {
                sing(level, order[beat / 12], 1f);
            }
            if (hint && age % 10 == 0) {
                spark(level, world(CRYSTALS[order[step]], 3, CRYSTAL_V));
            }
        } else if (kind == 1 && age % 10 == 0) {
            final boolean[] flow = grid.flow(arms);
            for (int c = 0; c < arms.length; c++) {
                if (flow[c]) {
                    final BlockPos pos = cell(c);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.2, 0.2, 0.2, 0.02);
                }
            }
            final int next = hint ? grid.next(arms) : -1;
            if (next >= 0) {
                final Vec3 front = Vec3.atCenterOf(cell(next)).add(inward().scale(0.6));
                level.sendParticles(ParticleTypes.END_ROD, front.x, front.y, front.z, 4, 0.2, 0.2, 0.2, 0.01);
            }
        } else if (kind == 2 && hint && age % 10 == 0) {
            for (int i = 0; i < 3; i++) {
                if (shown[i] != symbols[i]) {
                    spark(level, world(STELES[i], 2, STELE_V));
                    break;
                }
            }
        }
        return Outcome.RUNNING;
    }

    /** Barre du temps restant, rouge sur la fin, avec une alerte sonore chaque seconde. */
    /** Milieu du cadran, sur le mur du fond, au-dessus de l'enigme. */
    public Vec3 dial() {
        // plus haut au-dessus du panneau de conduits
        return Vec3.atCenterOf(world(0, 6, ForestDungeon.Side.DEPTH - 1)).add(inward().scale(-0.4)).add(0, kind == 1 ? 0.6 : 0, 0);
    }

    /** Du fond de la salle vers l'arene. */
    public Vec3 inward() {
        return Vec3.atCenterOf(world(0, 0, 0)).subtract(Vec3.atCenterOf(world(0, 0, 1)));
    }

    public int left() {
        return LIMIT_TICKS - spent;
    }

    public static int limit() {
        return LIMIT_TICKS;
    }

    private void count(ServerLevel level, List<Player> players) {
        final int left = LIMIT_TICKS - spent;
        clock.setProgress(left / (float) LIMIT_TICKS);
        if (left % 20 != 0) {
            return;
        }
        clock.setName(Component.translatable("message.therift.trial_clock", left / 20));
        for (ServerPlayer player : List.copyOf(clock.getPlayers())) {
            if (!players.contains(player)) {
                clock.removePlayer(player);
            }
        }
        for (Player player : players) {
            if (player instanceof ServerPlayer p) {
                clock.addPlayer(p);
            }
        }
        if (left <= HURRY_TICKS) {
            clock.setColor(BossEvent.BossBarColor.RED);
            if (left <= HURRY_TICKS / 2 || left == HURRY_TICKS) {
                for (Player player : players) {
                    level.playSound(null, player.blockPosition(), SoundContent.ARENA_WARNING.get(), SoundSource.HOSTILE, 0.6f, 1.3f);
                }
            }
        }
    }

    /** Temps ecoule : tous ceux de la salle se retrouvent dans l'arene, devant la porte qui se referme. */
    private void expel(ServerLevel level) {
        final Vec3 out = Vec3.atBottomCenterOf(world(0, 1, -7)), inward = ForestArena.center(site).subtract(out).normalize();
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (!player.isSpectator() && side.contains(site.toLocal(player.blockPosition()))) {
                player.stopRiding();
                player.teleportTo(level, out.x, out.y, out.z, (float) Math.toDegrees(Math.atan2(inward.z, inward.x)) - 90, 0);
                player.setDeltaMovement(inward.x * 0.6, 0.25, inward.z * 0.6);
                player.hurtMarked = true;
            }
        }
        level.sendParticles(ParticleTypes.LARGE_SMOKE, out.x, out.y + 2, out.z, 60, 1.5, 1.5, 1.5, 0.05);
        ForestArena.door(level, site, side, true);
        level.playSound(null, BlockPos.containing(out), SoundContent.ARENA_LOCK.get(), SoundSource.BLOCKS, 3f, 1.2f);
        TheRift.LOGGER.info("Enigme {} de l'arene en {} {} : temps ecoule", kind, site.cx(), site.cz());
    }

    private static void spark(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.02);
    }

    private void sing(ServerLevel level, int crystal, float volume) {
        final BlockPos pos = world(CRYSTALS[crystal], 3, CRYSTAL_V);
        level.playSound(null, pos, NOTES.get(crystal).value(), SoundSource.BLOCKS, 2f * volume, 1f);
        level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 0, crystal / 4.0, 0, 0, 1);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 25, 0.5, 0.6, 0.5, 0.05);
    }

    private void golem(ServerLevel level, SylvanGuardian guardian, List<Player> players, int most) {
        final int living = level.getEntitiesOfClass(BarkGolem.class, guardian.getBoundingBox().inflate(70, 20, 70)).size();
        if (living >= most || players.isEmpty()) {
            return;
        }
        final Player target = players.get(level.random.nextInt(players.size()));
        // au bord de l'arene, du cote de sa cible, pas sur elle
        final Vec3 center = ForestArena.center(site), to = target.position().subtract(center);
        final double a = Math.atan2(to.z, to.x) + (level.random.nextDouble() - 0.5) * 1.6;
        final BarkGolem golem = RiftCreatures.BARK_GOLEM.get().create(level);
        if (golem != null) {
            golem.moveTo(center.x + Math.cos(a) * 17, center.y, center.z + Math.sin(a) * 17, level.random.nextFloat() * 360, 0);
            golem.finalizeSpawn(level, level.getCurrentDifficultyAt(golem.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            golem.setTarget(target);
            level.addFreshEntity(golem);
            golem.playSound(fr.luc.therift.dimension.content.SoundContent.GOLEM_SPAWN.get(), 1f, 1f);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, golem.getX(), golem.getY() + 0.3, golem.getZ(), 16, 0.4, 0.2, 0.4, 0.02);
        }
    }

    // --- Reponses des joueurs ---

    static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || RUNNING.isEmpty()) {
            return;
        }
        final DungeonSite site = DungeonSite.at(event.getPos().getX(), event.getPos().getZ());
        final ArenaTrial trial = site == null || !fr.luc.therift.dimension.world.RiftWorld.isRift(level) ? null : RUNNING.get(site);
        if (trial == null || !trial.touches(event.getPos())) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && !trial.solved) {
            trial.answer(level, event.getPos(), event.getEntity());
        }
    }

    private int find(BlockPos pos) {
        final BlockPos local = site.toLocal(pos);
        if (kind == 0) {
            for (int i = 0; i < CRYSTALS.length; i++) {
                for (int h = 1; h <= 3; h++) {
                    if (side.at(CRYSTALS[i], h, CRYSTAL_V).equals(local)) {
                        return i;
                    }
                }
            }
        } else if (kind == 1) {
            for (int c = 0; c < PANEL_W * PANEL_H; c++) {
                // la lampe derriere compte aussi : on clique facilement entre deux bras
                if (side.at(panelU(c), panelH(c), PANEL_V).equals(local) || side.at(panelU(c), panelH(c), PANEL_V + 1).equals(local)) {
                    return c;
                }
            }
        } else {
            for (int i = 0; i < STELES.length; i++) {
                for (int h = 1; h <= 3; h++) {
                    if (side.at(STELES[i], h, STELE_V).equals(local)) {
                        return i;
                    }
                }
            }
        }
        return -1;
    }

    private boolean touches(BlockPos pos) {
        return find(pos) >= 0;
    }

    private void answer(ServerLevel level, BlockPos pos, Player player) {
        final int i = find(pos);
        if (kind == 0) {
            sing(level, i, 0.8f);
            if (i == order[step]) {
                step++;
                solved = step == order.length;
            } else {
                step = 0;
                // les notes reprennent une seconde plus tard
                age -= age % 160;
                level.playSound(null, pos, SoundContent.PUZZLE_WRONG.get(), SoundSource.BLOCKS, 1.5f, 1f);
            }
        } else if (kind == 1) {
            arms[i] = PipeGrid.turn(arms[i]);
            panel(level);
            level.playSound(null, pos, SoundContent.PUZZLE_TURN.get(), SoundSource.BLOCKS, 1f, 1f);
            solved = grid.solved(arms);
        } else {
            // chaque stele entraine sa voisine de droite : il faut commencer par la premiere
            for (int k = i; k <= Math.min(i + 1, 2); k++) {
                shown[k] = (shown[k] + 1) % 4;
                level.setBlock(world(STELES[k], 2, STELE_V), block(SYMBOLS[shown[k]]), Block.UPDATE_ALL);
            }
            level.playSound(null, pos, SoundContent.PUZZLE_TURN.get(), SoundSource.BLOCKS, 1f, 0.8f);
            solved = java.util.Arrays.equals(shown, symbols);
        }
        if (solved) {
            level.playSound(null, pos, SoundContent.PUZZLE_SOLVED.get(), SoundSource.BLOCKS, 3f, 1f);
        }
    }

    /** Pour les essais : la prochaine bonne action, en coordonnees du monde. */
    public static BlockPos next(DungeonSite site) {
        final ArenaTrial t = RUNNING.get(site);
        if (t == null || t.solved) {
            return null;
        }
        if (t.kind == 0) {
            return t.world(CRYSTALS[t.order[t.step]], 2, CRYSTAL_V);
        }
        if (t.kind == 1) {
            final int c = t.grid.next(t.arms);
            return c < 0 ? null : t.cell(c);
        }
        for (int i = 0; i < 3; i++) {
            if (t.shown[i] != t.symbols[i]) {
                return t.world(STELES[i], 2, STELE_V);
            }
        }
        return null;
    }
}

package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.reef.ReefArena;
import fr.luc.therift.dimension.reef.ReefSite;
import fr.luc.therift.dimension.rift.BiomeGaze;
import fr.luc.therift.dimension.rift.RiftVoice;
import fr.luc.therift.dimension.world.GiantIslands;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Ermite des lagons, premier boss du donjon des recifs. Sa coquille arrete presque tout.
 * <p>
 * Phase 1 : sa grosse pince, ratee, reste plantee dans le sol 5 s. A 65 %, la crue : quatre vannes a fermer avant la fin du temps,
 * sinon il reprend 8 % de sa vie et l'on recommence. Phase 3 : il roule ; seul le mur de l'arene l'assomme, les socles abritent. Sous
 * 35 %, la coquille eclate : il court en remettre une des trois qui restent, que l'on peut briser avant lui.
 */
public final class ReefHermit extends HermitBoss {
    private static final float[] ENDS = {0.65f, 0.65f, 0.35f};
    private static final int VALVES = 4, TURNS = 4, FLOOD_TICKS = 1500, FLOOD_LESS = 100, FLOOD_LEAST = 1200, DEPTH = 5;
    private static final float HEAL = 0.08f, SHELL = 0.15f, BARE = 0.6f;
    /** Renverse par le reflux, il ne descend pas plus bas : il doit rouler avant de perdre sa coquille. */
    private static final float BACK_LEAST = 0.5f;
    private static final double ROLL_SPEED = 0.8;

    /** Temps de la crue, dessine comme celui des enigmes du Gardien. */
    private final ServerBossEvent clock = new ServerBossEvent(Component.translatable("message.therift.flood_clock", 75), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private final int[] turns = new int[VALVES];
    private int flood, depth, calm, nextCrabs, nextRun;
    private boolean struck;
    @Nullable
    private Action last;

    public ReefHermit(EntityType<? extends ReefHermit> type, Level level) {
        super(type, level, false);
    }

    @Override
    protected float[] ends() {
        return ENDS;
    }

    @Override
    protected float least() {
        return action() == Action.BACK ? BACK_LEAST : 0;
    }

    @Override
    protected float opening() {
        return switch (action()) {
            case SLEEP, WAKE, ROAR, RETURN, FLOOD, DRESS -> 0;
            case STUCK, STUNNED -> 1;
            case BACK -> 1.25f;
            default -> bare() ? BARE : SHELL;
        };
    }

    @Override
    protected void perform(ServerLevel server, @Nullable Player target, List<Player> players) {
        switch (action()) {
            case IDLE -> idle(server, target, players);
            case CLAW -> {
                face(target, left > 30 ? 5 : 0);
                if (left == 54) {
                    zones(server).follow(this, 6, 4.6, 28);
                }
                if (left == 26) {
                    claw(server);
                }
            }
            case SWEEP -> {
                face(target, left > 22 ? 6 : 0);
                if (left == 40) {
                    zones(server).cone(9, Math.acos(0.05), 24);
                }
                if (left == 16) {
                    sweep(server);
                }
            }
            case JETS -> jets(server, target, players);
            case ROLL -> roll(server, target);
            case FLOOD -> flood(server, players);
            case RUN -> run(server);
            case STUNNED, BACK, STUCK -> {
                if (left % 12 == 0) {
                    splash(server, ParticleTypes.CRIT, position().add(0, 4, 0), 2.5, 6);
                }
            }
            default -> {
            }
        }
    }

    private void idle(ServerLevel server, @Nullable Player target, List<Player> players) {
        if (stageOver()) {
            advance(server);
            return;
        }
        if (target == null) {
            walk(home, 0.2);
            return;
        }
        final double distance = Math.hypot(target.getX() - getX(), target.getZ() - getZ());
        if (stage() >= 3 && tickCount > nextCrabs && level().getEntitiesOfClass(MossCrab.class, new AABB(home, home).inflate(radius(), 10, radius())).size() < 6) {
            nextCrabs = tickCount + SylvanGuardian.pace(1000, 600, crowd);
            crabs(server);
        }
        if (rest > 0) {
            follow(target, distance);
            return;
        }
        if (stage() == 4 && bare() && tickCount > nextRun && shell() != null) {
            act(Action.RUN);
            sound(SoundContent.HERMIT_AMBIENT, 3f, 1.4f);
            return;
        }
        if (stage() >= 3 && !bare() && calm >= 1 + random.nextInt(2)) {
            calm = 0;
            // colle a un socle, il n'aurait pas d'elan
            if (home(getX(), getZ()) > 11) {
                atCenter(Action.ROLL);
            } else {
                act(Action.ROLL);
            }
            return;
        }
        if (distance > 12) {
            if (last != Action.JETS || random.nextInt(3) == 0) {
                attack(Action.JETS);
            } else {
                last = null;
                follow(target, distance);
                rest = 30;
            }
        } else if (distance < 9) {
            attack(random.nextInt(3) == 0 && last != Action.JETS ? Action.JETS : last == Action.CLAW || random.nextInt(3) == 0 && last != Action.SWEEP ? Action.SWEEP : Action.CLAW);
        } else {
            follow(target, distance);
        }
    }

    private void attack(Action action) {
        calm++;
        last = action;
        struck = false;
        act(action);
    }

    private void follow(Player target, double distance) {
        face(target, 7);
        if (distance > 6.5) {
            walk(target.position(), bare() ? 0.3 : 0.21);
        }
    }

    /** La phase est finie : ce qui commence. */
    private void advance(ServerLevel server) {
        if (stage() <= 2) {
            stage(2);
            java.util.Arrays.fill(turns, 0);
            sound(SoundContent.HERMIT_ROAR, 4f, 0.9f);
            atCenter(Action.FLOOD);
            return;
        }
        stage(4);
        lose(server);
        nextRun = tickCount + 110;
        final ReefSite site = arena();
        if (site != null) {
            for (Vec3 at : ReefArena.emptyShells(site)) {
                ReefShell.large(server, at);
            }
        }
        act(Action.ROAR);
    }

    private void lose(ServerLevel server) {
        bare(true);
        sound(SoundContent.GUARDIAN_SHIELD_BREAK, 4f, 0.8f);
        server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                fr.luc.therift.dimension.content.ReefDungeonContent.MOSSY_BRICKS.get().defaultBlockState()), getX(), getY() + 6, getZ(), 220, 2.5, 3, 2.5, 0.3);
    }

    @Override
    protected void finished(ServerLevel server, Action done) {
        rest = bare() ? 14 : 24;
        switch (done) {
            case CLAW -> {
                if (!struck) {
                    act(Action.STUCK);
                    return;
                }
            }
            case RETURN, FLOOD -> {
                return;
            }
            case BACK -> {
                stage(3);
                nextCrabs = tickCount + 200;
                act(Action.ROAR);
                return;
            }
            case DRESS -> {
                bare(false);
                calm = 9;
            }
            case STUNNED -> {
                if (stage() == 4 && !bare()) {
                    lose(server);
                    nextRun = tickCount + 160;
                }
            }
            case RUN -> nextRun = tickCount + 160;
            default -> {
            }
        }
        act(Action.IDLE);
    }

    // --- Attaques ---

    private void claw(ServerLevel server) {
        final Vec3 at = front(6);
        sound(SoundContent.HERMIT_CLAW, 3f, 0.7f);
        sound(SoundContent.GUARDIAN_SLAM, 2f, 1.1f);
        splash(server, ParticleTypes.CLOUD, at, 4.4, 26);
        splash(server, ParticleContent.RIFT_DROP.get(), at, 4.4, 60);
        for (LivingEntity victim : near(at, 4.6, 3)) {
            struck |= hit(victim, power() * 1.45f, 1.1, 0.5, true) && victim instanceof Player;
        }
    }

    private void sweep(ServerLevel server) {
        sound(SoundContent.HERMIT_CLAW, 2.5f, 1.1f);
        final Vec3 look = Vec3.directionFromRotation(0, getYRot());
        for (LivingEntity victim : near(position(), 9, 4)) {
            if (look.dot(new Vec3(victim.getX() - getX(), 0, victim.getZ() - getZ()).normalize()) > 0.05) {
                hit(victim, power() * 1.1f, 1.6, 0.35, false);
            }
        }
        for (int i = -8; i <= 8; i++) {
            final Vec3 at = position().add(look.yRot(i * 0.18f).scale(7));
            server.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y + 1, at.z, 1, 0, 0, 0, 0);
        }
    }

    /** Un long jet d'eau : on s'ecarte, ou l'on se met derriere un socle. */
    private void jets(ServerLevel server, @Nullable Player target, List<Player> players) {
        face(target, left > 30 ? 6 : 0);
        if (left == 62) {
            zones(server).lane(1.6, 40);
        }
        if (left > 22 || left < 10) {
            return;
        }
        if (left == 22) {
            sound(SoundContent.LAKE_DRAIN, 3f, 1.6f);
        }
        final Vec3 from = mouth(), look = Vec3.directionFromRotation(0, getYRot());
        for (double d = 0; d < 70; d += 1.2) {
            final Vec3 at = from.add(look.scale(d));
            if (home(at.x, at.z) > radius() || !level().getBlockState(net.minecraft.core.BlockPos.containing(at)).getCollisionShape(level(), net.minecraft.core.BlockPos.containing(at)).isEmpty()) {
                splash(server, ParticleContent.RIFT_DROP.get(), at, 1, 8);
                break;
            }
            server.sendParticles(ParticleContent.RIFT_DROP.get(), at.x, at.y - d * 0.01, at.z, 3, 0.4, 0.4, 0.4, 0);
            if (left % 2 == 0) {
                server.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 1, 0.3, 0.3, 0.3, 0.01);
            }
        }
        for (LivingEntity victim : struck(players)) {
            final Vec3 off = new Vec3(victim.getX() - getX(), 0, victim.getZ() - getZ());
            final double along = off.dot(look);
            if (along > 0 && off.subtract(look.scale(along)).length() < 1.9 && victim.getY() < home.y + 5 && victim.invulnerableTime <= 10 && seen(from, victim.position())) {
                hit(victim, power() * 0.9f, 1.4, 0.3, false);
            }
        }
    }

    /** Il se met en boule et roule tout droit : le mur l'assomme, un socle l'arrete sans le blesser. */
    private void roll(ServerLevel server, @Nullable Player target) {
        if (left > 125) {
            face(target, left > 132 ? 7 : 0);
            heading = Vec3.directionFromRotation(0, getYRot());
            if (left == 168) {
                zones(server).lane(3, 43);
                sound(SoundContent.HERMIT_AMBIENT, 3f, 0.6f);
            }
            return;
        }
        if (left == 125) {
            sound(SoundContent.HERMIT_ROAR, 3f, 1.3f);
        }
        final Vec3 before = position();
        slide(heading.scale(ROLL_SPEED));
        if (left % 8 == 0) {
            sound(SoundContent.GUARDIAN_STEP, 2f, 0.7f);
            splash(server, ParticleTypes.CLOUD, before, 2, 6);
        }
        for (LivingEntity victim : near(before, 3.4, 5)) {
            if (victim.invulnerableTime <= 10) {
                hit(victim, power() * 1.4f, 1.8, 0.6, true);
            }
        }
        final Vec3 ahead = front(3.6);
        if (home(ahead.x, ahead.z) > radius() - 0.6) {
            sound(SoundContent.GUARDIAN_SLAM, 4f, 0.8f);
            splash(server, ParticleTypes.EXPLOSION, ahead.add(0, 3, 0), 2, 4);
            act(Action.STUNNED);
        } else if (left < 122 && horizontalCollision) {
            sound(SoundContent.GUARDIAN_SLAM, 2f, 1.2f);
            act(Action.IDLE);
            rest = 24;
        }
    }

    private void crabs(ServerLevel server) {
        final ReefSite site = arena();
        if (site == null) {
            return;
        }
        final List<Vec3> mouths = ReefArena.mouths(site);
        for (int i = 0; i < Math.min(5, 1 + crowd); i++) {
            final Vec3 at = mouths.get(random.nextInt(4)).lerp(home, 0.12);
            final MossCrab crab = ReefCreatures.MOSS_CRAB.get().create(server);
            if (crab != null) {
                crab.moveTo(at.x, home.y, at.z, random.nextFloat() * 360, 0);
                crab.setPersistenceRequired();
                server.addFreshEntity(crab);
            }
        }
        sound(SoundContent.HERMIT_AMBIENT, 3f, 1.5f);
    }

    // --- La crue ---

    private int floodTicks() {
        return Math.max(FLOOD_LEAST, FLOOD_TICKS - FLOOD_LESS * (Math.min(4, crowd) - 1));
    }

    private void flood(ServerLevel server, List<Player> players) {
        final ReefSite site = arena();
        if (site == null) {
            // hors du donjon (œuf) : pas de vannes
            overturn(server);
            return;
        }
        final int total = floodTicks();
        if (left == Action.FLOOD.ticks - 1) {
            left = total - 1;
            flood = 0;
            depth = 0;
        }
        flood++;
        if (flood % 110 == 1 && depth < DEPTH) {
            depth++;
            ReefArena.flood(server, site, false, depth, true);
            sound(SoundContent.LAKE_DRAIN, 4f, 1.1f);
        }
        if (flood % 4 == 0) {
            final List<Vec3> mouths = ReefArena.mouths(site);
            for (int i = 0; i < VALVES; i++) {
                if (turns[i] < TURNS) {
                    final Vec3 at = mouths.get(i).lerp(home.add(0, 7, 0), 0.06);
                    server.sendParticles(ParticleContent.RIFT_DROP.get(), at.x, at.y, at.z, 30, 1.4, 2.5, 1.4, 0);
                    server.sendParticles(ParticleContent.RIFT_DROP.get(), at.x, home.y + depth, at.z, 14, 1.6, 0.2, 1.6, 0.2);
                }
            }
        }
        // sa coquille souffle encore : un geyser sous un joueur
        if (flood % 90 == 60) {
            for (Player p : players) {
                final Vec3 at = p.position();
                zones(server).circle(at, 2.6, 30);
                fr.luc.therift.dimension.rift.Cinematic.later(server, 30, () -> geyser(server, at));
            }
        }
        if (left % 10 == 0) {
            clock.setProgress(Mth.clamp(left / (float) total, 0, 1));
            clock.setColor(left <= 200 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.BLUE);
            clock.setName(Component.translatable("message.therift.flood_clock", left / 20));
        }
        boolean all = true;
        for (int t : turns) {
            all &= t >= TURNS;
        }
        if (all) {
            overturn(server);
        } else if (left <= 1) {
            // trop tard : il reprend un peu de vie, et la meme phase recommence
            drain(server, site);
            stage(1);
            setHealth(Math.min(getMaxHealth(), getHealth() + getMaxHealth() * HEAL));
            splash(server, ParticleTypes.HEART, position().add(0, 6, 0), 3, 20);
            act(Action.ROAR);
        }
    }

    private void geyser(ServerLevel server, Vec3 at) {
        if (!isAlive() || action() != Action.FLOOD) {
            return;
        }
        server.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1, at.z, 24, 0.8, 1.4, 0.8, 0.05);
        server.playSound(null, at.x, at.y, at.z, SoundContent.LAKE_DRAIN.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1f, 1.8f);
        for (LivingEntity victim : near(at, 2.6, 4)) {
            if (BossBlow.hurt(victim, damageSources().mobAttack(this), power() * 0.6f)) {
                victim.setDeltaMovement(victim.getDeltaMovement().add(0, 0.6, 0));
                victim.hurtMarked = true;
            }
        }
    }

    /** Une vanne de l'arene tourne d'un cran ; faux hors de la crue ou si elle est deja fermee. */
    public boolean turnValve(int i) {
        if (action() != Action.FLOOD || turns[i] >= TURNS || !(level() instanceof ServerLevel server)) {
            return false;
        }
        if (++turns[i] == TURNS) {
            final ReefSite site = arena();
            if (site != null) {
                final Vec3 at = ReefArena.valve(site, i);
                server.playSound(null, at.x, at.y, at.z, SoundContent.PUZZLE_NOTE_3.get(), net.minecraft.sounds.SoundSource.BLOCKS, 3f, 1f);
            }
        }
        return true;
    }

    private void drain(ServerLevel server, ReefSite site) {
        for (int k = 1; k <= depth; k++) {
            ReefArena.flood(server, site, false, k, false);
        }
        depth = 0;
        clock.removeAllPlayers();
        sound(SoundContent.LAKE_DRAIN, 4f, 0.8f);
    }

    /** Plus une goutte : le reflux le retourne sur le dos. */
    private void overturn(ServerLevel server) {
        final ReefSite site = arena();
        if (site != null) {
            drain(server, site);
        }
        server.playSound(null, getX(), getY(), getZ(), SoundContent.PUZZLE_SOLVED.get(), net.minecraft.sounds.SoundSource.BLOCKS, 4f, 0.8f);
        stage(3);
        act(Action.BACK);
    }

    // --- Les coquilles vides ---

    @Nullable
    private ReefShell shell() {
        ReefShell best = null;
        for (ReefShell shell : level().getEntitiesOfClass(ReefShell.class, new AABB(home, home).inflate(radius(), 12, radius()), s -> s.isAlive() && s.isLarge())) {
            if (best == null || shell.distanceToSqr(this) < best.distanceToSqr(this)) {
                best = shell;
            }
        }
        return best;
    }

    private void run(ServerLevel server) {
        final ReefShell shell = shell();
        if (shell == null) {
            left = 0;
            return;
        }
        face(shell, 14);
        walk(shell.position(), 0.42);
        if (left % 6 == 0) {
            splash(server, ParticleTypes.CLOUD, position(), 2, 4);
        }
        if (Math.hypot(shell.getX() - getX(), shell.getZ() - getZ()) < 5.2) {
            shell.discard();
            sound(SoundContent.GUARDIAN_IMMORTAL, 3f, 1.2f);
            act(Action.DRESS);
        }
    }

    // --- Fin ---

    @Override
    protected void bars(ServerPlayer player, boolean show) {
        if (show && action() == Action.FLOOD) {
            clock.addPlayer(player);
        } else {
            clock.removePlayer(player);
        }
    }

    @Override
    protected void fallen(ServerLevel server, List<ServerPlayer> fighters) {
        level().getEntitiesOfClass(ReefShell.class, new AABB(home, home).inflate(radius(), 12, radius())).forEach(net.minecraft.world.entity.Entity::discard);
        for (ServerPlayer player : fighters) {
            RiftVoice.trigger(player, RiftVoice.Scene.BOSS_REEF);
            BiomeGaze.unlock(player, GiantIslands.Kind.FOREST, true);
        }
        // un fragment par combattant (le premier vient de la table de butin)
        for (int i = 1; i < fighters.size(); i++) {
            spawnAtLocation(ItemContent.REEF_FRAGMENT.get());
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        clock.removeAllPlayers();
    }
}

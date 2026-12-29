package fr.luc.therift.dimension.invasion;

import fr.luc.therift.dimension.content.InvasionContent;
import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.village.Quarter;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Reprendre un quartier (demande de Luc, 29 decembre 2026 : « les mobs devraient respawn tant qu'on ne l'a pas repris », puis « un batiment qui
 * deviendrait leur QG et qui produirait des monstres »). La greffe est dans le QG : elle fait naitre un monstre a intervalles reguliers tant qu'un
 * joueur est dans le quartier. Le chef la protege ; lui mort, on la frappe jusqu'a la detruire, et elle se soigne si on la laisse. Ensuite, les
 * survivants fuient par une breche ({@link #rout}).
 */
final class Siege {
    /** Ticks entre deux naissances, seul puis a quatre joueurs et plus ; premiere naissance apres l'arrivee d'un joueur. */
    private static final int ALONE = 180, CROWD = 90, FIRST = 50;
    /** Renforts presents en meme temps : seul, et par joueur en plus. */
    private static final int PRESENT = 5, PRESENT_PER_PLAYER = 2;
    /** Vie de la greffe pour un joueur ; +50 % par joueur, jusqu'a quatre. */
    private static final float LIFE = 200;
    /** Entre deux coups d'un meme joueur ; sans coup depuis ce temps, elle se soigne, en ce nombre de secondes. */
    private static final int BEAT = 8, HEALS_AFTER = 300, HEALS_IN = 120;
    private static final int ROUT = 900;

    /** Ce qui n'est pas sauvegarde : au redemarrage, tout repart d'un quartier calme. */
    private static final class Watch {
        long nextBirth, lastHit, lastSeen;
        int unguarded, births;
        int players = 1, progress;
        final Map<UUID, Long> blows = new HashMap<>();
        @Nullable
        FlowField nest;
    }

    /** Survivants d'un quartier libere, en route vers la breche qui les reprend. */
    static final class Rout {
        final InvasionRift rift;
        final FlowField field;
        final List<UUID> left = new ArrayList<>();
        final long until;

        Rout(InvasionRift rift, FlowField field, long until) {
            this.rift = rift;
            this.field = field;
            this.until = until;
        }
    }

    /** La breche de fuite s'ouvre au moins a cette distance des joueurs. */
    private static final int QUIET = 16;
    private static final Map<String, Watch> WATCHES = new HashMap<>();
    private static final List<Rout> ROUTS = new ArrayList<>();

    private Siege() {
    }

    static void clear() {
        WATCHES.clear();
        ROUTS.clear();
    }

    static void begin(String id) {
        WATCHES.remove(id);
    }

    static boolean owns(InvasionRift rift) {
        return ROUTS.stream().anyMatch(r -> r.rift == rift);
    }

    @Nullable
    static Rout routOf(Mob mob) {
        return ROUTS.stream().filter(r -> r.left.contains(mob.getUUID())).findFirst().orElse(null);
    }

    static List<ServerPlayer> inside(ServerLevel level, Quarter quarter) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && quarter.contains(p.blockPosition())).toList();
    }

    // ------------------------------------------------------------------ une fois par seconde

    static void watch(ServerLevel level, String id, InvasionData.Hold hold) {
        final Quarter quarter = Quarter.byId(id);
        if (hold.freed || quarter == null || !level.isPositionEntityTicking(hold.graft) || !level.areEntitiesLoaded(ChunkPos.asLong(hold.graft))) {
            return;
        }
        final BlockState state = level.getBlockState(hold.graft);
        if (!state.is(InvasionContent.GRAFT.get())) {
            level.setBlock(hold.graft, Invasion.graft(hold.attacker, GraftBlock.Hold.GUARDED), Block.UPDATE_ALL);
            return;
        }
        final Watch w = WATCHES.computeIfAbsent(id, key -> new Watch());
        final long now = level.getGameTime();
        final List<ServerPlayer> here = Defenders.ready(level, inside(level, quarter));
        final List<Mob> mobs = level.getEntitiesOfClass(Mob.class, quarter.area().inflate(24), m -> m.isAlive() && Invader.belongs(m, id));
        for (Mob mob : mobs) {
            // pris dans une pousse ou dans un mur : la faille le rend a la salle
            if (mob.isInWall()) {
                final FlowField around = new FlowField(level, hold.graft);
                around.advance(200);
                final BlockPos to = around.pick(level.random, 2, 5);
                if (to != null) {
                    Invader.leap(mob, to);
                }
            }
        }
        if (level.random.nextInt(2) == 0) {
            level.sendParticles(hold.attacker.spark(), hold.graft.getX() + 0.5, hold.graft.getY() + 1.4, hold.graft.getZ() + 0.5, 4, 0.5, 0.5, 0.5, 0.03);
        }
        if (now - w.lastHit > HEALS_AFTER && hold.life < 1) {
            hold.life = Math.min(1, hold.life + 1f / HEALS_IN);
            InvasionData.get(level).setDirty();
        }
        if (here.isEmpty()) {
            w.nextBirth = Math.max(w.nextBirth, now + FIRST);
            return;
        }
        if (now - w.lastSeen > 600) {
            // une nouvelle tentative : la force suit ceux qui viennent
            w.players = 1;
        }
        w.lastSeen = now;
        w.players = Math.max(w.players, Math.min(here.size(), Invasion.MOST_PLAYERS));
        w.progress = Defenders.progress(here);
        final boolean led = mobs.stream().anyMatch(m -> Invader.role(m) == Invader.Role.LEADER);
        if (state.getValue(GraftBlock.HOLD) == GraftBlock.Hold.GUARDED) {
            w.unguarded = led ? 0 : w.unguarded + 1;
            if (w.unguarded >= 3) {
                level.setBlock(hold.graft, Invasion.graft(hold.attacker, GraftBlock.Hold.BARE), Block.UPDATE_ALL);
                Invasion.burst(level, hold.graft);
                sound(level, hold.graft, SoundEvents.WARDEN_HEARTBEAT, 4, 0.6f);
            }
        }
        for (Mob mob : mobs) {
            // sans proie en vue, le renfort va vers le joueur le plus proche du quartier
            if (Invader.role(mob) == Invader.Role.SPAWNED && (mob.getTarget() == null || !mob.getTarget().isAlive())) {
                mob.setTarget(here.stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null));
            }
        }
        final long born = mobs.stream().filter(m -> Invader.role(m) == Invader.Role.SPAWNED).count();
        if (now >= w.nextBirth && born < PRESENT + (long) PRESENT_PER_PLAYER * (w.players - 1) + hold.attacker.excess(w.progress)) {
            birth(level, quarter, hold, w);
            final double crowd = (w.players - 1) / (double) (Invasion.MOST_PLAYERS - 1);
            w.nextBirth = now + Math.round((ALONE + (CROWD - ALONE) * crowd) / (1 + 0.1 * hold.attacker.excess(w.progress)));
        }
    }

    /** La greffe se contracte, et un monstre en sort ; ni butin ni experience. */
    private static void birth(ServerLevel level, Quarter quarter, InvasionData.Hold hold, Watch w) {
        if (w.nest == null || w.births % 4 == 0) {
            w.nest = new FlowField(level, hold.graft);
            w.nest.advance(300);
        }
        final BlockPos at = w.nest.pick(level.random, 2, 4);
        final Mob mob = Invasion.create(level, hold.attacker.reinforcement(w.births++), Vec3.atBottomCenterOf(at == null ? hold.graft.above() : at), level.random.nextFloat() * 360);
        if (mob == null) {
            return;
        }
        Invader.enlist(mob, quarter.id(), Invader.Role.SPAWNED, null);
        Invader.strengthen(mob, hold.attacker.excess(w.progress));
        if (mob.getAttribute(Attributes.FOLLOW_RANGE) != null) {
            mob.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(48);
        }
        level.addFreshEntity(mob);
        final Vec3 graft = Vec3.atCenterOf(hold.graft).add(0, 0.6, 0), way = mob.position().add(0, 0.6, 0).subtract(graft);
        for (int i = 0; i <= 8; i++) {
            final Vec3 p = graft.add(way.scale(i / 8.0));
            level.sendParticles(hold.attacker.spark(), p.x, p.y, p.z, 3, 0.12, 0.12, 0.12, 0.01);
        }
        level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), mob.getX(), mob.getY() + 0.6, mob.getZ(), 14, 0.4, 0.5, 0.4, 0.05);
        sound(level, hold.graft, SoundEvents.WARDEN_HEARTBEAT, 2.5f, 0.9f);
        sound(level, hold.graft, hold.attacker.voice(), 1.6f, 0.5f);
    }

    /** Une ligne pour {@code /rift invasion status}. */
    static String describe(ServerLevel level, String id, InvasionData.Hold hold) {
        final Quarter quarter = Quarter.byId(id);
        if (hold.freed || quarter == null) {
            final int left = ROUTS.stream().mapToInt(r -> r.left.size()).sum();
            return left == 0 ? "" : "\nRout: " + left + " fleeing";
        }
        final List<Mob> mobs = level.getEntitiesOfClass(Mob.class, quarter.area().inflate(24), m -> m.isAlive() && Invader.belongs(m, id));
        return "\nSiege: " + id + ", graft " + Math.round(hold.life * 100) + "%, leader " + (mobs.stream().anyMatch(m -> Invader.role(m) == Invader.Role.LEADER) ? "alive" : "dead")
                + ", " + mobs.stream().filter(m -> Invader.role(m) == Invader.Role.SPAWNED).count() + " reinforcements, " + mobs.size() + " in all";
    }

    // ------------------------------------------------------------------ les coups

    /** Un joueur frappe la greffe ; {@code damage} a deja la force de son arme. */
    static void hit(ServerLevel level, BlockPos pos, ServerPlayer player, float damage) {
        final InvasionData data = InvasionData.get(level);
        for (Map.Entry<String, InvasionData.Hold> e : data.held.entrySet()) {
            final InvasionData.Hold hold = e.getValue();
            if (hold.freed || !hold.graft.equals(pos)) {
                continue;
            }
            final Watch w = WATCHES.computeIfAbsent(e.getKey(), key -> new Watch());
            final long now = level.getGameTime();
            if (level.getBlockState(pos).getValue(GraftBlock.HOLD) != GraftBlock.Hold.BARE) {
                sound(level, pos, SoundEvents.SHIELD_BLOCK, 0.8f, 0.6f);
                return;
            }
            if (now - w.blows.getOrDefault(player.getUUID(), -100L) < BEAT) {
                return;
            }
            w.blows.put(player.getUUID(), now);
            w.lastHit = now;
            final float before = hold.life;
            hold.life -= damage / (LIFE * (1 + 0.5f * (w.players - 1)));
            final Quarter quarter = Quarter.byId(e.getKey());
            for (int third = 1; third < 3 && quarter != null; third++) {
                // a chaque tiers perdu, elle appelle a l'aide
                if (before > third / 3f && hold.life <= third / 3f) {
                    for (int i = 0; i <= w.players; i++) {
                        birth(level, quarter, hold, w);
                    }
                    Invasion.burst(level, pos);
                }
            }
            data.setDirty();
            level.sendParticles(hold.attacker.spark(), pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 10, 0.35, 0.4, 0.35, 0.12);
            sound(level, pos, hold.attacker.voice(), 1.2f, 0.7f + 0.6f * (1 - hold.life));
            if (hold.life <= 0) {
                level.removeBlock(pos, false);
                Invasion.uprooted(level, pos);
            }
            return;
        }
    }

    // ------------------------------------------------------------------ la fuite

    /** Quartier libere : ceux qui restent courent vers une breche, loin des joueurs ; ceux qui ne marchent pas s'enfoncent et disparaissent. */
    static void rout(ServerLevel level, Quarter quarter, InvasionData.Hold hold) {
        WATCHES.remove(quarter.id());
        final List<Mob> mobs = level.getEntitiesOfClass(Mob.class, quarter.area().inflate(32), m -> m.isAlive() && Invader.belongs(m, quarter.id()));
        if (mobs.isEmpty()) {
            return;
        }
        final FlowField ways = new FlowField(level, hold.graft);
        ways.reach(Invasion.FARTHEST);
        final List<BlockPos> all = ways.outskirts(Invasion.NEAREST, Invasion.FARTHEST);
        final List<BlockPos> quiet = all.stream().filter(p -> level.players().stream().noneMatch(o -> o.distanceToSqr(Vec3.atCenterOf(p)) < QUIET * QUIET)).toList();
        final BreachSite exit = BreachSite.find(level, quiet.isEmpty() ? all : quiet, p -> Vec3.atBottomCenterOf(ways.ahead(p, 12)), List.of(), level.random);
        if (exit == null) {
            mobs.forEach(Invader::vanish);
            return;
        }
        final InvasionRift rift = InvasionRift.crack(level, exit.floor(), exit.yaw(), hold.attacker);
        rift.open();
        final Rout rout = new Rout(rift, new FlowField(level, BlockPos.containing(rift.mouth())), level.getGameTime() + ROUT);
        ROUTS.add(rout);
        for (Mob mob : mobs) {
            if (hold.attacker.rooted(mob)) {
                Invader.vanish(mob);
            } else {
                rout.left.add(mob.getUUID());
                Invader.flee(mob);
            }
        }
        sound(level, hold.graft, SoundEvents.RAVAGER_STUNNED, 3, 0.8f);
    }

    static void tick(ServerLevel level) {
        for (Rout rout : new ArrayList<>(ROUTS)) {
            if (!rout.field.done()) {
                rout.field.advance();
            }
            final boolean late = level.getGameTime() > rout.until;
            rout.left.removeIf(id -> {
                if (!(level.getEntity(id) instanceof Mob mob) || !mob.isAlive()) {
                    return true;
                }
                if (late || rout.rift.ready() && mob.position().closerThan(rout.rift.position(), 2.6)) {
                    if (!late) {
                        rout.rift.swell();
                    }
                    Invader.vanish(mob);
                    return true;
                }
                return false;
            });
            if (rout.left.isEmpty()) {
                rout.rift.close();
                if (rout.rift.isRemoved() || rout.rift.state() == InvasionRift.State.GONE && !RiftWorld.here(level, rout.rift.blockPosition())) {
                    ROUTS.remove(rout);
                }
            }
        }
    }

    private static void sound(ServerLevel level, BlockPos at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at, sound, SoundSource.HOSTILE, volume, pitch);
    }
}

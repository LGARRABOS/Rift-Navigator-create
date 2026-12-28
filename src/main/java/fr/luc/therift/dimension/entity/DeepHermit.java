package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.reef.ReefArena;
import fr.luc.therift.dimension.reef.ReefSite;
import fr.luc.therift.dimension.rift.Cinematic;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Ermite des profondeurs, match retour dans la citerne : sa coquille est une cloche de bronze. Seules les quatre grandes cloches de la
 * salle l'assomment, quand il est pres d'elles. A 70 % la citerne se remplit ; sous 35 % il faut trois coups, et un tourbillon
 * emporte vers lui ceux qu'une colonne n'abrite pas. Ses attaques se decouvrent pendant le combat (choix de Luc).
 */
public final class DeepHermit extends HermitBoss {
    private static final float[] ENDS = {0.7f, 0.35f};
    private static final float SHELL = 0.1f;
    /** Portee d'une cloche, duree de l'etourdissement ; en derniere phase, trois coups et plus longtemps. */
    private static final double HEARS = 17;
    private static final int STUN = 120, LONG_STUN = 160, RINGS = 3, DEPTH = 6;
    private static final double WAVE = 0.55;

    private record Wave(Vec3 from, int since, Set<UUID> hit) {
    }

    private final List<Wave> waves = new ArrayList<>();
    private int rings, depth, wanted;
    private Action last = Action.IDLE;

    public DeepHermit(EntityType<? extends DeepHermit> type, Level level) {
        super(type, level, true);
        bar.setColor(net.minecraft.world.BossEvent.BossBarColor.BLUE);
    }

    @Override
    protected float[] ends() {
        return ENDS;
    }

    @Override
    protected float opening() {
        return switch (action()) {
            case SLEEP, WAKE, ROAR, RETURN -> 0;
            case STUNNED -> stage() == 3 ? 1.5f : 1;
            default -> SHELL;
        };
    }

    /** Une grande cloche sonne a cet endroit. */
    public void rung(Vec3 at) {
        if (!(level() instanceof ServerLevel server) || opening() <= 0 || action() == Action.STUNNED || stageOver()) {
            return;
        }
        if (Math.hypot(at.x - getX(), at.z - getZ()) > HEARS) {
            sound(SoundContent.HERMIT_AMBIENT, 2f, 1.4f);
            return;
        }
        if (stage() == 3 && ++rings < RINGS) {
            // il chancelle, sans s'arreter
            sound(SoundContent.GUARDIAN_SHIELD_HIT, 3f, 0.6f + rings * 0.15f);
            splash(server, ParticleTypes.CRIT, position().add(0, 9, 0), 4, 40);
            return;
        }
        rings = 0;
        act(Action.STUNNED);
        left = stage() == 3 ? LONG_STUN : STUN;
    }

    @Override
    protected void perform(ServerLevel server, @Nullable Player target, List<Player> players) {
        ripple(server, players);
        water(server);
        switch (action()) {
            case IDLE -> idle(server, target);
            case VICE -> {
                face(target, left > 26 ? 5 : 0);
                if (left == 50) {
                    zones(server).follow(this, 9, 6, 28);
                }
                if (left == 22) {
                    final Vec3 at = front(9);
                    sound(SoundContent.HERMIT_CLAW, 4f, 0.8f);
                    splash(server, ParticleTypes.CLOUD, at, 6, 40);
                    for (LivingEntity victim : near(at, 6, 5)) {
                        hit(victim, power() * 1.5f, 1.5, 0.5, true);
                    }
                }
            }
            case INK -> ink(server, target);
            case SURGE -> {
                if (left == 88) {
                    zones(server).circle(position(), 7, 20);
                }
                if (left == 68 || left == 44 || left == 20) {
                    sound(SoundContent.GUARDIAN_SLAM, 4f, 0.8f);
                    zones(server).wave(position(), 6, WAVE);
                    waves.add(new Wave(position(), tickCount, new HashSet<>()));
                    if (left == 68) {
                        near(position(), 7, 4).forEach(v -> hit(v, power(), 1.4, 0.4, false));
                    }
                }
            }
            case SWELL -> swell(server, players);
            case BUBBLES -> bubbles(server, players);
            case PEARLS -> pearls(server, players);
            case MAELSTROM -> maelstrom(server, players);
            case STUNNED -> {
                if (left % 10 == 0) {
                    splash(server, ParticleTypes.CRIT, position().add(0, 7, 0), 4, 10);
                }
            }
            default -> {
            }
        }
    }

    private void idle(ServerLevel server, @Nullable Player target) {
        if (stageOver()) {
            stage(stage() + 1);
            rings = 0;
            wanted = stage() == 2 ? DEPTH : 1;
            sound(SoundContent.LAKE_DRAIN, 5f, 0.8f);
            atCenter(Action.ROAR);
            return;
        }
        if (target == null) {
            walk(home, 0.2);
            return;
        }
        final double distance = Math.hypot(target.getX() - getX(), target.getZ() - getZ());
        face(target, 5);
        if (rest > 0) {
            if (distance > 10) {
                walk(target.position(), stage() == 3 ? 0.3 : 0.24);
            }
            return;
        }
        final List<Action> can = new ArrayList<>();
        if (distance < 15) {
            can.add(Action.VICE);
            can.add(Action.VICE);
        }
        can.add(Action.INK);
        switch (stage()) {
            case 1 -> can.add(Action.SURGE);
            case 2 -> can.addAll(List.of(Action.SWELL, Action.BUBBLES, Action.PEARLS));
            default -> can.addAll(List.of(Action.MAELSTROM, Action.PEARLS, Action.SWELL));
        }
        can.removeIf(a -> a == last);
        last = can.get(random.nextInt(can.size()));
        if (last == Action.MAELSTROM) {
            atCenter(last);
        } else {
            act(last);
        }
    }

    @Override
    protected void finished(ServerLevel server, Action done) {
        rest = stage() == 3 ? 24 : 34;
        act(Action.IDLE);
    }

    // --- Attaques ---

    /** Un nuage d'encre : aveugle et ronge tant qu'on y reste. */
    private void ink(ServerLevel server, @Nullable Player target) {
        face(target, left > 16 ? 6 : 0);
        if (left == 44 && target != null) {
            heading = target.position();
            zones(server).circle(heading, 5, 28);
        }
        if (left == 16 && heading != Vec3.ZERO) {
            sound(SoundContent.HERMIT_AMBIENT, 3f, 1.5f);
            final AreaEffectCloud cloud = new AreaEffectCloud(server, heading.x, home.y + 0.1, heading.z);
            cloud.setOwner(this);
            cloud.setRadius(5);
            cloud.setDuration(120);
            cloud.setWaitTime(0);
            cloud.setRadiusPerTick(-0.01f);
            cloud.setParticle(ParticleTypes.SQUID_INK);
            cloud.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60));
            cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 50));
            server.addFreshEntity(cloud);
        }
    }

    /** Anneaux qui courent au sol : on les saute. */
    private void ripple(ServerLevel server, List<Player> players) {
        if (waves.isEmpty()) {
            return;
        }
        final List<LivingEntity> struck = struck(players);
        for (Iterator<Wave> it = waves.iterator(); it.hasNext(); ) {
            final Wave wave = it.next();
            final double r = 6 + (tickCount - wave.since()) * WAVE;
            if (r > radius() * 2) {
                it.remove();
                continue;
            }
            for (LivingEntity p : struck) {
                if (Math.abs(Math.hypot(p.getX() - wave.from().x, p.getZ() - wave.from().z) - r) < 0.7 && p.getY() - home.y < 0.35 && wave.hit().add(p.getUUID())) {
                    hit(p, power() * 0.9f, 0.9, 0.5, false);
                }
            }
        }
    }

    /** Il gonfle, puis souffle toute la salle : une colonne abrite. */
    private void swell(ServerLevel server, List<Player> players) {
        if (left == 108) {
            zones(server).arena(88, shade(chest()));
            sound(SoundContent.GUARDIAN_IMMORTAL, 4f, 0.6f);
        }
        if (left > 20 && left % 4 == 0) {
            final double a = random.nextDouble() * Math.PI * 2;
            final Vec3 at = chest().add(Math.cos(a) * 9, 0, Math.sin(a) * 9);
            server.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 0, -Math.cos(a), 0, -Math.sin(a), 0.6);
        }
        if (left == 20) {
            sound(SoundContent.HERMIT_ROAR, 5f, 0.7f);
            for (int i = 0; i < 72; i++) {
                final double a = i * Math.PI / 36;
                server.sendParticles(ParticleTypes.CLOUD, getX(), home.y + 1.5, getZ(), 0, Math.cos(a), 0.05, Math.sin(a), 1.4);
            }
            for (LivingEntity p : struck(players)) {
                if (seen(chest(), p.position())) {
                    hit(p, power() * 1.3f, 2, 0.5, false);
                }
            }
        }
    }

    private Vec3 chest() {
        return new Vec3(getX(), home.y + 4, getZ());
    }

    /** Une bulle souleve chaque joueur qui reste sur place, puis eclate. */
    private void bubbles(ServerLevel server, List<Player> players) {
        if (left != 58 && left != 38 && left != 18) {
            return;
        }
        for (Player p : players) {
            final Vec3 at = p.position();
            zones(server).circle(at, 2.5, 24);
            Cinematic.later(server, 24, () -> {
                if (!isAlive()) {
                    return;
                }
                server.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y + 1, at.z, 60, 1.6, 1.2, 1.6, 0.1);
                server.playSound(null, at.x, at.y, at.z, SoundContent.PUZZLE_NOTE_2.get(), SoundSource.HOSTILE, 1.5f, 0.6f);
                for (LivingEntity victim : near(at, 2.5, 3)) {
                    if (BossBlow.hurt(victim, damageSources().mobAttack(this), power() * 0.4f)) {
                        victim.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 2));
                        victim.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100));
                    }
                }
            });
        }
    }

    /** Des perles tombent du plafond, dont une sur chaque joueur. */
    private void pearls(ServerLevel server, List<Player> players) {
        if (left % 12 != 6 || left < 16) {
            return;
        }
        for (Player p : players) {
            pearl(server, p.position());
        }
        for (int i = 0; i < 3; i++) {
            final double a = random.nextDouble() * Math.PI * 2, r = radius() * Math.sqrt(random.nextDouble()) * 0.95;
            pearl(server, home.add(Math.cos(a) * r, 0, Math.sin(a) * r));
        }
    }

    private void pearl(ServerLevel server, Vec3 at) {
        final Vec3 floor = new Vec3(at.x, home.y, at.z);
        zones(server).circle(floor, 2.6, 26);
        for (int t = 14; t < 26; t += 3) {
            final double y = (26 - t) * 1.4;
            Cinematic.later(server, t, () -> server.sendParticles(ParticleTypes.END_ROD, floor.x, floor.y + y, floor.z, 5, 0.2, 0.5, 0.2, 0.01));
        }
        Cinematic.later(server, 26, () -> {
            if (!isAlive()) {
                return;
            }
            server.sendParticles(ParticleTypes.EXPLOSION, floor.x, floor.y + 0.5, floor.z, 1, 0, 0, 0, 0);
            server.sendParticles(ParticleTypes.END_ROD, floor.x, floor.y + 0.5, floor.z, 16, 0.3, 0.3, 0.3, 0.2);
            server.playSound(null, floor.x, floor.y, floor.z, SoundContent.GUARDIAN_SHIELD_HIT.get(), SoundSource.HOSTILE, 1f, 1.6f);
            for (LivingEntity victim : near(floor, 2.6, 4)) {
                hit(victim, power() * 0.7f, 0.5, 0.3, false);
            }
        });
    }

    /** Le tourbillon attire vers lui tous ceux qu'une colonne n'abrite pas ; il finit par un grand coup autour de lui. */
    private void maelstrom(ServerLevel server, List<Player> players) {
        if (left == 198) {
            sound(SoundContent.LAKE_DRAIN, 5f, 0.6f);
            zones(server).circle(position(), 13, 176);
        }
        yBodyRot += 6;
        for (int i = 0; i < 3; i++) {
            final double a = tickCount * 0.12 + i * Math.PI * 2 / 3;
            for (double r = 8; r < radius(); r += 5) {
                final double b = a + r * 0.12;
                server.sendParticles(ParticleTypes.CLOUD, home.x + Math.cos(b) * r, home.y + 0.6 + depth, home.z + Math.sin(b) * r, 0, -Math.cos(b), 0, -Math.sin(b), 0.35);
            }
        }
        if (left > 22) {
            for (Player p : players) {
                final Vec3 in = new Vec3(getX() - p.getX(), 0, getZ() - p.getZ());
                if (in.length() > 5 && seen(chest(), p.position())) {
                    final Vec3 pull = in.normalize().scale(0.075);
                    p.setDeltaMovement(p.getDeltaMovement().add(pull));
                    p.hurtMarked = true;
                }
            }
        }
        if (left == 22) {
            sound(SoundContent.GUARDIAN_SLAM, 5f, 0.6f);
            splash(server, ParticleTypes.EXPLOSION, position().add(0, 1, 0), 12, 20);
            for (LivingEntity victim : near(position(), 13, 6)) {
                hit(victim, power() * 1.6f, 2, 0.7, true);
            }
        }
    }

    /** L'eau rejoint peu a peu la hauteur voulue par la phase. */
    private void water(ServerLevel server) {
        final ReefSite site = arena();
        if (site == null || depth == wanted || tickCount % 40 != 0) {
            return;
        }
        if (depth < wanted) {
            ReefArena.flood(server, site, true, ++depth, true);
        } else {
            ReefArena.flood(server, site, true, depth--, false);
        }
        sound(SoundContent.LAKE_DRAIN, 3f, 1f);
    }

    @Override
    protected void fallen(ServerLevel server, List<ServerPlayer> fighters) {
        // le butin est dans les coffres, un par combattant
    }
}

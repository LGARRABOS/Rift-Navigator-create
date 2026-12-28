package fr.luc.therift.dimension.temple;

import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.entity.StoneWatcher;
import fr.luc.therift.dimension.network.ZonePayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Salle du bas, apres la deuxieme porte (Luc, 28 decembre 2026 : « toujours trop facile », a deux en tenue de naufrage). Les statues tombees se
 * reforment sur leur socle jusqu'au nombre a vaincre ; a la moitie, elles s'embrasent. Entre deux souffles du masque, le feu jaillit sous
 * chaque joueur : on ne tient jamais en place, et jamais les deux a la fois.
 */
final class TempleOrdeal {
    /** Veilleurs a vaincre seul, et de plus par joueur ; debout ensemble au plus (un par socle). */
    private static final int ALONE = 7, EACH = 3, MOST = 5;
    /** Jet de feu : rayon, avertissement, degats. Les heures sont celles du masque, qui se repose jusqu'au tick 44. */
    private static final double RADIUS = 2.4;
    private static final int WARNING = 26;
    private static final float DAMAGE = 5;
    private static final int[] TIMES = {2, 18};

    record Jet(Vec3 at, long when) {
    }

    static final List<Jet> JETS = new ArrayList<>();
    /** Le plus de joueurs vus dans ce combat : partir ne le rend pas plus facile. */
    private static int crowd;

    private TempleOrdeal() {
    }

    static void forget() {
        JETS.clear();
        crowd = 0;
    }

    static TempleLayout.Breath room() {
        return TempleLayout.get().breaths.stream().filter(b -> b.name().equals("descente")).findFirst().orElseThrow();
    }

    private static AABB leash() {
        final TempleLayout.Breath b = room();
        // les trois dernieres marches comprises
        return new AABB(b.x0() - 1, b.floor() - 3, b.z0() - 6, b.x1() + 2, b.floor() + 9, b.z1() + 2);
    }

    static void begin(List<StoneWatcher> woken) {
        forget();
        woken.forEach(w -> w.leash(leash()));
    }

    private static int quota() {
        return ALONE + EACH * (Math.max(1, Math.min(4, crowd)) - 1);
    }

    private static long fallen(List<StoneWatcher> fight) {
        return fight.stream().filter(StoneWatcher::isDeadOrDying).count();
    }

    static boolean more(List<StoneWatcher> fight) {
        return fight.size() < quota();
    }

    /** Ce socle vide reprend une statue. */
    static boolean reforms(List<StoneWatcher> fight, List<StoneWatcher> asleep, ServerLevel level, BlockPos pos) {
        final long ready = asleep.stream().filter(w -> !fight.contains(w)).count();
        return fight.size() + ready < quota() && !level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 2);
    }

    /** Eveille le suivant s'il est temps. Vrai si l'un d'eux se leve. */
    static boolean next(ServerLevel level, List<StoneWatcher> fight, List<StoneWatcher> waiting, List<ServerPlayer> here) {
        crowd = Math.max(crowd, here.size());
        final long fallen = fallen(fight), up = fight.size() - fallen;
        if (fallen * 2 >= quota()) {
            fight.stream().filter(w -> w.isAlive() && !w.isAsleep()).forEach(StoneWatcher::ignite);
        }
        // deux d'abord, trois des que deux sont tombes ; un de plus par joueur
        if (here.isEmpty() || waiting.isEmpty() || !more(fight) || up >= Math.min(MOST, (fallen < 2 ? 2 : 3) + crowd - 1)) {
            return false;
        }
        waiting.sort(Comparator.comparingDouble(s -> s.distanceToSqr(here.getFirst())));
        final StoneWatcher woken = waiting.getFirst();
        woken.leash(leash());
        woken.wake(10);
        fight.add(woken);
        return true;
    }

    /** @param fight nul hors combat */
    static void tick(ServerLevel level, List<StoneWatcher> fight) {
        final long now = level.getGameTime();
        if (fight == null) {
            JETS.clear();
            return;
        }
        final int t = Temple.lowBreath(level);
        final boolean late = fallen(fight) * 2 >= quota();
        if (t == TIMES[0] || late && t == TIMES[1]) {
            final TempleLayout.Breath b = room();
            final List<ServerPlayer> all = level.players().stream().filter(p -> p.blockPosition().closerThan(b.mouth(), 60)).toList();
            for (ServerPlayer p : all) {
                if (!p.isAlive() || p.isCreative() || p.isSpectator() || !leash().contains(p.position())) {
                    continue;
                }
                final Vec3 at = new Vec3(p.getX(), p.getZ() < b.z0() - 2 ? p.getBlockY() : b.floor(), p.getZ());
                JETS.add(new Jet(at, now + WARNING));
                final ZonePayload zone = new ZonePayload(ZonePayload.Shape.CIRCLE, ZonePayload.Tint.DANGER, 0, false, 0, at.x, at.y, at.z, 0, (float) RADIUS, 0, WARNING, WARNING,
                        at.x, at.z, 24);
                all.forEach(q -> PacketDistributor.sendToPlayer(q, zone));
                Temple.sound(level, BlockPos.containing(at), SoundEvents.FIRE_AMBIENT, 1.2f, 0.6f);
            }
        }
        for (Jet jet : List.copyOf(JETS)) {
            if (jet.when - now > 0) {
                Temple.particles(level, ParticleContent.TEMPLE_SPARK.get(), jet.at.add(0, 0.2, 0), 2, 1, 0.02);
                continue;
            }
            JETS.remove(jet);
            burst(level, jet.at);
        }
    }

    private static void burst(ServerLevel level, Vec3 at) {
        final BlockPos pos = BlockPos.containing(at);
        Temple.sound(level, pos, SoundEvents.BLAZE_SHOOT, 1.2f, 0.7f);
        Temple.sound(level, pos, SoundContent.BRAZIER_LIGHT.get(), 1f, 0.8f);
        for (int k = 0; k < 34; k++) {
            final double a = level.random.nextDouble() * Math.PI * 2, r = Math.sqrt(level.random.nextDouble()) * RADIUS * 0.9;
            level.sendParticles(k % 3 == 0 ? ParticleContent.TEMPLE_BLAZE.get() : ParticleContent.TEMPLE_FLAME.get(), at.x + Math.cos(a) * r, at.y + 0.2, at.z + Math.sin(a) * r, 0,
                    0, 1, 0, 0.12 + level.random.nextDouble() * 0.28);
        }
        for (ServerPlayer p : level.players()) {
            if (p.isAlive() && !p.isCreative() && !p.isSpectator() && Math.hypot(p.getX() - at.x, p.getZ() - at.z) <= RADIUS && p.getY() > at.y - 1 && p.getY() < at.y + 3
                    && p.hurt(level.damageSources().inFire(), DAMAGE)) {
                p.igniteForSeconds(1);
            }
        }
    }
}

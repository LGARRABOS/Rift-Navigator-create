package fr.luc.therift.dimension.reef;

import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.entity.HermitBoss;
import fr.luc.therift.dimension.network.ScenePayload;
import fr.luc.therift.dimension.rift.Cinematic;
import fr.luc.therift.dimension.rift.RiftVoice;
import fr.luc.therift.dimension.rift.SceneView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Cinematiques du donjon des recifs : le lac qui se vide et la grande porte, le reveil de chaque Ermite, leurs defaites. Aucune ne
 * decide de rien : si elle ne se joue pas, le donjon avance quand meme.
 */
public final class ReefScene {
    private static final int LAKE_LENGTH = 190;
    /** Reveil : l'Ermite bouge a ce tick, rugit ensuite, et le combat commence a la fin. */
    private static final int WAKES = 40, WAKE_LENGTH = 142;
    /** Victoire : apres le corps, le gong du temple ; pour le second, la grille du jardin de nacre. */
    private static final int BODY = 100, GONG_LENGTH = 230, PEARLS_LENGTH = 180;

    private ReefScene() {
    }

    private static Cinematic.Id wakeId(boolean deep) {
        return deep ? Cinematic.Id.DEEP_HERMIT : Cinematic.Id.HERMIT;
    }

    private static List<ServerPlayer> inside(ServerLevel level, ReefSite site, boolean deep) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && site.equals(ReefArena.site(level, p.blockPosition(), deep))).toList();
    }

    private static List<ServerPlayer> free(List<ServerPlayer> players, Cinematic.Id id) {
        return players.stream().anyMatch(RiftVoice::listening) || !Cinematic.wanted(players, id) ? List.of() : players;
    }

    /** Une grande vanne vient de se fermer ; a la quatrieme, on voit le fond se decouvrir et la porte de l'arene s'ouvrir. */
    static void lake(ServerLevel level, ReefSite site, @Nullable ServerPlayer player, int count) {
        final Vec3 middle = site.point(0, ReefDungeon.WATER[count - 1], 0);
        level.playSound(null, middle.x, middle.y, middle.z, SoundContent.LAKE_DRAIN.get(), SoundSource.BLOCKS, 6f, 0.8f);
        if (count < 4) {
            return;
        }
        final BlockPos center = site.toWorld(0, 60, 0);
        final List<ServerPlayer> players = free(level.players().stream().filter(p -> p.isAlive() && !p.isSpectator()
                && Math.hypot(p.getX() - center.getX(), p.getZ() - center.getZ()) < 110 && SceneView.reaches(p, center)).toList(), Cinematic.Id.REEF_LAKE);
        if (players.isEmpty()) {
            return;
        }
        final Vec3 gate = site.point(33, ReefDungeon.FLOOR + 5, 33);
        final List<ScenePayload.Key> keys = List.of(
                Cinematic.key(0, site.point(-16, 78, 38), site.point(6, 50, 10)),
                Cinematic.key(70, site.point(-2, 66, 39), site.point(18, 46, 22)),
                Cinematic.key(130, site.point(12, 53, 34), gate),
                Cinematic.key(LAKE_LENGTH, site.point(18, 47.5, 27), gate));
        if (!Cinematic.open(level, keys)) {
            fr.luc.therift.TheRift.LOGGER.info("Donjon des recifs : trajet de la camera du lac bouche, scene sautee");
            return;
        }
        Cinematic.play(players, Cinematic.Id.REEF_LAKE, new ScenePayload(keys, LAKE_LENGTH), 0);
        SceneView.show(level, players, center, 0, LAKE_LENGTH);
    }

    /** La voix parle encore a un joueur de l'arene : il dort jusque-la. */
    public static boolean waits(ServerLevel level, HermitBoss boss, boolean deep) {
        final ReefSite site = ReefArena.site(level, boss.blockPosition(), deep);
        final List<ServerPlayer> players = site == null ? List.of() : inside(level, site, deep);
        return players.stream().anyMatch(RiftVoice::listening) && Cinematic.wanted(players, wakeId(deep));
    }

    /** Lance le reveil filme ; renvoie les ticks avant qu'il bouge, 0 s'il n'y a pas de scene. */
    public static int wake(ServerLevel level, HermitBoss boss, boolean deep) {
        final ReefSite site = ReefArena.site(level, boss.blockPosition(), deep);
        final List<ServerPlayer> players = site == null ? List.of() : free(inside(level, site, deep), wakeId(deep));
        if (players.isEmpty()) {
            return 0;
        }
        final Vec3 c = boss.position(), chest = c.add(0, deep ? 5 : 3, 0);
        final double k = deep ? 1.5 : 1;
        List<ScenePayload.Key> keys = List.of();
        // de face, sinon un peu de cote : ni mur sur le trajet, ni colonne devant lui
        for (int i = 0; i < 24; i++) {
            final int s = i % 2 == 0 ? 1 : -1;
            final Vec3 front = Vec3.directionFromRotation(0, boss.getYRot() + s * (i / 2) * 7), side = new Vec3(-front.z, 0, front.x);
            keys = List.of(
                    Cinematic.key(0, c.add(front.scale(20 * k)).add(side.scale(6 * s)).add(0, 1.4, 0), c.add(0, 3 * k, 0)),
                    Cinematic.key(WAKES, c.add(front.scale(15 * k)).add(side.scale(6 * s)).add(0, 1.4, 0), c.add(0, 3 * k, 0)),
                    Cinematic.key(WAKES + 55, c.add(front.scale(12 * k)).add(side.scale(3 * s)).add(0, 1.6, 0), c.add(0, 4 * k, 0)),
                    Cinematic.key(WAKE_LENGTH, c.add(front.scale(12.5 * k)).add(side.scale(s)).add(0, 2, 0), c.add(0, 3.6 * k, 0)));
            if (Cinematic.open(level, keys) && keys.stream().allMatch(key -> clear(level, key.at(), chest, 2.5))) {
                break;
            }
        }
        Cinematic.play(players, wakeId(deep), new ScenePayload(keys, WAKE_LENGTH), 0);
        return WAKES;
    }

    /** Rien entre la camera et lui, sur {@code wide} blocs de chaque cote. */
    private static boolean clear(ServerLevel level, Vec3 from, Vec3 to, double wide) {
        final Vec3 way = to.subtract(from), side = new Vec3(-way.z, 0, way.x).normalize().scale(wide);
        return Cinematic.open(level, from, to) && Cinematic.open(level, from, to.add(side)) && Cinematic.open(level, from, to.subtract(side));
    }

    /** Aucune grande cloche, bien plus large que son bloc, devant la camera. */
    private static boolean awayFromBells(ReefSite site, Vec3 from, Vec3 to) {
        for (int i = 0; i < ReefDungeon.BELLS.length; i++) {
            final Vec3 bell = ReefArena.bell(site, i), way = to.subtract(from).multiply(1, 0, 1), off = bell.subtract(from).multiply(1, 0, 1);
            final double along = Math.clamp(off.dot(way) / way.lengthSqr(), 0, 1);
            if (off.subtract(way.scale(along)).length() < 6) {
                return false;
            }
        }
        return true;
    }

    /** Duree du reveil, combat suspendu. */
    public static int busy(boolean deep) {
        return WAKE_LENGTH - WAKES;
    }

    /** Bas du milieu d'une grille. */
    private static BlockPos middle(List<BlockPos> gate) {
        int x = 0, y = Integer.MAX_VALUE, z = 0;
        for (BlockPos p : gate) {
            x += p.getX();
            y = Math.min(y, p.getY());
            z += p.getZ();
        }
        return new BlockPos(Math.round((float) x / gate.size()), y + 1, Math.round((float) z / gate.size()));
    }

    /** Un Ermite vient de tomber : son corps, puis l'endroit ou aller. */
    static void victory(ServerLevel level, ReefSite site, HermitBoss boss, boolean deep) {
        final Cinematic.Id id = deep ? Cinematic.Id.DEEP_VICTORY : Cinematic.Id.HERMIT_VICTORY;
        final List<ServerPlayer> players = free(inside(level, site, deep), id);
        final BlockPos goal = site.toWorld(deep ? middle(ReefDungeon.plan(site).gate(ReefDungeon.PEARLS)) : ReefDungeon.gong());
        if (players.isEmpty()) {
            after(level, site, deep, 40);
            return;
        }
        final Vec3 body = boss.position(), chest = body.add(0, deep ? 5 : 3, 0);
        final double far = deep ? 19 : 12;
        Vec3 a = null, b = null;
        for (int i = 0; i < 32 && a == null; i++) {
            final double turn = Math.toRadians(boss.getYRot() + 90) + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 16;
            final Vec3 way = new Vec3(Math.cos(turn), 0, Math.sin(turn));
            final Vec3 from = body.add(way.scale(far)).add(0, 1.6, 0), back = body.add(way.scale(far + 4)).add(0, 4, 0);
            if (Cinematic.open(level, from, back) && clear(level, from, chest, 2) && (!deep || awayFromBells(site, from, body))) {
                a = from;
                b = back;
            }
        }
        if (a == null) {
            a = body.add(0, far, far);
            b = a;
        }
        final List<ScenePayload.Key> keys = new ArrayList<>(List.of(Cinematic.key(0, a, chest), Cinematic.key(BODY - 1, b, chest)));
        final List<ServerPlayer> seeing = players.stream().filter(p -> SceneView.reaches(p, goal)).toList();
        final List<ServerPlayer> near = players.stream().filter(p -> !seeing.contains(p)).toList();
        if (!near.isEmpty()) {
            Cinematic.play(near, id, new ScenePayload(keys, BODY, ScenePayload.Entry.CUT, -1, false), 0);
        }
        final int length = deep ? PEARLS_LENGTH : GONG_LENGTH;
        if (!seeing.isEmpty()) {
            final Vec3 at = Vec3.atCenterOf(goal);
            if (deep) {
                // droit devant la porte, le regard dans le jardin
                final Vec3 in = ReefArena.center(site, true).subtract(at).multiply(1, 0, 1).normalize(), garden = at.subtract(in.scale(14)).add(0, 2, 0);
                keys.add(Cinematic.key(BODY, at.add(in.scale(10)).add(0, 1.5, 0), garden));
                keys.add(Cinematic.key(length, at.add(in.scale(2)).add(0, 1.4, 0), garden));
            } else {
                // le gong regarde vers +x
                final BlockPos g = ReefDungeon.gong();
                keys.add(Cinematic.key(BODY, site.point(g.getX() + 13, g.getY() + 1.5, g.getZ() + 1.4), at));
                keys.add(Cinematic.key(BODY + 60, site.point(g.getX() + 7, g.getY() + 0.6, g.getZ() + 0.7), at));
                keys.add(Cinematic.key(length, site.point(g.getX() + 6, g.getY() + 0.5, g.getZ() + 0.4), at.add(0, -0.5, 0)));
            }
            Cinematic.play(seeing, id, new ScenePayload(keys, length, ScenePayload.Entry.CUT, -1, false, BODY), 0);
            SceneView.show(level, seeing, goal, BODY, length);
        }
        after(level, site, deep, BODY + 50);
    }

    /** Le gong resonne tout seul une fois, pour que l'on sache ou aller. */
    private static void after(ServerLevel level, ReefSite site, boolean deep, int ticks) {
        Cinematic.later(level, ticks, () -> {
            if (!deep) {
                final BlockPos gong = site.toWorld(ReefDungeon.gong());
                level.playSound(null, gong, SoundContent.REEF_GONG.get(), SoundSource.BLOCKS, 10f, 0.8f);
                final Vec3 at = Vec3.atCenterOf(gong);
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 40, 0.8, 0.8, 0.8, 0.05);
            }
            ReefWorks.refresh(level, site);
        });
    }

    /** Debug, {@code /rift scene} : oublie la scene et place le joueur ; le combat repart de zero. */
    public static void replay(ServerLevel level, ReefSite site, ServerPlayer player, Cinematic.Id id) {
        final boolean deep = id == Cinematic.Id.DEEP_HERMIT || id == Cinematic.Id.DEEP_VICTORY, wins = id == Cinematic.Id.HERMIT_VICTORY || id == Cinematic.Id.DEEP_VICTORY;
        final ReefData data = ReefData.get(level);
        final ReefData.State s = data.of(site);
        level.players().forEach(p -> {
            Cinematic.mark(p, id, false);
            if (wins) {
                Cinematic.mark(p, wakeId(deep), true);
            }
        });
        player.stopRiding();
        if (id == Cinematic.Id.REEF_LAKE) {
            s.valves = 7;
            s.defeated = false;
            s.water = Math.min(s.water, ReefDungeon.WATER[3]);
            data.setDirty();
            final Vec3 to = site.point(0, ReefDungeon.SURFACE + 1, -ReefDungeon.R - 4);
            player.teleportTo(level, to.x, to.y, to.z, player.getYRot(), 30);
            Cinematic.later(level, 60, () -> ReefWorks.closeGreatValve(level, site, 3, player));
            return;
        }
        skip(level, site, deep);
        final Vec3 center = ReefArena.center(site, deep), door = ReefArena.door(site, deep);
        final Vec3 to = center.add(door.subtract(center).multiply(1, 0, 1).normalize().scale(28));
        player.teleportTo(level, to.x, to.y, to.z, (float) Math.toDegrees(Math.atan2(center.z - to.z, center.x - to.x)) - 90, 0);
        Cinematic.later(level, 40, () -> {
            ReefArena.forget(level, site);
            Cinematic.later(level, 2, () -> {
                final HermitBoss boss = ReefArena.prepare(level, site, deep);
                if (boss != null && wins) {
                    Cinematic.later(level, 5, boss::kill);
                } else if (boss != null) {
                    boss.start();
                }
            });
        });
    }

    /** Debug : tout ce qui precede ce combat est fait, et ce combat est a refaire. */
    public static void skip(ServerLevel level, ReefSite site, boolean deep) {
        final ReefData data = ReefData.get(level);
        final ReefData.State s = data.of(site);
        s.valves = 15;
        s.defeated = deep;
        s.slab = deep;
        s.deepDefeated = false;
        data.setDirty();
        ReefArena.forget(level, site);
        ReefWorks.refresh(level, site);
    }
}

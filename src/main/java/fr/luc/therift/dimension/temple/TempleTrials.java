package fr.luc.therift.dimension.temple;

import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Epreuves des ailes, allongees a la demande de Luc (27 decembre 2026). La vasque ne prend qu'une fois son aile finie : trois feux perches au-dessus
 * des nuages ; cinq relais qui brulent en meme temps ; trois sceaux que seul le marteau d'un veilleur rallume ; trois braises que le souffle
 * du masque enflamme. Aucun texte : toucher la vasque trop tot fait luire ce qui manque.
 */
public final class TempleTrials {
    static final String FLAME = "flamme";
    /** Un relais brule ce temps, puis s'eteint s'il en manque encore un. */
    static final int RELAY = 1100;
    private static final int RELAY_DIES = 160;
    private static final double SEAL = 2.9;

    /** Braises ouvertes, que le prochain souffle allumera. */
    private static final Set<Integer> OPENED = new HashSet<>();

    private TempleTrials() {
    }

    static void forget() {
        OPENED.clear();
    }

    private static boolean all(TempleData data, String prefix, int count) {
        for (int i = 0; i < count; i++) {
            if (!data.has(prefix + i)) {
                return false;
            }
        }
        return true;
    }

    /** L'epreuve de cette aile est finie ; sa vasque attend. */
    static boolean done(ServerLevel level, TempleData data, int bowl) {
        if (bowl != 2 && TempleDoor.missing(level) || TempleFlame.missing(level)) {
            return true;
        }
        final TempleLayout plan = TempleLayout.get();
        return switch (bowl) {
            case 0 -> all(data, "nuage_", plan.cloudFires.size());
            case 1 -> data.has(FLAME);
            case 2 -> data.has("won_veilleurs_2");
            default -> all(data, "braise_", plan.breathFires.size());
        };
    }

    static boolean sealed(ServerLevel level, TempleData data) {
        return TempleDoor.missing(level) || all(data, "sceau_", TempleLayout.get().seals.size());
    }

    /** Vasque touchee trop tot : ce qui manque luit un instant. */
    static void hint(ServerLevel level, TempleData data, int bowl) {
        final TempleLayout plan = TempleLayout.get();
        if (bowl == 0) {
            glow(level, data, "nuage_", plan.cloudFires);
        } else if (bowl == 1) {
            glow(level, data, "relais_", plan.relays);
        } else if (bowl == 2) {
            glow(level, data, "sceau_", plan.seals.stream().map(s -> s.get(s.size() / 2)).toList());
        } else {
            glow(level, data, "braise_", plan.breathFires);
        }
    }

    public static void showSeals(ServerLevel level) {
        hint(level, TempleData.get(level), 2);
    }

    /** Feux qui manquent encore a cette aile. */
    static List<BlockPos> missing(ServerLevel level, TempleData data, int bowl) {
        final TempleLayout plan = TempleLayout.get();
        final List<BlockPos> all = switch (bowl) {
            case 0 -> plan.cloudFires;
            case 1 -> plan.relays;
            case 2 -> plan.seals.stream().map(TempleTrials::middle).toList();
            default -> plan.breathFires;
        };
        final String prefix = new String[]{"nuage_", "relais_", "sceau_", "braise_"}[bowl];
        return java.util.stream.IntStream.range(0, all.size()).filter(i -> !data.has(prefix + i)).mapToObj(all::get).toList();
    }

    /** Le premier veilleur eveille va frapper le sceau le plus proche : il s'allume, et l'on comprend que c'est son marteau qu'il faut attirer. */
    static void lesson(ServerLevel level, TempleData data, fr.luc.therift.dimension.entity.StoneWatcher watcher) {
        final List<List<BlockPos>> seals = TempleLayout.get().seals;
        if (TempleDoor.missing(level) || seals.isEmpty() || missing(level, data, 2).size() < seals.size()) {
            return;
        }
        seals.stream().map(s -> Vec3.atBottomCenterOf(middle(s).above())).min(java.util.Comparator.comparingDouble(watcher::distanceToSqr)).ifPresent(watcher::demonstrate);
    }

    private static void glow(ServerLevel level, TempleData data, String prefix, List<BlockPos> fires) {
        for (int i = 0; i < fires.size(); i++) {
            if (!data.has(prefix + i)) {
                Temple.particles(level, ParticleContent.TEMPLE_FLAME.get(), Vec3.atCenterOf(fires.get(i)).add(0, 0.8, 0), 14, 0.25, 0.03);
            }
        }
    }

    /** Braise du souffle ouverte a la main ; faux si ce n'en est pas une, ou si elle brule deja. */
    static boolean open(ServerLevel level, TempleData data, BlockPos pos) {
        final int breath = TempleLayout.get().breathFires.indexOf(pos);
        if (breath < 0 || data.has("braise_" + breath)) {
            return false;
        }
        if (OPENED.add(breath)) {
            Temple.sound(level, pos, SoundContent.PUZZLE_NOTE_1.get(), 0.9f, 0.7f);
        }
        return true;
    }

    /** Le flambeau touche un feu eteint ; faux s'il ne le prend pas. */
    static boolean light(ServerLevel level, TempleData data, BlockPos pos) {
        final TempleLayout plan = TempleLayout.get();
        final int cloud = plan.cloudFires.indexOf(pos), relay = plan.relays.indexOf(pos), breath = plan.breathFires.indexOf(pos);
        final String event = cloud >= 0 ? "nuage_" + cloud : relay >= 0 ? "relais_" + relay : breath >= 0 ? "braise_" + breath : null;
        if (event == null || !Temple.start(level, event, 0)) {
            return false;
        }
        OPENED.remove(breath);
        lit(level, data, pos, cloud >= 0 ? "nuage_" : relay >= 0 ? "relais_" : "braise_", cloud >= 0 ? plan.cloudFires.size() : relay >= 0 ? plan.relays.size() : plan.breathFires.size());
        return true;
    }

    private static void lit(ServerLevel level, TempleData data, BlockPos pos, String prefix, int count) {
        Temple.sound(level, pos, SoundContent.BRAZIER_LIGHT.get(), 1.3f, 1.1f);
        Temple.particles(level, ParticleContent.TEMPLE_FLAME.get(), Vec3.atCenterOf(pos).add(0, 0.7, 0), 20, 0.3, 0.04);
        if (all(data, prefix, count)) {
            // la vasque attend : une note, le vrai son de fin vient quand elle brule
            Temple.sound(level, pos, SoundContent.PUZZLE_NOTE_1.get(), 1.4f, 1.3f);
        }
    }

    /** Le grand masque crache : les braises ouvertes prennent feu. */
    static void breathed(ServerLevel level, TempleData data) {
        final List<BlockPos> fires = TempleLayout.get().breathFires;
        for (int i : List.copyOf(OPENED)) {
            if (Temple.start(level, "braise_" + i, 6)) {
                lit(level, data, fires.get(i), "braise_", fires.size());
            }
        }
        OPENED.clear();
    }

    /** Coup au sol d'un veilleur ({@code entity/StoneWatcher}). */
    public static void slam(ServerLevel level, Vec3 at) {
        if (!RiftWorld.isRift(level) || !TempleData.get(level).built) {
            return;
        }
        final TempleData data = TempleData.get(level);
        final List<List<BlockPos>> seals = TempleLayout.get().seals;
        for (int i = 0; i < seals.size(); i++) {
            final BlockPos middle = middle(seals.get(i));
            if (Math.abs(at.y - middle.getY()) < 3 && Math.hypot(at.x - middle.getX() - 0.5, at.z - middle.getZ() - 0.5) < SEAL && Temple.start(level, "sceau_" + i, 0)) {
                lit(level, data, middle, "sceau_", seals.size());
                if (sealed(level, data)) {
                    fr.luc.therift.dimension.rift.Cinematic.later(level, 14, () -> Temple.release("veilleurs_2"));
                }
            }
        }
    }

    private static BlockPos middle(List<BlockPos> ring) {
        final BlockPos a = ring.getFirst(), b = ring.getLast();
        return new BlockPos((a.getX() + b.getX()) / 2, a.getY(), Math.floorDiv(a.getZ() + b.getZ(), 2));
    }

    static void tick(ServerLevel level, TempleData data) {
        final TempleLayout plan = TempleLayout.get();
        final long now = level.getGameTime();
        if (now % 5 == 0) {
            for (int i : OPENED) {
                // ouverte : elle rougeoie en attendant le souffle
                Temple.particles(level, ParticleContent.TEMPLE_FLAME.get(), Vec3.atCenterOf(plan.breathFires.get(i)).add(0, 0.4, 0), 2, 0.2, 0.01);
            }
        }
        if (data.has(FLAME) || data.has("bowl_1")) {
            return;
        }
        if (all(data, "relais_", plan.relays.size())) {
            Temple.start(level, FLAME, 0);
            plan.relays.forEach(p -> Temple.particles(level, ParticleContent.TEMPLE_FLAME.get(), Vec3.atCenterOf(p).add(0, 0.8, 0), 20, 0.3, 0.05));
            return;
        }
        for (int i = 0; i < plan.relays.size(); i++) {
            final Long since = data.events.get("relais_" + i);
            if (since == null) {
                continue;
            }
            final long left = since + RELAY - now;
            if (left <= 0) {
                Temple.stop(level, "relais_" + i);
                Temple.sound(level, plan.relays.get(i), net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, 0.8f, 0.8f);
            } else if (left < RELAY_DIES && now % 8 == 0) {
                Temple.particles(level, ParticleTypes.LARGE_SMOKE, Vec3.atCenterOf(plan.relays.get(i)).add(0, 0.7, 0), 2, 0.15, 0.01);
            }
        }
    }
}

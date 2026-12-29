package fr.luc.therift.dimension.temple;

import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.content.TempleContent;
import java.util.HashMap;
import java.util.Map;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Portes ornees des salles (demande de Luc, 28 decembre 2026 : plus de grilles) : leurs braises s'allument, puis les deux vantaux coulissent dans
 * les murs. Celle de la descente montre les quatre vasques : une braise par vasque rallumee.
 */
final class TempleGates {
    private static final int LIGHTS = 24, STEP = 7;
    private static final int STILL = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Dernier etat pose de chaque porte. */
    private static final Map<String, Integer> SHOWN = new HashMap<>();

    private TempleGates() {
    }

    static void forget() {
        SHOWN.clear();
    }

    static void tick(ServerLevel level, TempleData data) {
        TempleLayout.get().gates.forEach((name, gate) -> {
            if (!gate.bridge() && settled(level, gate.first()) && settled(level, gate.middle())) {
                tick(level, data, name, gate);
            }
        });
    }

    private static boolean settled(ServerLevel level, BlockPos pos) {
        return RiftWorld.settled(level, pos.getX() >> 4, pos.getZ() >> 4);
    }

    private static void tick(ServerLevel level, TempleData data, String name, TempleLayout.Gate gate) {
        final long now = level.getGameTime();
        final Long since = data.events.get(name);
        final long age = since == null || now < since ? -1 : now - since;
        final int step = age < 0 ? 0 : age < LIGHTS ? 1 : 2 + (int) Math.min((age - LIGHTS) / STEP, gate.half() + 1);
        int bowls = 0;
        for (int i = 0; i < 4; i++) {
            bowls |= data.has("bowl_" + i) && now >= data.events.get("bowl_" + i) + 60 ? 1 << i : 0;
        }
        final int state = step * 16 + (name.equals("descente") ? bowls : 0);
        final Integer shown = SHOWN.put(name, state);
        if (shown != null && shown == state && now % 40 != 0) {
            return;
        }
        show(level, name, gate, step, bowls);
        if (shown != null && shown != state) {
            noise(level, gate, step, shown / 16);
        }
    }

    private static void show(ServerLevel level, String name, TempleLayout.Gate gate, int step, int bowls) {
        final int open = Math.max(0, step - 2);
        final BlockPos middle = gate.middle();
        for (BlockPos p : gate.cells().keySet()) {
            final int t = gate.along(p) - gate.along(middle), side = Integer.signum(t);
            // le vantail recule vers son mur ; le verrou part avec celui de l'est ou du sud
            final int from = t - side * open;
            final BlockPos source = open > 0 && t * side - open < (side > 0 ? 0 : 1) || open > 0 && t == 0 ? null : gate.at(p, from - t);
            BlockState want = source == null ? null : gate.cells().get(source);
            if (want == null) {
                want = Blocks.AIR.defaultBlockState();
            } else if (want.hasProperty(TempleContent.LIT)) {
                final int bowl = (from > 0 ? 2 : 0) + (source.getY() > middle.getY() ? 0 : 1);
                want = want.setValue(TempleContent.LIT, step > 0 || name.equals("descente") && (bowls >> bowl & 1) != 0);
            }
            final BlockState now = level.getBlockState(p);
            // les anciennes grilles des iles pas encore mises a jour s'ouvrent aussi
            if (now != want && (now.isAir() || gate.cells().containsValue(now) || now.hasProperty(TempleContent.LIT) || now.is(TempleLayout.oldGrate()))) {
                level.setBlock(p, want, STILL);
            }
        }
    }

    private static void noise(ServerLevel level, TempleLayout.Gate gate, int step, int before) {
        final BlockPos at = gate.middle();
        if (step < 2) {
            Temple.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.8f, 0.7f);
            Temple.particles(level, ParticleContent.TEMPLE_SPARK.get(), Vec3.atCenterOf(at), 10, 0.6, 0.02);
            return;
        }
        if (step < before) {
            return;
        }
        if (step == 2) {
            Temple.sound(level, at, SoundContent.DUNGEON_DOOR_OPEN.get(), 2.4f, 0.8f);
        }
        Temple.sound(level, at, SoundEvents.GRINDSTONE_USE, 1.3f, 0.5f);
        for (int side = -1; side <= 1; side += 2) {
            final BlockPos edge = gate.at(gate.first(), gate.along(at) + side * Math.min(step - 1, gate.half()) - gate.along(gate.first()));
            Temple.particles(level, ParticleContent.RIFT_DUST_PUFF.get(), Vec3.atBottomCenterOf(edge).add(0, 0.2, 0), 6, 0.3, 0.03);
        }
    }
}

package fr.luc.therift.dimension.temple;

import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.content.TempleContent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Grande porte de la bouche (demande de Luc, 27 decembre 2026) : ses braises s'allument, le verrou s'enfonce dans le sol, puis les deux vantaux
 * coulissent dans le mur. Ce qu'elle montre se deduit de l'heure ou elle s'est ouverte, comme le reste du decor.
 */
final class TempleDoor {
    static final String EVENT = "entree";
    /** Depuis l'ouverture : braises, verrou, vantaux (ticks). */
    private static final int BOLT = 26, BOLT_STEP = 2, STEP = 9, HALF = 5;
    private static final int STILL = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Dernier etat pose ; -1 : a revoir. */
    private static int shown = -1;
    private static Map<BlockPos, BlockState> closed;
    private static int middle, bottom, top;

    private TempleDoor() {
    }

    static void forget() {
        shown = -1;
    }

    /** Ile d'avant la grande porte, tant que {@code /rift temple build} n'est pas passe : les epreuves ajoutees avec elle n'y sont pas. */
    static boolean missing(ServerLevel level) {
        final BlockPos key = TempleLayout.get().keystone;
        return RiftWorld.here(level, key) && !level.getBlockState(key).is(TempleContent.keystone());
    }

    private static int slide() {
        return BOLT + (top - bottom + 1) * BOLT_STEP;
    }

    /** Ticks avant que le passage soit entierement libre. */
    static int length() {
        blocks();
        return slide() + HALF * STEP;
    }

    private static Map<BlockPos, BlockState> blocks() {
        if (closed == null) {
            final Map<BlockPos, BlockState> out = new HashMap<>(TempleLayout.get().door);
            middle = (int) Math.round(out.keySet().stream().mapToInt(BlockPos::getX).average().orElse(0));
            bottom = out.keySet().stream().mapToInt(BlockPos::getY).min().orElse(0);
            top = out.keySet().stream().mapToInt(BlockPos::getY).max().orElse(0);
            closed = out;
        }
        return closed;
    }

    static void tick(ServerLevel level, TempleData data) {
        final BlockPos key = TempleLayout.get().keystone;
        // ile pas encore mise a jour : sa bouche n'a pas de porte
        if (!RiftWorld.settled(level, key.getX() >> 4, key.getZ() >> 4) || !level.getBlockState(key).is(TempleContent.keystone())) {
            shown = -1;
            return;
        }
        final long now = level.getGameTime();
        if (!data.has(EVENT)) {
            if (now % 5 == 0) {
                final List<ServerPlayer> near = near(level);
                if (!near.isEmpty()) {
                    TempleScene.entrance(level, near, true);
                }
            }
        } else if (now % 10 == 0) {
            final List<ServerPlayer> late = near(level).stream().filter(p -> !fr.luc.therift.dimension.rift.Cinematic.seen(p, fr.luc.therift.dimension.rift.Cinematic.Id.ENTRANCE)
                    && !fr.luc.therift.dimension.rift.RiftVoice.frozen(p)).toList();
            if (!late.isEmpty()) {
                TempleScene.entrance(level, late, false);
            }
        }
        final Long since = data.events.get(EVENT);
        final int age = since == null || now < since ? -1 : (int) Math.min(now - since, length() + 1);
        final int step = age < 0 ? 0 : age < BOLT ? 1 + age / 3 : age < slide() ? 100 + (age - BOLT) / BOLT_STEP : 200 + (age - slide()) / STEP;
        if (step == shown && now % 40 != 0) {
            return;
        }
        if (age >= 0 && step != shown && shown >= 0) {
            noise(level, step);
        }
        shown = step;
        show(level, step);
    }

    /** Devant la porte, d'un cote ou de l'autre. */
    private static List<ServerPlayer> near(ServerLevel level) {
        blocks();
        final Vec3 at = new Vec3(middle + 0.5, bottom, TempleLayout.get().keystone.getZ());
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && Math.abs(p.getX() - at.x) < 8 && Math.abs(p.getY() - at.y) < 7
                && Math.abs(p.getZ() - at.z) < 7).toList();
    }

    private static void show(ServerLevel level, int step) {
        final Map<BlockPos, BlockState> all = blocks();
        final int sunk = step < 100 ? 0 : step < 200 ? step - 99 : 99, open = step < 200 ? 0 : step - 199;
        for (BlockPos p : all.keySet()) {
            final int t = Math.abs(p.getX() - middle), side = Integer.signum(p.getX() - middle);
            final BlockPos from = t == 0 ? p.above(sunk) : p.offset(-side * open, 0, 0);
            BlockState want = t > 0 && t - open < 1 ? null : all.get(from);
            if (want == null) {
                want = Blocks.AIR.defaultBlockState();
            } else if (want.hasProperty(TempleContent.LIT)) {
                // les braises s'allument du bas vers le haut
                want = want.setValue(TempleContent.LIT, step >= 100 || step > 0 && from.getY() - bottom < 2 * step);
            }
            final BlockState now = level.getBlockState(p);
            if (now != want && (now.isAir() || all.containsValue(now) || now.hasProperty(TempleContent.LIT))) {
                level.setBlock(p, want, STILL);
            }
        }
    }

    private static void noise(ServerLevel level, int step) {
        final BlockPos at = new BlockPos(middle, bottom + 3, TempleLayout.get().keystone.getZ() - 1);
        if (step < 100) {
            Temple.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.7f, 0.6f + step * 0.05f);
            return;
        }
        if (step == 100) {
            Temple.sound(level, at, SoundContent.DUNGEON_DOOR_OPEN.get(), 3f, 0.6f);
        }
        if (step < 200) {
            Temple.particles(level, ParticleContent.RIFT_DUST_PUFF.get(), new Vec3(middle + 0.5, bottom + 0.2, at.getZ() + 1.2), 2, 0.4, 0.03);
            return;
        }
        Temple.sound(level, at, SoundEvents.GRINDSTONE_USE, 2f, 0.5f);
        for (int side = -1; side <= 1; side += 2) {
            final double x = middle + 0.5 + side * (step - 199);
            level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), x, bottom + 0.3, at.getZ() + 1.1, 8, 0.4, 0.2, 0.3, 0.03);
            level.sendParticles(ParticleContent.TEMPLE_EMBER.get(), x, bottom + 8, at.getZ() + 0.5, 6, 0.1, 4, 0.1, 0.01);
        }
    }
}

package team.useless.therift.dimension.reef;

import team.useless.therift.dimension.content.SoundContent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Trap rooms (the team, 1 January 2027): the rooms with nothing in them close on whoever walks in, until the creatures that come out are dead. Nothing
 * of the fight is saved: a room is never found closed after a restart, and it opens again as soon as nobody alive is left inside.
 */
final class ReefTraps {
    /** Room, in local positions, and creatures of each wave. */
    record Trap(BlockPos min, BlockPos max, List<List<ResourceLocation>> waves) {
        boolean contains(Vec3 p, double edge) {
            return p.x > min.getX() + edge && p.x < max.getX() + 1 - edge && p.z > min.getZ() + edge && p.z < max.getZ() + 1 - edge
                    && p.y > min.getY() - 2 && p.y < max.getY() + 1;
        }
    }

    private static final String TAG = "therift_trap";
    /** Ticks between two looks; before a wave; without anyone inside before it opens; before the last ones shine; at most for a wave. */
    private static final int STEP = 5, BREATH = 30, EMPTY = 60, GLOW = 900, LONGEST = 4800;
    /** One more creature per wave for each player beyond the first, up to four players. */
    private static final int MOST = 4;

    private static final class Fight {
        final Set<UUID> foes = new HashSet<>();
        int wave, wait = BREATH, empty, since;
    }

    private static final Map<ReefSite, Map<Integer, Fight>> FIGHTS = new HashMap<>();

    private ReefTraps() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (event.loadedFromDisk() && event.getEntity().getTags().contains(TAG) && !isFighting(event.getEntity().getUUID())) {
                event.setCanceled(true); // server stopped during a fight
            }
        });
    }

    private static boolean isFighting(UUID foe) {
        return FIGHTS.values().stream().flatMap(m -> m.values().stream()).anyMatch(f -> f.foes.contains(foe));
    }

    static void clear() {
        FIGHTS.clear();
    }

    static boolean isShut(ReefSite site, int i) {
        return FIGHTS.getOrDefault(site, Map.of()).containsKey(i);
    }

    /** Dungeons where a room is closed, even without a player nearby. */
    static void sites(Set<ReefSite> into) {
        FIGHTS.forEach((site, all) -> {
            if (!all.isEmpty()) {
                into.add(site);
            }
        });
    }

    static String gate(int i) {
        return "trap" + i;
    }

    /** The dungeon is rebuilt: the fights stop. */
    static void stop(ServerLevel level, ReefSite site) {
        final Map<Integer, Fight> all = FIGHTS.remove(site);
        if (all != null) {
            all.values().forEach(f -> leave(level, f));
        }
    }

    private static void leave(ServerLevel level, Fight fight) {
        for (UUID id : fight.foes) {
            final Entity foe = level.getEntity(id);
            if (foe != null) {
                level.sendParticles(ParticleTypes.POOF, foe.getX(), foe.getY() + 0.5, foe.getZ(), 12, 0.3, 0.3, 0.3, 0.02);
                foe.discard();
            }
        }
        fight.foes.clear();
    }

    static void tick(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s) {
        if (level.getGameTime() % STEP != 0) {
            return;
        }
        for (int i = 0; i < plan.traps.size(); i++) {
            final Trap trap = plan.traps.get(i);
            final Fight fight = FIGHTS.getOrDefault(site, Map.of()).get(i);
            if (fight != null) {
                fight(level, site, plan, s, i, trap, fight);
            } else if ((s.traps >> i & 1) == 0 && !s.defeated && level.getDifficulty() != Difficulty.PEACEFUL) {
                spring(level, site, plan, i, trap);
            }
        }
    }

    private static List<ServerPlayer> inside(ServerLevel level, ReefSite site, Trap trap, double edge) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && trap.contains(site.local(p.position()), edge)).toList();
    }

    /** Someone is well inside, and nobody under the grates: they fall. */
    private static void spring(ServerLevel level, ReefSite site, ReefPlan plan, int i, Trap trap) {
        if (!inside(level, site, trap, 2.5).isEmpty() && canFall(level, site, plan, gate(i))) {
            FIGHTS.computeIfAbsent(site, k -> new HashMap<>()).put(i, new Fight());
            ReefWorks.gate(level, site, gate(i));
        }
    }

    /** Nobody stands under this grate. */
    static boolean canFall(ServerLevel level, ReefSite site, ReefPlan plan, String name) {
        if (ReefGates.moving(site, name)) {
            return false;
        }
        for (BlockPos p : plan.gate(name)) {
            final BlockPos pos = site.toWorld(p);
            if (!level.isLoaded(pos) || level.players().stream().anyMatch(o -> !o.isSpectator() && o.getBoundingBox().intersects(new AABB(pos).inflate(0.3)))) {
                return false;
            }
        }
        return true;
    }

    private static void fight(ServerLevel level, ReefSite site, ReefPlan plan, ReefData.State s, int i, Trap trap, Fight fight) {
        final List<ServerPlayer> inside = inside(level, site, trap, 0);
        fight.empty = inside.isEmpty() ? fight.empty + STEP : 0;
        if (fight.empty >= EMPTY || level.getDifficulty() == Difficulty.PEACEFUL || s.defeated) {
            end(level, site, i, fight); // dead, gone or disconnected: the room waits for the next visitor
            return;
        }
        if (fight.wait > 0) {
            if (!inside.isEmpty() && (fight.wait -= STEP) <= 0) {
                fight.since = 0;
                wave(level, site, trap, fight, trap.waves().get(fight.wave), inside);
            }
            return;
        }
        fight.since += STEP;
        fight.foes.removeIf(id -> {
            final Entity foe = level.getEntity(id);
            if (!(foe instanceof LivingEntity living) || !living.isAlive()) {
                return true;
            }
            if (!trap.contains(site.local(foe.position()), 0)) {
                // thrown through a wall or a grate: back into the room, otherwise it would stay closed
                final BlockPos back = spot(level, site, trap, List.of());
                if (back != null) {
                    foe.teleportTo(back.getX() + 0.5, back.getY(), back.getZ() + 0.5);
                }
            }
            if (fight.since == GLOW) {
                living.addEffect(new MobEffectInstance(MobEffects.GLOWING, LONGEST, 0, false, false));
            }
            return false;
        });
        if (!fight.foes.isEmpty() && fight.since < LONGEST) {
            return;
        }
        leave(level, fight);
        if (++fight.wave < trap.waves().size()) {
            fight.wait = BREATH;
            return;
        }
        s.traps |= 1 << i;
        ReefData.get(level).setDirty();
        ReefWorks.play(level, site.toWorld(new BlockPos((trap.min().getX() + trap.max().getX()) / 2, trap.min().getY(), (trap.min().getZ() + trap.max().getZ()) / 2)),
                SoundContent.PUZZLE_SOLVED.get(), 2f, 1f);
        end(level, site, i, fight);
    }

    private static void end(ServerLevel level, ReefSite site, int i, Fight fight) {
        leave(level, fight);
        FIGHTS.get(site).remove(i);
        ReefWorks.gate(level, site, gate(i));
    }

    private static void wave(ServerLevel level, ReefSite site, Trap trap, Fight fight, List<ResourceLocation> types, List<ServerPlayer> players) {
        final List<ResourceLocation> all = new ArrayList<>(types);
        for (int k = 1; k < Math.min(players.size(), MOST); k++) {
            all.add(types.get(k % types.size()));
        }
        for (ResourceLocation type : all) {
            final BlockPos pos = spot(level, site, trap, players);
            final Entity foe = pos == null ? null : ReefWorks.spawn(level, type, pos);
            if (foe == null) {
                continue;
            }
            foe.addTag(TAG);
            fight.foes.add(foe.getUUID());
            level.sendParticles(ParticleTypes.SPLASH, foe.getX(), foe.getY() + 0.3, foe.getZ(), 40, 0.5, 0.3, 0.5, 0.2);
            level.sendParticles(ParticleTypes.POOF, foe.getX(), foe.getY() + 0.3, foe.getZ(), 10, 0.4, 0.3, 0.4, 0.02);
            ReefWorks.play(level, pos, SoundContent.LAKE_DRAIN.get(), 1f, 1.5f);
        }
    }

    /** Dry floor of the room, away from the players if possible. */
    @Nullable
    private static BlockPos spot(ServerLevel level, ReefSite site, Trap trap, List<ServerPlayer> players) {
        BlockPos any = null;
        for (int k = 0; k < 80; k++) {
            final BlockPos pos = site.toWorld(new BlockPos(trap.min().getX() + 1 + level.random.nextInt(trap.max().getX() - trap.min().getX() - 1), trap.min().getY(),
                    trap.min().getZ() + 1 + level.random.nextInt(trap.max().getZ() - trap.min().getZ() - 1)));
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) || !level.noCollision(new AABB(pos).inflate(0.4, 0, 0.4))) {
                continue;
            }
            any = pos;
            if (players.stream().allMatch(p -> p.distanceToSqr(Vec3.atBottomCenterOf(pos)) > 25)) {
                return pos;
            }
        }
        return any;
    }
}

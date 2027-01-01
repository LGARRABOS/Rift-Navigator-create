package team.useless.therift.navigation.rift;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import team.useless.therift.navigation.RiftConfig;
import team.useless.therift.TheRift;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The rift is lethal: only living beings seated in a seat of the ship (Create seat or any mount living in the ship's
 * Sable plot) go through it alive. Exceptions: Creative and Spectator, the tag {@code therift:rift_immune}, the option
 * {@code rifts.lethalRift}; bosses ({@code c:bosses}) are pushed back.
 */
public final class RiftPassengers {

    /** Damage type "torn apart by the rift" (data/therift/damage_type/rift.json). */
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            TheRift.id("rift"));
    /** Entities that go through the rift unharmed. */
    public static final TagKey<EntityType<?>> IMMUNE = TagKey.create(Registries.ENTITY_TYPE,
            TheRift.id("rift_immune"));

    /** What happens to an entity going through a rift. */
    public enum Fate {
        /** Goes through unharmed (items, arrows, seated passengers, Creative...). */
        SAFE,
        /** Torn apart by the rift. */
        KILL,
        /** Pushed back (bosses). */
        REPEL
    }

    private RiftPassengers() {
    }

    /** Seated in a seat of the ship: its (lowest) mount lives in the plot of a Sable ship. */
    public static boolean isSeated(Entity entity) {
        return entity.isPassenger() && Sable.HELPER.isInPlotGrid(entity.getRootVehicle());
    }

    public static Fate fate(Entity entity) {
        if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
            return Fate.SAFE;
        }
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return Fate.SAFE;
        }
        if (isSeated(entity) || entity.getType().is(IMMUNE)) {
            return Fate.SAFE;
        }
        if (entity.getType().is(Tags.EntityTypes.BOSSES)) {
            return Fate.REPEL;
        }
        return RiftConfig.LETHAL_RIFT.get() ? Fate.KILL : Fate.SAFE;
    }

    /** Would this player die if the jump left now? (to warn them) Never with a tier 3 emitter. */
    public static boolean atRisk(Player player, int emitterTier, Collection<ServerSubLevel> group) {
        return emitterTier < 3 && fate(player) == Fate.KILL && isAboard(player, group);
    }

    /**
     * Is the entity aboard one of the ships of {@code group}? Seated in one of their seats, standing on their blocks,
     * or in the air above them (jump, ladder). Someone on the ground against the hull, or on a neighbouring ship that
     * is not leaving, is not aboard.
     */
    public static boolean isAboard(Entity entity, Collection<ServerSubLevel> group) {
        final Entity root = entity.getRootVehicle();
        SubLevel on = Sable.HELPER.isInPlotGrid(root) ? Sable.HELPER.getContaining(root) : Sable.HELPER.getTrackingSubLevel(root);
        if (on == null) {
            on = shipUnder(root, group);
        }
        if (on == null) {
            return false;
        }
        for (ServerSubLevel member : group) {
            if (member.getUniqueId().equals(on.getUniqueId())) {
                return Sable.HELPER.isInPlotGrid(root) || near(root, member);
            }
        }
        return false;
    }

    /** Ship of the group that carries an entity Sable attaches to nothing: ladder, jump, narrow edge. */
    @Nullable
    private static SubLevel shipUnder(Entity entity, Collection<ServerSubLevel> group) {
        final List<ServerSubLevel> close = group.stream().filter(s -> near(entity, s)).toList();
        if (close.isEmpty()) {
            return null;
        }
        final Vec3 feet = entity.position().add(0, 0.1, 0);
        for (ServerSubLevel ship : close) {
            if (inBlock(ship, feet)) {
                return ship;
            }
        }
        // First block under the body, of the world or of a ship: that is what carries it.
        final double bottom = close.stream().mapToDouble(s -> s.boundingBox().minY()).min().getAsDouble() - 1.0;
        final double half = entity.getBbWidth() / 2;
        final double[][] points = {{0, 0}, {-half, -half}, {-half, half}, {half, -half}, {half, half}};
        for (double[] point : points) {
            final Vec3 from = feet.add(point[0], 0, point[1]);
            final BlockHitResult below = entity.level().clip(new ClipContext(from, new Vec3(from.x, Math.min(bottom, from.y - 0.5), from.z),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, entity));
            if (below.getType() != HitResult.Type.MISS) {
                return Sable.HELPER.getContaining(entity.level(), Vec3.atCenterOf(below.getBlockPos()));
            }
        }
        // Nothing underneath: clinging to the side of the hull.
        for (ServerSubLevel ship : close) {
            for (double[] point : points) {
                if (point[0] != 0 && (inBlock(ship, feet.add(point[0] * 2, -0.3, point[1] * 2)) || inBlock(ship, feet.add(point[0] * 2, 0.9, point[1] * 2)))) {
                    return ship;
                }
            }
        }
        return null;
    }

    private static boolean inBlock(ServerSubLevel ship, Vec3 point) {
        final BlockPos pos = BlockPos.containing(ship.logicalPose().transformPositionInverse(point));
        return ship.getLevel().isLoaded(pos) && !ship.getLevel().getBlockState(pos).isAir();
    }

    private static boolean near(Entity entity, ServerSubLevel ship) {
        return ship.boundingBox().toMojang().inflate(2.0).intersects(entity.getBoundingBox());
    }

    /** Living beings standing aboard the departing ships (docked daughter ships included): the rift tears them apart. */
    public static List<LivingEntity> victims(ServerLevel level, Collection<ServerSubLevel> group) {
        final Set<LivingEntity> victims = new LinkedHashSet<>();
        for (ServerSubLevel member : group) {
            for (Entity e : level.getEntities((Entity) null, member.boundingBox().toMojang().inflate(2.0),
                    e -> e instanceof LivingEntity && !Sable.HELPER.isInPlotGrid(e))) {
                if (fate(e) == Fate.KILL && isAboard(e, group)) {
                    victims.add((LivingEntity) e);
                }
            }
        }
        return new ArrayList<>(victims);
    }

    /**
     * Tears an entity apart. If {@code at} is given, it is first placed there (entry point of the rift): its body and
     * its items fall there, outside the ship, and so do not travel with it.
     */
    public static void kill(ServerLevel level, LivingEntity victim, Vec3 at) {
        if (at != null) {
            victim.stopRiding();
            victim.ejectPassengers();
            victim.teleportTo(level, at.x, at.y, at.z, Set.of(), victim.getYRot(), victim.getXRot());
            victim.setDeltaMovement(Vec3.ZERO);
        }
        final DamageSource source = new DamageSource(
                level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE));
        victim.hurt(source, Float.MAX_VALUE);
        if (victim instanceof net.minecraft.server.level.ServerPlayer player && player.isDeadOrDying()) {
            team.useless.therift.dimension.progress.Milestones.award(player, "navigation/standing");
        }
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), team.useless.therift.navigation.content.RiftSounds.RIFT_TEAR.get(),
                SoundSource.HOSTILE, 1.5f, 1.0f);
        TheRift.LOGGER.info("{} dechire par la faille (vivant : {})", victim.getName().getString(),
                victim.isAlive());
    }

    /** Pushes back an entity (boss) going through the rift along {@code normal}. */
    public static void repel(Entity entity, Vec3 normal, double side) {
        entity.setDeltaMovement(normal.scale(-Math.signum(side == 0 ? 1 : side) * 1.5).add(0, 0.4, 0));
        entity.hurtMarked = true;
    }
}

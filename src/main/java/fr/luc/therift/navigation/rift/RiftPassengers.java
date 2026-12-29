package fr.luc.therift.navigation.rift;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import fr.luc.therift.navigation.RiftConfig;
import fr.luc.therift.TheRift;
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
 * La faille est mortelle : seuls les etres vivants assis dans un siege du vaisseau (siege Create ou toute monture
 * qui vit dans le plot Sable du vaisseau) la traversent vivants. Exceptions : Creatif et Spectateur, le tag
 * {@code therift:rift_immune}, l'option {@code rifts.lethalRift} ; les boss ({@code c:bosses}) sont repousses.
 */
public final class RiftPassengers {

    /** Type de degats « dechire par la faille » (data/therift/damage_type/rift.json). */
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            TheRift.id("rift"));
    /** Entites qui traversent la faille sans dommage. */
    public static final TagKey<EntityType<?>> IMMUNE = TagKey.create(Registries.ENTITY_TYPE,
            TheRift.id("rift_immune"));

    /** Ce qui arrive a une entite qui traverse une faille. */
    public enum Fate {
        /** Passe intacte (objets, fleches, passagers assis, Creatif...). */
        SAFE,
        /** Dechiree par la faille. */
        KILL,
        /** Repoussee (boss). */
        REPEL
    }

    private RiftPassengers() {
    }

    /** Assise dans un siege du vaisseau : sa monture (la plus basse) vit dans le plot d'un vaisseau Sable. */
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

    /** Ce joueur mourrait-il si le saut partait maintenant ? (pour l'avertir) Jamais avec un emetteur tier 3. */
    public static boolean atRisk(Player player, int emitterTier, Collection<ServerSubLevel> group) {
        return emitterTier < 3 && fate(player) == Fate.KILL && isAboard(player, group);
    }

    /**
     * L'entite est-elle a bord d'un des vaisseaux de {@code group} ? Assise dans un de leurs sieges, debout sur leurs
     * blocs, ou en l'air au-dessus d'eux (saut, echelle). Quelqu'un au sol contre la coque, ou sur un vaisseau voisin
     * qui ne part pas, n'est pas a bord.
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

    /** Vaisseau du groupe qui porte une entite que Sable ne rattache a rien : echelle, saut, bord etroit. */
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
        // Premier bloc sous le corps, du monde ou d'un vaisseau : c'est lui qui le porte.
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
        // Rien dessous : accroche au flanc de la coque.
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

    /** Etres vivants debout a bord des vaisseaux qui partent (vaisseaux fille amarres compris) : la faille les dechire. */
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
     * Dechire une entite. Si {@code at} est donne, elle y est d'abord placee (point d'entree de la faille) : son corps
     * et ses objets tombent la, hors du vaisseau, et ne voyagent donc pas avec lui.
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
            fr.luc.therift.dimension.progress.Milestones.award(player, "navigation/standing");
        }
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), fr.luc.therift.navigation.content.RiftSounds.RIFT_TEAR.get(),
                SoundSource.HOSTILE, 1.5f, 1.0f);
        TheRift.LOGGER.info("{} dechire par la faille (vivant : {})", victim.getName().getString(),
                victim.isAlive());
    }

    /** Repousse une entite (boss) qui traverse la faille selon {@code normal}. */
    public static void repel(Entity entity, Vec3 normal, double side) {
        entity.setDeltaMovement(normal.scale(-Math.signum(side == 0 ? 1 : side) * 1.5).add(0, 0.4, 0));
        entity.hurtMarked = true;
    }
}

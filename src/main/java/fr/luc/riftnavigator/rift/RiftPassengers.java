package fr.luc.riftnavigator.rift;

import dev.ryanhcode.sable.Sable;
import fr.luc.riftnavigator.RiftConfig;
import fr.luc.riftnavigator.RiftNavigator;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * La faille est mortelle : seuls les etres vivants assis dans un siege du vaisseau (siege Create ou toute monture
 * qui vit dans le plot Sable du vaisseau) la traversent vivants. Exceptions : Creatif et Spectateur, le tag
 * {@code riftnavigator:rift_immune}, l'option {@code rifts.lethalRift} ; les boss ({@code c:bosses}) sont repousses.
 */
public final class RiftPassengers {

    /** Type de degats « dechire par la faille » (data/riftnavigator/damage_type/rift.json). */
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            RiftNavigator.id("rift"));
    /** Entites qui traversent la faille sans dommage. */
    public static final TagKey<EntityType<?>> IMMUNE = TagKey.create(Registries.ENTITY_TYPE,
            RiftNavigator.id("rift_immune"));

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
    public static boolean atRisk(Player player, int emitterTier) {
        return emitterTier < 3 && fate(player) == Fate.KILL;
    }

    /** Etres vivants a bord (debout sur le pont ou autour), hors plot, qui seraient dechires par la faille. */
    public static List<LivingEntity> victims(ServerLevel level, AABB shipBox) {
        final List<LivingEntity> victims = new ArrayList<>();
        for (Entity e : level.getEntities((Entity) null, shipBox.inflate(2.0),
                e -> e instanceof LivingEntity && !(e instanceof RiftEntity) && !Sable.HELPER.isInPlotGrid(e))) {
            if (fate(e) == Fate.KILL) {
                victims.add((LivingEntity) e);
            }
        }
        return victims;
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
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.HOSTILE, 1.5f, 0.5f);
        RiftNavigator.LOGGER.info("{} dechire par la faille (vivant : {})", victim.getName().getString(),
                victim.isAlive());
    }

    /** Repousse une entite (boss) qui traverse la faille selon {@code normal}. */
    public static void repel(Entity entity, Vec3 normal, double side) {
        entity.setDeltaMovement(normal.scale(-Math.signum(side == 0 ? 1 : side) * 1.5).add(0, 0.4, 0));
        entity.hurtMarked = true;
    }
}

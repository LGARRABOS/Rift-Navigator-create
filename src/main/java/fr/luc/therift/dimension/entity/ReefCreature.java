package fr.luc.therift.dimension.entity;

import fr.luc.therift.dimension.content.TerrainContent;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.Fluid;

/** Creature des recifs dont le geste en cours est decide au serveur et joue par le client (client/ReefClient). */
public interface ReefCreature {
    /** Geste en cours ; 0 : rien de particulier. */
    int action();

    /** Tick de l'entite ({@code tickCount}) ou ce geste a commence. */
    int actionStart();

    /** L'eau de faille a son propre type de fluide : NeoForge ne la compte pas comme de l'eau pour les entites. */
    static boolean wet(Entity entity) {
        return entity.isInFluidType(TerrainContent.RIFT_WATER_TYPE.get());
    }

    static boolean eyesWet(Entity entity, TagKey<Fluid> tag) {
        return tag == FluidTags.WATER && entity.isEyeInFluidType(TerrainContent.RIFT_WATER_TYPE.get());
    }
}

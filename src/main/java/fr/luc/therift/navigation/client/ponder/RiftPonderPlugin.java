package fr.luc.therift.navigation.client.ponder;

import fr.luc.therift.dimension.content.EnergyContent;
import fr.luc.therift.dimension.content.CrystalContent;

import fr.luc.therift.TheRift;
import fr.luc.therift.navigation.content.RiftContent;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Scenes Ponder du mod (touche W au survol d'un objet, comme pour Create). Les structures viennent de
 * assets/therift/ponder/*.nbt, generees par tools/make_ponder.js (node) ; les textes sont dans les fichiers de
 * langue (cles therift.ponder.*), le texte anglais du code ne sert que de reference.
 */
public final class RiftPonderPlugin implements PonderPlugin {

    public static final ResourceLocation TAG = TheRift.id("rift_navigation");

    @Override
    public String getModId() {
        return TheRift.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        final PonderSceneRegistrationHelper<DeferredHolder<?, ?>> h = helper.withKeyFunction(DeferredHolder::getId);
        h.forComponents(RiftContent.GENERATOR, RiftContent.CONSOLE, RiftContent.EMITTER,
                        RiftContent.EMITTER_T2, RiftContent.EMITTER_T3)
                .addStoryBoard("rift_generator", RiftPonderScenes::generator, TAG);
        h.forComponents(RiftContent.ANCHOR_T1, RiftContent.ANCHOR_T2, RiftContent.ANCHOR_KEY)
                .addStoryBoard("dimensional_anchor", RiftPonderScenes::anchor, TAG);
        h.forComponents(RiftContent.CELL_CHARGER, EnergyContent.RIFT_CELL, EnergyContent.RIFT_CELL_REINFORCED,
                        CrystalContent.RIFT_DUST)
                .addStoryBoard("cell_charger", RiftPonderScenes::charger, TAG);
        h.forComponents(RiftContent.FLYWHEEL_BEARING, RiftContent.FLYWHEEL_MASS)
                .addStoryBoard("flywheel_bearing", RiftPonderScenes::flywheel, TAG);
        h.forComponents(RiftContent.CONNECTOR_ANCHOR, RiftContent.RIFT_CONNECTOR)
                .addStoryBoard("connector_anchor", RiftPonderScenes::connector, TAG);
        h.forComponents(RiftContent.MOTHERSHIP_ANCHOR)
                .addStoryBoard("mothership_anchor", RiftPonderScenes::mothership, TAG);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(TAG)
                .addToIndex()
                .item(RiftContent.GENERATOR.get(), true, false)
                .title("Rift Navigation")
                .description("Blocks and items used to jump airships through rifts")
                .register();
        final PonderTagRegistrationHelper<DeferredHolder<?, ?>> h = helper.withKeyFunction(DeferredHolder::getId);
        h.addToTag(TAG)
                .add(RiftContent.GENERATOR)
                .add(RiftContent.CONSOLE)
                .add(RiftContent.EMITTER)
                .add(RiftContent.ANCHOR_T1)
                .add(RiftContent.ANCHOR_T2)
                .add(RiftContent.MOTHERSHIP_ANCHOR)
                .add(RiftContent.CONNECTOR_ANCHOR)
                .add(RiftContent.RIFT_CONNECTOR)
                .add(RiftContent.CELL_CHARGER)
                .add(RiftContent.FLYWHEEL_BEARING);
    }
}

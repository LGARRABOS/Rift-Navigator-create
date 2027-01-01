package fr.luc.therift.dimension;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.command.DimensionCommands;
import fr.luc.therift.dimension.content.AlloyContent;
import fr.luc.therift.dimension.content.BiomeContent;
import fr.luc.therift.dimension.content.CrystalContent;
import fr.luc.therift.dimension.content.DecoContent;
import fr.luc.therift.dimension.content.DungeonContent;
import fr.luc.therift.dimension.content.EnergyContent;
import fr.luc.therift.dimension.content.FloraContent;
import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.content.MachineContent;
import fr.luc.therift.dimension.content.MechanicsContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.content.TerrainContent;
import fr.luc.therift.dimension.content.TravelContent;
import fr.luc.therift.dimension.content.WoodContent;
import fr.luc.therift.dimension.entity.RiftCreatures;
import fr.luc.therift.dimension.network.DimensionNetwork;
import fr.luc.therift.dimension.rift.RiftTravel;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Partie « dimension » de The Rift : terrain, bois, cristaux et minerais, flore, deco, blocs a mecanique, ile de crash,
 * dimension {@code therift:rift} ({@link RiftWorld}).
 * <p>
 * Regle de separation (demande de Luc du 20 decembre 2026 : une version de The Rift sans Create: Aeronautics sera
 * publiee plus tard) : rien dans {@code fr.luc.therift.dimension} n'importe {@code fr.luc.therift.navigation}, Create,
 * Sable, Simulated ou Aeronautics. La navigation peut utiliser la dimension, jamais l'inverse.
 */
public final class RiftDimension {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TheRift.MOD_ID);

    /** Onglet creatif de la dimension ; chaque registre de contenu y ajoute ses objets. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("dimension",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.therift.dimension"))
                    .icon(() -> new ItemStack(TerrainContent.RIFT_GRASS_BLOCK.get()))
                    .build());

    private RiftDimension() {
    }

    public static void register(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, DimensionConfig.SPEC, DimensionConfig.FILE);
        container.registerConfig(ModConfig.Type.CLIENT, MenuConfig.SPEC, MenuConfig.FILE);
        modBus.addListener(DimensionNetwork::register);
        RiftTravel.register(modBus);
        fr.luc.therift.dimension.progress.Milestones.register(modBus);
        TABS.register(modBus);
        DecoContent.register(modBus);
        TerrainContent.register(modBus);
        WoodContent.register(modBus);
        CrystalContent.register(modBus);
        FloraContent.register(modBus);
        MechanicsContent.register(modBus);
        DungeonContent.register(modBus);
        fr.luc.therift.dimension.content.ReefDungeonContent.register(modBus);
        fr.luc.therift.dimension.content.AbyssDungeonContent.register(modBus);
        fr.luc.therift.dimension.content.CrystalDungeonContent.register(modBus);
        fr.luc.therift.dimension.content.WorkshopContent.register(modBus);
        ItemContent.register(modBus);
        fr.luc.therift.dimension.content.GearEffects.register();
        fr.luc.therift.dimension.travel.RiftGlider.register();
        if (net.neoforged.fml.ModList.get().isLoaded("curios")) {
            fr.luc.therift.dimension.compat.DimensionCurios.register(modBus);
        }
        AlloyContent.register(modBus);
        EnergyContent.register(modBus);
        TravelContent.register(modBus);
        MachineContent.register(modBus);
        BiomeContent.register(modBus);
        fr.luc.therift.dimension.content.ReefContent.register(modBus);
        fr.luc.therift.dimension.content.VillageContent.register(modBus);
        fr.luc.therift.dimension.content.RiggingContent.register(modBus);
        fr.luc.therift.dimension.content.CastawayContent.register(modBus);
        fr.luc.therift.dimension.content.TempleContent.register(modBus);
        fr.luc.therift.dimension.content.WakingStoneContent.register(modBus);
        fr.luc.therift.dimension.content.InvasionContent.register(modBus);
        fr.luc.therift.dimension.content.QuarterContent.register(modBus);
        fr.luc.therift.dimension.town.TownContent.register(modBus);
        RiftCreatures.register(modBus);
        fr.luc.therift.dimension.entity.ReefCreatures.register(modBus);
        fr.luc.therift.dimension.loot.RiftFishing.register(modBus);
        SoundContent.register(modBus);
        fr.luc.therift.dimension.content.ParticleContent.register(modBus);
        RiftWorld.register(modBus);
        fr.luc.therift.dimension.world.RiftWeather.register();
        fr.luc.therift.dimension.dungeon.DungeonRules.register();
        fr.luc.therift.dimension.temple.Temple.register();
        NeoForge.EVENT_BUS.addListener(DimensionCommands::register);
        // graine du monde pour les iles geantes et leur relief, notee avant la creation des mondes
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerAboutToStartEvent event) ->
                fr.luc.therift.dimension.world.RiftOpening.prepare(event.getServer()));
    }
}

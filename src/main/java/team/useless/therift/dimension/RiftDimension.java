package team.useless.therift.dimension;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.command.DimensionCommands;
import team.useless.therift.dimension.content.AlloyContent;
import team.useless.therift.dimension.content.BiomeContent;
import team.useless.therift.dimension.content.CrystalContent;
import team.useless.therift.dimension.content.DecoContent;
import team.useless.therift.dimension.content.DungeonContent;
import team.useless.therift.dimension.content.EnergyContent;
import team.useless.therift.dimension.content.FloraContent;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.content.MachineContent;
import team.useless.therift.dimension.content.MechanicsContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.content.TerrainContent;
import team.useless.therift.dimension.content.TravelContent;
import team.useless.therift.dimension.content.WoodContent;
import team.useless.therift.dimension.entity.RiftCreatures;
import team.useless.therift.dimension.network.DimensionNetwork;
import team.useless.therift.dimension.rift.RiftTravel;
import team.useless.therift.dimension.world.RiftWorld;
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
 * "Dimension" part of The Rift: terrain, woods, crystals and ores, flora, decoration, mechanic blocks, crash island,
 * dimension {@code therift:rift} ({@link RiftWorld}).
 * <p> Separation rule (asked by the team on 20 December 2026: a version of The Rift without Create: Aeronautics will be
 * published later): nothing in {@code team.useless.therift.dimension} imports {@code team.useless.therift.navigation}, Create,
 * Sable, Simulated or Aeronautics. The navigation may use the dimension, never the other way round.
 */
public final class RiftDimension {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TheRift.MOD_ID);

    /** Creative tab of the dimension; each content registry adds its items to it. */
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
        team.useless.therift.dimension.progress.Milestones.register(modBus);
        TABS.register(modBus);
        DecoContent.register(modBus);
        TerrainContent.register(modBus);
        WoodContent.register(modBus);
        CrystalContent.register(modBus);
        FloraContent.register(modBus);
        MechanicsContent.register(modBus);
        DungeonContent.register(modBus);
        team.useless.therift.dimension.content.ReefDungeonContent.register(modBus);
        team.useless.therift.dimension.content.AbyssDungeonContent.register(modBus);
        team.useless.therift.dimension.content.CrystalDungeonContent.register(modBus);
        team.useless.therift.dimension.content.WorkshopContent.register(modBus);
        ItemContent.register(modBus);
        team.useless.therift.dimension.content.GearEffects.register();
        team.useless.therift.dimension.travel.RiftGlider.register();
        if (net.neoforged.fml.ModList.get().isLoaded("curios")) {
            team.useless.therift.dimension.compat.DimensionCurios.register(modBus);
        }
        AlloyContent.register(modBus);
        EnergyContent.register(modBus);
        TravelContent.register(modBus);
        MachineContent.register(modBus);
        BiomeContent.register(modBus);
        team.useless.therift.dimension.content.ReefContent.register(modBus);
        team.useless.therift.dimension.content.VillageContent.register(modBus);
        team.useless.therift.dimension.content.RiggingContent.register(modBus);
        team.useless.therift.dimension.content.BenchContent.register(modBus);
        team.useless.therift.dimension.content.CastawayContent.register(modBus);
        team.useless.therift.dimension.content.TempleContent.register(modBus);
        team.useless.therift.dimension.content.WakingStoneContent.register(modBus);
        team.useless.therift.dimension.content.InvasionContent.register(modBus);
        team.useless.therift.dimension.content.QuarterContent.register(modBus);
        team.useless.therift.dimension.town.TownContent.register(modBus);
        RiftCreatures.register(modBus);
        team.useless.therift.dimension.entity.ReefCreatures.register(modBus);
        team.useless.therift.dimension.loot.RiftFishing.register(modBus);
        SoundContent.register(modBus);
        team.useless.therift.dimension.content.ParticleContent.register(modBus);
        RiftWorld.register(modBus);
        team.useless.therift.dimension.world.RiftWeather.register();
        team.useless.therift.dimension.dungeon.DungeonRules.register();
        team.useless.therift.dimension.world.IslandRules.register();
        team.useless.therift.dimension.temple.Temple.register();
        NeoForge.EVENT_BUS.addListener(DimensionCommands::register);
        // world seed for the giant islands and their relief, noted before the worlds are created
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerAboutToStartEvent event) ->
                team.useless.therift.dimension.world.RiftOpening.prepare(event.getServer()));
    }
}

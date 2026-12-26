package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import java.util.List;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Toile de l'enveloppe du dirigeable qui abrite le village abandonne (26 decembre 2026), claire ou usee. Blocs pleins,
 * variantes tirees au hasard par le blockstate. Ressources generees par {@code tools/make_village.py}.
 */
public final class VillageContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);

    public static final DeferredBlock<Block> AIRSHIP_CANVAS = BLOCKS.registerSimpleBlock("airship_canvas", canvas(MapColor.SAND));
    public static final DeferredBlock<Block> WORN_AIRSHIP_CANVAS =
            BLOCKS.registerSimpleBlock("worn_airship_canvas", canvas(MapColor.TERRACOTTA_WHITE));
    private static final List<DeferredItem<BlockItem>> TAB_ORDER = List.of(
            ITEMS.registerSimpleBlockItem(AIRSHIP_CANVAS), ITEMS.registerSimpleBlockItem(WORN_AIRSHIP_CANVAS));

    private VillageContent() {
    }

    private static BlockBehaviour.Properties canvas(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.8f).sound(SoundType.WOOL).ignitedByLava();
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(VillageContent::fillTab);
        modBus.addListener(VillageContent::commonSetup);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(event::accept);
        }
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // comme la laine
            final FireBlock fire = (FireBlock) Blocks.FIRE;
            fire.setFlammable(AIRSHIP_CANVAS.get(), 30, 60);
            fire.setFlammable(WORN_AIRSHIP_CANVAS.get(), 30, 60);
        });
    }
}

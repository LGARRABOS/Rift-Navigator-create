package team.useless.therift.dimension.content;

import team.useless.therift.TheRift;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Rift energy: core, cells and their charge. In the dimension because the rift battery uses them (it does not import
 * the navigation); shown in the navigation tab, with the generator and the charger.
 */
public final class EnergyContent {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, TheRift.MOD_ID);

    /** Charge of an energy cell, in charge units (CU). Absent: empty cell. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CELL_CHARGE =
            COMPONENTS.registerComponentType("cell_charge", b -> b
                    .persistent(ExtraCodecs.NON_NEGATIVE_INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredItem<RiftCellItem> RIFT_CELL = ITEMS.registerItem("rift_cell",
            p -> new RiftCellItem(RiftCellItem.CAPACITY, p), new Item.Properties().stacksTo(16));
    public static final DeferredItem<RiftCellItem> RIFT_CELL_REINFORCED = ITEMS.registerItem("rift_cell_reinforced",
            p -> new RiftCellItem(RiftCellItem.REINFORCED_CAPACITY, p), new Item.Properties().stacksTo(16));
    /** Rift core: ingredient of the cells and of every machine. */
    public static final DeferredItem<Item> RIFT_CORE = ITEMS.registerSimpleItem("rift_core");

    private EnergyContent() {
    }

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
        ITEMS.register(modBus);
    }
}

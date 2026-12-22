package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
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
 * Energie de faille : noyau, cellules et leur charge. Dans la dimension car la batterie de faille s'en sert
 * (elle n'importe pas la navigation) ; montres dans l'onglet de la navigation, avec le generateur et le chargeur.
 */
public final class EnergyContent {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, TheRift.MOD_ID);

    /** Charge d'une cellule d'energie, en unites de charge (UC). Absent : cellule vide. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CELL_CHARGE =
            COMPONENTS.registerComponentType("cell_charge", b -> b
                    .persistent(ExtraCodecs.NON_NEGATIVE_INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredItem<RiftCellItem> RIFT_CELL = ITEMS.registerItem("rift_cell",
            p -> new RiftCellItem(RiftCellItem.CAPACITY, p), new Item.Properties().stacksTo(16));
    public static final DeferredItem<RiftCellItem> RIFT_CELL_REINFORCED = ITEMS.registerItem("rift_cell_reinforced",
            p -> new RiftCellItem(RiftCellItem.REINFORCED_CAPACITY, p), new Item.Properties().stacksTo(16));
    /** Noyau de faille : ingredient des cellules et de toutes les machines. */
    public static final DeferredItem<Item> RIFT_CORE = ITEMS.registerSimpleItem("rift_core");

    private EnergyContent() {
    }

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
        ITEMS.register(modBus);
    }
}

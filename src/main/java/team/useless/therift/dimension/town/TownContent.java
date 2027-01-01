package team.useless.therift.dimension.town;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.RiftDimension;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Residents of the town and management table. Resources and texts: {@code tools/make_town.py}. */
public final class TownContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, TheRift.MOD_ID);

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheRift.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Resident>> RESIDENT = TYPES.register("resident", () -> EntityType.Builder.of(Resident::new, MobCategory.MISC)
            .sized(0.6f, 1.85f).eyeHeight(1.6f).noSave().noSummon().fireImmune().clientTrackingRange(8).build("resident"));
    /** Unbreakable: the whole town is managed here. */
    public static final DeferredBlock<TownDesk> DESK = BLOCKS.registerBlock("town_desk", TownDesk::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(-1, 3_600_000).sound(SoundType.WOOD).lightLevel(state -> 9).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
    /** The other cells of the council table: no item or recipe. */
    public static final DeferredBlock<TownTable> TABLE = BLOCKS.registerBlock("town_table", TownTable::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(-1, 3_600_000).sound(SoundType.WOOD).lightLevel(state -> 5).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
    /** What piles up in the warehouse: placed and removed by the game, a click opens the reserve. No item or loot. */
    public static final DeferredBlock<StockBlock> STOCK = BLOCKS.registerBlock("town_stock", StockBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(-1, 3_600_000).sound(SoundType.WOOD).noLootTable().pushReaction(PushReaction.BLOCK));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TownDeskEntity>> DESK_ENTITY = ENTITIES.register("town_desk", () -> BlockEntityType.Builder.of(TownDeskEntity::new, DESK.get()).build(null));
    private static final DeferredItem<BlockItem> DESK_ITEM = ITEMS.registerSimpleBlockItem(DESK);

    private TownContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TYPES.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(RESIDENT.get(), Resident.attributes().build()));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
                event.accept(DESK_ITEM);
            }
        });
        Town.register();
    }
}

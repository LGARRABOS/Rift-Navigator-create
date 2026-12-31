package fr.luc.therift.dimension.town;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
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

/** Habitants de la ville et table de gestion. Ressources et textes : {@code tools/make_town.py}. */
public final class TownContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, TheRift.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Resident>> RESIDENT = TYPES.register("resident", () -> EntityType.Builder.of(Resident::new, MobCategory.MISC)
            .sized(0.6f, 1.85f).eyeHeight(1.6f).noSave().noSummon().fireImmune().clientTrackingRange(8).build("resident"));
    /** Incassable : toute la ville se gere ici. */
    public static final DeferredBlock<TownDesk> DESK = BLOCKS.registerBlock("town_desk", TownDesk::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(-1, 3_600_000).sound(SoundType.WOOD).lightLevel(state -> 9).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
    private static final DeferredItem<BlockItem> DESK_ITEM = ITEMS.registerSimpleBlockItem(DESK);

    private TownContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TYPES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(RESIDENT.get(), Resident.attributes().build()));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
                event.accept(DESK_ITEM);
            }
        });
        Town.register();
    }
}

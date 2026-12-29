package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import fr.luc.therift.dimension.invasion.BulbBlock;
import fr.luc.therift.dimension.invasion.GraftBlock;
import fr.luc.therift.dimension.invasion.Invasion;
import fr.luc.therift.dimension.invasion.InvasionRift;
import fr.luc.therift.dimension.village.Quarter;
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
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Invasions du village (demande de Luc, 29 decembre 2026) : la greffe et la faille des envahisseurs. Regles dans {@link Invasion}. */
public final class InvasionContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, TheRift.MOD_ID);

    public static final DeferredBlock<GraftBlock> GRAFT = BLOCKS.registerBlock("invasion_graft", GraftBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(-1, 3_600_000).sound(SoundType.FUNGUS)
                    .lightLevel(state -> 9).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
    /** Portee sur le dos par un envahisseur. */
    public static final DeferredItem<BlockItem> GRAFT_ITEM = ITEMS.registerSimpleBlockItem(GRAFT);

    /** Pointe lumineuse des pousses d'un quartier pris ; ne donne rien. */
    public static final DeferredBlock<BulbBlock> BULB = BLOCKS.registerBlock("invasion_bulb", BulbBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.4f).sound(SoundType.SHROOMLIGHT)
                    .lightLevel(state -> 13).noLootTable());

    public static final DeferredHolder<EntityType<?>, EntityType<InvasionRift>> RIFT = ENTITIES.register("invasion_rift",
            () -> EntityType.Builder.<InvasionRift>of(InvasionRift::new, MobCategory.MISC).sized(0.5f, 0.5f)
                    .clientTrackingRange(12).updateInterval(20).noSave().fireImmune().build("invasion_rift"));

    private InvasionContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
                event.accept(GRAFT_ITEM);
            }
        });
        Quarter.register();
        Invasion.register();
    }
}

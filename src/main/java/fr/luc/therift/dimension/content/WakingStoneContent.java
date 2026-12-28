package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import fr.luc.therift.dimension.respawn.WakingStoneBlock;
import fr.luc.therift.dimension.respawn.WakingStoneBlockEntity;
import fr.luc.therift.dimension.respawn.WakingStones;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Pierre de reapparition (demande de Luc, 28 decembre 2026 ; « cocon de pierre, ambre » choisi par lui). Modele, textures et clips :
 * {@code blockbench/waking_stone}, exportes par {@code tools/make_waking_stone.py}. Regles : {@link WakingStones}.
 */
public final class WakingStoneContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheRift.MOD_ID);

    public static final DeferredBlock<WakingStoneBlock> STONE = BLOCKS.registerBlock("waking_stone", WakingStoneBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3, 9).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)
                    .noOcclusion().pushReaction(PushReaction.BLOCK));
    private static final DeferredItem<BlockItem> ITEM = ITEMS.registerSimpleBlockItem(STONE);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WakingStoneBlockEntity>> STONE_BE = ENTITIES.register("waking_stone",
            () -> BlockEntityType.Builder.of(WakingStoneBlockEntity::new, STONE.get()).build(null));

    private WakingStoneContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
                event.accept(ITEM);
            }
        });
        WakingStones.register();
    }
}

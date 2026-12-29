package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import fr.luc.therift.dimension.respawn.WakingMapItem;
import fr.luc.therift.dimension.respawn.WakingStoneBlock;
import fr.luc.therift.dimension.respawn.WakingStoneBlockEntity;
import fr.luc.therift.dimension.respawn.WakingStones;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Pierre de reapparition (demande de Luc, 28 decembre 2026 ; « cocon de pierre, ambre » choisi par lui). Modele, textures et clips :
 * {@code blockbench/waking_stone}, exportes par {@code tools/make_waking_stone.py}. Regles : {@link WakingStones}.
 * <p>
 * Celle en ambre est posee par le jeu ; les joueurs fabriquent {@link #WAYFARER}, en bois et laiton (choix de Luc, 29 decembre 2026), qui marche
 * de la meme façon. {@link #MAP} mene de l'une a l'autre.
 */
public final class WakingStoneContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TheRift.MOD_ID);

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TheRift.MOD_ID);

    public static final DeferredBlock<WakingStoneBlock> STONE = BLOCKS.registerBlock("waking_stone", WakingStoneBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3, 9).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)
                    .noOcclusion().pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<WakingStoneBlock> WAYFARER = BLOCKS.registerBlock("wayfarer_stone", WakingStoneBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PURPLE).strength(2.5f, 6).sound(SoundType.WOOD)
                    .noOcclusion().pushReaction(PushReaction.BLOCK));
    public static final DeferredItem<BlockItem> ITEM = ITEMS.registerSimpleBlockItem(STONE), WAYFARER_ITEM = ITEMS.registerSimpleBlockItem(WAYFARER);
    public static final DeferredItem<WakingMapItem> MAP = ITEMS.register("waking_map", () -> new WakingMapItem(new Item.Properties().stacksTo(1)));
    /** Pierres connues du joueur, par monde ({@code respawn/WakingAtlas}). */
    public static final Supplier<AttachmentType<CompoundTag>> KNOWN = ATTACHMENTS.register("waking_known",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).copyOnDeath().build());
    /** Tronçons vus par le joueur, par monde ({@code respawn/WakingChart}). */
    public static final Supplier<AttachmentType<CompoundTag>> SEEN = ATTACHMENTS.register("waking_seen",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).copyOnDeath().build());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WakingStoneBlockEntity>> STONE_BE = ENTITIES.register("waking_stone",
            () -> BlockEntityType.Builder.of(WakingStoneBlockEntity::new, STONE.get(), WAYFARER.get()).build(null));

    private WakingStoneContent() {
    }

    /** L'une ou l'autre pierre. */
    public static boolean isStone(BlockState state) {
        return state.getBlock() instanceof WakingStoneBlock;
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
                event.accept(ITEM);
                event.accept(WAYFARER_ITEM);
                event.accept(MAP);
            }
        });
        WakingStones.register();
    }
}

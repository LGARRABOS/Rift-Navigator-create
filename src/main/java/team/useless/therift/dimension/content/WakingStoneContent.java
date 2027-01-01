package team.useless.therift.dimension.content;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.RiftDimension;
import team.useless.therift.dimension.respawn.WakingMapItem;
import team.useless.therift.dimension.respawn.WakingStoneBlock;
import team.useless.therift.dimension.respawn.WakingStoneBlockEntity;
import team.useless.therift.dimension.respawn.WakingStones;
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
 * Respawn stone (asked by the team, 28 December 2026; "stone cocoon, amber" chosen by them). Model, textures and clips: {@code
 * blockbench/waking_stone}, exported by {@code tools/make_waking_stone.py}. Rules: {@link WakingStones}.
 * <p> The amber one is placed by the game; players craft {@link #WAYFARER}, in wood and brass (the team's choice, 29 December 2026), which works the
 * same way. {@link #MAP} leads from one to the other.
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
    /** Stones known to the player, per world ({@code respawn/WakingAtlas}). */
    public static final Supplier<AttachmentType<CompoundTag>> KNOWN = ATTACHMENTS.register("waking_known",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).copyOnDeath().build());
    /** Chunks seen by the player, per world ({@code respawn/WakingChart}). */
    public static final Supplier<AttachmentType<CompoundTag>> SEEN = ATTACHMENTS.register("waking_seen",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).copyOnDeath().build());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WakingStoneBlockEntity>> STONE_BE = ENTITIES.register("waking_stone",
            () -> BlockEntityType.Builder.of(WakingStoneBlockEntity::new, STONE.get(), WAYFARER.get()).build(null));

    private WakingStoneContent() {
    }

    /** Either stone. */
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

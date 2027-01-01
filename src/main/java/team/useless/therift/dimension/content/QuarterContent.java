package team.useless.therift.dimension.content;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.RiftDimension;
import team.useless.therift.dimension.village.QuarterPostBlock;
import team.useless.therift.dimension.village.QuarterServices;
import team.useless.therift.dimension.village.ServiceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/** Service blocks of the village quarters, placed by {@link QuarterServices}; unbreakable, without recipe. Resources: {@code tools/make_quarters.py}. */
public final class QuarterContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final Map<String, DeferredBlock<ServiceBlock>> BY_SERVICE = new LinkedHashMap<>();

    /** Entrance post of a quarter. */
    public static final DeferredBlock<QuarterPostBlock> POST = BLOCKS.registerBlock("quarter_post", QuarterPostBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE)
            .strength(-1, 3_600_000).sound(SoundType.POLISHED_DEEPSLATE).lightLevel(state -> state.getValue(QuarterPostBlock.HALF) == DoubleBlockHalf.UPPER ? 11 : 0)
            .noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));

    static {
        add(QuarterServices.SALVAGE, "salvage_crates", SoundType.WOOD, 0);
        add(QuarterServices.LOOKOUT, "watch_bell", SoundType.METAL, 0);
        add(QuarterServices.REPAIR, "craftsmen_bench", SoundType.WOOD, 0);
        add(QuarterServices.TRADE, "barter_counter", SoundType.WOOD, 8);
        add(QuarterServices.FORECAST, "observatory_eyepiece", SoundType.COPPER, 6);
        add(QuarterServices.HEALING, "healing_crystal", SoundType.AMETHYST, 13);
        add(QuarterServices.TIMBER, "timber_stack", SoundType.WOOD, 5);
        add(QuarterServices.STORE, "warehouse_ledger", SoundType.WOOD, 9);
        add(QuarterServices.MEAL, "common_pot", SoundType.COPPER, 9);
    }

    private QuarterContent() {
    }

    private static void add(String service, String name, SoundType sound, int light) {
        final DeferredBlock<ServiceBlock> block = BLOCKS.registerBlock(name, ServiceBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                .strength(-1, 3_600_000).sound(sound).lightLevel(state -> state.getValue(ServiceBlock.STAGE) > 0 ? light : 0).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
        ITEMS.registerSimpleBlockItem(block);
        BY_SERVICE.put(service, block);
    }

    @Nullable
    public static Block block(String service) {
        final DeferredBlock<ServiceBlock> block = BY_SERVICE.get(service);
        return block == null ? null : block.get();
    }

    public static Block[] all() {
        return BY_SERVICE.values().stream().map(DeferredBlock::get).toArray(Block[]::new);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
                BY_SERVICE.values().forEach(event::accept);
            }
        });
        QuarterServices.register();
    }
}

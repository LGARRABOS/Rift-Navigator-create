package team.useless.therift.dimension.content;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.RiftDimension;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Travel in The Rift (the team's decision of 20 December 2026): blocks of the rift gate, a 5 x 7 arch, ruined then repaired
 * ({@link team.useless.therift.dimension.world.RiftGate} places it). Models of the Blockbench thread ({@code
 * blockbench/travel}), textures under {@code textures/block/machine}. The glider and the grapple are in {@link
 * ItemContent}. Repair, power and fast travel between visited gates: later. Resources by {@code tools/make_travel.py}.
 */
public final class TravelContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    public static final DeferredBlock<Block> RIFT_GATE_STONE = block("rift_gate_stone", Block::new, stone());
    public static final DeferredBlock<Block> RIFT_GATE_STONE_CRACKED = block("rift_gate_stone_cracked", Block::new, stone());
    public static final DeferredBlock<Block> RIFT_GATE_STONE_MOSSY = block("rift_gate_stone_mossy", Block::new, stone());
    public static final DeferredBlock<RiftGatePartBlock> RIFT_GATE_STONE_LIT = block("rift_gate_stone_lit",
            p -> new RiftGatePartBlock(RiftGatePartBlock.Kind.LIT_STONE, p), stone().lightLevel(s -> 10));
    public static final DeferredBlock<RiftGatePartBlock> RIFT_GATE_KEYSTONE = block("rift_gate_keystone",
            p -> new RiftGatePartBlock(RiftGatePartBlock.Kind.KEYSTONE, p),
            stone().lightLevel(s -> s.getValue(RiftGatePartBlock.POWERED) ? 12 : 4));
    public static final DeferredBlock<RiftGatePartBlock> RIFT_GATE_ARCH = block("rift_gate_arch",
            p -> new RiftGatePartBlock(RiftGatePartBlock.Kind.ARCH, p), stone().noOcclusion()
                    .lightLevel(s -> s.getValue(RiftGatePartBlock.POWERED) ? 11 : 0));
    public static final DeferredBlock<RiftGatePartBlock> RIFT_GATE_SOCLE = block("rift_gate_socle",
            p -> new RiftGatePartBlock(RiftGatePartBlock.Kind.SOCLE, p), stone().noOcclusion()
                    .lightLevel(s -> s.getValue(RiftGatePartBlock.POWERED) ? 10 : 0));
    /** Veil: no item (like the Nether portal), placed by the gate. */
    public static final DeferredBlock<RiftGateVeilBlock> RIFT_GATE_VEIL = BLOCKS.register("rift_gate_veil",
            () -> new RiftGateVeilBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollission()
                    .strength(-1.0f).sound(SoundType.GLASS).lightLevel(s -> 11).noLootTable()
                    .pushReaction(PushReaction.BLOCK).noOcclusion()));

    private TravelContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(TravelContent::fillTab);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
        }
    }

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GRAY).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(3.0f, 9.0f).sound(SoundType.DEEPSLATE_BRICKS);
    }

    private static <B extends Block> DeferredBlock<B> block(String name,
                                                            java.util.function.Function<BlockBehaviour.Properties, B> factory,
                                                            BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }
}

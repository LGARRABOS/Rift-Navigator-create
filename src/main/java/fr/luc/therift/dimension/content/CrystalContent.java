package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Cristaux et minerais de The Rift (jalon 6 ; planche validee par Luc le 20 decembre 2026, {@code blockbench/crystals}).
 * <p>
 * Le bloc de cristal de faille est celui de la deco ({@code rift_crystal_block}, {@link DecoContent}) : sa texture vient
 * maintenant de la planche. Ici : trois grappes (comme les pousses d'amethyste, orientees sur la face posee), huit
 * minerais dans la pierre de faille qui donnent les objets normaux (fer brut, zinc brut de Create...) et le cristal de
 * braise, combustible (data map {@code neoforge:furnace_fuels}). Ressources generees par {@code tools/make_crystals.py}.
 */
public final class CrystalContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    // --- Grappes de cristal (hauteur, retrait sur les cotes, lumiere : comme les pousses d'amethyste) ---

    public static final DeferredBlock<AmethystClusterBlock> SMALL_RIFT_CRYSTAL_CLUSTER =
            cluster("small_rift_crystal_cluster", 3, 4, 2, SoundType.SMALL_AMETHYST_BUD);
    public static final DeferredBlock<AmethystClusterBlock> MEDIUM_RIFT_CRYSTAL_CLUSTER =
            cluster("medium_rift_crystal_cluster", 4, 3, 3, SoundType.MEDIUM_AMETHYST_BUD);
    public static final DeferredBlock<AmethystClusterBlock> LARGE_RIFT_CRYSTAL_CLUSTER =
            cluster("large_rift_crystal_cluster", 7, 3, 5, SoundType.AMETHYST_CLUSTER);

    // --- Minerais dans la pierre de faille ---

    public static final DeferredBlock<DropExperienceBlock> RIFT_IRON_ORE = ore("rift_iron_ore", ConstantInt.of(0), 0);
    public static final DeferredBlock<DropExperienceBlock> RIFT_COPPER_ORE = ore("rift_copper_ore", ConstantInt.of(0), 0);
    public static final DeferredBlock<DropExperienceBlock> RIFT_ZINC_ORE = ore("rift_zinc_ore", ConstantInt.of(0), 0);
    public static final DeferredBlock<DropExperienceBlock> RIFT_GOLD_ORE = ore("rift_gold_ore", ConstantInt.of(0), 0);
    public static final DeferredBlock<DropExperienceBlock> RIFT_REDSTONE_ORE = ore("rift_redstone_ore", UniformInt.of(1, 5), 0);
    public static final DeferredBlock<DropExperienceBlock> RIFT_LAPIS_ORE = ore("rift_lapis_ore", UniformInt.of(2, 5), 0);
    public static final DeferredBlock<DropExperienceBlock> EMBER_CRYSTAL_ORE = ore("ember_crystal_ore", UniformInt.of(0, 2), 5);
    public static final DeferredBlock<DropExperienceBlock> RICH_RIFT_ORE = ore("rich_rift_ore", UniformInt.of(2, 5), 7);

    // --- Objets ---

    /** Cristal de braise : combustible (2 400 ticks, 12 objets cuits ; data map {@code neoforge:furnace_fuels}). */
    public static final DeferredItem<Item> EMBER_CRYSTAL = tab(ITEMS.registerSimpleItem("ember_crystal"));
    /** Fragment brut de faille : minerai de l'End (navigation) et minerai riche de The Rift. */
    public static final DeferredItem<Item> RAW_RIFT = tab(ITEMS.registerSimpleItem("raw_rift"));
    /** Poussiere de faille : concassage du fragment brut ou du chorus eclate, grandes grappes. Recharge les cellules. */
    public static final DeferredItem<Item> RIFT_DUST = tab(ITEMS.registerSimpleItem("rift_dust"));

    private CrystalContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(CrystalContent::fillTab);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
        }
    }

    // --- Enregistrement ---

    private static DeferredBlock<AmethystClusterBlock> cluster(String name, float height, float offset, int light,
                                                               SoundType sound) {
        DeferredBlock<AmethystClusterBlock> block = BLOCKS.register(name, () -> new AmethystClusterBlock(height, offset,
                BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).forceSolidOn().noOcclusion()
                        .sound(sound).strength(1.5f).lightLevel(s -> light).pushReaction(PushReaction.DESTROY)));
        tab(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    private static DeferredBlock<DropExperienceBlock> ore(String name, IntProvider xp, int light) {
        DeferredBlock<DropExperienceBlock> block = BLOCKS.register(name, () -> new DropExperienceBlock(xp,
                BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).instrument(NoteBlockInstrument.BASEDRUM)
                        .requiresCorrectToolForDrops().strength(3.0f, 3.0f).lightLevel(s -> light)));
        tab(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    private static <I extends Item> DeferredItem<I> tab(DeferredItem<I> item) {
        TAB_ORDER.add(item);
        return item;
    }
}

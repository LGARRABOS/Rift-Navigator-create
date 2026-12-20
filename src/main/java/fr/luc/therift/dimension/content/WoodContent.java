package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Bois de The Rift (jalon 6, textures validees par Luc le 20 decembre 2026, {@code blockbench/wood}) : quatre essences.
 * Bois de faille ({@code rift_*}) et foret petrifiee ({@code petrified_log}, {@code crystal_*}), decoratives ; bois de
 * brume ({@code mist_*}) et de crepuscule ({@code dusk_*}), pour construire. Ressources : {@code tools/make_wood.py}.
 * Arbres des pousses : {@code data/therift/worldgen/configured_feature/<essence>_tree.json}.
 */
public final class WoodContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    public static final Species RIFT = new Species("rift", "rift", MapColor.COLOR_PURPLE, MapColor.COLOR_MAGENTA,
            SoundType.WOOD, SoundType.CHERRY_WOOD, true, true);
    public static final Species PETRIFIED = new Species("petrified", "crystal", MapColor.COLOR_GRAY,
            MapColor.COLOR_LIGHT_BLUE, SoundType.BASALT, SoundType.AMETHYST, true, false);
    public static final Species MIST = new Species("mist", "mist", MapColor.COLOR_LIGHT_GRAY, MapColor.COLOR_LIGHT_GRAY,
            SoundType.WOOD, SoundType.WOOD, false, true);
    public static final Species DUSK = new Species("dusk", "dusk", MapColor.COLOR_BROWN, MapColor.TERRACOTTA_PURPLE,
            SoundType.WOOD, SoundType.WOOD, false, true);

    private WoodContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(WoodContent::fillTab);
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
        }
    }

    /**
     * Une essence. {@code log} prefixe buche et bois ({@code petrified_log}), {@code board} prefixe planches et
     * derives ({@code crystal_planks}, {@code crystal_leaves}...). Pas de porte ni de trappe pour la foret petrifiee,
     * pas de pousse pour les essences de construction (pas encore de texture).
     */
    public static final class Species {
        public final DeferredBlock<RotatedPillarBlock> log;
        public final DeferredBlock<RotatedPillarBlock> wood;
        public final DeferredBlock<Block> planks;
        public final DeferredBlock<SlabBlock> slab;
        public final DeferredBlock<StairBlock> stairs;
        public final DeferredBlock<FenceBlock> fence;
        public final DeferredBlock<FenceGateBlock> fenceGate;
        public final DeferredBlock<DoorBlock> door;
        public final DeferredBlock<TrapDoorBlock> trapdoor;
        public final DeferredBlock<LeavesBlock> leaves;
        public final DeferredBlock<RiftSaplingBlock> sapling;

        Species(String log, String board, MapColor bark, MapColor color, SoundType woodSound, SoundType boardSound,
                boolean sapling, boolean doors) {
            this.log = block(log + "_log", RotatedPillarBlock::new, wood(bark, woodSound));
            this.wood = block(log + "_wood", RotatedPillarBlock::new, wood(bark, woodSound));
            this.planks = block(board + "_planks", Block::new, wood(color, boardSound));
            this.slab = block(board + "_slab", SlabBlock::new, wood(color, boardSound));
            DeferredBlock<Block> base = this.planks;
            this.stairs = block(board + "_stairs", p -> new StairBlock(base.get().defaultBlockState(), p),
                    wood(color, boardSound));
            this.fence = block(board + "_fence", FenceBlock::new, wood(color, boardSound).forceSolidOn());
            this.fenceGate = block(board + "_fence_gate", p -> new FenceGateBlock(WoodType.OAK, p),
                    wood(color, boardSound).forceSolidOn());
            if (doors) {
                DeferredBlock<DoorBlock> d = BLOCKS.register(board + "_door",
                        () -> new DoorBlock(BlockSetType.OAK, wood(color, boardSound).strength(3.0f).noOcclusion()
                                .pushReaction(PushReaction.DESTROY)));
                TAB_ORDER.add(ITEMS.register(board + "_door", () -> new DoubleHighBlockItem(d.get(), new Item.Properties())));
                this.door = d;
                this.trapdoor = block(board + "_trapdoor", p -> new TrapDoorBlock(BlockSetType.OAK, p),
                        wood(color, boardSound).strength(3.0f).noOcclusion().isValidSpawn((s, l, pos, e) -> false));
            } else {
                this.door = null;
                this.trapdoor = null;
            }
            this.leaves = block(board + "_leaves", LeavesBlock::new, leavesProperties(color,
                    boardSound == SoundType.AMETHYST ? SoundType.AMETHYST_CLUSTER : SoundType.GRASS));
            if (sapling) {
                ResourceKey<ConfiguredFeature<?, ?>> tree = ResourceKey.create(Registries.CONFIGURED_FEATURE,
                        ResourceLocation.fromNamespaceAndPath(TheRift.MOD_ID, log + "_tree"));
                TreeGrower grower = new TreeGrower(TheRift.MOD_ID + ":" + log, Optional.empty(), Optional.of(tree),
                        Optional.empty());
                this.sapling = block(board + "_sapling", p -> new RiftSaplingBlock(grower, p),
                        BlockBehaviour.Properties.of().mapColor(color).noCollission().randomTicks().instabreak()
                                .sound(boardSound == SoundType.AMETHYST ? SoundType.AMETHYST_CLUSTER : SoundType.GRASS)
                                .pushReaction(PushReaction.DESTROY));
            } else {
                this.sapling = null;
            }
        }
    }

    private static BlockBehaviour.Properties wood(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASS).strength(2.0f, 3.0f)
                .sound(sound);
    }

    private static BlockBehaviour.Properties leavesProperties(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.2f).randomTicks().sound(sound).noOcclusion()
                .isValidSpawn((s, l, p, e) -> false).isSuffocating((s, l, p) -> false)
                .isViewBlocking((s, l, p) -> false).pushReaction(PushReaction.DESTROY)
                .isRedstoneConductor((s, l, p) -> false);
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<BlockBehaviour.Properties, B> factory,
                                                            BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.register(name, () -> factory.apply(properties));
        TAB_ORDER.add(ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }
}

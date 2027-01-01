package team.useless.therift.dimension.content;

import com.mojang.serialization.Codec;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.RiftDimension;
import team.useless.therift.dimension.village.CastawayTrunk;
import team.useless.therift.dimension.village.CastawayTrunkBlock;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Castaway outfit (asked by the team, 28 December 2026; "airship canvas" style chosen by them): free starting equipment, at
 * leather level, with a blade at stone level. No recipe: the refuge's trunk gives it once to each player ({@link
 * CastawayTrunk}). Models and textures: {@code blockbench/castaway}, exported by {@code tools/make_castaway.py}.
 */
public final class CastawayContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, TheRift.MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TheRift.MOD_ID);

    /** Durability of leather. */
    private static final int DURABILITY = 5;
    /** Stone level, slightly more durable. */
    private static final Tier BLADE_TIER = new SimpleTier(BlockTags.INCORRECT_FOR_STONE_TOOL, 180, 4, 1, 5,
            () -> Ingredient.of(Items.IRON_INGOT));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MATERIAL = MATERIALS.register("castaway", () -> new ArmorMaterial(
            new EnumMap<>(Map.of(ArmorItem.Type.HELMET, 1, ArmorItem.Type.CHESTPLATE, 3, ArmorItem.Type.LEGGINGS, 2,
                    ArmorItem.Type.BOOTS, 1, ArmorItem.Type.BODY, 3)),
            15, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(VillageContent.AIRSHIP_CANVAS.get(), VillageContent.WORN_AIRSHIP_CANVAS.get()),
            List.of(new ArmorMaterial.Layer(TheRift.id("castaway"))), 0, 0));

    public static final DeferredItem<ArmorItem> CAP = armor("castaway_cap", ArmorItem.Type.HELMET);
    public static final DeferredItem<ArmorItem> JACKET = armor("castaway_jacket", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> TROUSERS = armor("castaway_trousers", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> BOOTS = armor("castaway_boots", ArmorItem.Type.BOOTS);
    public static final DeferredItem<SwordItem> BLADE = ITEMS.register("castaway_blade", () -> new SwordItem(BLADE_TIER,
            new Item.Properties().attributes(SwordItem.createAttributes(BLADE_TIER, 3, -2.4f))));
    /** Starting tools, same level as the blade (asked by the team, 1 January 2027): no plank is made by hand, so nobody must start without an axe. */
    public static final List<DeferredItem<? extends DiggerItem>> TOOLS = List.of(
            ITEMS.register("castaway_pickaxe", () -> new PickaxeItem(BLADE_TIER, new Item.Properties().attributes(DiggerItem.createAttributes(BLADE_TIER, 1, -2.8f)))),
            ITEMS.register("castaway_axe", () -> new AxeItem(BLADE_TIER, new Item.Properties().attributes(DiggerItem.createAttributes(BLADE_TIER, 6, -3.2f)))),
            ITEMS.register("castaway_shovel", () -> new ShovelItem(BLADE_TIER, new Item.Properties().attributes(DiggerItem.createAttributes(BLADE_TIER, 1.5f, -3)))),
            ITEMS.register("castaway_hoe", () -> new HoeItem(BLADE_TIER, new Item.Properties().attributes(DiggerItem.createAttributes(BLADE_TIER, -1, -2)))));
    public static final List<DeferredItem<ArmorItem>> ARMOR = List.of(CAP, JACKET, TROUSERS, BOOTS);

    /** Unbreakable in survival: every player must be able to take their outfit from it. */
    public static final DeferredBlock<CastawayTrunkBlock> TRUNK = BLOCKS.registerBlock("castaway_trunk", CastawayTrunkBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1, 3_600_000).sound(SoundType.WOOD)
                    .noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
    private static final DeferredItem<BlockItem> TRUNK_ITEM = ITEMS.registerSimpleBlockItem(TRUNK);

    /** The player has already taken their outfit; kept after death. */
    public static final Supplier<AttachmentType<Boolean>> CLAIMED = ATTACHMENTS.register("castaway_claimed",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    /** Same for the tools and the workbench, which came later: a player from before gets them too. */
    public static final Supplier<AttachmentType<Boolean>> EQUIPPED = ATTACHMENTS.register("castaway_equipped",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    private CastawayContent() {
    }

    private static DeferredItem<ArmorItem> armor(String name, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new ArmorItem(MATERIAL, type, new Item.Properties().durability(type.getDurability(DURABILITY))));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        MATERIALS.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener(CastawayContent::fillTab);
        CastawayTrunk.register();
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            ARMOR.forEach(event::accept);
            event.accept(BLADE);
            TOOLS.forEach(event::accept);
            event.accept(TRUNK_ITEM);
        }
    }
}

package fr.luc.therift.dimension.content;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import fr.luc.therift.dimension.quest.CompassGoal;
import fr.luc.therift.dimension.quest.RiftCompassItem;
import fr.luc.therift.dimension.travel.RiftGlider;
import fr.luc.therift.dimension.travel.RiftGrapple;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Objets de The Rift (planche {@code planche_objets_v1} validee par Luc le 20 decembre 2026, {@code blockbench/items}) :
 * matieres, deux series d'outils et d'armure (cristal de faille, puis ecorce petrifiee) et objets du parcours (balises,
 * boussole, fragments des donjons, coeur de la faille, plans). Effets des deux series et usure des outils de Minecraft :
 * {@link GearEffects}. La boussole montre l'etape suivante ({@code quest/RiftCompassItem}). Ressources generees par
 * {@code tools/make_items.py}.
 * Le cristal de braise existe deja ({@link CrystalContent#EMBER_CRYSTAL}).
 */
public final class ItemContent {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, TheRift.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, TheRift.MOD_ID);
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    /** Machine dessinee sur un plan (identifiant de l'objet de la machine). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> BLUEPRINT_MACHINE =
            COMPONENTS.registerComponentType("blueprint_machine", b -> b
                    .persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC));

    /** Destination d'une boussole de faille ({@code quest/Guide}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompassGoal>> COMPASS_GOAL =
            COMPONENTS.registerComponentType("compass_goal", b -> b.persistent(CompassGoal.CODEC).networkSynchronized(CompassGoal.STREAM_CODEC));

    // --- Matieres ---

    public static final DeferredItem<Item> RIFT_CRYSTAL = simple("rift_crystal", new Item.Properties());
    public static final DeferredItem<Item> CRYSTAL_SHARD = simple("crystal_shard", new Item.Properties());
    public static final DeferredItem<Item> ABYSS_DUST = simple("abyss_dust", new Item.Properties());
    public static final DeferredItem<Item> PETRIFIED_BARK = simple("petrified_bark", new Item.Properties());
    /** Plaque de carapace de l'Ermite des lagons : bouclier de l'Ermite, fontaine des marees. */
    public static final DeferredItem<Item> CARAPACE_PLATE = simple("carapace_plate", new Item.Properties().rarity(Rarity.UNCOMMON));

    // --- Outils et armure ---

    /** Cristal de faille : premiere serie, au niveau du fer (un peu plus rapide, moins solide). */
    public static final Tier CRYSTAL_TIER = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 320, 7.0f, 2.0f, 18,
            () -> Ingredient.of(RIFT_CRYSTAL.get()));
    /** Ecorce petrifiee : deuxieme serie, au niveau du diamant. */
    public static final Tier BARK_TIER = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1400, 7.5f, 3.0f, 12,
            () -> Ingredient.of(PETRIFIED_BARK.get()));

    /** Carapace de l'Ermite : un bouclier seulement. */
    private static final Tier HERMIT_TIER = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 560, 6.0f, 2.0f, 14,
            () -> Ingredient.of(CARAPACE_PLATE.get()));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> CRYSTAL_ARMOR = armorMaterial("rift_crystal",
            new int[] {2, 5, 6, 2, 5}, 18, 0.0f, 0.0f, () -> Ingredient.of(RIFT_CRYSTAL.get()));
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> BARK_ARMOR = armorMaterial("petrified_bark",
            new int[] {3, 6, 8, 3, 11}, 12, 2.0f, 0.1f, () -> Ingredient.of(PETRIFIED_BARK.get()));

    // solidite des armures : 16 et 30 avant le 26 decembre 2026 (Luc : elles duraient bien plus longtemps que les armes)
    public static final Series CRYSTAL = series("rift_crystal", CRYSTAL_TIER, CRYSTAL_ARMOR, 6,
            new float[] {3, -2.4f, 1, -2.8f, 6, -3.1f, 1.5f, -3.0f, -2, -1.0f});
    public static final Series BARK = series("petrified_bark", BARK_TIER, BARK_ARMOR, 14,
            new float[] {3, -2.4f, 1, -2.8f, 5, -3.0f, 1.5f, -3.0f, -3, 0.0f});

    // --- Boucliers, arcs et fleche (demande de Luc, planche_boucliers_arcs_v1 validee le 26 decembre 2026) ---

    public static final DeferredItem<RiftShieldItem> CRYSTAL_SHIELD = tab(ITEMS.register("rift_crystal_shield",
            () -> new RiftShieldItem(CRYSTAL_TIER, new Item.Properties().durability(336))));
    public static final DeferredItem<RiftBowItem> CRYSTAL_BOW = tab(ITEMS.register("rift_crystal_bow",
            () -> new RiftBowItem(CRYSTAL_TIER, 16, 1, new Item.Properties().durability(384))));
    public static final DeferredItem<RiftShieldItem> BARK_SHIELD = tab(ITEMS.register("petrified_bark_shield",
            () -> new RiftShieldItem(BARK_TIER, new Item.Properties().durability(1000))));
    public static final DeferredItem<RiftBowItem> BARK_BOW = tab(ITEMS.register("petrified_bark_bow",
            () -> new RiftBowItem(BARK_TIER, 25, 1.25, new Item.Properties().durability(1000))));
    public static final DeferredItem<CrystalArrowItem> CRYSTAL_ARROW = tab(ITEMS.register("crystal_arrow",
            () -> new CrystalArrowItem(new Item.Properties())));
    /** Bouclier de l'Ermite : un coup pare repousse l'attaquant ({@link GearEffects}). */
    public static final DeferredItem<RiftShieldItem> HERMIT_SHIELD = tab(ITEMS.register("hermit_shield",
            () -> new RiftShieldItem(HERMIT_TIER, new Item.Properties().durability(560).rarity(Rarity.UNCOMMON))));
    public static final List<DeferredItem<RiftShieldItem>> SHIELDS = List.of(CRYSTAL_SHIELD, BARK_SHIELD, HERMIT_SHIELD);
    public static final List<DeferredItem<RiftBowItem>> BOWS = List.of(CRYSTAL_BOW, BARK_BOW);

    // --- Parcours ---

    public static final DeferredItem<DistressBeaconItem> DISTRESS_BEACON = tab(ITEMS.register("distress_beacon",
            () -> new DistressBeaconItem(new Item.Properties().stacksTo(16))));
    public static final DeferredItem<RiftCompassItem> RIFT_COMPASS = tab(ITEMS.register("rift_compass",
            () -> new RiftCompassItem(new Item.Properties().stacksTo(1))));
    public static final DeferredItem<Item> REEF_FRAGMENT = simple("reef_fragment", fragment());
    public static final DeferredItem<Item> FOREST_FRAGMENT = simple("forest_fragment", fragment());
    public static final DeferredItem<Item> CRYSTAL_FRAGMENT = simple("crystal_fragment", fragment());
    public static final DeferredItem<Item> ABYSS_FRAGMENT = simple("abyss_fragment", fragment());
    public static final DeferredItem<Item> RIFT_HEART = simple("rift_heart",
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    public static final DeferredItem<ReturnBeaconItem> RETURN_BEACON = tab(ITEMS.register("return_beacon",
            () -> new ReturnBeaconItem(new Item.Properties().stacksTo(16))));
    public static final DeferredItem<BlueprintItem> BLUEPRINT = tab(ITEMS.register("blueprint",
            () -> new BlueprintItem(new Item.Properties().stacksTo(1))));

    /** Icone de progres sans objet a elle (baleine des nues) : ni onglet, ni recette. */
    public static final DeferredItem<Item> MILESTONE_ICON = ITEMS.registerSimpleItem("milestone_icon");

    // --- Nourriture ---

    /** Plat de fruits : baies de faille, baie lanterne et bulbe de brume dans un bol, qu'on recupere. */
    public static final DeferredItem<Item> FRUIT_PLATTER = simple("fruit_platter", new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(9).saturationModifier(0.8f).usingConvertsTo(Items.BOWL).build()));

    // --- Deplacements (decision de Luc du 20 decembre 2026) ---

    /** Planeur de faille : fait au village, plane longtemps grace a la gravite faible de The Rift. */
    public static final DeferredItem<RiftGlider> RIFT_GLIDER = tab(ITEMS.register("rift_glider",
            () -> new RiftGlider(new Item.Properties().durability(432))));
    /** Grappin de faille : fait a l'atelier, tire un trait d'energie et attire le joueur vers l'ile visee. */
    public static final DeferredItem<RiftGrapple> RIFT_GRAPPLE = tab(ITEMS.register("rift_grapple",
            () -> new RiftGrapple(new Item.Properties().durability(256))));

    /** Les cinq outils et quatre pieces d'armure d'une serie. */
    public record Series(DeferredItem<SwordItem> sword, DeferredItem<PickaxeItem> pickaxe, DeferredItem<AxeItem> axe,
                         DeferredItem<ShovelItem> shovel, DeferredItem<HoeItem> hoe, DeferredItem<ArmorItem> helmet,
                         DeferredItem<ArmorItem> chestplate, DeferredItem<ArmorItem> leggings,
                         DeferredItem<ArmorItem> boots) {
    }

    private ItemContent() {
    }

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
        ARMOR_MATERIALS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(ItemContent::fillTab);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(
                () -> DispenserBlock.registerProjectileBehavior(CRYSTAL_ARROW.get())));
    }

    private static void fillTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(RiftDimension.TAB.getKey())) {
            TAB_ORDER.forEach(item -> event.accept(item.get()));
        }
    }

    // --- Enregistrement ---

    private static Item.Properties fragment() {
        return new Item.Properties().stacksTo(16).rarity(Rarity.RARE);
    }

    private static DeferredItem<Item> simple(String name, Item.Properties properties) {
        return tab(ITEMS.registerSimpleItem(name, properties));
    }

    private static <I extends Item> DeferredItem<I> tab(DeferredItem<I> item) {
        TAB_ORDER.add(item);
        return item;
    }

    /** Defense dans l'ordre : casque, jambieres, plastron, bottes, armure de cheval. */
    private static DeferredHolder<ArmorMaterial, ArmorMaterial> armorMaterial(String name, int[] defense,
                                                                             int enchantability, float toughness, float knockbackResistance,
                                                                             Supplier<Ingredient> repair) {
        return ARMOR_MATERIALS.register(name, () -> {
            Map<ArmorItem.Type, Integer> map = new EnumMap<>(ArmorItem.Type.class);
            map.put(ArmorItem.Type.HELMET, defense[0]);
            map.put(ArmorItem.Type.CHESTPLATE, defense[2]);
            map.put(ArmorItem.Type.LEGGINGS, defense[1]);
            map.put(ArmorItem.Type.BOOTS, defense[3]);
            map.put(ArmorItem.Type.BODY, defense[4]);
            return new ArmorMaterial(map, enchantability, SoundEvents.ARMOR_EQUIP_DIAMOND, repair,
                    List.of(new ArmorMaterial.Layer(TheRift.id(name))), toughness, knockbackResistance);
        });
    }

    /** Attributs : degats puis vitesse d'attaque, pour l'epee, la pioche, la hache, la pelle et la houe. */
    private static Series series(String name, Tier tier, DeferredHolder<ArmorMaterial, ArmorMaterial> armor,
                                 int durability, float[] a) {
        return new Series(
                tab(ITEMS.register(name + "_sword", () -> new SwordItem(tier,
                        new Item.Properties().attributes(SwordItem.createAttributes(tier, (int) a[0], a[1]))))),
                tab(ITEMS.register(name + "_pickaxe", () -> new PickaxeItem(tier,
                        new Item.Properties().attributes(DiggerItem.createAttributes(tier, a[2], a[3]))))),
                tab(ITEMS.register(name + "_axe", () -> new AxeItem(tier,
                        new Item.Properties().attributes(DiggerItem.createAttributes(tier, a[4], a[5]))))),
                tab(ITEMS.register(name + "_shovel", () -> new ShovelItem(tier,
                        new Item.Properties().attributes(DiggerItem.createAttributes(tier, a[6], a[7]))))),
                tab(ITEMS.register(name + "_hoe", () -> new HoeItem(tier,
                        new Item.Properties().attributes(DiggerItem.createAttributes(tier, a[8], a[9]))))),
                armor(name + "_helmet", armor, ArmorItem.Type.HELMET, durability),
                armor(name + "_chestplate", armor, ArmorItem.Type.CHESTPLATE, durability),
                armor(name + "_leggings", armor, ArmorItem.Type.LEGGINGS, durability),
                armor(name + "_boots", armor, ArmorItem.Type.BOOTS, durability));
    }

    private static DeferredItem<ArmorItem> armor(String name, DeferredHolder<ArmorMaterial, ArmorMaterial> material,
                                                 ArmorItem.Type type, int durability) {
        return tab(ITEMS.register(name, () -> new ArmorItem(material, type,
                new Item.Properties().durability(type.getDurability(durability)))));
    }
}

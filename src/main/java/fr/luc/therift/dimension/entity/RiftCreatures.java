package fr.luc.therift.dimension.entity;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.RiftDimension;
import fr.luc.therift.dimension.content.RiftPulse;
import fr.luc.therift.dimension.content.TerrainContent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Creatures de The Rift : types, attributs, regles d'apparition, oeufs, nourriture et selle. Les biomes ou elles
 * apparaissent sont dans {@code tools/make_rift_world.py} ; modeles, textures, butin et textes dans
 * {@code tools/make_creatures.py}.
 */
public final class RiftCreatures {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final Map<Supplier<? extends EntityType<? extends Mob>>, Supplier<AttributeSupplier.Builder>> ATTRIBUTES =
            new LinkedHashMap<>();
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    public static final DeferredHolder<EntityType<?>, EntityType<RiftGleaner>> RIFT_GLEANER = mob("rift_gleaner",
            EntityType.Builder.of(RiftGleaner::new, MobCategory.CREATURE).sized(1.0f, 1.3f).clientTrackingRange(10),
            0x969EAC, 0xF05FE1, () -> stats(14, 0.2));
    public static final DeferredHolder<EntityType<?>, EntityType<CloudBird>> CLOUD_BIRD = mob("cloud_bird",
            EntityType.Builder.of(CloudBird::new, MobCategory.CREATURE).sized(0.6f, 0.9f).clientTrackingRange(8),
            0xECE4FA, 0xB08CEC, () -> stats(6, 0.22).add(Attributes.FLYING_SPEED, 0.7));
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalTurtle>> CRYSTAL_TURTLE = mob("crystal_turtle",
            EntityType.Builder.of(CrystalTurtle::new, MobCategory.CREATURE).sized(1.0f, 0.9f).clientTrackingRange(10),
            0x78C8D2, 0x5AAF78, () -> stats(24, 0.12).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.4));
    public static final DeferredHolder<EntityType<?>, EntityType<RiftFish>> RIFT_FISH = mob("rift_fish",
            EntityType.Builder.of(RiftFish::new, MobCategory.WATER_AMBIENT).sized(0.5f, 0.5f).clientTrackingRange(4),
            0x965AE6, 0x82E6FF, () -> stats(4, 0.7));
    public static final DeferredHolder<EntityType<?>, EntityType<RiftFirefly>> RIFT_FIREFLY = mob("rift_firefly",
            EntityType.Builder.of(RiftFirefly::new, MobCategory.AMBIENT).sized(0.5f, 0.6f).clientTrackingRange(6),
            0x3C285A, 0xE6FFA0, () -> stats(2, 0.2).add(Attributes.FLYING_SPEED, 0.12));
    public static final DeferredHolder<EntityType<?>, EntityType<PrismMoth>> PRISM_MOTH = mob("prism_moth",
            EntityType.Builder.of(PrismMoth::new, MobCategory.AMBIENT).sized(0.6f, 0.6f).clientTrackingRange(6),
            0xEEE8F6, 0xE6A0FF, () -> stats(3, 0.2).add(Attributes.FLYING_SPEED, 0.18));
    public static final DeferredHolder<EntityType<?>, EntityType<IsleGlider>> ISLE_GLIDER = mob("isle_glider",
            EntityType.Builder.of(IsleGlider::new, MobCategory.AMBIENT).sized(1.8f, 0.9f).clientTrackingRange(10),
            0x46968C, 0xFF965A, () -> stats(16, 0.2).add(Attributes.FLYING_SPEED, 0.32));
    public static final DeferredHolder<EntityType<?>, EntityType<RiftRay>> RIFT_RAY = mob("rift_ray",
            EntityType.Builder.of(RiftRay::new, MobCategory.CREATURE).sized(1.9f, 0.75f).passengerAttachments(0.95f)
                    .clientTrackingRange(10),
            0x5848AF, 0x78F0FF, () -> stats(30, 0.2).add(Attributes.FLYING_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 4));
    /** Categorie MISC : la baleine n'entre dans aucun plafond, elle a sa propre regle (une par zone). */
    public static final DeferredHolder<EntityType<?>, EntityType<SkyWhale>> SKY_WHALE = mob("sky_whale",
            EntityType.Builder.of(SkyWhale::new, MobCategory.MISC).sized(4.95f, 4.0f).clientTrackingRange(20),
            0x6870CA, 0xCE70DC, () -> stats(200, 0.2).add(Attributes.FLYING_SPEED, 0.16).add(Attributes.KNOCKBACK_RESISTANCE, 0.85));

    // hostiles, du niveau d'un zombie (foret) a celui d'un enderman (abime)
    public static final DeferredHolder<EntityType<?>, EntityType<PetrifiedSentinel>> PETRIFIED_SENTINEL = mob("petrified_sentinel",
            EntityType.Builder.of(PetrifiedSentinel::new, MobCategory.MONSTER).sized(1.1f, 2.8f).clientTrackingRange(10),
            0x6E6478, 0xB450DC, () -> monster(30, 0.19, 5).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                    .add(Attributes.ATTACK_KNOCKBACK, 2.5));
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalBramble>> CRYSTAL_BRAMBLE = mob("crystal_bramble",
            EntityType.Builder.of(CrystalBramble::new, MobCategory.MONSTER).sized(1.0f, 1.7f).clientTrackingRange(8),
            0x503C64, 0xF05FE1, () -> monster(20, 0, 4));
    public static final DeferredHolder<EntityType<?>, EntityType<BarkLarva>> BARK_LARVA = mob("bark_larva",
            EntityType.Builder.of(BarkLarva::new, MobCategory.MONSTER).sized(0.9f, 0.7f).clientTrackingRange(8),
            0x78645A, 0xAA5AD2, () -> monster(8, 0.28, 2));
    public static final DeferredHolder<EntityType<?>, EntityType<ShardSwarm>> SHARD_SWARM = mob("shard_swarm",
            EntityType.Builder.of(ShardSwarm::new, MobCategory.MONSTER).sized(0.8f, 1.2f).clientTrackingRange(8),
            0xF0A0F0, 0x78F0FF, () -> monster(8, 0.2, 2).add(Attributes.FLYING_SPEED, 0.42));
    public static final DeferredHolder<EntityType<?>, EntityType<PrismaticStrider>> PRISMATIC_STRIDER = mob("prismatic_strider",
            EntityType.Builder.of(PrismaticStrider::new, MobCategory.MONSTER).sized(1.3f, 3.2f).clientTrackingRange(10),
            0x78DCE6, 0xF078DC, () -> monster(26, 0.29, 4));
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalShooter>> CRYSTAL_SHOOTER = mob("crystal_shooter",
            EntityType.Builder.of(CrystalShooter::new, MobCategory.MONSTER).sized(0.9f, 1.8f).clientTrackingRange(10),
            0xA05AC8, 0xFFB4F0, () -> monster(22, 0.2, 3).add(Attributes.FLYING_SPEED, 0.2));
    public static final DeferredHolder<EntityType<?>, EntityType<AbyssProwler>> ABYSS_PROWLER = mob("abyss_prowler",
            EntityType.Builder.of(AbyssProwler::new, MobCategory.MONSTER).sized(1.1f, 1.5f).clientTrackingRange(10),
            0x1E1428, 0xFF3C5A, () -> monster(40, ProwlerGait.WALK_MOVEMENT_SPEED, 7)
                    .add(Attributes.FOLLOW_RANGE, ProwlerPursuit.DETECTION_RANGE)
                    .add(Attributes.KNOCKBACK_RESISTANCE, 0.35));
    public static final DeferredHolder<EntityType<?>, EntityType<VoidJelly>> VOID_JELLY = mob("void_jelly",
            EntityType.Builder.of(VoidJelly::new, MobCategory.MONSTER).sized(1.3f, 2.3f).clientTrackingRange(10),
            0x3C2864, 0x8CF0FF, () -> monster(30, 0.2, 4).add(Attributes.FLYING_SPEED, 0.17));
    public static final DeferredHolder<EntityType<?>, EntityType<TornShade>> TORN_SHADE = mob("torn_shade",
            EntityType.Builder.of(TornShade::new, MobCategory.MONSTER).sized(0.7f, 2.7f).clientTrackingRange(10),
            0x140A1E, 0x9646F0, () -> monster(36, 0.27, 6));
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalSpike>> CRYSTAL_SPIKE = TYPES.register("crystal_spike",
            () -> EntityType.Builder.<CrystalSpike>of(CrystalSpike::new, MobCategory.MISC).sized(0.3f, 0.3f)
                    .clientTrackingRange(6).updateInterval(5).build("crystal_spike"));

    /** Fleche de cristal des joueurs (pas une creature, mais le registre d'entites est ici). */
    public static final DeferredHolder<EntityType<?>, EntityType<CrystalArrow>> CRYSTAL_ARROW = TYPES.register("crystal_arrow",
            () -> EntityType.Builder.<CrystalArrow>of(CrystalArrow::new, MobCategory.MISC).sized(0.5f, 0.5f).eyeHeight(0.13f)
                    .clientTrackingRange(4).updateInterval(20).build("crystal_arrow"));

    /** Boss du donjon de la foret petrifiee ; jamais sauvegarde, l'arene le remet. Environ 9 blocs avec sa couronne. */
    public static final DeferredHolder<EntityType<?>, EntityType<SylvanGuardian>> SYLVAN_GUARDIAN = mob("sylvan_guardian",
            EntityType.Builder.of(SylvanGuardian::new, MobCategory.MONSTER).sized(3.2f, 7.0f).fireImmune().noSave().clientTrackingRange(12),
            0x4A4456, 0x82F0E6, () -> monster(250, 0.24, 7).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                    .add(Attributes.STEP_HEIGHT, 1.5).add(Attributes.FOLLOW_RANGE, 64));
    /** Mini golem leve par le gardien pendant l'enigme. */
    public static final DeferredHolder<EntityType<?>, EntityType<BarkGolem>> BARK_GOLEM = mob("bark_golem",
            EntityType.Builder.of(BarkGolem::new, MobCategory.MONSTER).sized(0.8f, 1.2f).noSave().clientTrackingRange(8),
            0x5A5064, 0x82F0E6, () -> monster(12, 0.3, 3));
    /** Statue du temple cache ; jamais sauvegardee, {@code temple/Temple} la remet sur son socle. */
    public static final DeferredHolder<EntityType<?>, EntityType<StoneWatcher>> STONE_WATCHER = mob("stone_watcher",
            EntityType.Builder.of(StoneWatcher::new, MobCategory.MONSTER).sized(1.2f, 2.3f).fireImmune().noSave().clientTrackingRange(8),
            0x4A4A5E, 0xFF8A3C, () -> monster(26, 0.24, 5).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.STEP_HEIGHT, 1.1));
    public static final DeferredHolder<EntityType<?>, EntityType<RootSpike>> ROOT_SPIKE = TYPES.register("petrified_root_spike",
            () -> EntityType.Builder.<RootSpike>of(RootSpike::new, MobCategory.MISC).sized(0.9f, 1.8f).fireImmune().noSave().noSummon()
                    .clientTrackingRange(6).updateInterval(20).build("petrified_root_spike"));

    /** Rocher lance par le gardien. */
    public static final DeferredHolder<EntityType<?>, EntityType<HurledStone>> HURLED_STONE = TYPES.register("hurled_stone",
            () -> EntityType.Builder.<HurledStone>of(HurledStone::new, MobCategory.MISC).sized(0.9f, 0.9f).fireImmune().noSave().noSummon()
                    .clientTrackingRange(6).updateInterval(5).build("hurled_stone"));

    /** Crochet du grappin de faille (pas une creature, mais le registre d'entites est ici). */
    public static final DeferredHolder<EntityType<?>, EntityType<fr.luc.therift.dimension.travel.RiftGrappleHook>> RIFT_GRAPPLE_HOOK =
            TYPES.register("rift_grapple_hook", () -> EntityType.Builder.<fr.luc.therift.dimension.travel.RiftGrappleHook>of(
                    fr.luc.therift.dimension.travel.RiftGrappleHook::new, MobCategory.MISC).sized(0.25f, 0.25f).noSave().noSummon()
                    .clientTrackingRange(12).updateInterval(2).build("rift_grapple_hook"));

    public static final DeferredHolder<EntityType<?>, EntityType<CloudEggEntity>> CLOUD_EGG_ENTITY = TYPES.register("cloud_egg",
            () -> EntityType.Builder.<CloudEggEntity>of(CloudEggEntity::new, MobCategory.MISC).sized(0.25f, 0.25f)
                    .clientTrackingRange(4).updateInterval(10).build("cloud_egg"));

    public static final DeferredItem<Item> RAW_GLEANER = food("raw_gleaner", 3, 0.3f);
    public static final DeferredItem<Item> COOKED_GLEANER = food("cooked_gleaner", 8, 0.8f);
    /** Meme identifiant que la creature, comme la morue et la poule du jeu. */
    public static final DeferredItem<Item> RAW_RIFT_FISH = food("rift_fish", 2, 0.1f);
    public static final DeferredItem<Item> COOKED_RIFT_FISH = food("cooked_rift_fish", 6, 0.7f);
    public static final DeferredItem<CloudEggItem> CLOUD_EGG = tab(ITEMS.register("cloud_egg",
            () -> new CloudEggItem(new Item.Properties().stacksTo(16))));
    public static final DeferredItem<Item> RIFT_FISH_BUCKET = tab(ITEMS.register("rift_fish_bucket",
            () -> new MobBucketItem(RIFT_FISH.get(), TerrainContent.RIFT_WATER.get(), SoundEvents.BUCKET_EMPTY_FISH,
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1))));
    public static final DeferredItem<Item> RIFT_RAY_SADDLE = tab(ITEMS.register("rift_ray_saddle",
            () -> new Item(new Item.Properties().stacksTo(1))));

    private RiftCreatures() {
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) ->
                ATTRIBUTES.forEach((type, stats) -> event.put(type.get(), stats.get().build())));
        modBus.addListener(RiftCreatures::placements);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == RiftDimension.TAB.getKey()) {
                TAB_ORDER.forEach(item -> event.accept(item.get()));
            }
        });
        NeoForge.EVENT_BUS.addListener(SkyWhale::onLevelTick);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, SylvanGuardian::onCritical);
        NeoForge.EVENT_BUS.addListener(RiftRay::onMount);
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        for (var type : List.of(RIFT_GLEANER, CLOUD_BIRD, CRYSTAL_TURTLE)) {
            ground(event, type.get(), 4);
        }
        event.register(RIFT_FISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getFluidState(pos).is(FluidTags.WATER)
                        && level.getFluidState(pos.below()).is(FluidTags.WATER) && roomFor(type, level, reason, pos, 4),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        air(event, RIFT_FIREFLY.get(), 6, 5);
        air(event, PRISM_MOTH.get(), 10, 3);
        air(event, ISLE_GLIDER.get(), 30, 1);
        air(event, RIFT_RAY.get(), 16, 3);
        for (var type : List.of(PETRIFIED_SENTINEL, CRYSTAL_BRAMBLE, BARK_LARVA, PRISMATIC_STRIDER, ABYSS_PROWLER, TORN_SHADE)) {
            event.register(type.get(), AshGround.INSTANCE, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    RiftMonster::canAppear, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
        for (var type : List.of(SHARD_SWARM, CRYSTAL_SHOOTER, VOID_JELLY)) {
            event.register(type.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                    (t, level, reason, pos, random) -> random.nextInt(4) == 0 && overGround(level, pos, 5) && RiftMonster.canAppear(t, level, reason, pos, random),
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    private static <T extends Mob> void ground(RegisterSpawnPlacementsEvent event, EntityType<T> type, int most) {
        event.register(type, AshGround.INSTANCE, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (t, level, reason, pos, random) -> MobSpawnType.isSpawner(reason) || level.canSeeSky(pos) && roomFor(t, level, reason, pos, most),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static <T extends Mob> void air(RegisterSpawnPlacementsEvent event, EntityType<T> type, int height, int most) {
        event.register(type, SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                (t, level, reason, pos, random) -> inAir(t, level, pos, random, height) && roomInSky(t, level, reason, pos, most),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    /**
     * Pas plus de {@code most} de cette espece a 64 blocs a la ronde. Seulement pour les apparitions au fil du temps : a la
     * generation, sur un autre fil d'execution, on ne peut pas compter (le nombre vient alors du biome).
     */
    private static boolean roomFor(EntityType<?> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, int most) {
        return reason != MobSpawnType.NATURAL || count(type, level, Vec3.atCenterOf(pos), 64) < most;
    }

    /** Meme regle pour les volantes, qui vont et viennent : comptees autour du joueur le plus proche, aussi loin qu'il en apparait. */
    private static boolean roomInSky(EntityType<?> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, int most) {
        if (reason != MobSpawnType.NATURAL) {
            return true;
        }
        final Player player = level.getLevel().getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 160, false);
        return player != null && count(type, level, player.position(), 128) < most;
    }

    private static int count(EntityType<?> type, ServerLevelAccessor level, Vec3 around, double range) {
        return level.getLevel().getEntities(type, AABB.ofSize(around, range * 2, range * 2, range * 2), Entity::isAlive).size();
    }

    /** Dans l'air, a {@code height} blocs au plus au-dessus d'une ile ; lucioles : surtout pendant la phase sombre. */
    private static boolean inAir(EntityType<?> type, ServerLevelAccessor level, BlockPos pos, RandomSource random, int height) {
        if (!level.isEmptyBlock(pos) || !level.canSeeSky(pos)
                || type == RIFT_FIREFLY.get() && RiftPulse.lit(level.getLevel()) && random.nextInt(12) != 0) {
            return false;
        }
        return overGround(level, pos, height);
    }

    private static boolean overGround(ServerLevelAccessor level, BlockPos pos, int height) {
        if (!level.isEmptyBlock(pos)) {
            return false;
        }
        for (int i = 1; i <= height; i++) {
            if (!level.isEmptyBlock(pos.below(i))) {
                return true;
            }
        }
        return false;
    }

    private static AttributeSupplier.Builder stats(double health, double speed) {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed);
    }

    private static AttributeSupplier.Builder monster(double health, double speed, double damage) {
        return stats(health, speed).add(Attributes.ATTACK_DAMAGE, damage).add(Attributes.FOLLOW_RANGE, 24);
    }

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> mob(String name, EntityType.Builder<T> builder,
            int background, int spots, Supplier<AttributeSupplier.Builder> stats) {
        final DeferredHolder<EntityType<?>, EntityType<T>> type = TYPES.register(name, () -> builder.build(name));
        ATTRIBUTES.put(type, stats);
        tab(ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, background, spots, new Item.Properties())));
        return type;
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return tab(ITEMS.registerSimpleItem(name, new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    private static <I extends Item> DeferredItem<I> tab(DeferredItem<I> item) {
        TAB_ORDER.add(item);
        return item;
    }
}

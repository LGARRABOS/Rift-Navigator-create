package team.useless.therift.dimension.entity;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.RiftDimension;
import team.useless.therift.dimension.content.TerrainContent;
import team.useless.therift.dimension.world.ReefTerrain;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The seven creatures specific to the reefs, a former seabed (approved by the team on 27 December 2026). Models, textures, loot,
 * texts: tools/make_reef_creatures.py; share of each in the biome: SPAWNS table of tools/make_rift_world.py.
 */
public final class ReefCreatures {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, TheRift.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheRift.MOD_ID);
    private static final Map<Supplier<? extends EntityType<? extends Mob>>, Supplier<AttributeSupplier.Builder>> ATTRIBUTES = new LinkedHashMap<>();
    private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();

    public static final DeferredHolder<EntityType<?>, EntityType<TideGrazer>> TIDE_GRAZER = mob("tide_grazer",
            EntityType.Builder.of(TideGrazer::new, MobCategory.CREATURE).sized(1.1f, 1.0f).clientTrackingRange(10),
            0xF4C496, 0x54E4D4, () -> stats(12, 0.16));
    public static final DeferredHolder<EntityType<?>, EntityType<AirMinnow>> AIR_MINNOW = mob("air_minnow",
            EntityType.Builder.of(AirMinnow::new, MobCategory.AMBIENT).sized(0.4f, 0.4f).clientTrackingRange(6),
            0x4E86D6, 0xE2ECFA, () -> stats(2, 0.2).add(Attributes.FLYING_SPEED, 0.2));
    public static final DeferredHolder<EntityType<?>, EntityType<CoralbackTurtle>> CORALBACK_TURTLE = mob("coralback_turtle",
            EntityType.Builder.of(CoralbackTurtle::new, MobCategory.CREATURE).sized(2.4f, 1.9f).clientTrackingRange(12),
            0xAC6C3E, 0xF06EAA, () -> stats(60, 0.14).add(Attributes.ARMOR, 8).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                    .add(Attributes.STEP_HEIGHT, 2.1).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 0.6));
    public static final DeferredHolder<EntityType<?>, EntityType<MistSeahorse>> MIST_SEAHORSE = mob("mist_seahorse",
            EntityType.Builder.of(MistSeahorse::new, MobCategory.CREATURE).sized(1.0f, 3.1f).clientTrackingRange(10),
            0xB084E6, 0xE2FAFF, () -> stats(14, 0.2).add(Attributes.FLYING_SPEED, 0.11));
    public static final DeferredHolder<EntityType<?>, EntityType<LanternJelly>> LANTERN_JELLY = mob("lantern_jelly",
            EntityType.Builder.of(LanternJelly::new, MobCategory.WATER_AMBIENT).sized(0.75f, 1.4f).clientTrackingRange(6),
            0xFFB040, 0xFFF8CE, () -> stats(5, 0.2));
    public static final DeferredHolder<EntityType<?>, EntityType<RiftMoray>> RIFT_MORAY = mob("rift_moray",
            EntityType.Builder.of(RiftMoray::new, MobCategory.WATER_CREATURE).sized(0.8f, 0.7f).clientTrackingRange(6),
            0x36583E, 0xCCC456, () -> stats(14, 0.2));
    public static final DeferredHolder<EntityType<?>, EntityType<ReefAngelfish>> REEF_ANGELFISH = mob("reef_angelfish",
            EntityType.Builder.of(ReefAngelfish::new, MobCategory.WATER_AMBIENT).sized(0.6f, 0.8f).clientTrackingRange(4),
            0x28BCC8, 0xF4E68C, () -> stats(4, 0.7));

    /** Boss of the reef dungeon and its rematch; never saved, {@code ReefArena} puts them back. */
    public static final DeferredHolder<EntityType<?>, EntityType<ReefHermit>> REEF_HERMIT = mob("reef_hermit",
            EntityType.Builder.of(ReefHermit::new, MobCategory.MONSTER).sized(5.0f, 7.5f).eyeHeight(3f).fireImmune().noSave().clientTrackingRange(12),
            0x7A6A54, 0x6EA04A, () -> boss(200, 5.25));
    public static final DeferredHolder<EntityType<?>, EntityType<DeepHermit>> DEEP_HERMIT = mob("deep_hermit",
            EntityType.Builder.of(DeepHermit::new, MobCategory.MONSTER).sized(7.5f, 11.5f).eyeHeight(5f).fireImmune().noSave().clientTrackingRange(12),
            0x33485C, 0xC88C3C, () -> boss(400, 7.35));
    public static final DeferredHolder<EntityType<?>, EntityType<MossCrab>> MOSS_CRAB = mob("moss_crab",
            EntityType.Builder.of(MossCrab::new, MobCategory.MONSTER).sized(1.2f, 0.8f).clientTrackingRange(8),
            0x5F8A44, 0xD88C64, () -> monster(14, 0.26, 3).add(Attributes.ARMOR, 4).add(Attributes.STEP_HEIGHT, 1.1));
    public static final DeferredHolder<EntityType<?>, EntityType<SpittingJar>> SPITTING_JAR = mob("spitting_jar",
            EntityType.Builder.of(SpittingJar::new, MobCategory.MONSTER).sized(0.95f, 1.4f).clientTrackingRange(8),
            0xA87850, 0x50A0D8, () -> monster(16, 0, 4));
    public static final DeferredHolder<EntityType<?>, EntityType<SpearFish>> SPEAR_FISH = mob("spear_fish",
            EntityType.Builder.of(SpearFish::new, MobCategory.MONSTER).sized(0.9f, 0.6f).clientTrackingRange(8),
            0x3A4C66, 0xF0A030, () -> monster(12, 0.2, 5));
    public static final DeferredHolder<EntityType<?>, EntityType<RollingUrchin>> ROLLING_URCHIN = mob("rolling_urchin",
            EntityType.Builder.of(RollingUrchin::new, MobCategory.MONSTER).sized(0.95f, 0.95f).clientTrackingRange(8),
            0x46305A, 0xE8A050, () -> monster(16, 0.24, 4).add(Attributes.STEP_HEIGHT, 1.1));
    public static final DeferredHolder<EntityType<?>, EntityType<ReefShell>> REEF_SHELL = plain("reef_shell",
            EntityType.Builder.of(ReefShell::new, MobCategory.MISC).sized(1.3f, 1.4f).fireImmune().noSave().noSummon().clientTrackingRange(10), () -> monster(16, 0, 0));
    public static final DeferredHolder<EntityType<?>, EntityType<RollingBoulder>> ROLLING_BOULDER = TYPES.register("rolling_boulder",
            () -> EntityType.Builder.<RollingBoulder>of(RollingBoulder::new, MobCategory.MISC).sized(2.4f, 2.4f).fireImmune().noSave().noSummon()
                    .clientTrackingRange(6).updateInterval(1).build("rolling_boulder"));
    public static final DeferredHolder<EntityType<?>, EntityType<WaterBall>> WATER_BALL = TYPES.register("water_ball",
            () -> EntityType.Builder.<WaterBall>of(WaterBall::new, MobCategory.MISC).sized(0.5f, 0.5f).noSave().noSummon()
                    .clientTrackingRange(6).updateInterval(5).build("water_ball"));

    public static final DeferredItem<Item> RAW_TIDE_GRAZER = food("raw_tide_grazer", 3, 0.3f);
    public static final DeferredItem<Item> COOKED_TIDE_GRAZER = food("cooked_tide_grazer", 8, 0.8f);
    public static final DeferredItem<Item> RAW_REEF_ANGELFISH = food("reef_angelfish", 2, 0.1f);
    public static final DeferredItem<Item> COOKED_REEF_ANGELFISH = food("cooked_reef_angelfish", 6, 0.7f);
    public static final DeferredItem<Item> REEF_ANGELFISH_BUCKET = tab(ITEMS.register("reef_angelfish_bucket",
            () -> new MobBucketItem(REEF_ANGELFISH.get(), TerrainContent.RIFT_WATER.get(), SoundEvents.BUCKET_EMPTY_FISH,
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1))));

    private ReefCreatures() {
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) ->
                ATTRIBUTES.forEach((type, stats) -> event.put(type.get(), stats.get().build())));
        modBus.addListener(ReefCreatures::placements);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == RiftDimension.TAB.getKey()) {
                TAB_ORDER.forEach(item -> event.accept(item.get()));
            }
        });
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        // mostly shores; elsewhere on the island, one time in twenty
        place(event, TIDE_GRAZER.get(), SpawnPlacementTypes.ON_GROUND, 5, (type, level, reason, pos, random) ->
                level.canSeeSky(pos) && (ReefTerrain.sea(pos.getX(), pos.getZ()) > -0.45 || random.nextInt(20) == 0));
        place(event, CORALBACK_TURTLE.get(), SpawnPlacementTypes.ON_GROUND, 1, (type, level, reason, pos, random) -> level.canSeeSky(pos));
        place(event, MIST_SEAHORSE.get(), SpawnPlacementTypes.ON_GROUND, 3, (type, level, reason, pos, random) -> level.canSeeSky(pos));
        place(event, AIR_MINNOW.get(), SpawnPlacementTypes.NO_RESTRICTIONS, 18, (type, level, reason, pos, random) ->
                level.isEmptyBlock(pos) && level.canSeeSky(pos) && overGround(level, pos, 7));
        place(event, LANTERN_JELLY.get(), SpawnPlacementTypes.IN_WATER, 6, (type, level, reason, pos, random) ->
                water(level, pos) && water(level, pos.below(2)) && water(level, pos.above(2)));
        place(event, REEF_ANGELFISH.get(), SpawnPlacementTypes.IN_WATER, 12, (type, level, reason, pos, random) ->
                water(level, pos) && water(level, pos.below()));
        place(event, RIFT_MORAY.get(), SpawnPlacementTypes.IN_WATER, 4, (type, level, reason, pos, random) ->
                RiftMoray.hole(level, pos) != null && !team.useless.therift.dimension.dungeon.DungeonRules.isQuiet(level.getLevel(), pos));
    }

    private static boolean water(ServerLevelAccessor level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER);
    }

    /** At most {@code most} of this species within 64 blocks, for spawns over time (see RiftCreatures.roomFor). */
    private static <T extends Mob> void place(RegisterSpawnPlacementsEvent event, EntityType<T> type, SpawnPlacementType where, int most,
                                              SpawnPlacements.SpawnPredicate<T> rule) {
        event.register(type, where, where == SpawnPlacementTypes.ON_GROUND ? Heightmap.Types.MOTION_BLOCKING_NO_LEAVES : Heightmap.Types.MOTION_BLOCKING,
                (t, level, reason, pos, random) -> MobSpawnType.isSpawner(reason) || rule.test(t, level, reason, pos, random)
                        && (reason != MobSpawnType.NATURAL || level.getLevel().getEntities(t,
                        AABB.ofSize(Vec3.atCenterOf(pos), 128, 128, 128), Entity::isAlive).size() < most),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static boolean overGround(ServerLevelAccessor level, BlockPos pos, int height) {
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

    private static AttributeSupplier.Builder boss(double health, double damage) {
        return stats(health, 0.25).add(Attributes.ATTACK_DAMAGE, damage).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 1.1);
    }

    /** No egg. */
    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> plain(String name, EntityType.Builder<T> builder, Supplier<AttributeSupplier.Builder> stats) {
        final DeferredHolder<EntityType<?>, EntityType<T>> type = TYPES.register(name, () -> builder.build(name));
        ATTRIBUTES.put(type, stats);
        return type;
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

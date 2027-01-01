package team.useless.therift.dimension.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.entity.ReefCreatures;
import team.useless.therift.dimension.entity.RiftCreatures;
import team.useless.therift.dimension.world.RiftWorld;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Fishing in The Rift: any fish caught with a rod there is a rift fish (treasure and junk unchanged). */
public final class RiftFishing extends LootModifier {
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, TheRift.MOD_ID);
    private static final MapCodec<RiftFishing> CODEC =
            RecordCodecBuilder.mapCodec(i -> codecStart(i).apply(i, RiftFishing::new));

    static {
        SERIALIZERS.register("rift_fishing", () -> CODEC);
    }

    private RiftFishing(LootItemCondition[] conditions) {
        super(conditions);
    }

    public static void register(IEventBus modBus) {
        SERIALIZERS.register(modBus);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (RiftWorld.isRift(context.getLevel())) {
            loot.replaceAll(stack -> stack.is(ItemTags.FISHES)
                    ? new ItemStack(fish(context), stack.getCount()) : stack);
        }
        return loot;
    }

    /** In the reefs, the fish of the biome. */
    private static Item fish(LootContext context) {
        final Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        return origin != null && context.getLevel().getBiome(BlockPos.containing(origin)).is(TheRift.id("rift_reefs"))
                ? ReefCreatures.RAW_REEF_ANGELFISH.get() : RiftCreatures.RAW_RIFT_FISH.get();
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}

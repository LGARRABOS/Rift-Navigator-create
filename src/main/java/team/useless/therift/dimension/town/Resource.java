package team.useless.therift.dimension.town;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.AlloyContent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/** What the town reserve keeps, and what an item put into it is worth. The order is that of {@code town.json} and of the save. */
public enum Resource {
    WOOD, STONE, FOOD, METAL, CANVAS;

    private static final TagKey<Item> COBBLES = TagKey.create(Registries.ITEM, TheRift.id("cobblestones")), INGOTS = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:ingots")),
            CANVASES = TagKey.create(Registries.ITEM, TheRift.id("town_canvas")), STONES = TagKey.create(Registries.ITEM, TheRift.id("town_stone"));

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Value of a single item; 0: the reserve does not want it. */
    public double worth(ItemStack stack) {
        if (stack.isEmpty() || stack.isDamageableItem() || stack.isEnchanted()) {
            return 0;
        }
        return switch (this) {
            case WOOD -> stack.is(ItemTags.LOGS) ? 1 : stack.is(ItemTags.PLANKS) ? 0.25 : 0;
            case STONE -> stack.is(STONES) || stack.is(COBBLES) || stack.is(ItemTags.STONE_CRAFTING_MATERIALS) ? 1 : 0;
            case FOOD -> {
                if (BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(TheRift.id("shard_wheat"))) {
                    yield 0.5;
                }
                final var food = stack.get(DataComponents.FOOD);
                yield food == null || !food.effects().isEmpty() ? 0 : food.nutrition() / 4.0;
            }
            case METAL -> stack.is(AlloyContent.RIFT_ALLOY_INGOT.get()) ? 2 : stack.is(INGOTS) ? 1 : 0;
            case CANVAS -> stack.is(CANVASES) || stack.is(ItemTags.WOOL) ? 1 : 0;
        };
    }
}

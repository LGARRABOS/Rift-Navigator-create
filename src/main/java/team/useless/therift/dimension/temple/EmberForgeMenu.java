package team.useless.therift.dimension.temple;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.content.TempleContent;
import team.useless.therift.dimension.content.VillageContent;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;

/** Ember forge: two items, the glider and the grapple, paid for from the player's inventory; no energy or waiting. */
public final class EmberForgeMenu extends AbstractContainerMenu {
    /** @param icon item shown on the screen */
    public record Cost(Supplier<? extends Item> icon, Predicate<ItemStack> is, int count) {
    }

    public record Work(Supplier<? extends Item> result, List<Cost> costs) {
    }

    private static Cost cost(Item item, int count) {
        return new Cost(() -> item, s -> s.is(item), count);
    }

    private static final Cost STRING = new Cost(() -> Items.STRING, s -> s.is(Tags.Items.STRINGS), 2);
    /** Everything is found on the crash island: canvas from the wreck, iron and copper from chests and ores. */
    public static final List<Work> WORKS = List.of(
            new Work(ItemContent.RIFT_GLIDER, List.of(new Cost(() -> VillageContent.AIRSHIP_CANVAS.get().asItem(), EmberForgeMenu::isCanvas, 6),
                    new Cost(() -> Items.STICK, s -> s.is(Tags.Items.RODS_WOODEN), 4), STRING)),
            new Work(ItemContent.RIFT_GRAPPLE, List.of(cost(Items.IRON_INGOT, 6), cost(Items.COPPER_INGOT, 3), STRING)));
    /** Top of the player's inventory. */
    public static final int INVENTORY_Y = 105;

    private final BlockPos pos;
    private final Player player;

    public EmberForgeMenu(int id, Inventory inventory, BlockPos pos) {
        super(TempleContent.FORGE_MENU.get(), id);
        this.pos = pos;
        this.player = inventory.player;
        for (int row = 0; row < 3; row++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inventory, 9 + row * 9 + c, 8 + c * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inventory, c, 8 + c * 18, INVENTORY_Y + 58));
        }
    }

    public static boolean isCanvas(ItemStack stack) {
        return stack.is(VillageContent.AIRSHIP_CANVAS.get().asItem()) || stack.is(VillageContent.WORN_AIRSHIP_CANVAS.get().asItem());
    }

    public int owned(Cost cost) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) {
            n += cost.is().test(stack) ? stack.getCount() : 0;
        }
        return n;
    }

    public boolean affordable(Work work) {
        return player.hasInfiniteMaterials() || work.costs().stream().allMatch(c -> owned(c) >= c.count());
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button < 0 || button >= WORKS.size() || !affordable(WORKS.get(button))) {
            return false;
        }
        final Work work = WORKS.get(button);
        if (!player.level().isClientSide) {
            if (!player.hasInfiniteMaterials()) {
                for (Cost cost : work.costs()) {
                    int left = cost.count();
                    for (ItemStack stack : player.getInventory().items) {
                        if (left > 0 && cost.is().test(stack)) {
                            final int n = Math.min(left, stack.getCount());
                            stack.shrink(n);
                            left -= n;
                        }
                    }
                }
            }
            player.getInventory().placeItemBackInInventory(new ItemStack(work.result().get()));
            player.level().playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7f, 1.1f);
            TheRift.LOGGER.debug("Forge de braise : {}", work.result().get());
            broadcastChanges();
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        final Slot slot = slots.get(index);
        final ItemStack stack = slot.getItem(), before = stack.copy();
        if (stack.isEmpty() || !moveItemStackTo(stack, index < 27 ? 27 : 0, index < 27 ? 36 : 27, false)) {
            return ItemStack.EMPTY;
        }
        slot.setChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockState(pos).is(TempleContent.EMBER_FORGE.get()) && player.canInteractWithBlock(pos, 4);
    }
}

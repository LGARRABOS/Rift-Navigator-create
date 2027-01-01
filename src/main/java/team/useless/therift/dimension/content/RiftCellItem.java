package team.useless.therift.dimension.content;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Rift energy cell: the generator's fuel. It pays for the distance of a jump in charge units (CU). Each jump completely
 * empties the cells it uses; the cell charger fills them.
 */
public class RiftCellItem extends Item {

    /** Capacity of a simple cell. */
    public static final int CAPACITY = 8;
    /** Capacity of a reinforced cell (late game). */
    public static final int REINFORCED_CAPACITY = 32;
    private static final int BAR_COLOR = 0xB45CFF;

    private final int capacity;

    public RiftCellItem(int capacity, Properties properties) {
        super(properties);
        this.capacity = capacity;
    }

    public int capacity() {
        return capacity;
    }

    public static int charge(ItemStack stack) {
        if (!(stack.getItem() instanceof RiftCellItem cell)) {
            return 0;
        }
        return Math.min(cell.capacity, stack.getOrDefault(EnergyContent.CELL_CHARGE.get(), 0));
    }

    public static void setCharge(ItemStack stack, int charge) {
        if (charge <= 0) {
            stack.remove(EnergyContent.CELL_CHARGE.get());
        } else {
            stack.set(EnergyContent.CELL_CHARGE.get(), charge);
        }
    }

    /** A full cell (creative tab, tests). */
    public static ItemStack full(RiftCellItem item) {
        final ItemStack stack = new ItemStack(item);
        setCharge(stack, item.capacity);
        return stack;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * charge(stack) / capacity);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return charge(stack) >= capacity;
    }

    @Override
    public Component getName(ItemStack stack) {
        return charge(stack) == 0
                ? Component.translatable(getDescriptionId() + ".empty")
                : super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.therift.rift_cell.charge", charge(stack), capacity)
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("item.therift.rift_cell.hint").withStyle(ChatFormatting.GRAY));
    }

    /** For display: number of full cells needed to pay {@code cost} CU. */
    public static int cellsFor(int cost) {
        return Mth.positiveCeilDiv(cost, CAPACITY);
    }
}

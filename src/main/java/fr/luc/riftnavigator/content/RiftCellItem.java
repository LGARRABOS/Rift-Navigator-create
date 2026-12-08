package fr.luc.riftnavigator.content;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Cellule d'energie de faille : le carburant du generateur. Elle paie la distance d'un saut en unites de charge (UC).
 * Chaque saut vide entierement les cellules utilisees ; le chargeur de cellules les remplit.
 */
public class RiftCellItem extends Item {

    /** Capacite d'une cellule simple. */
    public static final int CAPACITY = 8;
    /** Capacite d'une cellule renforcee (fin de jeu). */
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
        return Math.min(cell.capacity, stack.getOrDefault(RiftContent.CELL_CHARGE.get(), 0));
    }

    public static void setCharge(ItemStack stack, int charge) {
        if (charge <= 0) {
            stack.remove(RiftContent.CELL_CHARGE.get());
        } else {
            stack.set(RiftContent.CELL_CHARGE.get(), charge);
        }
    }

    /** Une cellule pleine (onglet creatif, tests). */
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
        tooltip.add(Component.translatable("item.riftnavigator.rift_cell.charge", charge(stack), capacity)
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("item.riftnavigator.rift_cell.hint").withStyle(ChatFormatting.GRAY));
    }

    /** Pour l'affichage : nombre de cellules pleines qu'il faut pour payer {@code cost} UC. */
    public static int cellsFor(int cost) {
        return Mth.positiveCeilDiv(cost, CAPACITY);
    }
}

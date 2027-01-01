package team.useless.therift.dimension.bench;

import team.useless.therift.dimension.content.BenchContent;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.machine.MachineRecipe;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper;

/** A specialised bench: only the player's inventory, the recipes are in the screen. */
public final class BenchMenu extends AbstractContainerMenu {
    /** Top left corner of the inventory in the window. */
    public static final int INVENTORY_X = 8, INVENTORY_Y = 135;

    private final Bench bench;
    private final BlockPos pos;
    private final Player player;

    public BenchMenu(int id, Inventory inventory, Bench bench, BlockPos pos) {
        super(BenchContent.MENU.get(), id);
        this.bench = bench;
        this.pos = pos;
        this.player = inventory.player;
        for (int row = 0; row < 3; row++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inventory, 9 + row * 9 + c, INVENTORY_X + c * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inventory, c, INVENTORY_X + c * 18, INVENTORY_Y + 58));
        }
    }

    public BenchMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, Bench.STREAM_CODEC.decode(data), data.readBlockPos());
    }

    public Bench bench() {
        return bench;
    }

    /** How many of this material the player carries. */
    public int owned(SizedIngredient material) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) {
            n += material.ingredient().test(stack) ? stack.getCount() : 0;
        }
        return n;
    }

    /** What to take from each slot of the inventory, or {@code null} if something is missing. */
    @Nullable
    private int[] plan(BenchRecipe recipe) {
        final Inventory inventory = player.getInventory();
        return MachineRecipe.match(recipe.ingredients(), new PlayerMainInvWrapper(inventory), inventory.items.size(), false);
    }

    /** Whether the blueprint this recipe asks for is on the bench, or in the player's inventory. */
    public boolean knows(BenchRecipe recipe) {
        return recipe.blueprint().isEmpty() || player.level().getBlockEntity(pos) instanceof MechanicBenchBlock.Board board && board.pinned().contains(recipe.blueprint().get())
                || player.getInventory().items.stream().anyMatch(s -> recipe.blueprint().get().equals(s.get(ItemContent.BLUEPRINT_MACHINE.get())));
    }

    public boolean affordable(BenchRecipe recipe) {
        return player.hasInfiniteMaterials() || knows(recipe) && recipe.ingredients().stream().allMatch(m -> owned(m) >= m.count()) && plan(recipe) != null;
    }

    /** One item, paid from the inventory. */
    public void craft(ServerPlayer player, ResourceLocation id) {
        if (!stillValid(player) || player.isSpectator()
                || !(player.level().getRecipeManager().byKey(id).map(net.minecraft.world.item.crafting.RecipeHolder::value).orElse(null) instanceof BenchRecipe recipe)
                || recipe.bench() != bench) {
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            final int[] used = knows(recipe) && recipe.ingredients().stream().allMatch(m -> owned(m) >= m.count()) ? plan(recipe) : null;
            if (used == null) {
                return;
            }
            for (int slot = 0; slot < used.length; slot++) {
                final ItemStack stack = player.getInventory().items.get(slot);
                if (used[slot] > 0) {
                    final ItemStack left = stack.hasCraftingRemainingItem() ? stack.getCraftingRemainingItem().copyWithCount(used[slot]) : ItemStack.EMPTY;
                    stack.shrink(used[slot]);
                    if (!left.isEmpty()) {
                        player.getInventory().placeItemBackInInventory(left);
                    }
                }
            }
        }
        final ItemStack made = recipe.result().copy();
        // statistics, advancements and other mods, as at a crafting table
        made.onCraftedBy(player.level(), player, made.getCount());
        EventHooks.firePlayerCraftingEvent(player, made, player.getInventory());
        player.getInventory().placeItemBackInInventory(made);
        final SoundEvent sound = switch (bench) {
            case CASTAWAY -> SoundEvents.VILLAGER_WORK_FLETCHER;
            case FORGE -> SoundEvents.ANVIL_USE;
            case NAVIGATION -> SoundEvents.VILLAGER_WORK_CARTOGRAPHER;
            case MECHANIC -> SoundEvents.SMITHING_TABLE_USE;
        };
        player.level().playSound(null, pos, sound, SoundSource.BLOCKS, bench == Bench.FORGE ? 0.35f : 0.8f, 1.1f + player.getRandom().nextFloat() * 0.2f);
        broadcastChanges();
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
        final Block block = player.level().getBlockState(pos).getBlock();
        return block instanceof BenchBlock found && found.bench() == bench && player.canInteractWithBlock(pos, 4);
    }
}

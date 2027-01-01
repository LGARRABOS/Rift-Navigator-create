package team.useless.therift.dimension.bench;

import team.useless.therift.dimension.content.BenchContent;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.machine.MachineRecipe;
import team.useless.therift.dimension.network.BenchStockPayload;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper;
import net.neoforged.neoforge.network.PacketDistributor;

/** A specialised bench: only the player's inventory, and the chests nearby from level 2 on; the recipes are in the screen. */
public final class BenchMenu extends AbstractContainerMenu {
    /** Top left corner of the inventory in the window. */
    public static final int INVENTORY_X = 8, INVENTORY_Y = 135, MAX_BATCH = 64;

    private final Bench bench;
    private final BlockPos pos;
    private final Player player;
    /** Chests nearby: what they hold, and what the client knows of it. */
    private NonNullList<ItemStack> stock = NonNullList.create(), sent = NonNullList.create();
    private int age;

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

    /** Level of the bench, 1 if it is gone. */
    public int benchLevel() {
        final BlockState state = player.level().getBlockState(pos);
        return state.hasProperty(BenchBlock.LEVEL) ? state.getValue(BenchBlock.LEVEL) : 1;
    }

    /** How many of this material the player carries, or the chests nearby hold. */
    public int owned(SizedIngredient material) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) {
            n += material.ingredient().test(stack) ? stack.getCount() : 0;
        }
        for (ItemStack stack : stock) {
            n += material.ingredient().test(stack) ? stack.getCount() : 0;
        }
        return n;
    }

    /** What the chests nearby hold, seen from the client. */
    public void receive(NonNullList<ItemStack> stock) {
        this.stock = stock;
    }

    /** Changes each time the chests nearby do. */
    public Object stock() {
        return stock;
    }

    /** What to take from each slot of the inventory, then of the chests, or {@code null} if something is missing. */
    @Nullable
    private int[] plan(BenchRecipe recipe, IItemHandler items) {
        return recipe.ingredients().stream().allMatch(m -> owned(m) >= m.count()) ? MachineRecipe.match(recipe.ingredients(), items, items.getSlots(), false) : null;
    }

    /** Whether the blueprint this recipe asks for is on the bench, or in the player's inventory. */
    public boolean knows(BenchRecipe recipe) {
        return recipe.blueprint().isEmpty() || player.level().getBlockEntity(pos) instanceof MechanicBenchBlock.Board board && board.pinned().contains(recipe.blueprint().get())
                || player.getInventory().items.stream().anyMatch(s -> recipe.blueprint().get().equals(s.get(ItemContent.BLUEPRINT_MACHINE.get())));
    }

    private boolean allowed(BenchRecipe recipe) {
        return player.hasInfiniteMaterials() || knows(recipe) && benchLevel() >= recipe.level();
    }

    public boolean affordable(BenchRecipe recipe) {
        return player.hasInfiniteMaterials() || allowed(recipe)
                && plan(recipe, new CombinedInvWrapper(new PlayerMainInvWrapper(player.getInventory()), new ItemStackHandler(stock))) != null;
    }

    /** One item, or several from level 3 on, paid from the inventory and the chests nearby. */
    public void craft(ServerPlayer player, ResourceLocation id, int times) {
        if (!stillValid(player) || player.isSpectator()
                || !(player.level().getRecipeManager().byKey(id).map(net.minecraft.world.item.crafting.RecipeHolder::value).orElse(null) instanceof BenchRecipe recipe)
                || recipe.bench() != bench || !allowed(recipe)) {
            return;
        }
        final List<Container> chests = chests();
        final Inventory inventory = player.getInventory();
        int made = 0;
        for (final int most = benchLevel() < BenchBlock.BATCH_LEVEL ? 1 : Mth.clamp(times, 1, MAX_BATCH); made < most; made++) {
            // a batch stops when the bag is full; a single item may fall at the player's feet
            if (made > 0 && inventory.getFreeSlot() < 0 && inventory.getSlotWithRemainingSpace(recipe.result()) < 0 || !craft(player, recipe, chests)) {
                break;
            }
        }
        if (made == 0) {
            return;
        }
        final SoundEvent sound = switch (bench) {
            case CASTAWAY -> SoundEvents.VILLAGER_WORK_FLETCHER;
            case FORGE -> SoundEvents.ANVIL_USE;
            case NAVIGATION -> SoundEvents.VILLAGER_WORK_CARTOGRAPHER;
            case MECHANIC -> SoundEvents.SMITHING_TABLE_USE;
        };
        player.level().playSound(null, pos, sound, SoundSource.BLOCKS, bench == Bench.FORGE ? 0.35f : 0.8f, 1.1f + player.getRandom().nextFloat() * 0.2f);
        refresh(chests);
        broadcastChanges();
    }

    private boolean craft(ServerPlayer player, BenchRecipe recipe, List<Container> chests) {
        final ItemStack made = recipe.result().copy();
        if (!player.hasInfiniteMaterials()) {
            final IItemHandlerModifiable[] all = new IItemHandlerModifiable[chests.size() + 1];
            all[0] = new PlayerMainInvWrapper(player.getInventory());
            for (int i = 0; i < chests.size(); i++) {
                all[i + 1] = new InvWrapper(chests.get(i));
            }
            final CombinedInvWrapper items = new CombinedInvWrapper(all);
            stock = BenchStock.merged(chests);
            final int[] used = plan(recipe, items);
            if (used == null) {
                return false;
            }
            for (int slot = 0; slot < used.length; slot++) {
                if (used[slot] == 0) {
                    continue;
                }
                final ItemStack taken = items.extractItem(slot, used[slot], false);
                improve(taken, made);
                if (taken.hasCraftingRemainingItem()) {
                    player.getInventory().placeItemBackInInventory(taken.getCraftingRemainingItem().copyWithCount(taken.getCount()));
                }
            }
        }
        // statistics, advancements and other mods, as at a crafting table
        made.onCraftedBy(player.level(), player, made.getCount());
        EventHooks.firePlayerCraftingEvent(player, made, player.getInventory());
        player.getInventory().placeItemBackInInventory(made);
        return true;
    }

    /** A piece of gear made from another one keeps its enchantments, its name and its trim. */
    private static void improve(ItemStack from, ItemStack made) {
        if (from.isDamageableItem() && made.isDamageableItem()) {
            final DataComponentPatch patch = from.getComponentsPatch();
            for (DataComponentType<?> type : List.of(DataComponents.ENCHANTMENTS, DataComponents.CUSTOM_NAME, DataComponents.REPAIR_COST, DataComponents.TRIM)) {
                keep(type, patch, made);
            }
        }
    }

    private static <T> void keep(DataComponentType<T> type, DataComponentPatch patch, ItemStack made) {
        final Optional<? extends T> value = patch.get(type);
        if (value != null && value.isPresent()) {
            made.set(type, value.get());
        }
    }

    private List<Container> chests() {
        return benchLevel() < BenchBlock.CHESTS_LEVEL ? List.of() : BenchStock.around(player.level(), pos);
    }

    private void refresh(List<Container> chests) {
        final NonNullList<ItemStack> now = BenchStock.merged(chests);
        stock = now;
        if (!ItemStack.listMatches(now, sent)) {
            sent = now;
            PacketDistributor.sendToPlayer((ServerPlayer) player, new BenchStockPayload(containerId, now));
        }
    }

    /** Called every tick on the server. */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player instanceof ServerPlayer && age++ % 10 == 1) {
            refresh(chests());
        }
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

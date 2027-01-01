package team.useless.therift.dimension.machine;

import team.useless.therift.dimension.content.MachineContent;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Recipe machine: crusher, press, mixer (4-bucket tank) and workshop. Energy is paid as the work goes on; the
 * ingredients are taken only at the end, in one go with the output of the results: nothing to duplicate or lose by
 * removing them midway.
 */
public class ProcessorBlockEntity extends MachineBlockEntity {
    private static final int CAPACITY = 1000;
    public static final int TANK = 4000;

    private final FluidTank tank = new FluidTank(TANK) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            dirty = true;
        }
    };
    private boolean dirty = true;
    /** Workshop: the only item to make, chosen in its screen; air: whatever the ingredients give. */
    private Item model = Items.AIR;
    /** Recipes that give the model, read again with the data. */
    @Nullable
    private List<RecipeHolder<MachineRecipe>> modelRecipes;
    @Nullable
    private Object readFrom;
    @Nullable
    private MachineRecipes.Found found;
    private boolean fits;
    private int progress;
    /** Recipe started, kept when saving so as to resume at the same point. */
    private String recipeId = "";

    public ProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.PROCESSOR_BE.get(), pos, state, MachineContent.kindOf(state));
    }

    @Override
    public int capacity() {
        return CAPACITY;
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        if (level == null || model == Items.AIR) {
            return level == null || MachineRecipes.uses(kind(), level, stack);
        }
        // a hopper must not fill every slot with a single ingredient
        for (RecipeHolder<MachineRecipe> recipe : modelRecipes()) {
            final int share = kind().inputs / recipe.value().ingredients().size();
            for (SizedIngredient ingredient : recipe.value().ingredients()) {
                if (ingredient.ingredient().test(stack)) {
                    int others = 0;
                    for (int i = 0; i < kind().inputs; i++) {
                        others += i != slot && ingredient.ingredient().test(items.getStackInSlot(i)) ? 1 : 0;
                    }
                    if (others < share) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private List<RecipeHolder<MachineRecipe>> modelRecipes() {
        final Object now = level.getRecipeManager().getRecipes();
        if (modelRecipes == null || readFrom != now) {
            modelRecipes = MachineRecipes.giving(level, model);
            readFrom = now;
        }
        return modelRecipes;
    }

    /** Workshop: only make this item from now on, nothing in particular if it is empty. False if no recipe gives it. */
    public boolean setModel(ItemStack wanted) {
        if (kind() != MachineKind.WORKSHOP || !wanted.isEmpty() && MachineRecipes.giving(level, wanted.getItem()).isEmpty()) {
            return false;
        }
        model = wanted.getItem();
        modelRecipes = null;
        dirty = true;
        setChanged();
        return true;
    }

    @Override
    protected void contentsChanged() {
        dirty = true;
    }

    @Override
    public IFluidHandler tank() {
        return kind() == MachineKind.MIXER ? tank : null;
    }

    @Override
    protected boolean work() {
        if (energy < CAPACITY && kind() == MachineKind.WORKSHOP && level.getGameTime() % 20 == 0
                && team.useless.therift.dimension.dungeon.DungeonHeart.isForge(level, worldPosition)) {
            energy = CAPACITY;
        }
        if (dirty) {
            dirty = false;
            found = model == Items.AIR ? MachineRecipes.find(kind(), level, items, tank.getFluid()) : MachineRecipes.find(modelRecipes(), items);
            final String id = found == null ? "" : found.recipe().id().toString();
            if (!id.equals(recipeId)) {
                recipeId = id;
                progress = 0;
                setChanged();
            }
            fits = found != null && finish(true);
        }
        if (found == null) {
            status = empty() ? MachineStatus.IDLE : MachineStatus.NO_RECIPE;
            return false;
        }
        if (!fits) {
            status = MachineStatus.OUTPUT_FULL;
            return false;
        }
        final MachineRecipe recipe = found.recipe().value();
        final int due = (int) ((long) recipe.energy() * (progress + 1) / recipe.duration()
                - (long) recipe.energy() * progress / recipe.duration());
        if (energy < due) {
            status = MachineStatus.NO_ENERGY;
            return false;
        }
        energy -= due;
        status = MachineStatus.WORKING;
        if (++progress >= recipe.duration()) {
            finish(false);
            progress = 0;
        }
        return true;
    }

    private boolean empty() {
        for (int i = 0; i < kind().inputs; i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Takes the ingredients and outputs the results. In simulation, says whether the largest possible result would fit,
     * ingredient remainders included (empty bucket, blueprint).
     */
    private boolean finish(boolean simulate) {
        final MachineRecipe recipe = found.recipe().value();
        final int[] used = found.used();
        final List<ItemStack> out = new ArrayList<>();
        for (MachineRecipe.Result result : recipe.results()) {
            int count = result.stack().getCount();
            if (!simulate && result.chance() < 1f) {
                int kept = 0;
                for (int i = 0; i < count; i++) {
                    kept += level.random.nextFloat() < result.chance() ? 1 : 0;
                }
                count = kept;
            }
            if (count > 0) {
                out.add(result.stack().copyWithCount(count));
            }
        }
        for (int i = 0; i < used.length; i++) {
            final ItemStack stack = items.getStackInSlot(i);
            if (used[i] > 0 && stack.hasCraftingRemainingItem()) {
                final ItemStack rest = stack.getCraftingRemainingItem();
                out.add(rest.copyWithCount(rest.getCount() * used[i]));
            }
        }
        // tank
        final int drained = recipe.fluid().map(f -> f.amount()).orElse(0);
        final FluidStack fluidOut = recipe.fluidResult();
        final FluidTank after = new FluidTank(TANK);
        after.setFluid(tank.getFluid().copyWithAmount(tank.getFluidAmount() - drained));
        if (!fluidOut.isEmpty() && after.fill(fluidOut.copy(), IFluidHandler.FluidAction.EXECUTE) < fluidOut.getAmount()) {
            return false;
        }
        // outputs
        final int inputs = kind().inputs, outputs = kind().outputs;
        final ItemStackHandler test = new ItemStackHandler(outputs);
        for (int i = 0; i < outputs; i++) {
            test.setStackInSlot(i, items.getStackInSlot(inputs + i).copy());
        }
        for (ItemStack stack : out) {
            ItemStack rest = stack;
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i < outputs && !rest.isEmpty(); i++) {
                    if (test.getStackInSlot(i).isEmpty() == (pass == 1)) {
                        rest = test.insertItem(i, rest, false);
                    }
                }
            }
            if (!rest.isEmpty()) {
                return false;
            }
        }
        if (!simulate) {
            for (int i = 0; i < used.length; i++) {
                items.extractItem(i, used[i], false);
            }
            for (int i = 0; i < outputs; i++) {
                items.setStackInSlot(inputs + i, test.getStackInSlot(i));
            }
            if (drained > 0 || !fluidOut.isEmpty()) {
                tank.setFluid(after.getFluid());
                setChanged();
            }
            dirty = true;
        }
        return true;
    }

    @Override
    protected int progress() {
        return found == null ? 0 : (int) (1000L * progress / found.recipe().value().duration());
    }

    /** Tank: amount and fluid. Workshop: the item to make, in two halves. */
    @Override
    protected int extra(int index) {
        if (kind() == MachineKind.WORKSHOP) {
            final int id = BuiltInRegistries.ITEM.getId(model);
            return index == 1 ? id & 0x7FFF : index == 2 ? id >> 15 : 0;
        }
        return switch (index) {
            case 1 -> tank.getFluidAmount();
            case 2 -> tank.isEmpty() ? 0 : BuiltInRegistries.FLUID.getId(tank.getFluid().getFluid());
            default -> 0;
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("progress", progress);
        tag.putString("recipe", recipeId);
        if (model != Items.AIR) {
            tag.putString("model", BuiltInRegistries.ITEM.getKey(model).toString());
        }
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        final ResourceLocation wanted = ResourceLocation.tryParse(tag.getString("model"));
        model = wanted == null ? Items.AIR : BuiltInRegistries.ITEM.get(wanted);
        modelRecipes = null;
        if (tag.contains("items")) {
            progress = tag.getInt("progress");
            recipeId = tag.getString("recipe");
            tank.readFromNBT(registries, tag.getCompound("tank"));
            dirty = true;
        }
    }
}

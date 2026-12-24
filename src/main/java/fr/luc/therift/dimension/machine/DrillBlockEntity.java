package fr.luc.therift.dimension.machine;

import com.mojang.authlib.GameProfile;
import fr.luc.therift.dimension.DimensionConfig;
import fr.luc.therift.dimension.content.MachineContent;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Foreuse de faille : casse le bloc devant elle comme une pioche en fer, au nom du joueur qui l'a posee (zones protegees
 * respectees). Les objets vont dans son inventaire, puis dans le conteneur derriere elle. Pleine, elle s'arrete ; ce qui
 * ne tenait pas attend dans {@link #waiting}, rien n'est perdu. Elle laisse les blocs a contenu (coffres, machines).
 */
public class DrillBlockEntity extends MachineBlockEntity {
    private static final GameProfile NOBODY = new GameProfile(UUID.fromString("7e1f2c50-6a0e-4b0e-9d5b-3f0a4c1f7d11"), "[Rift Drill]");
    private static final int CAPACITY = 4000;

    @Nullable
    private GameProfile owner;
    private final List<ItemStack> waiting = new ArrayList<>();
    private int progress;
    private int duration = 1;
    private int cost;
    /** Bloc en cours, pour recommencer s'il change. */
    @Nullable
    private BlockState target;
    private int pause;

    public DrillBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.DRILL_BE.get(), pos, state, MachineKind.DRILL);
    }

    public void setOwner(Player player) {
        owner = player.getGameProfile();
        setChanged();
    }

    @Override
    public int capacity() {
        return CAPACITY;
    }

    @Override
    protected int progress() {
        return progress * 1000 / duration;
    }

    @Override
    protected boolean work() {
        final ServerLevel server = (ServerLevel) level;
        if (server.getGameTime() % 8 == 0) {
            pushBehind(server);
        }
        if (!store()) {
            status = MachineStatus.OUTPUT_FULL;
            return false;
        }
        if (pause > 0) {
            pause--;
            return false;
        }
        final Direction facing = getBlockState().getValue(DirectionalBlock.FACING);
        final BlockPos pos = worldPosition.relative(facing);
        if (!server.isLoaded(pos)) {
            status = MachineStatus.IDLE;
            return false;
        }
        final BlockState state = server.getBlockState(pos);
        if (state != target) {
            stopCracks(server, pos);
            target = state;
            progress = 0;
            if (!state.isAir()) {
                final float hardness = Math.max(0, state.getDestroySpeed(server, pos));
                cost = Math.round((DimensionConfig.DRILL_BASE.get().floatValue() + DimensionConfig.DRILL_HARDNESS.get().floatValue()
                        * hardness) * 1000);
                duration = 20 + Math.round(10 * hardness);
            }
        }
        if (state.isAir() || state.getBlock() instanceof LiquidBlock) {
            status = MachineStatus.IDLE;
            return false;
        }
        final ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        if (state.getDestroySpeed(server, pos) < 0 || state.hasBlockEntity()
                || state.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(state)) {
            status = MachineStatus.BLOCKED;
            return false;
        }
        final int due = (int) ((long) cost * (progress + 1) / duration - (long) cost * progress / duration);
        if (energy < due) {
            status = MachineStatus.NO_ENERGY;
            return false;
        }
        if (progress == 0 && !allowed(server, pos, state)) {
            status = MachineStatus.BLOCKED;
            pause = 40;
            return false;
        }
        energy -= due;
        status = MachineStatus.WORKING;
        progress++;
        if (progress % 4 == 0) {
            server.destroyBlockProgress(crackId(), pos, progress * 10 / duration);
        }
        if (progress >= duration) {
            progress = 0;
            stopCracks(server, pos);
            // le droit de casser est revu au dernier moment : la zone a pu etre protegee entre-temps
            if (allowed(server, pos, state)) {
                waiting.addAll(Block.getDrops(state, server, pos, null, player(server), tool));
                server.destroyBlock(pos, false, player(server));
                store();
            }
            target = null;
        }
        return true;
    }

    private int crackId() {
        return -1 - Math.floorMod(worldPosition.hashCode(), Integer.MAX_VALUE);
    }

    private void stopCracks(ServerLevel server, BlockPos pos) {
        server.destroyBlockProgress(crackId(), pos, -1);
    }

    private FakePlayer player(ServerLevel server) {
        final FakePlayer player = FakePlayerFactory.get(server, owner == null ? NOBODY : owner);
        player.setPos(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5);
        return player;
    }

    private boolean allowed(ServerLevel server, BlockPos pos, BlockState state) {
        final FakePlayer player = player(server);
        return !server.getServer().isUnderSpawnProtection(server, pos, player) && !fr.luc.therift.dimension.dungeon.DungeonRules.isProtected(server, pos) && server.getWorldBorder().isWithinBounds(pos)
                && !CommonHooks.fireBlockBreak(server, GameType.SURVIVAL, player, pos, state).isCanceled();
    }

    /** Range ce qui attend ; vrai si tout est range. */
    private boolean store() {
        if (waiting.isEmpty()) {
            return true;
        }
        waiting.replaceAll(stack -> ItemHandlerHelper.insertItemStacked(items, stack, false));
        waiting.removeIf(ItemStack::isEmpty);
        setChanged();
        return waiting.isEmpty();
    }

    private void pushBehind(ServerLevel server) {
        final Direction facing = getBlockState().getValue(DirectionalBlock.FACING);
        final BlockPos behind = worldPosition.relative(facing.getOpposite());
        if (!server.isLoaded(behind)) {
            return;
        }
        final IItemHandler container = server.getCapability(Capabilities.ItemHandler.BLOCK, behind, facing);
        if (container == null) {
            return;
        }
        for (int i = 0; i < items.getSlots(); i++) {
            final ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                final ItemStack rest = ItemHandlerHelper.insertItemStacked(container, stack.copy(), false);
                if (rest.getCount() != stack.getCount()) {
                    items.setStackInSlot(i, rest);
                    return;
                }
            }
        }
    }

    /** Assemblage en vaisseau : ce qui attend est deja dans la copie, comme l'inventaire. */
    @Override
    public void clearContent() {
        super.clearContent();
        waiting.clear();
    }

    @Override
    public void dropContents() {
        super.dropContents();
        waiting.forEach(stack -> Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack));
        waiting.clear();
        stopCracks((ServerLevel) level, worldPosition.relative(getBlockState().getValue(DirectionalBlock.FACING)));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) {
            tag.putUUID("owner", owner.getId());
            tag.putString("owner_name", owner.getName());
        }
        final ListTag list = new ListTag();
        waiting.forEach(stack -> list.add(stack.save(registries)));
        tag.put("waiting", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasUUID("owner")) {
            owner = new GameProfile(tag.getUUID("owner"), tag.getString("owner_name"));
        }
        waiting.clear();
        for (Tag entry : tag.getList("waiting", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, entry).ifPresent(waiting::add);
        }
    }
}

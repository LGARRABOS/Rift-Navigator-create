package fr.luc.therift.navigation.content;

import fr.luc.therift.dimension.content.RiftCellItem;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import fr.luc.therift.navigation.jump.JumpCost;
import fr.luc.therift.navigation.jump.JumpService;

import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Generateur de faille : le « moteur » du saut. Il porte les cellules d'energie et la charge en rotation ;
 * la navigation (ancres, selection, saut) est sur la console de navigation du meme vaisseau.
 * <p>
 * C'est un bloc cinetique de Create : pendant la charge, il impose au reseau une charge de stress fixe
 * (16 384 SU par defaut, quelle que soit la vitesse) et accumule l'energie demandee. En surcharge ou sans
 * rotation, la charge se met en pause. Il emet un signal redstone pendant la charge (pour liberer les volants).
 */
public class RiftGeneratorBlockEntity extends KineticBlockEntity implements net.minecraft.world.Clearable {

    /** Logements de cellules d'energie (une cellule par logement), accessibles aussi aux entonnoirs. */
    public static final int CELL_SLOTS = 12;
    private final ItemStackHandler cells = new ItemStackHandler(CELL_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof RiftCellItem;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };

    // --- Charge en rotation ---
    private boolean charging;
    @Nullable
    private UUID chargeTarget;
    @Nullable
    private UUID chargeStarter;
    /** Energie demandee et accumulee, en SU.s. */
    private double chargeRequired;
    private double chargeStored;
    private boolean stressDirty;
    private int chargeTicks;

    public RiftGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(RiftContent.GENERATOR_BE.get(), pos, state);
    }

    public boolean isCharging() {
        return charging;
    }

    @Nullable
    public UUID chargeTarget() {
        return chargeTarget;
    }

    public double chargeRequired() {
        return chargeRequired;
    }

    public double chargeStored() {
        return chargeStored;
    }

    /** Lance la charge vers une ancre (les verifications sont faites par JumpService). */
    public void startCharge(UUID anchor, double required, @Nullable UUID player) {
        charging = true;
        chargeTarget = anchor;
        chargeStarter = player;
        chargeRequired = required;
        chargeStored = 0;
        chargeTicks = 0;
        onChargeStateChanged();
    }

    /** Arrete la charge. L'energie deja aspiree est perdue ; les cellules n'ont pas ete touchees. */
    public void stopCharge() {
        if (!charging) {
            return;
        }
        charging = false;
        chargeTarget = null;
        chargeRequired = 0;
        chargeStored = 0;
        onChargeStateChanged();
    }

    private void onChargeStateChanged() {
        stressDirty = true;
        setChanged();
        if (level != null && !level.isClientSide) {
            final BlockState state = getBlockState();
            if (state.hasProperty(RiftGeneratorBlock.CHARGING) && state.getValue(RiftGeneratorBlock.CHARGING) != charging) {
                level.setBlock(worldPosition, state.setValue(RiftGeneratorBlock.CHARGING, charging), Block.UPDATE_ALL);
            }
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            sendData();
        }
    }

    /** Joueur qui a lance la charge (pour les messages), s'il est en ligne. */
    @Nullable
    public ServerPlayer chargeStarter() {
        if (chargeStarter == null || !(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return serverLevel.getServer().getPlayerList().getPlayer(chargeStarter);
    }

    @Override
    public float calculateStressApplied() {
        final float speed = Math.abs(getTheoreticalSpeed());
        final float impact = charging && speed > 0 && level != null && !level.isClientSide
                ? JumpCost.chargeStress() / speed : (level != null && level.isClientSide ? lastStressApplied : 0f);
        lastStressApplied = impact;
        return impact;
    }

    @Override
    public void initialize() {
        super.initialize();
        stressDirty = true;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        final boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        if (!charging) {
            return added;
        }
        tooltip.add(Component.literal("    ").append(Component.translatable("goggles.therift.generator.charging",
                JumpService.kilo(chargeStored), JumpService.kilo(chargeRequired)).withStyle(ChatFormatting.LIGHT_PURPLE)));
        return true;
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        // La charge de stress par tr/min depend de la vitesse : on la recalcule au prochain tick.
        stressDirty = true;
    }

    /** Bourdonnement de charge, plus aigu a mesure que la charge monte ; muet en pause (surcharge). */
    private void clientSound() {
        final var state = getBlockState();
        if (!state.hasProperty(RiftGeneratorBlock.CHARGING) || !state.getValue(RiftGeneratorBlock.CHARGING)
                || getSpeed() == 0) {
            return;
        }
        final double fraction = chargeRequired <= 0 ? 0 : Math.min(1.0, chargeStored / chargeRequired);
        final net.minecraft.world.phys.Vec3 pos = dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(level,
                net.minecraft.world.phys.Vec3.atCenterOf(worldPosition));
        fr.luc.therift.navigation.client.ClientHooks.loop(this, RiftSounds.GENERATOR_CHARGE_LOOP.get(), pos, 1.2f,
                (float) (0.8 + 0.6 * fraction));
    }

    @Override
    public void tick() {
        super.tick();
        if (level != null && level.isClientSide) {
            clientSound();
            return;
        }
        if (level == null) {
            return;
        }
        if (stressDirty) {
            stressDirty = false;
            if (hasNetwork()) {
                getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
            }
        }
        if (!charging) {
            return;
        }
        // getSpeed() vaut 0 en surcharge : la charge est alors en pause.
        if (getSpeed() != 0) {
            chargeStored = Math.min(chargeRequired, chargeStored + JumpCost.chargeStress() / 20.0);
            setChanged();
        }
        chargeTicks++;
        if (chargeTicks % 10 == 0) {
            sendData();
        }
        if (chargeStored >= chargeRequired) {
            JumpService.completeCharge(this);
        } else if (chargeTicks % 20 == 0) {
            JumpService.checkCharge(this);
        }
    }

    /** Le vaisseau Sable qui porte ce generateur, ou null s'il est pose au sol. */
    @Nullable
    public ServerSubLevel ship() {
        final SubLevel subLevel = level == null || level.isClientSide ? null : Sable.HELPER.getContaining(this);
        return subLevel instanceof ServerSubLevel server && !server.isRemoved() ? server : null;
    }

    public ItemStackHandler cells() {
        return cells;
    }

    /**
     * Vide les logements sans rien lacher. Appele par Sable a l'assemblage d'un vaisseau (apres copie de l'entite de
     * bloc dans le plot) et par {@code /setblock} : sans cela, {@code onRemove} lachait les cellules en plus de la
     * copie (duplication).
     */
    @Override
    public void clearContent() {
        for (int i = 0; i < cells.getSlots(); i++) {
            cells.setStackInSlot(i, net.minecraft.world.item.ItemStack.EMPTY);
        }
    }

    /** Charge totale des cellules, en UC. */
    public int totalCharge() {
        int total = 0;
        for (int i = 0; i < cells.getSlots(); i++) {
            total += RiftCellItem.charge(cells.getStackInSlot(i));
        }
        return total;
    }

    /** Capacite totale des cellules presentes, en UC. */
    public int totalCapacity() {
        int total = 0;
        for (int i = 0; i < cells.getSlots(); i++) {
            if (cells.getStackInSlot(i).getItem() instanceof RiftCellItem cell) {
                total += cell.capacity();
            }
        }
        return total;
    }

    /** Logements dans l'ordre ou un saut les vide : les cellules les moins chargees d'abord. */
    private Integer[] drainOrder() {
        final Integer[] order = new Integer[cells.getSlots()];
        java.util.Arrays.setAll(order, i -> i);
        java.util.Arrays.sort(order, java.util.Comparator.comparingInt(i -> RiftCellItem.charge(cells.getStackInSlot(i))));
        return order;
    }

    /**
     * UC vraiment retirees par {@link #drain} pour un saut a {@code cost} UC : les cellules se vident entieres, donc une
     * cellule renforcee peut en donner plus que le prix. Le prix lui-meme si la charge ne suffit pas.
     */
    public int billed(int cost) {
        if (totalCharge() < cost) {
            return cost;
        }
        int paid = 0;
        for (int i : drainOrder()) {
            if (paid >= cost) {
                break;
            }
            paid += RiftCellItem.charge(cells.getStackInSlot(i));
        }
        return paid;
    }

    /**
     * Vide entierement les cellules utilisees pour payer {@code cost} UC, en commencant par les moins chargees
     * pour limiter le gaspillage. Renvoie une copie des cellules d'avant, pour annuler si le saut echoue,
     * ou null si la charge ne suffit pas (rien n'est alors consomme).
     */
    @Nullable
    public ItemStack[] drain(int cost) {
        if (totalCharge() < cost) {
            return null;
        }
        final ItemStack[] before = new ItemStack[cells.getSlots()];
        final Integer[] order = drainOrder();
        for (int i = 0; i < before.length; i++) {
            before[i] = cells.getStackInSlot(i).copy();
        }
        int paid = 0;
        for (int i : order) {
            if (paid >= cost) {
                break;
            }
            final int charge = RiftCellItem.charge(before[i]);
            if (charge <= 0) {
                continue;
            }
            final ItemStack emptied = before[i].copy();
            RiftCellItem.setCharge(emptied, 0);
            cells.setStackInSlot(i, emptied);
            paid += charge;
        }
        return before;
    }

    public void restoreCells(ItemStack[] before) {
        for (int i = 0; i < before.length; i++) {
            cells.setStackInSlot(i, before[i]);
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("charging", charging);
        if (charging) {
            tag.putDouble("chargeRequired", chargeRequired);
            tag.putDouble("chargeStored", chargeStored);
            if (chargeTarget != null) {
                tag.putUUID("chargeTarget", chargeTarget);
            }
            if (chargeStarter != null) {
                tag.putUUID("chargeStarter", chargeStarter);
            }
        }
        if (clientPacket) {
            return;
        }
        tag.put("cells", cells.serializeNBT(registries));
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        charging = tag.getBoolean("charging");
        chargeRequired = tag.getDouble("chargeRequired");
        chargeStored = tag.getDouble("chargeStored");
        chargeTarget = tag.hasUUID("chargeTarget") ? tag.getUUID("chargeTarget") : null;
        chargeStarter = tag.hasUUID("chargeStarter") ? tag.getUUID("chargeStarter") : null;
        if (clientPacket) {
            return;
        }
        if (tag.contains("cells")) {
            cells.deserializeNBT(registries, tag.getCompound("cells"));
        }
    }
}

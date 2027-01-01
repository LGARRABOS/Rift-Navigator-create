package team.useless.therift.dimension.rift;

import team.useless.therift.dimension.world.RiftWorld;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Death in The Rift (the team's decision of 19 December 2026): inventory and experience kept, respawn at the player's stone if it is in The Rift ({@code
 * respawn/WakingStones}), otherwise at the colony. The inventory is set aside in the player's data at their death (nothing drops, even if they disconnect
 * before respawning), then given back. Outside The Rift, nothing changes.
 */
final class RiftDeath {

    private RiftDeath() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, RiftDeath::onDeath);
        NeoForge.EVENT_BUS.addListener(RiftDeath::onClone);
        NeoForge.EVENT_BUS.addListener(RiftDeath::onRespawnPosition);
        NeoForge.EVENT_BUS.addListener(RiftDeath::onPlayerTick);
    }

    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !RiftWorld.isRift(player.level()) || player.isSpectator()
                || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY) || player.hasData(RiftTravel.KEPT.get())) {
            return;
        }
        // Item held by the mouse and crafting grid: stored first, otherwise they would drop
        gather(player, player.containerMenu.getCarried());
        player.containerMenu.setCarried(ItemStack.EMPTY);
        for (int i = 0; i < player.inventoryMenu.getCraftSlots().getContainerSize(); i++) {
            gather(player, player.inventoryMenu.getCraftSlots().removeItemNoUpdate(i));
        }
        final CompoundTag kept = new CompoundTag();
        kept.put("items", player.getInventory().save(new ListTag()));
        kept.putInt("selected", player.getInventory().selected);
        kept.putInt("level", player.experienceLevel);
        kept.putInt("total", player.totalExperience);
        kept.putFloat("progress", player.experienceProgress);
        player.setData(RiftTravel.KEPT.get(), kept);
        player.getInventory().clearContent();
        player.skipDropExperience();
    }

    private static void gather(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static void onClone(PlayerEvent.Clone event) {
        if (event.isWasDeath() && event.getEntity() instanceof ServerPlayer player
                && event.getOriginal().hasData(RiftTravel.KEPT.get())) {
            restore(player, event.getOriginal().getData(RiftTravel.KEPT.get()));
        }
    }

    /** Safety: player revived by another mod without going through respawn. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive() && player.hasData(RiftTravel.KEPT.get())) {
            final CompoundTag kept = player.getData(RiftTravel.KEPT.get());
            player.removeData(RiftTravel.KEPT.get());
            restore(player, kept);
        }
    }

    private static void restore(ServerPlayer player, CompoundTag kept) {
        // What the player would already have received (other mod, bound items) is not overwritten
        final List<ItemStack> already = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (!player.getInventory().getItem(i).isEmpty()) {
                already.add(player.getInventory().getItem(i).copy());
            }
        }
        player.getInventory().load(kept.getList("items", Tag.TAG_COMPOUND));
        player.getInventory().selected = kept.getInt("selected");
        already.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
        player.experienceLevel = kept.getInt("level");
        player.totalExperience = kept.getInt("total");
        player.experienceProgress = kept.getFloat("progress");
    }

    private static void onRespawnPosition(PlayerRespawnPositionEvent event) {
        if (event.isFromEndFight() || !(event.getEntity() instanceof ServerPlayer player) || !RiftWorld.isRift(player.level())) {
            return;
        }
        final ServerLevel rift = player.serverLevel();
        final DimensionTransition planned = event.getDimensionTransition();
        if (planned.newLevel() == rift && !planned.missingRespawnBlock()) {
            return;
        }
        event.setDimensionTransition(new DimensionTransition(rift, RiftTravel.village(rift), Vec3.ZERO, player.getYRot(), 0f,
                DimensionTransition.DO_NOTHING));
        // Keeps the bed of another world; a destroyed stone of The Rift is forgotten
        event.setCopyOriginalSpawnPosition(player.getRespawnDimension() != RiftWorld.LEVEL);
    }
}

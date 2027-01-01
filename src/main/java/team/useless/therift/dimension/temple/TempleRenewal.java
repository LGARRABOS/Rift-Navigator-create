package team.useless.therift.dimension.temple;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.TempleContent;
import team.useless.therift.dimension.rift.RiftVoice;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * The temple for every new player (the team, January 1st, 2027): when someone who has not done it comes near and nobody is inside, its trials close again and
 * its chests refill, so that each player can forge a glider and a grapple. The village forge keeps burning, and the town that lives from it
 * is not touched. Not an option (the team): a finished temple would block the next players; alone in a world, nobody is ever waiting for it. No clock and no worker: the decor already follows the state of the temple, chunk by chunk ({@link Temple}).
 */
final class TempleRenewal {
    /** Horizontal distance from the nave; the landing area and the village are beyond 250. */
    private static final double NEAR = 130;
    /** Around the fire of the summit. */
    private static final double TOP = 32;
    /** Rest after the forge is relit; a temple left unfinished this long by players who are all away can be given to another. */
    private static final int REST = 1200, ABANDONED = 36_000;

    private TempleRenewal() {
    }

    /** This player still has the temple to do: neither done, nor already equipped with what it gives. */
    static boolean awaits(Player player) {
        return player instanceof ServerPlayer p && !Temple.isDone(p)
                && !(has(p, "adventure/glider") && has(p, "adventure/grapple"));
    }

    private static boolean has(ServerPlayer player, String id) {
        return team.useless.therift.dimension.progress.Milestones.has(player, id);
    }

    /** Every second, when someone is around. */
    static void tick(ServerLevel level, TempleData data) {
        final List<ServerPlayer> here = level.players().stream().filter(p -> !p.isSpectator() && p.isAlive() && isIn(level, p)).toList();
        if (!here.isEmpty()) {
            if (!Temple.isFinished(level)) {
                here.stream().filter(p -> !p.isCreative()).forEach(p -> data.visitors.add(p.getUUID()));
            }
            data.visited = level.getGameTime();
            data.setDirty();
            return;
        }
        if (isDue(level, data) && level.players().stream().anyMatch(p -> isNew(p, data))) {
            renew(level);
        }
    }

    private static boolean isIn(ServerLevel level, ServerPlayer player) {
        final TempleLayout plan = TempleLayout.get();
        final BlockPos at = player.blockPosition();
        return plan.rooms.has(at) || plan.walls.has(at) || plan.shell.has(at) || at.closerThan(plan.summit.get(4), TOP) || HearthFlame.carries(player);
    }

    private static boolean isDue(ServerLevel level, TempleData data) {
        final long now = level.getGameTime();
        if (Temple.isFinished(level)) {
            return now >= Math.max(data.events.get(Temple.SUMMIT), data.events.getOrDefault(Temple.FORGE, 0L)) + REST;
        }
        return !data.visitors.isEmpty() && now >= data.visited + ABANDONED
                && level.getServer().getPlayerList().getPlayers().stream().noneMatch(p -> data.visitors.contains(p.getUUID()) || Temple.hasHeart(p));
    }

    private static boolean isNew(ServerPlayer player, TempleData data) {
        final BlockPos nave = TempleLayout.get().nave;
        return player.isAlive() && !player.isSpectator() && !player.isCreative() && !RiftVoice.frozen(player) && !Temple.isDone(player) && !data.visitors.contains(player.getUUID())
                && Math.hypot(player.getX() - nave.getX(), player.getZ() - nave.getZ()) < NEAR;
    }

    /** As in a new world, except for the village forge, and with full chests. */
    static void renew(ServerLevel level) {
        final TempleData data = TempleData.get(level);
        final Long village = data.events.get(Temple.VILLAGE);
        Temple.rebuilt();
        // hearts of the last time are of no use any more, and would keep the pedestal empty
        level.getServer().getPlayerList().getPlayers().forEach(p -> p.getInventory().clearOrCountMatchingItems(s -> s.is(TempleContent.EMBER_HEART.get()), -1, p.inventoryMenu.getCraftSlots()));
        TempleReturn.endRehearsal(level);
        data.events.clear();
        if (village != null) {
            data.events.put(Temple.VILLAGE, village);
        }
        data.taken = false;
        data.regrows = 0;
        data.visitors.clear();
        TempleLayout.get().chests.forEach(p -> data.refill.add(p.asLong()));
        data.setDirty();
        TheRift.LOGGER.info("Temple renewed");
    }

    /** What is left in a chest stays if there is room; a chest nobody has opened is still full. */
    static void refill(ServerLevel level, TempleData data) {
        if (data.refill.isEmpty()) {
            return;
        }
        final List<BlockPos> chests = TempleLayout.get().chests;
        for (int i = 0; i < chests.size(); i++) {
            final BlockPos pos = chests.get(i);
            if (!data.refill.contains(pos.asLong()) || !RiftWorld.here(level, pos)) {
                continue;
            }
            data.refill.remove(pos.asLong());
            data.setDirty();
            if (level.getBlockState(pos).canBeReplaced()) {
                // broken before the island was protected
                level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, pos.closerThan(TempleLayout.get().islet, 8) ? Direction.EAST : Direction.SOUTH),
                        Block.UPDATE_ALL);
            }
            if (!(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest) || chest.getLootTable() != null) {
                continue;
            }
            final ResourceKey<LootTable> table = ResourceKey.create(Registries.LOOT_TABLE,
                    TheRift.id("chests/crash_island/" + (i < TempleLayout.get().bowls.size() ? "temple" : "temple_secret")));
            if (chest.isEmpty()) {
                chest.setLootTable(table, level.random.nextLong());
                chest.setChanged();
            } else {
                // the new loot first, in whole stacks: what is left, scattered everywhere, must not take its place
                final SimpleContainer box = new SimpleContainer(chest.getContainerSize());
                level.getServer().reloadableRegistries().getLootTable(table)
                        .getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).create(LootContextParamSets.CHEST)).forEach(box::addItem);
                for (int k = 0; k < chest.getContainerSize(); k++) {
                    box.addItem(chest.getItem(k));
                }
                for (int k = 0; k < chest.getContainerSize(); k++) {
                    chest.setItem(k, box.getItem(k));
                }
            }
        }
    }
}

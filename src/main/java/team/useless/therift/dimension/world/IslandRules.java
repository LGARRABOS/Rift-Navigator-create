package team.useless.therift.dimension.world;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.dimension.content.InvasionContent;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.temple.Temple;
import team.useless.therift.dimension.town.Town;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorStandItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Crash Island cannot be built on (asked by the team, 1 January 2027): in Survival nobody places or breaks a block there, neither on the ground, nor in the
 * village, nor above. What is gathered stays free (tag {@code therift:island_harvest}: ores, crystals, crops, plants), otherwise the players would run out of
 * metal before they can leave the island. Creative is not concerned, nor is what the game does itself (town, invasions, temple). A wrecked ship is not the
 * island: its blocks live elsewhere. Breaking goes through {@code dungeon/DungeonRules#isProtected}.
 */
public final class IslandRules {
    /** What a player may still break on the island. */
    public static final TagKey<Block> HARVEST = TagKey.create(Registries.BLOCK, TheRift.id("island_harvest"));

    private IslandRules() {
    }

    public static void register() {
        // before the temple notes what is placed between its walls
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, IslandRules::onPlace);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, IslandRules::onUseItem);
        NeoForge.EVENT_BUS.addListener((BlockEvent.FarmlandTrampleEvent event) -> {
            if (event.getLevel() instanceof Level level && holds(level, event.getPos())) {
                event.setCanceled(true);
            }
        });
    }

    /** In the footprint of the island, islets of its surroundings included, at any height. Also true on the client. */
    public static boolean holds(Level level, BlockPos pos) {
        return RiftWorld.isRift(level) && RiftWorld.inIsland(pos.getX(), pos.getZ(), 0) && RiftWorld.crashClearance(pos.getX(), pos.getZ()) < 0
                && DimensionConfig.ISLAND_PROTECTED.get();
    }

    /** This block of the island does not break. */
    public static boolean isProtected(ServerLevel level, BlockPos pos) {
        if (!holds(level, pos)) {
            return false;
        }
        final BlockState state = level.getBlockState(pos);
        // the graft of an invasion is torn out; what a player placed before this rule must not block the temple or a construction
        return !state.isAir() && !state.is(HARVEST) && !state.is(InvasionContent.GRAFT.get()) && !Temple.isPlaced(level, pos) && !Town.isObstacle(pos);
    }

    /** This player may not change the island here. {@code null}: a machine. */
    public static boolean refuses(Level level, BlockPos pos, @Nullable Player player) {
        return (player == null || !player.isCreative()) && holds(level, pos);
    }

    public static void warn(@Nullable Player player) {
        if (player instanceof ServerPlayer to) {
            NoticePayload.show(to, "island_protected");
            // their client already thinks the item is used
            to.inventoryMenu.sendAllDataToRemote();
        }
    }

    /** Placing a block, but also what a hoe, an axe, a shovel, a lighter or bone meal changes: NeoForge announces them all here. */
    private static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Player player) || player.isCreative()) {
            return;
        }
        if (event instanceof BlockEvent.EntityMultiPlaceEvent many) {
            for (BlockSnapshot one : many.getReplacedBlockSnapshots()) {
                if (isRefused(level, one.getPos(), one.getState(), level.getBlockState(one.getPos()))) {
                    event.setCanceled(true);
                    break;
                }
            }
        } else {
            event.setCanceled(event.isCanceled() || isRefused(level, event.getPos(), event.getBlockSnapshot().getState(), event.getPlacedBlock()));
        }
        if (event.isCanceled() && holds(level, event.getPos())) {
            warn(player);
        }
    }

    private static boolean isRefused(ServerLevel level, BlockPos pos, BlockState before, BlockState after) {
        // air: the navigation simulates a placement to know whether a ship may arrive (ZoneProtection)
        if (after.isAir() || !holds(level, pos)) {
            return false;
        }
        // sowing a field, growing a crop, lighting a fire already there
        return !after.is(BlockTags.CROPS) && !(after.is(before.getBlock()) && after.hasProperty(BlockStateProperties.LIT));
    }

    /**
     * Frames, paintings and armour stands are not blocks: refused here. On the client, a block is not even shown placed. The block that is clicked still
     * answers (chest, door, table).
     */
    private static void onUseItem(PlayerInteractEvent.RightClickBlock event) {
        final Item item = event.getItemStack().getItem();
        final boolean decor = item instanceof HangingEntityItem || item instanceof ArmorStandItem;
        final boolean block = event.getLevel().isClientSide && item instanceof BlockItem one && !one.getBlock().defaultBlockState().is(BlockTags.CROPS);
        if (!decor && !block || !refuses(event.getLevel(), event.getPos(), event.getEntity())) {
            return;
        }
        event.setUseItem(TriState.FALSE);
        if (decor) {
            warn(event.getEntity());
        }
    }
}

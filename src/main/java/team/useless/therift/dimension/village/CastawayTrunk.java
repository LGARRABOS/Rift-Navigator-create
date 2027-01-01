package team.useless.therift.dimension.village;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.CastawayContent;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.content.RiggingContent;
import team.useless.therift.dimension.content.WakingStoneContent;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.respawn.WakingMapItem;
import team.useless.therift.dimension.world.RiftWorld;
import team.useless.therift.dimension.world.RiftWorldData;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The trunk of the castaway outfit, in the refuge of the village. It is not in the island tiles: the game places it
 * when a player approaches the refuge, so also in already explored worlds, only once per world. It sparkles, for that
 * player alone, as long as they have not taken their outfit.
 */
public final class CastawayTrunk {
    private static final int PERIOD = 10, NEAR = 32;
    /** Intended place, between the two chests of the refuge, relative to the marker {@code therift:village_spawn}. */
    private static final BlockPos PLACE = new BlockPos(5, 0, -1);
    private static final int SEARCH = 6;

    private CastawayTrunk() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CastawayTrunk::onPlayerTick);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> event.getDispatcher().register(Commands.literal("rift")
                .then(Commands.literal("trunk").requires(source -> source.hasPermission(4) && TheRift.testCommands())
                        .then(Commands.literal("reset").executes(ctx -> {
                            ctx.getSource().getPlayerOrException().removeData(CastawayContent.CLAIMED);
                            ctx.getSource().getPlayerOrException().removeData(CastawayContent.EQUIPPED);
                            ctx.getSource().sendSuccess(() -> Component.literal("Castaway's Trunk: outfit can be taken again"), false);
                            return 1;
                        })))));
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % PERIOD != 0 || !RiftWorld.isRift(player.level())) {
            return;
        }
        final ServerLevel level = player.serverLevel();
        final BlockPos center = RiftWorldData.get(level).marker(TheRift.MOD_ID + ":village_spawn").orElse(null);
        if (center == null || !center.closerToCenterThan(player.position(), NEAR) || !level.isLoaded(center.offset(PLACE))) {
            return;
        }
        final Placed placed = Placed.get(level);
        if (placed.pos == null) {
            place(level, center, placed);
        }
        if (placed.pos != null && placed.bench == null) {
            placeBench(level, center, placed);
        }
        if (placed.pos != null && (!player.getData(CastawayContent.EQUIPPED) || !player.getData(CastawayContent.CLAIMED) || !hasCompass(player) || !WakingMapItem.carries(player)) && level.getBlockState(placed.pos).is(CastawayContent.TRUNK)) {
            level.sendParticles(player, ParticleTypes.END_ROD, false,
                    placed.pos.getX() + 0.5, placed.pos.getY() + 0.9, placed.pos.getZ() + 0.5, 1, 0.25, 0.15, 0.25, 0.01);
        }
    }

    private static void place(ServerLevel level, BlockPos center, Placed placed) {
        final BlockPos wanted = center.offset(PLACE);
        final Direction side = wall(level, wanted);
        BlockPos at = side != null ? wanted : null;
        Direction back = side;
        if (at == null) {
            // refuge furnished by a player: nearest free place against a wall
            final Optional<BlockPos> other = BlockPos.findClosestMatch(center, SEARCH, 1, pos -> wall(level, pos) != null);
            if (other.isEmpty()) {
                return;
            }
            at = other.get().immutable();
            back = wall(level, at);
        }
        level.setBlock(at, CastawayContent.TRUNK.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, back.getOpposite()), Block.UPDATE_ALL);
        placed.pos = at;
        placed.setDirty();
        TheRift.LOGGER.info("Malle de naufrage posee en {}", at.toShortString());
    }

    /** A castaways' workbench near the trunk, for whoever arrives without anything; only once per world, like the trunk. */
    private static void placeBench(ServerLevel level, BlockPos center, Placed placed) {
        // never right against the trunk: it must stay in reach
        final Optional<BlockPos> free = BlockPos.findClosestMatch(placed.pos, SEARCH, 1,
                pos -> pos.getY() == placed.pos.getY() && pos.distManhattan(placed.pos) > 1 && wall(level, pos) != null);
        if (free.isEmpty()) {
            return;
        }
        final BlockPos at = free.get().immutable();
        level.setBlock(at, RiggingContent.WORKBENCH.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, wall(level, at).getOpposite()), Block.UPDATE_ALL);
        placed.bench = at;
        placed.setDirty();
        TheRift.LOGGER.info("Etabli du refuge pose en {}", at.toShortString());
    }

    /** Wall to set the trunk against here, or {@code null}: cell and cell above empty, solid ground, free in front, full block behind (not a door). */
    @Nullable
    private static Direction wall(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos) || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())
                || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
            return null;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            final BlockPos behind = pos.relative(side), front = pos.relative(side.getOpposite());
            if (level.isLoaded(behind) && level.isLoaded(front) && level.getBlockState(behind).isCollisionShapeFullBlock(level, behind)
                    && level.isEmptyBlock(front)) {
                return side;
            }
        }
        return null;
    }

    private static boolean hasCompass(ServerPlayer player) {
        return player.getInventory().contains(stack -> stack.is(ItemContent.RIFT_COMPASS)) || player.containerMenu.getCarried().is(ItemContent.RIFT_COMPASS);
    }

    /**
     * Gives the outfit, once per player: each piece is put on if its place is free, otherwise stored. The rift compass and the waking map come
     * with it, and come back to whoever no longer has them: without them, nothing tells where to go or how to return.
     */
    static void take(ServerLevel level, BlockPos pos, ServerPlayer player) {
        if (player.isSpectator()) {
            return;
        }
        final boolean compass = !hasCompass(player);
        if (compass) {
            give(player, ItemContent.RIFT_COMPASS.toStack());
        }
        final boolean map = !WakingMapItem.carries(player);
        if (map) {
            final ItemStack chart = WakingStoneContent.MAP.toStack();
            if (!WakingMapItem.wear.test(player, chart)) {
                give(player, chart);
            }
        }
        final boolean claimed = player.getData(CastawayContent.CLAIMED);
        if (!player.getData(CastawayContent.EQUIPPED)) {
            player.setData(CastawayContent.EQUIPPED, true);
            CastawayContent.TOOLS.forEach(tool -> give(player, tool.toStack()));
            give(player, new ItemStack(RiggingContent.WORKBENCH.get()));
            if (claimed) {
                NoticePayload.show(player, "trunk_tools");
                level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4f, 1.4f);
                return;
            }
        }
        if (claimed) {
            NoticePayload.show(player, map ? "trunk_map" : compass ? "trunk_compass" : "trunk_empty");
            if (compass || map) {
                level.playSound(null, pos, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.6f, 1.2f);
            }
            return;
        }
        player.setData(CastawayContent.CLAIMED, true);
        team.useless.therift.dimension.progress.Milestones.award(player, "adventure/castaway");
        for (DeferredItem<ArmorItem> piece : CastawayContent.ARMOR) {
            final ItemStack stack = piece.toStack();
            final EquipmentSlot slot = piece.get().getEquipmentSlot();
            if (player.getItemBySlot(slot).isEmpty()) {
                player.setItemSlot(slot, stack);
            } else {
                give(player, stack);
            }
        }
        give(player, CastawayContent.BLADE.toStack());
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 16, 0.3, 0.2, 0.3, 0.05);
        level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4f, 1.4f);
        NoticePayload.show(player, "trunk_taken");
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** Where the trunk was placed in this world; removed by an operator, it does not come back. */
    private static final class Placed extends SavedData {
        @Nullable
        private BlockPos pos, bench;

        static Placed get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Placed::new, (tag, registries) -> {
                final Placed data = new Placed();
                data.pos = NbtUtils.readBlockPos(tag, "pos").orElse(null);
                data.bench = NbtUtils.readBlockPos(tag, "bench").orElse(null);
                return data;
            }, null), "therift_castaway_trunk");
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            if (pos != null) {
                tag.put("pos", NbtUtils.writeBlockPos(pos));
            }
            if (bench != null) {
                tag.put("bench", NbtUtils.writeBlockPos(bench));
            }
            return tag;
        }
    }
}

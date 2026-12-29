package fr.luc.therift.dimension.village;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.CastawayContent;
import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.content.WakingStoneContent;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.respawn.WakingMapItem;
import fr.luc.therift.dimension.world.RiftWorld;
import fr.luc.therift.dimension.world.RiftWorldData;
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
 * La malle de la tenue de naufrage, dans le refuge du village. Elle n'est pas dans les tuiles de l'ile : le jeu la pose
 * quand un joueur approche du refuge, donc aussi dans les mondes deja explores, une seule fois par monde. Elle brille,
 * pour lui seul, tant qu'un joueur n'a pas pris sa tenue.
 */
public final class CastawayTrunk {
    private static final int PERIOD = 10, NEAR = 32;
    /** Place prevue, entre les deux coffres du refuge, par rapport au repere {@code therift:village_spawn}. */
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
        if (placed.pos != null && (!player.getData(CastawayContent.CLAIMED) || !hasCompass(player) || !WakingMapItem.carries(player)) && level.getBlockState(placed.pos).is(CastawayContent.TRUNK)) {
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
            // refuge amenage par un joueur : place libre contre un mur la plus proche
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

    /** Mur auquel adosser la malle ici, ou {@code null} : case et case du dessus vides, sol plein, devant libre, bloc plein derriere (pas une porte). */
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
     * Donne la tenue, une fois par joueur : chaque piece est enfilee si la place est libre, sinon rangee. La boussole de faille et la carte des
     * eveils viennent avec, et reviennent a qui n'en a plus : sans elles, rien ne dit ou aller ni comment revenir.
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
        if (player.getData(CastawayContent.CLAIMED)) {
            NoticePayload.show(player, map ? "trunk_map" : compass ? "trunk_compass" : "trunk_empty");
            if (compass || map) {
                level.playSound(null, pos, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.6f, 1.2f);
            }
            return;
        }
        player.setData(CastawayContent.CLAIMED, true);
        fr.luc.therift.dimension.progress.Milestones.award(player, "adventure/castaway");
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

    /** Ou la malle a ete posee dans ce monde ; retiree par un operateur, elle ne revient pas. */
    private static final class Placed extends SavedData {
        @Nullable
        private BlockPos pos;

        static Placed get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Placed::new, (tag, registries) -> {
                final Placed data = new Placed();
                data.pos = NbtUtils.readBlockPos(tag, "pos").orElse(null);
                return data;
            }, null), "therift_castaway_trunk");
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            if (pos != null) {
                tag.put("pos", NbtUtils.writeBlockPos(pos));
            }
            return tag;
        }
    }
}

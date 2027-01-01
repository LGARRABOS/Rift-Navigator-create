package team.useless.therift.dimension.content;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.rift.NaturalRiftEntity;
import team.useless.therift.dimension.rift.RiftTravel;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Distress beacon: used in The Rift, it opens for 10 minutes a rift without attraction at the player's entry point, so
 * that their friends can join them. Not consumed, 10-minute cooldown kept in the player's data.
 */
public class DistressBeaconItem extends Item {
    public static final int DURATION = 10 * 60 * 20;
    /** Keeps the rift's chunk loaded until it closes. */
    private static final TicketType<ChunkPos> TICKET = TicketType.create("therift_distress",
            java.util.Comparator.comparingLong(ChunkPos::toLong), DURATION + 100);

    private static final Component ARENA = Component.translatable("message.therift.arena_no_escape");

    public DistressBeaconItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        final ItemStack stack = user.getItemInHand(hand);
        if (!(user instanceof ServerPlayer player)) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        final Component refusal = activate(player);
        if (refusal != null) {
            if (refusal == ARENA) {
                team.useless.therift.dimension.network.NoticePayload.show(player, refusal);
                return InteractionResultHolder.fail(stack);
            }
            player.displayClientMessage(refusal.copy().withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    private Component activate(ServerPlayer player) {
        if (!RiftWorld.isRift(player.level())) {
            return Component.translatable("message.therift.distress.not_here");
        }
        if (team.useless.therift.dimension.dungeon.ForestArena.isLocked(player.level(), player.blockPosition())) {
            // its plaque, not the red text of the other refusals
            return ARENA;
        }
        final RiftTravel.Entry entry = RiftTravel.entry(player).orElse(null);
        final ServerLevel target = entry == null ? null : player.server.getLevel(entry.level());
        if (target == null) {
            return Component.translatable("message.therift.distress.no_entry");
        }
        final long now = player.server.overworld().getGameTime();
        final long wait = player.getData(RiftTravel.DISTRESS_READY.get()) - now;
        if (wait > 0) {
            final long seconds = (wait + 19) / 20;
            return Component.translatable("message.therift.distress.wait", String.format("%d:%02d", seconds / 60, seconds % 60));
        }
        final Vec3 pos = entry.pos();
        final BlockPos block = BlockPos.containing(pos);
        final ChunkPos chunk = new ChunkPos(block);
        target.getChunkSource().addRegionTicket(TICKET, chunk, 3, chunk);
        target.getChunk(chunk.x, chunk.z);
        NaturalRiftEntity.open(target, pos, entry.yaw(), DURATION, 0);
        player.setData(RiftTravel.DISTRESS_READY.get(), now + DURATION);
        player.getCooldowns().addCooldown(this, DURATION);
        player.server.getPlayerList().broadcastSystemMessage(Component.translatable("message.therift.distress.open",
                player.getDisplayName(), block.getX(), block.getY(), block.getZ(),
                Component.translatableWithFallback("dimension." + target.dimension().location().toLanguageKey(),
                        target.dimension().location().toString())).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        TheRift.LOGGER.info("Balise de detresse de {} : faille en {}", player.getScoreboardName(), block.toShortString());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new team.useless.therift.dimension.api.DistressBeaconEvent(player));
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.therift.distress_beacon.hint").withStyle(ChatFormatting.GRAY));
    }
}

package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.RiftBerryBushBlock;
import team.useless.therift.dimension.content.TerrainContent;
import team.useless.therift.dimension.entity.RiftFish;
import team.useless.therift.dimension.entity.RiftRay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.IShearable;
import org.jetbrains.annotations.Nullable;

/**
 * Accessibility (asked by the team, 26 December 2026): what the mod does on right click also works on left click. The game sends exactly what a
 * right click would send. Breaking and hitting remain possible: a block of {@link #BLOCKS} answers a brief press and breaks if you hold; a
 * creature only answers if you hold what it expects. Dungeon puzzles, unbreakable, are handled by the server ({@code dungeon/DungeonRules}).
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class LeftClickUse {
    private static final TagKey<Block> BLOCKS = TagKey.create(Registries.BLOCK, TheRift.id("left_click"));
    private static final TagKey<Item> ITEMS = TagKey.create(Registries.ITEM, TheRift.id("left_click")),
            CROUCHED = TagKey.create(Registries.ITEM, TheRift.id("left_click_crouched"));
    /** A longer press breaks the block (ticks). */
    private static final int TAP_TICKS = 5;

    /** This press has already been used: while the button is held, it neither breaks nor hits. */
    private static boolean spent;
    @Nullable
    private static BlockHitResult tapped;
    @Nullable
    private static BlockState tappedState;
    private static int held;

    private LeftClickUse() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) {
            return;
        }
        if (spent) {
            event.setSwingHand(false);
            event.setCanceled(true);
            return;
        }
        final Minecraft mc = Minecraft.getInstance();
        final LocalPlayer player = mc.player;
        final HitResult hit = mc.hitResult;
        if (player == null || mc.level == null || mc.gameMode == null || hit == null || player.isSpectator() || tapped != null) {
            return;
        }
        final ItemStack stack = player.getMainHandItem();
        if (hit instanceof EntityHitResult entity && hit.getType() == HitResult.Type.ENTITY) {
            if (awaits(entity.getEntity(), stack, player)
                    && mc.gameMode.interact(player, entity.getEntity(), InteractionHand.MAIN_HAND).consumesAction()) {
                spend(event);
            }
            return;
        }
        final boolean block = hit.getType() == HitResult.Type.BLOCK;
        if (block && hit instanceof BlockHitResult at) {
            final BlockState state = mc.level.getBlockState(at.getBlockPos());
            final boolean bypassed = player.isSecondaryUseActive() && !stack.isEmpty();
            if (bypassed && stack.is(CROUCHED) || !bypassed && !player.isCreative() && state.getBlock() instanceof RiftBerryBushBlock && RiftBerryBushBlock.isRipe(state)) {
                if (use(mc, player, at)) {
                    spend(event);
                }
                return;
            }
            if (state.is(BLOCKS)) {
                // in Creative, a click already breaks
                if (!bypassed && !player.isCreative()) {
                    tapped = at;
                    tappedState = state;
                    held = 0;
                }
                return;
            }
        }
        if (stack.is(ITEMS) && mc.gameMode.useItem(player, InteractionHand.MAIN_HAND).consumesAction()) {
            if (block && !player.isCreative()) {
                // the first hit still goes to the block: it may be a dungeon lever
                spent = true;
            } else {
                spend(event);
            }
        }
    }

    private static void spend(InputEvent.InteractionKeyMappingTriggered event) {
        spent = true;
        event.setCanceled(true);
    }

    private static boolean use(Minecraft mc, LocalPlayer player, BlockHitResult at) {
        final InteractionResult result = mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, at);
        if (result.shouldSwing()) {
            player.swing(InteractionHand.MAIN_HAND);
        }
        return result.consumesAction();
    }

    /** Is this creature of the mod waiting for what the player holds? Crouching, you always hit. */
    private static boolean awaits(Entity entity, ItemStack stack, LocalPlayer player) {
        if (player.isShiftKeyDown() || !BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace().equals(TheRift.MOD_ID)) {
            return false;
        }
        return entity instanceof RiftRay ray && ray.isTame() && ray.isOwnedBy(player)
                || entity instanceof Animal animal && animal.isFood(stack)
                || entity instanceof IShearable && stack.is(Items.SHEARS)
                || entity instanceof RiftFish && stack.is(TerrainContent.RIFT_WATER_BUCKET.get());
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        final boolean down = mc.options.keyAttack.isDown();
        spent &= down;
        if (tapped == null) {
            return;
        }
        if (mc.player == null || mc.level == null || mc.gameMode == null || mc.screen != null || held > TAP_TICKS) {
            if (!down || mc.player == null) {
                tapped = null;
            }
            return;
        }
        if (down) {
            held++;
            return;
        }
        final BlockHitResult at = tapped;
        tapped = null;
        final BlockPos pos = at.getBlockPos();
        if (mc.level.getBlockState(pos) == tappedState && mc.hitResult instanceof BlockHitResult now && now.getBlockPos().equals(pos)) {
            use(mc, mc.player, at);
        }
    }
}

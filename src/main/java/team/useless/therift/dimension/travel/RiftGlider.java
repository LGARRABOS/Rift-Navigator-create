package team.useless.therift.dimension.travel;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.rift.NoFlight;
import team.useless.therift.dimension.rift.RiftVoice;
import java.util.List;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Rift glider. It opens when the player presses jump twice in a row, or releases their grapple. It is worn in place of the chestplate, or in a slot of its own
 * with Curios. It closes if they sneak, land or enter water. The movement is computed by the player's client ({@code client/GliderClient}); here, the server
 * decides that the player is gliding, wears the item down and cancels the fall.
 * <p> The state is a gravity modifier (x 0), synchronised to all clients: the other players see the arms raised, and a server that forbids flight does not kick
 * the glider (Minecraft does not count time spent in the air without gravity).
 */
public final class RiftGlider extends Item {
    private static final ResourceLocation ID = TheRift.id("rift_glider");
    private static final AttributeModifier WEIGHTLESS =
            new AttributeModifier(ID, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    /** Falling faster than this: the canopy is still braking, the height fallen still counts. */
    private static final double SAFE_FALL = 0.7;
    private static final int WEAR_TICKS = 20;

    private static final boolean CURIOS = ModList.get().isLoaded("curios");

    /** Glider worn in a slot of another mod, or empty. Connected by the Curios compat. */
    public static Function<LivingEntity, ItemStack> extraSlot = entity -> ItemStack.EMPTY;

    public RiftGlider(Properties properties) {
        super(properties);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                tick(player);
            }
        });
    }

    /** Hand holding a glider, or null. */
    private static EquipmentSlot held(Player player) {
        return player.getMainHandItem().is(ItemContent.RIFT_GLIDER.get()) ? EquipmentSlot.MAINHAND
                : player.getOffhandItem().is(ItemContent.RIFT_GLIDER.get()) ? EquipmentSlot.OFFHAND : null;
    }

    public static boolean isHeld(LivingEntity entity) {
        return entity.isHolding(ItemContent.RIFT_GLIDER.get());
    }

    /** Glider worn by this entity, or empty. */
    public static ItemStack worn(LivingEntity entity) {
        final ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        return chest.is(ItemContent.RIFT_GLIDER.get()) ? chest : extraSlot.apply(entity);
    }

    /** Does nothing prevent gliding? (client and server) */
    public static boolean canGlide(Player player) {
        return (isHeld(player) || !worn(player).isEmpty()) && player.isAlive() && !player.onGround() && !player.isPassenger() && !player.isSpectator()
                && !player.getAbilities().flying && !player.isFallFlying() && !player.isShiftKeyDown() && !player.isSleeping()
                && !player.onClimbable() && !player.isInFluidType() && !NoFlight.held(player) && !RiftVoice.frozen(player)
                && !RiftGrapple.pulled(player) && clear(player, 0.05);
    }

    /**
     * Nothing underfoot over this height? Without gravity, a landed player no longer presses on the ground and Minecraft
     * no longer says they are on it: the glider stayed open.
     */
    public static boolean clear(Player player, double depth) {
        return player.level().noCollision(player, player.getBoundingBox().deflate(0.01, 0, 0.01).expandTowards(0, -depth, 0));
    }

    /** Is this player gliding? According to the server, known to all clients. */
    public static boolean gliding(LivingEntity entity) {
        final AttributeInstance gravity = entity.getAttribute(Attributes.GRAVITY);
        return gravity != null && gravity.hasModifier(ID);
    }

    private static void tick(ServerPlayer player) {
        if (!gliding(player)) {
            return;
        }
        if (!canGlide(player)) {
            set(player, false);
            return;
        }
        if (-player.getKnownMovement().y < SAFE_FALL) {
            player.resetFallDistance();
        }
        if (player.tickCount % WEAR_TICKS == 0) {
            // the worn one is used first: a glider kept in hand does not wear out as well
            final ItemStack worn = worn(player);
            final EquipmentSlot slot = held(player);
            if (!worn.isEmpty()) {
                worn.hurtAndBreak(1, player.serverLevel(), player, item -> player.onEquippedItemBroken(item, EquipmentSlot.CHEST));
            } else if (slot != null) {
                player.getItemBySlot(slot).hurtAndBreak(1, player, slot);
            }
        }
    }

    /** The player's client opens or folds the glider ({@code GliderPayload}); the server only checks that it may. */
    public static void set(ServerPlayer player, boolean open) {
        final AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
        if (gravity == null || gravity.hasModifier(ID) == open || open && !canGlide(player)) {
            return;
        }
        if (open) {
            gravity.addTransientModifier(WEIGHTLESS);
            player.level().playSound(null, player, SoundEvents.ARMOR_EQUIP_ELYTRA.value(), player.getSoundSource(), 0.8f, 0.8f);
        } else {
            gravity.removeModifier(ID);
        }
    }

    /** With Curios, it has its slot; without it, it takes that of the chestplate. */
    @Override
    public EquipmentSlot getEquipmentSlot(ItemStack stack) {
        return CURIOS ? null : EquipmentSlot.CHEST;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        final ItemStack stack = player.getItemInHand(hand), before = player.getItemBySlot(EquipmentSlot.CHEST);
        if (CURIOS || !player.onGround() || before.is(this)
                || EnchantmentHelper.has(before, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) {
            return InteractionResultHolder.pass(stack);
        }
        final ItemStack taken = before.copy();
        player.setItemSlot(EquipmentSlot.CHEST, stack.copyAndClear());
        return InteractionResultHolder.sidedSuccess(taken, level.isClientSide);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ItemContent.RIFT_CRYSTAL.get()) || team.useless.therift.dimension.temple.EmberForgeMenu.isCanvas(repair);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.therift.rift_glider.hint").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.therift.rift_glider.hint_worn").withStyle(ChatFormatting.GRAY));
    }
}

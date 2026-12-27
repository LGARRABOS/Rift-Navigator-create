package fr.luc.therift.dimension.travel;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.rift.NoFlight;
import fr.luc.therift.dimension.rift.RiftVoice;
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
 * Planeur de faille. Il s'ouvre quand le joueur appuie deux fois de suite sur saut, ou lache son grappin. Il se porte a la place du plastron, ou dans un emplacement a lui avec Curios. Il se referme s'il s'accroupit, se pose ou entre dans l'eau. Le mouvement est calcule par le client du joueur ({@code client/GliderClient}) ; ici, le serveur decide
 * que le joueur plane, use l'objet et annule la chute.
 * <p>
 * L'etat est un modificateur de gravite (x 0), synchronise a tous les clients : les autres joueurs voient les bras leves, et
 * un serveur qui interdit le vol n'expulse pas le planeur (Minecraft ne compte pas le temps passe en l'air sans gravite).
 */
public final class RiftGlider extends Item {
    private static final ResourceLocation ID = TheRift.id("rift_glider");
    private static final AttributeModifier WEIGHTLESS =
            new AttributeModifier(ID, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    /** Chute plus rapide que cela : la voile freine encore, la hauteur tombee compte toujours. */
    private static final double SAFE_FALL = 0.7;
    private static final int WEAR_TICKS = 20;

    private static final boolean CURIOS = ModList.get().isLoaded("curios");

    /** Planeur porte dans un emplacement d'un autre mod, ou vide. Branche par la compat Curios. */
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

    /** Main qui tient un planeur, ou null. */
    private static EquipmentSlot held(Player player) {
        return player.getMainHandItem().is(ItemContent.RIFT_GLIDER.get()) ? EquipmentSlot.MAINHAND
                : player.getOffhandItem().is(ItemContent.RIFT_GLIDER.get()) ? EquipmentSlot.OFFHAND : null;
    }

    public static boolean isHeld(LivingEntity entity) {
        return entity.isHolding(ItemContent.RIFT_GLIDER.get());
    }

    /** Planeur porte par cette entite, ou vide. */
    public static ItemStack worn(LivingEntity entity) {
        final ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        return chest.is(ItemContent.RIFT_GLIDER.get()) ? chest : extraSlot.apply(entity);
    }

    /** Rien n'empeche-t-il de planer ? (client et serveur) */
    public static boolean canGlide(Player player) {
        return (isHeld(player) || !worn(player).isEmpty()) && player.isAlive() && !player.onGround() && !player.isPassenger() && !player.isSpectator()
                && !player.getAbilities().flying && !player.isFallFlying() && !player.isShiftKeyDown() && !player.isSleeping()
                && !player.onClimbable() && !player.isInFluidType() && !NoFlight.held(player) && !RiftVoice.frozen(player)
                && !RiftGrapple.pulled(player) && clear(player, 0.05);
    }

    /**
     * Rien sous les pieds sur cette hauteur ? Sans gravite, un joueur pose n'appuie plus sur le sol et Minecraft ne le dit
     * plus au sol : le planeur restait ouvert.
     */
    public static boolean clear(Player player, double depth) {
        return player.level().noCollision(player, player.getBoundingBox().deflate(0.01, 0, 0.01).expandTowards(0, -depth, 0));
    }

    /** Ce joueur plane-t-il ? D'apres le serveur, connu de tous les clients. */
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
            // celui qui est porte sert d'abord : un planeur garde en main ne s'use pas en plus
            final ItemStack worn = worn(player);
            final EquipmentSlot slot = held(player);
            if (!worn.isEmpty()) {
                worn.hurtAndBreak(1, player.serverLevel(), player, item -> player.onEquippedItemBroken(item, EquipmentSlot.CHEST));
            } else if (slot != null) {
                player.getItemBySlot(slot).hurtAndBreak(1, player, slot);
            }
        }
    }

    /** Le client du joueur ouvre ou replie le planeur ({@code GliderPayload}) ; le serveur verifie seulement qu'il le peut. */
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

    /** Avec Curios, il a son emplacement ; sans lui, il prend celui du plastron. */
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
        return repair.is(ItemContent.RIFT_CRYSTAL.get()) || fr.luc.therift.dimension.temple.EmberForgeMenu.isCanvas(repair);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.therift.rift_glider.hint").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.therift.rift_glider.hint_worn").withStyle(ChatFormatting.GRAY));
    }
}

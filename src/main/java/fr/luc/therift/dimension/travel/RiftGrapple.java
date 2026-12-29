package fr.luc.therift.dimension.travel;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.dungeon.DungeonRules;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.rift.BiomeGaze;
import fr.luc.therift.dimension.rift.NoFlight;
import fr.luc.therift.dimension.rift.RiftVoice;
import java.util.List;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Grappin de faille, porte au bras (Curios) ou tenu en main : un crochet part droit devant ({@link RiftGrappleHook}) ; s'il touche un bloc, le joueur est
 * tire jusqu'a lui et y reste suspendu. Tirer encore ou s'accroupir le lache, sauter le lache avec un elan.
 * <p>
 * Comme pour le planeur, le mouvement est calcule par le client du joueur ({@code client/GrappleClient}), et l'etat est un
 * modificateur de gravite (x 0) pose par le serveur : personne n'est expulse pour vol.
 */
public final class RiftGrapple extends Item {
    private static final ResourceLocation ID = TheRift.id("rift_grapple");
    private static final AttributeModifier WEIGHTLESS =
            new AttributeModifier(ID, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    /** Grappin porte dans un emplacement d'un autre mod, ou vide. Branche par la compat Curios. */
    public static Function<LivingEntity, ItemStack> extraSlot = entity -> ItemStack.EMPTY;
    /** Clic droit chez le client du joueur : avance le bras, puis envoie {@code GrapplePayload}. Branche par le client. */
    public static Runnable trigger = () -> { };

    public RiftGrapple(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        final ItemStack stack = player.getItemInHand(hand);
        if (!canFire(player)) {
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            trigger.run();
        }
        return InteractionResultHolder.consume(stack);
    }

    /** Rien n'empeche-t-il de tirer ? (client et serveur) */
    public static boolean canFire(Player player) {
        return !stack(player).isEmpty() && player.isAlive() && !player.isSpectator() && !player.isPassenger()
                && !player.isFallFlying() && !player.isSleeping() && !NoFlight.held(player) && !RiftVoice.frozen(player);
    }

    /** Le client du joueur tire ou lache le grappin ; le serveur verifie seulement qu'il le peut. */
    public static void set(ServerPlayer player, boolean fire) {
        final RiftGrappleHook out = RiftGrappleHook.of(player);
        if (fire && BiomeGaze.settling(player)) {
            // tir parti avant que le client sache qu'il a ete depose ailleurs : il l'arracherait a l'endroit sur, ecran cache
            return;
        }
        if (!fire && out != null) {
            out.discard();
        } else if (fire && out == null && canFire(player) && DungeonRules.isInside(player.level(), player.blockPosition())) {
            fizzle(player);
        } else if (fire && out == null && canFire(player)) {
            player.level().addFreshEntity(new RiftGrappleHook(player));
            player.level().playSound(null, player, SoundEvents.CROSSBOW_SHOOT, player.getSoundSource(), 0.7f, 1.5f);
        }
    }

    /** Dans un donjon, le grappin s'eteint : le bras se leve, quelques etincelles, une note fausse et la plaque des donjons. */
    static void fizzle(ServerPlayer player) {
        final Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(0.9)).add(0, -0.3, 0);
        player.serverLevel().sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 8, 0.08, 0.08, 0.08, 0.01);
        player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 10, 0.1, 0.1, 0.1, 0.15);
        player.level().playSound(null, player, SoundContent.PUZZLE_WRONG.get(), player.getSoundSource(), 0.6f, 1.4f);
        NoticePayload.show(player, "grapple_dungeon");
    }

    /** Main qui tient un grappin, ou null. */
    @Nullable
    public static InteractionHand held(LivingEntity entity) {
        return entity.getMainHandItem().is(ItemContent.RIFT_GRAPPLE.get()) ? InteractionHand.MAIN_HAND
                : entity.getOffhandItem().is(ItemContent.RIFT_GRAPPLE.get()) ? InteractionHand.OFF_HAND : null;
    }

    public static boolean isHeld(LivingEntity entity) {
        return held(entity) != null;
    }

    /** Grappin porte par cette entite, ou vide. */
    public static ItemStack worn(LivingEntity entity) {
        return extraSlot.apply(entity);
    }

    /** Grappin dont ce joueur se sert : celui qu'il tient, sinon celui qu'il porte. */
    static ItemStack stack(LivingEntity entity) {
        final InteractionHand hand = held(entity);
        return hand == null ? worn(entity) : entity.getItemInHand(hand);
    }

    static void wear(ServerPlayer player) {
        final InteractionHand hand = held(player);
        if (hand != null) {
            player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        } else {
            worn(player).hurtAndBreak(1, player.serverLevel(), player, item -> player.onEquippedItemBroken(item, EquipmentSlot.OFFHAND));
        }
    }

    /** Le grappin tire-t-il cette entite ? D'apres le serveur, connu de tous les clients. */
    public static boolean pulled(LivingEntity entity) {
        final AttributeInstance gravity = entity.getAttribute(Attributes.GRAVITY);
        return gravity != null && gravity.hasModifier(ID);
    }

    static void setPulled(LivingEntity entity, boolean pulled) {
        final AttributeInstance gravity = entity.getAttribute(Attributes.GRAVITY);
        if (gravity != null && gravity.hasModifier(ID) != pulled) {
            if (pulled) {
                gravity.addTransientModifier(WEIGHTLESS);
            } else {
                gravity.removeModifier(ID);
            }
            if (entity instanceof ServerPlayer player) {
                fr.luc.therift.dimension.progress.Milestones.grapple(player, pulled);
            }
        }
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(ItemContent.RIFT_CRYSTAL.get()) || repair.is(net.minecraft.world.item.Items.IRON_INGOT);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.therift.rift_grapple.hint", Component.keybind("key.therift.grapple")).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.therift.rift_grapple.hint_release").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.therift.rift_grapple.hint_dungeon").withStyle(ChatFormatting.GRAY));
    }
}

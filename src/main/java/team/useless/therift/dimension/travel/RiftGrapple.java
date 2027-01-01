package team.useless.therift.dimension.travel;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.dungeon.DungeonRules;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.rift.BiomeGaze;
import team.useless.therift.dimension.rift.NoFlight;
import team.useless.therift.dimension.rift.RiftVoice;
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
 * Rift grapple, worn on the arm (Curios) or held in hand: a hook flies straight ahead ({@link RiftGrappleHook}); if it hits a block, the player is pulled
 * to it and stays hanging there. Firing again or sneaking releases it, jumping releases it with momentum.
 * <p> As for the glider, the movement is computed by the player's client ({@code client/GrappleClient}), and the state is a gravity modifier (x 0) set by
 * the server: nobody is kicked for flying.
 */
public final class RiftGrapple extends Item {
    private static final ResourceLocation ID = TheRift.id("rift_grapple");
    private static final AttributeModifier WEIGHTLESS =
            new AttributeModifier(ID, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    /** Grapple worn in a slot of another mod, or empty. Connected by the Curios compat. */
    public static Function<LivingEntity, ItemStack> extraSlot = entity -> ItemStack.EMPTY;
    /**
     * Right click on the player's client: extends the arm, then sends {@code GrapplePayload}. Connected by the client.
     */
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

    /** Does nothing prevent firing? (client and server) */
    public static boolean canFire(Player player) {
        return !stack(player).isEmpty() && player.isAlive() && !player.isSpectator() && !player.isPassenger()
                && !player.isFallFlying() && !player.isSleeping() && !NoFlight.held(player) && !RiftVoice.frozen(player);
    }

    /** The player's client fires or releases the grapple; the server only checks that it may. */
    public static void set(ServerPlayer player, boolean fire) {
        final RiftGrappleHook out = RiftGrappleHook.of(player);
        if (fire && BiomeGaze.settling(player)) {
            // shot fired before the client knew it had been set down elsewhere: it would tear the player away from the
            // safe place, screen hidden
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

    /** In a dungeon, the grapple goes out: the arm rises, a few sparks, a false note and the dungeon plaque. */
    static void fizzle(ServerPlayer player) {
        final Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(0.9)).add(0, -0.3, 0);
        player.serverLevel().sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 8, 0.08, 0.08, 0.08, 0.01);
        player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 10, 0.1, 0.1, 0.1, 0.15);
        player.level().playSound(null, player, SoundContent.PUZZLE_WRONG.get(), player.getSoundSource(), 0.6f, 1.4f);
        NoticePayload.show(player, "grapple_dungeon");
    }

    /** Hand holding a grapple, or null. */
    @Nullable
    public static InteractionHand held(LivingEntity entity) {
        return entity.getMainHandItem().is(ItemContent.RIFT_GRAPPLE.get()) ? InteractionHand.MAIN_HAND
                : entity.getOffhandItem().is(ItemContent.RIFT_GRAPPLE.get()) ? InteractionHand.OFF_HAND : null;
    }

    public static boolean isHeld(LivingEntity entity) {
        return held(entity) != null;
    }

    /** Grapple worn by this entity, or empty. */
    public static ItemStack worn(LivingEntity entity) {
        return extraSlot.apply(entity);
    }

    /** Grapple this player uses: the one they hold, otherwise the one they wear. */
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

    /** Is the grapple pulling this entity? According to the server, known to all clients. */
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
                team.useless.therift.dimension.progress.Milestones.grapple(player, pulled);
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

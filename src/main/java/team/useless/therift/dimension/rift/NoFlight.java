package team.useless.therift.dimension.rift;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Nobody flies in The Rift (asked by the team, 23 December 2026): no elytra, no "creative" flight given by a mod to a survival
 * player, no items from {@link #ITEMS}, no mounts from {@link #MOUNTS}. Creative and Spectator modes keep their flight. The
 * Rift's ray, glider and grapple go through none of this. Ships are navigation's business.
 */
public final class NoFlight {
    /**
     * Flying items that push the player without going through the right to fly (jetpacks): neither worn nor used here.
     */
    public static final TagKey<Item> ITEMS = TagKey.create(Registries.ITEM, TheRift.id("no_flight"));
    /** Mounts and flying machines from other mods: one does not get on them here. */
    public static final TagKey<EntityType<?>> MOUNTS = TagKey.create(Registries.ENTITY_TYPE, TheRift.id("grounded_mounts"));

    private static final ResourceLocation ID = TheRift.id("no_flight");
    /** Multiplies the right to fly by zero: NeoForge's "no", stronger than all the mods that grant it. */
    private static final AttributeModifier DENY = new AttributeModifier(ID, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /**
     * A mod had given flight to this player through their abilities. No effect next to {@link #DENY}: notifies their
     * client.
     */
    private static final ResourceLocation LENT = TheRift.id("flight_lent");

    private NoFlight() {
    }

    static void register() {
        // Last: the mods that give flight back every tick go before.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlayerTickEvent.Pre event) -> tick(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlayerTickEvent.Post event) -> tick(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(NoFlight::onUse);
        NeoForge.EVENT_BUS.addListener(NoFlight::onMount);
    }

    /** Are players deprived of flight in this world? */
    public static boolean grounded(Level level) {
        return RiftWorld.isRift(level) && DimensionConfig.SPEC.isLoaded() && DimensionConfig.NO_PLAYER_FLIGHT.get();
    }

    private static boolean free(Player player) {
        return player.isCreative() || player.isSpectator();
    }

    /** The player has just tried to glide, in the air with their elytra: they are told why nothing happens. */
    public static void explainGlide(Player player) {
        if (player.level().isClientSide && !player.onGround() && !player.isFallFlying() && !player.isInWater()) {
            tell(player);
        }
    }

    public static void tell(Player player) {
        player.displayClientMessage(Component.translatable("message.therift.no_flight"), true);
    }

    private static void tick(Player player) {
        final boolean grounded = grounded(player.level());
        if (grounded && player.isFallFlying()) {
            // arrived in the dimension while gliding
            player.stopFallFlying();
        }
        if (!(player instanceof ServerPlayer server)) {
            // A mod giving flight back every tick must not make the client take off between two packets.
            if (grounded && !free(player) && !held(player)) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
            }
            return;
        }
        if (grounded && server.tickCount % 20 == 0) {
            warn(server);
        }
        final AttributeInstance flight = server.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (!grounded || free(server)) {
            if (flight != null && flight.hasModifier(ID)) {
                flight.removeModifier(ID);
            }
            if (flight != null) {
                flight.removeModifier(LENT);
            }
            if (server.hasData(RiftTravel.FLIGHT_LENT.get())) {
                server.removeData(RiftTravel.FLIGHT_LENT.get());
                if (!free(server)) {
                    server.getAbilities().mayfly = true;
                    server.onUpdateAbilities();
                }
            }
        } else {
            if (flight != null && server.hasData(RiftTravel.FLIGHT_LENT.get()) && !flight.hasModifier(LENT)) {
                flight.addTransientModifier(new AttributeModifier(LENT, 1, AttributeModifier.Operation.ADD_VALUE));
            }
            // The voice holds the player in the air through a temporary right to fly: it is left to them.
            final boolean held = held(server);
            if (flight != null && held == flight.hasModifier(ID)) {
                if (held) {
                    flight.removeModifier(ID);
                } else {
                    flight.addTransientModifier(DENY);
                }
            }
            if (server.getAbilities().mayfly || server.getAbilities().flying && !held) {
                if (server.getAbilities().mayfly) {
                    server.setData(RiftTravel.FLIGHT_LENT.get(), true);
                }
                server.getAbilities().mayfly = false;
                server.getAbilities().flying = false;
                server.onUpdateAbilities();
                tell(server);
            }
            for (EquipmentSlot slot : ARMOR) {
                final ItemStack worn = server.getItemBySlot(slot);
                if (worn.is(ITEMS)) {
                    server.setItemSlot(slot, ItemStack.EMPTY);
                    server.getInventory().placeItemBackInInventory(worn);
                    tell(server);
                }
            }
        }
        if (server.getVehicle() != null && refused(server, server.getVehicle().getType())) {
            server.stopRiding();
            tell(server);
        }
    }

    /** In chat, once per player, when the vortex and the voice are over: they know before jumping into the void. */
    private static void warn(ServerPlayer player) {
        if (!player.getData(RiftTravel.NO_FLIGHT_TOLD.get()) && player.isAlive() && !RiftTravel.justTravelled(player)
                && RiftVoice.quiet(player)) {
            player.setData(RiftTravel.NO_FLIGHT_TOLD.get(), true);
            player.sendSystemMessage(Component.translatable("message.therift.no_flight_arrival").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** Does a mod give flight to this player, and The Rift refuse it? (on the client too) */
    public static boolean denied(Player player) {
        final AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        return flight != null && flight.hasModifier(ID) && !free(player) && (flight.getBaseValue() > 0
                || flight.getModifiers().stream().anyMatch(m -> m.operation() == AttributeModifier.Operation.ADD_VALUE && m.amount() > 0));
    }

    /** Is the boss's voice holding this player in the air? */
    public static boolean held(Player player) {
        final AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        return flight != null && flight.hasModifier(RiftVoice.HOLD);
    }

    private static boolean refused(Player player, EntityType<?> mount) {
        return RiftWorld.isRift(player.level()) && DimensionConfig.SPEC.isLoaded() && DimensionConfig.NO_FLYING_MOUNTS.get()
                && !free(player) && mount.is(MOUNTS);
    }

    private static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (grounded(event.getLevel()) && !free(event.getEntity()) && event.getItemStack().is(ITEMS)) {
            event.setCanceled(true);
            tell(event.getEntity());
        }
    }

    private static void onMount(EntityMountEvent event) {
        if (event.isMounting() && event.getEntityMounting() instanceof Player player && event.getEntityBeingMounted() != null
                && refused(player, event.getEntityBeingMounted().getType())) {
            event.setCanceled(true);
            tell(player);
        }
    }
}

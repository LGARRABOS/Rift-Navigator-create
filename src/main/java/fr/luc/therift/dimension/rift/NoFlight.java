package fr.luc.therift.dimension.rift;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.DimensionConfig;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * Personne ne vole dans The Rift (demande de Luc, 23 decembre 2026) : ni elytres, ni vol « creatif » donne par un mod a un
 * joueur en survie, ni objets de {@link #ITEMS}, ni montures de {@link #MOUNTS}. Les modes Creatif et Spectateur gardent
 * leur vol. La raie, le planeur et le grappin de The Rift ne passent par rien de tout cela. Les vaisseaux sont l'affaire de
 * la navigation.
 */
public final class NoFlight {
    /** Objets volants qui poussent le joueur sans passer par le droit de vol (jetpacks) : ni portes, ni utilises ici. */
    public static final TagKey<Item> ITEMS = TagKey.create(Registries.ITEM, TheRift.id("no_flight"));
    /** Montures et engins volants d'autres mods : on n'y monte pas ici. */
    public static final TagKey<EntityType<?>> MOUNTS = TagKey.create(Registries.ENTITY_TYPE, TheRift.id("grounded_mounts"));

    private static final ResourceLocation ID = TheRift.id("no_flight");
    /** Multiplie le droit de vol par zero : le « non » de NeoForge, plus fort que tous les mods qui l'accordent. */
    private static final AttributeModifier DENY = new AttributeModifier(ID, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Un mod avait donne le vol a ce joueur par ses capacites. Sans effet a cote de {@link #DENY} : previent son client. */
    private static final ResourceLocation LENT = TheRift.id("flight_lent");

    private NoFlight() {
    }

    static void register() {
        // En dernier : les mods qui redonnent le vol a chaque tick passent avant.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlayerTickEvent.Pre event) -> tick(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlayerTickEvent.Post event) -> tick(event.getEntity()));
        NeoForge.EVENT_BUS.addListener(NoFlight::onUse);
        NeoForge.EVENT_BUS.addListener(NoFlight::onMount);
    }

    /** Les joueurs sont-ils prives de vol dans ce monde ? */
    public static boolean grounded(Level level) {
        return RiftWorld.isRift(level) && DimensionConfig.SPEC.isLoaded() && DimensionConfig.NO_PLAYER_FLIGHT.get();
    }

    private static boolean free(Player player) {
        return player.isCreative() || player.isSpectator();
    }

    /** Le joueur vient d'essayer de planer, en l'air avec ses elytres : on lui dit pourquoi rien ne se passe. */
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
            // arrive dans la dimension en plein vol plane
            player.stopFallFlying();
        }
        if (!(player instanceof ServerPlayer server)) {
            // Un mod qui redonne le vol a chaque tick ne doit pas faire decoller le client entre deux paquets.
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
            // La voix tient le joueur en l'air par un droit de vol passager : on le lui laisse.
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

    /** Dans le tchat, une fois par joueur, quand le vortex et la voix sont finis : on le sait avant de sauter dans le vide. */
    private static void warn(ServerPlayer player) {
        if (!player.getData(RiftTravel.NO_FLIGHT_TOLD.get()) && player.isAlive() && !RiftTravel.justTravelled(player)
                && RiftVoice.quiet(player)) {
            player.setData(RiftTravel.NO_FLIGHT_TOLD.get(), true);
            player.sendSystemMessage(Component.translatable("message.therift.no_flight_arrival").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    /** Un mod donne le vol a ce joueur, et The Rift le lui refuse ? (chez le client aussi) */
    public static boolean denied(Player player) {
        final AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        return flight != null && flight.hasModifier(ID) && !free(player) && (flight.getBaseValue() > 0
                || flight.getModifiers().stream().anyMatch(m -> m.operation() == AttributeModifier.Operation.ADD_VALUE && m.amount() > 0));
    }

    /** La voix du boss tient-elle ce joueur en l'air ? */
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

package fr.luc.therift.dimension.temple;

import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.content.TempleContent;
import fr.luc.therift.dimension.network.EmberPayload;
import fr.luc.therift.dimension.network.ZonePayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Salle de la flamme (demande de Luc, 27 decembre 2026 : pas d'enigme deja vue dans un donjon) : prendre une braise au brasero qui brule et la
 * porter jusqu'a la vasque avant qu'elle meure. Courir l'use plus vite, un courant d'air l'eteint. Chaque relais atteint s'allume :
 * il ranime la braise, et on peut en reprendre une. Il s'eteint au bout d'un moment tant que les cinq ne brulent pas ensemble ({@link TempleTrials}). Le rouge du courant est celui des attaques de boss.
 */
final class TempleFlame {
    /** Duree d'une braise en marchant ; ce qu'elle perd par tick en courant. */
    static final int LIFE = 160, RUNNING = 3;
    /** Courant d'air : calme, avertissement, souffle. Les deux couloirs soufflent tour a tour. */
    private static final int CALM = 60, WARNING = 40, GUST = 30, CYCLE = CALM + WARNING + GUST;
    private static final double HALF = 1.5, REACH = 2.7;
    /** Vitesse a laquelle un souffle emporte le joueur, en blocs par tick. */
    private static final double PUSH = 0.95;

    private static final Map<UUID, Integer> EMBERS = new HashMap<>();

    private TempleFlame() {
    }

    static void forget() {
        EMBERS.clear();
    }

    static boolean carries(ServerPlayer player) {
        return EMBERS.containsKey(player.getUUID());
    }

    static int life(ServerPlayer player) {
        return EMBERS.getOrDefault(player.getUUID(), 0);
    }

    /** Clic sur le premier brasero ou sur un relais. Faux si ce n'en est pas un. */
    static boolean use(ServerLevel level, TempleData data, ServerPlayer player, BlockPos pos) {
        final TempleLayout plan = TempleLayout.get();
        final int relay = plan.relays.indexOf(pos);
        if (relay < 0 && !pos.equals(plan.source)) {
            return false;
        }
        if (relay < 0 || data.has("relais_" + relay)) {
            if (EMBERS.put(player.getUUID(), LIFE) == null) {
                equip(player);
                Temple.sound(level, pos, SoundEvents.FIRECHARGE_USE, 0.8f, 1.2f);
            }
        } else if (!carries(player)) {
            Temple.particles(level, ParticleTypes.SMOKE, Vec3.atCenterOf(pos).add(0, 0.3, 0), 6, 0.15, 0.01);
            Temple.sound(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.6f, 0.9f);
        }
        return true;
    }

    /** La braise passe dans la vasque. */
    static void give(ServerPlayer player) {
        EMBERS.remove(player.getUUID());
        player.getInventory().clearOrCountMatchingItems(TempleFlame::isTorch, -1, player.inventoryMenu.getCraftSlots());
    }

    private static boolean isTorch(ItemStack stack) {
        return stack.is(TempleContent.TEMPLE_TORCH.get());
    }

    /** Le flambeau passe dans la main ; ce qu'elle tenait va dans une case libre. Inventaire plein : la braise se porte sans lui. */
    private static void equip(ServerPlayer player) {
        final Inventory bag = player.getInventory();
        int from = -1;
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            if (isTorch(bag.items.get(i))) {
                from = i;
            }
        }
        final ItemStack held = player.getMainHandItem();
        if (isTorch(held) || isTorch(player.getOffhandItem())) {
            return;
        }
        final ItemStack torch = from >= 0 ? bag.items.get(from) : new ItemStack(TempleContent.TEMPLE_TORCH.get());
        if (from >= 0) {
            bag.items.set(from, held);
        } else if (!held.isEmpty()) {
            final int free = bag.getFreeSlot();
            if (free < 0) {
                return;
            }
            bag.items.set(free, held);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, torch);
    }

    private static void mark(ServerPlayer player, int percent) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            final ItemStack stack = player.getInventory().getItem(i);
            if (isTorch(stack)) {
                stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(percent));
            }
        }
    }

    static void tick(ServerLevel level, TempleData data) {
        final TempleLayout plan = TempleLayout.get();
        if (!data.has("bowl_1")) {
            for (int i = 0; i < plan.drafts.size(); i++) {
                draft(level, plan.drafts.get(i), (int) ((level.getGameTime() + i * CYCLE / 2) % CYCLE));
            }
        }
        if (EMBERS.isEmpty()) {
            return;
        }
        EMBERS.keySet().removeIf(id -> !(level.getPlayerByUUID(id) instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator());
        for (UUID id : List.copyOf(EMBERS.keySet())) {
            final ServerPlayer player = (ServerPlayer) level.getPlayerByUUID(id);
            int life = EMBERS.get(id) - (player.isSprinting() ? RUNNING : 1);
            if (player.isInWaterOrRain() || player.getInventory().getFreeSlot() >= 0 && !player.getInventory().contains(TempleFlame::isTorch)) {
                // noyee, ou flambeau jete
                life = 0;
            }
            if (life <= 0) {
                quench(level, player);
                continue;
            }
            for (int i = -1; i < plan.relays.size(); i++) {
                final BlockPos fire = i < 0 ? plan.source : plan.relays.get(i);
                if (!near(player, fire)) {
                    continue;
                }
                if (i >= 0 && !data.has(TempleTrials.FLAME) && data.has("relais_" + i)) {
                    // une braise ravive un relais qui faiblit
                    data.events.put("relais_" + i, level.getGameTime());
                    data.setDirty();
                }
                if (i >= 0 && Temple.start(level, "relais_" + i, 0)) {
                    Temple.sound(level, fire, SoundContent.BRAZIER_LIGHT.get(), 1.2f, 1.1f);
                    Temple.particles(level, ParticleContent.TEMPLE_FLAME.get(), Vec3.atCenterOf(fire).add(0, 0.6, 0), 16, 0.25, 0.04);
                } else if (life < LIFE / 2) {
                    Temple.sound(level, fire, SoundEvents.FIRECHARGE_USE, 0.5f, 1.3f);
                }
                life = LIFE;
            }
            EMBERS.put(id, life);
            if (level.getGameTime() % 4 == 0) {
                mark(player, Math.max(1, 100 * life / LIFE));
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new EmberPayload(player.getId(), 100 * life / LIFE));
            }
        }
    }

    private static boolean near(ServerPlayer player, BlockPos fire) {
        return Math.abs(player.getY() - fire.getY()) < 3 && Math.hypot(player.getX() - fire.getX() - 0.5, player.getZ() - fire.getZ() - 0.5) < REACH;
    }

    private static void quench(ServerLevel level, ServerPlayer player) {
        EMBERS.remove(player.getUUID());
        mark(player, 0);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new EmberPayload(player.getId(), 0));
        Temple.sound(level, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, 0.8f, 1.1f);
        Temple.particles(level, ParticleTypes.LARGE_SMOKE, player.position().add(player.getLookAngle().multiply(0.5, 0, 0.5)).add(0, 1.1, 0), 8, 0.12, 0.02);
    }

    private static void draft(ServerLevel level, TempleLayout.Draft d, int t) {
        final double x = d.x() + 0.5, middle = (d.z0() + d.z1() + 1) / 2.0, length = d.z1() + 1 - d.z0();
        final List<ServerPlayer> close = level.players().stream().filter(p -> Math.abs(p.getX() - x) < 26 && Math.abs(p.getZ() - middle) < 26 && Math.abs(p.getY() - d.floor()) < 12)
                .toList();
        if (close.isEmpty() || t < CALM) {
            return;
        }
        final BlockPos mouth = BlockPos.containing(x, d.floor() + 2, d.z0());
        if (t == CALM) {
            final ZonePayload zone = new ZonePayload(ZonePayload.Shape.LANE, ZonePayload.Tint.DANGER, 0, false, 0, x, d.floor(), d.z0(), (float) (Math.PI / 2), (float) length,
                    (float) HALF, WARNING, WARNING, x, middle, (float) length);
            close.forEach(p -> PacketDistributor.sendToPlayer(p, zone));
            Temple.sound(level, mouth, SoundEvents.BREEZE_INHALE, 1.4f, 0.7f);
        }
        if (t < CALM + WARNING) {
            return;
        }
        if (t == CALM + WARNING) {
            Temple.sound(level, mouth, SoundEvents.BREEZE_SHOOT, 1.6f, 0.6f);
        }
        for (int k = 0; k < 4; k++) {
            level.sendParticles(ParticleTypes.CLOUD, x + (level.random.nextDouble() - 0.5) * 2 * HALF, d.floor() + 0.4 + level.random.nextDouble() * 2.4,
                    d.z0() + level.random.nextDouble() * length * 0.7, 0, 0, 0, 1, 0.55);
        }
        // la poussee d'abord franche, puis elle tient jusqu'au bout du couloir (Luc : "fais les bien pousser") ; aucun degat
        final int blown = t - CALM - WARNING;
        for (ServerPlayer p : close) {
            if (p.isSpectator() || Math.abs(p.getX() - x) >= HALF + 0.3 || p.getZ() <= d.z0() - 0.3 || p.getZ() >= d.z1() + 1 || p.getY() < d.floor() - 1
                    || p.getY() >= d.floor() + 4) {
                continue;
            }
            if (!p.isCreative()) {
                final Vec3 own = p.getKnownMovement();
                p.connection.send(new ClientboundSetEntityMotionPacket(p.getId(),
                        new Vec3(own.x * 0.5, blown == 0 && p.onGround() ? 0.3 : Math.max(own.y, -0.4), Math.min(PUSH, 0.5 + blown * 0.1))));
                p.resetFallDistance();
            }
            if (carries(p)) {
                quench(level, p);
            }
        }
    }
}

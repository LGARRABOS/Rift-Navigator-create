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
import fr.luc.therift.dimension.world.RiftWorld;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Flambeau du temple (Luc, 27 et 28 decembre 2026) : il se prend eteint sur un support, s'allume d'un clic a un feu qui brule, et allume d'un clic
 * braseros et vasques. Dans la salle de la flamme il faut faire vite : courir l'use, un courant d'air l'eteint, et un relais s'eteint au bout d'un
 * moment tant que les cinq ne brulent pas ensemble ({@link TempleTrials}). Chaque feu le ranime. Le rouge du courant est celui des attaques de boss.
 */
final class TempleFlame {
    /** Duree d'une flamme en marchant ; ce qu'elle perd par tick en courant ; duree dans la salle des nuages, courir compris. */
    static final int LIFE = 600, RUNNING = 2, CLOUDS = 1500;
    private static final int REFILL = 160;
    /** Courant d'air : calme, avertissement, souffle. Les deux couloirs soufflent tour a tour. */
    private static final int CALM = 60, WARNING = 40, GUST = 30, CYCLE = CALM + WARNING + GUST;
    private static final double HALF = 1.5;
    /** Vitesse a laquelle un souffle emporte le joueur, en blocs par tick. */
    private static final double PUSH = 0.95;

    /** Joueur vers ce qui reste de sa flamme, de 1 a 0. Seule verite : un flambeau dont le porteur n'est pas ici est eteint ({@code TorchItem}). */
    private static final Map<UUID, Float> EMBERS = new HashMap<>();

    private TempleFlame() {
    }

    static void forget() {
        EMBERS.clear();
    }

    static boolean carries(ServerPlayer player) {
        return EMBERS.containsKey(player.getUUID());
    }

    static int life(ServerPlayer player) {
        return Math.round(100 * EMBERS.getOrDefault(player.getUUID(), 0f));
    }

    static boolean holds(ServerPlayer player) {
        return player.getInventory().contains(TempleFlame::isTorch);
    }

    /** Ile d'avant les supports, tant que {@code /rift temple build} n'est pas passe : pas de flambeau a prendre, les vasques s'allument a la main. */
    static boolean missing(ServerLevel level) {
        final BlockPos first = TempleLayout.get().stands.getFirst();
        return RiftWorld.here(level, first) && !level.getBlockState(first).is(TempleContent.TORCH_STAND.get());
    }

    /** Support, ou feu que le flambeau touche. */
    static boolean isFire(BlockPos pos) {
        final TempleLayout plan = TempleLayout.get();
        return pos.equals(plan.source) || pos.equals(plan.cloudSource) || plan.sources.contains(pos) || plan.stands.contains(pos) || plan.relays.contains(pos) || plan.cloudFires.contains(pos)
                || plan.breathFires.contains(pos) || plan.seals.stream().anyMatch(s -> s.contains(pos));
    }

    /** Clic sur un support ou un feu. Faux si ce n'en est pas un. */
    static boolean use(ServerLevel level, TempleData data, ServerPlayer player, BlockPos pos) {
        final BlockState state = level.getBlockState(pos);
        if (state.is(TempleContent.TORCH_STAND.get())) {
            stand(level, player, pos, state);
            return true;
        }
        final boolean burning = state.hasProperty(TempleContent.LIT) && state.getValue(TempleContent.LIT);
        if (!holds(player)) {
            if (!isFire(pos)) {
                return false;
            }
            if (!TempleTrials.open(level, data, pos)) {
                hint(level, player);
                refuse(level, pos);
            }
            return true;
        }
        if (!burning && !isFire(pos)) {
            return false;
        }
        equip(player);
        if (burning) {
            final int relay = TempleLayout.get().relays.indexOf(pos);
            if (relay >= 0 && carries(player) && !data.has(TempleTrials.FLAME)) {
                // une flamme ravive un relais qui faiblit
                data.events.put("relais_" + relay, level.getGameTime());
                data.setDirty();
            }
            kindle(level, player, pos);
        } else if (carries(player) && TempleTrials.light(level, data, pos)) {
            EMBERS.put(player.getUUID(), 1f);
        } else if (!TempleTrials.open(level, data, pos)) {
            refuse(level, pos);
        }
        return true;
    }

    /** Le flambeau quitte son support, ou y retourne. */
    private static void stand(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state) {
        final boolean filled = state.getValue(TempleContent.StandBlock.FILLED);
        if (holds(player)) {
            if (carries(player)) {
                equip(player);
            } else if (!filled) {
                give(player);
                level.setBlock(pos, state.setValue(TempleContent.StandBlock.FILLED, true), Block.UPDATE_CLIENTS);
                Temple.sound(level, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, 1f, 0.8f);
            } else {
                equip(player);
            }
            return;
        }
        if (!filled) {
            return;
        }
        player.getInventory().placeItemBackInInventory(new ItemStack(TempleContent.TEMPLE_TORCH.get()));
        equip(player);
        level.setBlock(pos, state.setValue(TempleContent.StandBlock.FILLED, false), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, state.getBlock(), REFILL);
        Temple.sound(level, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1f, 0.8f);
    }

    private static void kindle(ServerLevel level, ServerPlayer player, BlockPos pos) {
        final Float before = EMBERS.put(player.getUUID(), 1f);
        show(player, 1);
        if (before == null || before < 0.9f) {
            Temple.sound(level, pos, SoundEvents.FIRECHARGE_USE, 0.8f, 1.2f);
            Temple.particles(level, ParticleContent.TEMPLE_FLAME.get(), Vec3.atCenterOf(pos).add(0, 0.6, 0), 6, 0.2, 0.02);
        }
    }

    private static void refuse(ServerLevel level, BlockPos pos) {
        Temple.particles(level, ParticleTypes.SMOKE, Vec3.atCenterOf(pos).add(0, 0.3, 0), 6, 0.15, 0.01);
        Temple.sound(level, pos, SoundContent.PUZZLE_WRONG.get(), 0.6f, 0.9f);
    }

    /** Pas de flamme en main : les supports proches luisent. */
    static void hint(ServerLevel level, ServerPlayer player) {
        for (BlockPos p : TempleLayout.get().stands) {
            if (p.closerThan(player.blockPosition(), 48)) {
                Temple.particles(level, ParticleContent.TEMPLE_FLAME.get(), Vec3.atCenterOf(p).add(0, 0.8, 0), 10, 0.2, 0.02);
            }
        }
    }

    /** Ce joueur peut allumer une vasque. */
    static boolean ready(ServerLevel level, ServerPlayer player) {
        return carries(player) || missing(level);
    }

    /** Reprend le flambeau. */
    static void give(ServerPlayer player) {
        EMBERS.remove(player.getUUID());
        player.getInventory().clearOrCountMatchingItems(TempleFlame::isTorch, -1, player.inventoryMenu.getCraftSlots());
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new EmberPayload(player.getId(), 0));
    }

    private static boolean isTorch(ItemStack stack) {
        return stack.is(TempleContent.TEMPLE_TORCH.get());
    }

    /** Le flambeau passe dans la main ; ce qu'elle tenait prend sa place. */
    private static void equip(ServerPlayer player) {
        final Inventory bag = player.getInventory();
        final ItemStack held = player.getMainHandItem();
        if (isTorch(held) || isTorch(player.getOffhandItem())) {
            return;
        }
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            final ItemStack stack = bag.items.get(i);
            if (isTorch(stack)) {
                bag.items.set(i, held);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                return;
            }
        }
    }

    private static void show(ServerPlayer player, float life) {
        final int percent = life <= 0 ? 0 : Math.max(1, Math.round(100 * life));
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            final ItemStack stack = player.getInventory().getItem(i);
            if (isTorch(stack)) {
                stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(percent));
            }
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new EmberPayload(player.getId(), percent));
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
            float life = EMBERS.get(id) - (plan.clouds.contains(player.position()) ? 1f / CLOUDS : (player.isSprinting() ? RUNNING : 1f) / LIFE);
            if (player.isInWaterOrRain() || !holds(player)) {
                // noyee, ou flambeau jete
                life = 0;
            }
            if (life <= 0) {
                quench(level, player);
                continue;
            }
            EMBERS.put(id, life);
            if (level.getGameTime() % 4 == 0) {
                show(player, life);
            }
        }
    }

    private static void quench(ServerLevel level, ServerPlayer player) {
        EMBERS.remove(player.getUUID());
        show(player, 0);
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

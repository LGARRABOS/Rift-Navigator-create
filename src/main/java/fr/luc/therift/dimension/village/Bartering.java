package fr.luc.therift.dimension.village;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/** Comptoir du marche : quatre trocs tires au sort a chaque cycle, en petit nombre et communs a tous les joueurs. Ecran de Minecraft. */
final class Bartering {
    private record Lot(String item, int count) {
    }

    /** Ce qui s'entasse, contre ce qui manque : aucune matiere des deux cotes, sinon on tournerait en rond. */
    private static final List<Lot> SURPLUS = List.of(new Lot("therift:cobbled_riftstone", 48), new Lot("therift:rift_log", 20), new Lot("therift:mist_log", 20),
            new Lot("therift:dusk_log", 20), new Lot("therift:shard_wheat", 18), new Lot("therift:rift_berries", 20), new Lot("therift:shadow_root", 16),
            new Lot("therift:mist_bulb", 14), new Lot("minecraft:raw_copper", 20), new Lot("minecraft:leather", 8));
    private static final List<Lot> RARE = List.of(new Lot("therift:rift_crystal", 1), new Lot("therift:ember_crystal", 3), new Lot("minecraft:iron_ingot", 5),
            new Lot("minecraft:gold_ingot", 3), new Lot("minecraft:redstone", 10), new Lot("minecraft:lapis_lazuli", 8), new Lot("therift:rift_alloy_nugget", 3),
            new Lot("therift:crystal_arrow", 12), new Lot("therift:airship_canvas", 6));
    private static final int OFFERS = 4, MOST = 4;

    /** Offres du cycle en cours, partagees par tous les ecrans ouverts. */
    @Nullable
    private static MerchantOffers current;
    private static long currentCycle = ServiceData.NEVER;

    private Bartering() {
    }

    static void forget() {
        current = null;
        currentCycle = ServiceData.NEVER;
    }

    static void open(ServerPlayer player, BlockPos counter, Component title) {
        final MerchantOffers offers = offers(player.serverLevel());
        final OptionalInt id = player.openMenu(new SimpleMenuProvider((menu, inventory, who) -> new Menu(menu, inventory, new Counter(who, offers), counter), title));
        if (id.isPresent()) {
            player.sendMerchantOffers(id.getAsInt(), offers, 1, 0, false, false);
        }
    }

    static MerchantOffers offers(ServerLevel level) {
        final long cycle = QuarterServices.cycle(level);
        if (current != null && currentCycle == cycle) {
            return current;
        }
        final ServiceData data = ServiceData.get(level);
        final RandomSource random = RandomSource.create(level.getSeed() ^ cycle * 0x9E3779B97F4A7C15L);
        final List<Lot> surplus = new ArrayList<>(SURPLUS), rare = new ArrayList<>(RARE);
        final MerchantOffers offers = new MerchantOffers();
        for (int i = 0; i < OFFERS; i++) {
            final Lot asked = surplus.remove(random.nextInt(surplus.size())), given = rare.remove(random.nextInt(rare.size()));
            final MerchantOffer offer = new MerchantOffer(new ItemCost(item(asked), asked.count), new ItemStack(item(given), given.count), MOST, 0, 0);
            for (int used = data.offers == cycle && i < data.uses.length ? data.uses[i] : 0; used > 0; used--) {
                offer.increaseUses();
            }
            offers.add(offer);
        }
        data.offers = cycle;
        current = offers;
        currentCycle = cycle;
        note(level, offers);
        return offers;
    }

    private static Item item(Lot lot) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(lot.item));
    }

    private static void note(ServerLevel level, MerchantOffers offers) {
        final ServiceData data = ServiceData.get(level);
        data.uses = offers.stream().mapToInt(MerchantOffer::getUses).toArray();
        data.setDirty();
    }

    private static final class Counter implements Merchant {
        private final MerchantOffers offers;
        @Nullable
        private Player player;
        /** Le menu de Minecraft prend le marchand pour une creature quand il joue son bruit : on lui dit alors qu'il est chez le client. */
        private boolean silent;

        Counter(Player player, MerchantOffers offers) {
            this.player = player;
            this.offers = offers;
        }

        @Override
        public void setTradingPlayer(@Nullable Player player) {
            this.player = player;
        }

        @Override
        @Nullable
        public Player getTradingPlayer() {
            return player;
        }

        @Override
        public MerchantOffers getOffers() {
            return offers;
        }

        @Override
        public void overrideOffers(MerchantOffers offers) {
        }

        @Override
        public void notifyTrade(MerchantOffer offer) {
            offer.increaseUses();
            if (player instanceof ServerPlayer trader) {
                note(trader.serverLevel(), offers);
                trader.serverLevel().playSound(null, trader.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.BLOCKS, 0.7f, 1.2f);
                // les autres clients voient ce qui reste
                for (ServerPlayer other : trader.serverLevel().players()) {
                    if (other != trader && other.containerMenu instanceof Menu menu && menu.counter.offers == offers) {
                        other.sendMerchantOffers(menu.containerId, offers, 1, 0, false, false);
                    }
                }
            }
        }

        @Override
        public void notifyTradeUpdated(ItemStack stack) {
        }

        @Override
        public int getVillagerXp() {
            return 0;
        }

        @Override
        public void overrideXp(int xp) {
        }

        @Override
        public boolean showProgressBar() {
            return false;
        }

        @Override
        public SoundEvent getNotifyTradeSound() {
            return SoundEvents.AMETHYST_BLOCK_CHIME;
        }

        @Override
        public boolean isClientSide() {
            return silent;
        }
    }

    private static final class Menu extends MerchantMenu {
        private final Counter counter;
        private final BlockPos pos;

        Menu(int id, Inventory inventory, Counter counter, BlockPos pos) {
            super(id, inventory, counter);
            this.counter = counter;
            this.pos = pos;
        }

        @Override
        public boolean stillValid(Player player) {
            return player.level() instanceof ServerLevel level && counter.offers == current && currentCycle == QuarterServices.cycle(level)
                    && player.canInteractWithBlock(pos, 4) && level.getBlockState(pos).getBlock() instanceof ServiceBlock
                    && level.getBlockState(pos).getValue(ServiceBlock.STAGE) > 0;
        }

        @Override
        public ItemStack quickMoveStack(Player player, int slot) {
            counter.silent = true;
            try {
                return super.quickMoveStack(player, slot);
            } finally {
                counter.silent = false;
            }
        }
    }
}

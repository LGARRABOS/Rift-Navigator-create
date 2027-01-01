package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.bench.BenchMenu;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Server to client: what the chests around the open bench hold, one entry per kind. */
public record BenchStockPayload(int menu, List<ItemStack> stock) implements CustomPacketPayload {
    public static final Type<BenchStockPayload> TYPE = new Type<>(TheRift.id("bench_stock"));
    /** The number goes apart: it exceeds what a stack may hold. */
    private static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> ENTRY = StreamCodec.composite(
            ItemStack.STREAM_CODEC, s -> s.copyWithCount(1), ByteBufCodecs.VAR_INT, ItemStack::getCount, ItemStack::copyWithCount);
    public static final StreamCodec<RegistryFriendlyByteBuf, BenchStockPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BenchStockPayload::menu, ENTRY.apply(ByteBufCodecs.list()), BenchStockPayload::stock, BenchStockPayload::new);

    public static void receive(Player player, BenchStockPayload payload) {
        if (player.containerMenu instanceof BenchMenu open && open.containerId == payload.menu) {
            final NonNullList<ItemStack> stock = NonNullList.create();
            stock.addAll(payload.stock);
            open.receive(stock);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

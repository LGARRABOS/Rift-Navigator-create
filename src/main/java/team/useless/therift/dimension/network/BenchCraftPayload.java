package team.useless.therift.dimension.network;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.bench.BenchMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Client to server: craft this recipe, once or several times, at the bench that is open. */
public record BenchCraftPayload(int menu, ResourceLocation recipe, int times) implements CustomPacketPayload {
    public static final Type<BenchCraftPayload> TYPE = new Type<>(TheRift.id("bench_craft"));
    public static final StreamCodec<FriendlyByteBuf, BenchCraftPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BenchCraftPayload::menu, ResourceLocation.STREAM_CODEC, BenchCraftPayload::recipe, ByteBufCodecs.VAR_INT, BenchCraftPayload::times, BenchCraftPayload::new);

    public static void receive(ServerPlayer player, BenchCraftPayload payload) {
        if (player.containerMenu instanceof BenchMenu open && open.containerId == payload.menu) {
            open.craft(player, payload.recipe, payload.times);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

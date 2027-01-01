package team.useless.therift.navigation.network;

import dev.ryanhcode.sable.Sable;
import team.useless.therift.navigation.anchor.AccessMode;
import team.useless.therift.navigation.anchor.AnchorRecord;
import team.useless.therift.navigation.anchor.AnchorRegistry;
import team.useless.therift.navigation.anchor.AnchorRules;
import team.useless.therift.navigation.client.ClientHooks;
import team.useless.therift.navigation.content.DimensionalAnchorBlock;
import team.useless.therift.navigation.content.DimensionalAnchorBlockEntity;
import team.useless.therift.navigation.content.RiftConsoleBlockEntity;
import team.useless.therift.navigation.jump.JumpService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Packets of the mod. The client only sends intents; the server checks everything again (distance, owner, known anchor,
 * jump rules) before acting.
 */
public final class RiftNetwork {

    private static final String VERSION = "3";
    /** Maximum distance between the player and the block they are operating. */
    private static final double MAX_REACH = 10.0;

    private RiftNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(AnchorViewPayload.TYPE, AnchorViewPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.openAnchor(payload)));
        registrar.playToClient(ConsoleViewPayload.TYPE, ConsoleViewPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.showConsole(payload)));
        registrar.playToClient(JumpSettlePayload.TYPE, JumpSettlePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.settleAfterJump(payload.ticks())));
        registrar.playToClient(BannerPayload.TYPE, BannerPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.showBanner(payload)));
        registrar.playToClient(AnchorScanPayload.TYPE, AnchorScanPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientHooks.showAnchorScan(payload)));
        registrar.playToServer(AnchorSettingsPayload.TYPE, AnchorSettingsPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> onAnchorSettings(payload, ctx)));
        registrar.playToServer(AnchorRescuePayload.TYPE, AnchorRescuePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> onAnchorRescue(payload, ctx)));
        registrar.playToServer(ConsoleActionPayload.TYPE, ConsoleActionPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> onConsoleAction(payload, ctx)));
    }

    private static boolean inReach(ServerPlayer player, BlockPos pos) {
        final ServerLevel level = player.serverLevel();
        if (!level.isLoaded(pos)) {
            return false;
        }
        final double d2 = Sable.HELPER.distanceSquaredWithSubLevels(level, player.getEyePosition(), Vec3.atCenterOf(pos));
        return d2 <= MAX_REACH * MAX_REACH;
    }

    private static void onAnchorRescue(AnchorRescuePayload payload, IPayloadContext ctx) {
        if (ctx.player() instanceof ServerPlayer player && inReach(player, payload.pos()) && player.isAlive()
                && player.serverLevel().getBlockEntity(payload.pos()) instanceof team.useless.therift.navigation.content.AnchorHolder be
                && be.record() != null) {
            team.useless.therift.navigation.wreck.Shipwreck.openRescueRift(player, be.record());
        }
    }

    private static void onAnchorSettings(AnchorSettingsPayload payload, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player) || !inReach(player, payload.pos())
                || !(player.serverLevel().getBlockEntity(payload.pos()) instanceof team.useless.therift.navigation.content.AnchorHolder be)) {
            return;
        }
        final AnchorRecord record = be.record();
        if (record == null || !DimensionalAnchorBlock.canEdit(player, record)) {
            return;
        }
        final String name = AnchorRules.cleanName(payload.name());
        record.name = name.isEmpty() ? record.code : name;
        final int max = AnchorRules.maxHeight(player.server, record);
        final int min = AnchorRules.minHeight(record);
        record.height = Math.max(min, Math.min(payload.height(), Math.max(max, min)));
        record.access = payload.privateMode() ? AccessMode.PRIVATE : AccessMode.PUBLIC;
        final Set<UUID> allowed = new HashSet<>(payload.allowed());
        allowed.retainAll(record.knownShips.keySet());
        record.allowedShips.clear();
        record.allowedShips.addAll(allowed);
        AnchorRegistry.get(player.server).setDirty();
        player.displayClientMessage(Component.translatable("message.therift.anchor.saved", record.name, record.code)
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static void onConsoleAction(ConsoleActionPayload payload, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer player) || !inReach(player, payload.pos())
                || !(player.serverLevel().getBlockEntity(payload.pos()) instanceof RiftConsoleBlockEntity console)) {
            return;
        }
        switch (payload.action()) {
            case SELECT -> console.select(payload.anchor());
            case FORGET -> {
                if (payload.anchor() != null) {
                    console.forget(payload.anchor());
                }
            }
            case JUMP -> {
                if (payload.anchor() != null) {
                    JumpService.startCharge(player, console, payload.anchor());
                }
            }
            case CANCEL -> JumpService.cancelCharge(player, JumpService.inspect(console).generator());
            case LINK -> {
                if (payload.anchor() != null) {
                    team.useless.therift.navigation.jump.Fleet.link(player, console, payload.anchor());
                }
            }
            case UNLINK -> {
                if (payload.anchor() != null) {
                    team.useless.therift.navigation.jump.Fleet.unlink(player, console, payload.anchor());
                }
            }
            case RECALL -> {
                if (payload.anchor() != null) {
                    team.useless.therift.navigation.jump.Fleet.recall(player, console, payload.anchor());
                }
            }
            case REFRESH -> {
            }
        }
        ServerViews.sendConsole(player, console);
    }
}

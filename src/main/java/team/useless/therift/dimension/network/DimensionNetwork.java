package team.useless.therift.dimension.network;

import team.useless.therift.dimension.client.RiftPassage;
import team.useless.therift.dimension.client.RiftVoiceOverlay;
import team.useless.therift.dimension.travel.RiftGrapple;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Packets of the dimension (the vortex is also used by navigation's jumps). */
public final class DimensionNetwork {
    private static final String VERSION = "34";

    private DimensionNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToServer(GrapplePayload.TYPE, GrapplePayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() ->
                RiftGrapple.set((ServerPlayer) ctx.player(), payload.fire())));
        registrar.playToServer(GliderPayload.TYPE, GliderPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() ->
                team.useless.therift.dimension.travel.RiftGlider.set((ServerPlayer) ctx.player(), payload.open())));
        registrar.playToServer(VoiceSkipPayload.TYPE, VoiceSkipPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() ->
                team.useless.therift.dimension.rift.RiftVoice.skip((ServerPlayer) ctx.player())));
        registrar.playToServer(SceneOverPayload.TYPE, SceneOverPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() ->
                team.useless.therift.dimension.rift.RiftVoice.over((ServerPlayer) ctx.player())));
        registrar.playToServer(ScenePausePayload.TYPE, ScenePausePayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() ->
                team.useless.therift.dimension.rift.SceneView.pause((ServerPlayer) ctx.player(), payload.paused())));
        registrar.playToClient(BenchStockPayload.TYPE, BenchStockPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> BenchStockPayload.receive(ctx.player(), payload)));
        registrar.playToServer(BenchCraftPayload.TYPE, BenchCraftPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() ->
                BenchCraftPayload.receive((ServerPlayer) ctx.player(), payload)));
        registrar.playToClient(PassagePayload.TYPE, PassagePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> RiftPassage.start(payload.minMillis(), payload.otherLevel(), payload.wreck())));
        registrar.playToClient(RiftStatePayload.TYPE, RiftStatePayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() ->
                team.useless.therift.dimension.world.RiftWeather.receive(payload.pulseOffset(), payload.stormStart(), payload.stormEnd())));
        registrar.playToClient(WellPayload.TYPE, WellPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(team.useless.therift.dimension.client.WellWind::hear));
        registrar.playToClient(ZonePayload.TYPE, ZonePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.ZoneRenderer.add(payload)));
        registrar.playToClient(EmberPayload.TYPE, EmberPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.CarriedEmber.receive(payload)));
        registrar.playToClient(CalmPayload.TYPE, CalmPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.PulseCalm.receive(payload.calm())));
        registrar.playToClient(InvasionMusicPayload.TYPE, InvasionMusicPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.InvasionMusicClient.receive(payload)));
        registrar.playToClient(NoticePayload.TYPE, NoticePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.NoticeOverlay.show(payload.text())));
        registrar.playToClient(team.useless.therift.dimension.respawn.WakingStonePayload.TYPE, team.useless.therift.dimension.respawn.WakingStonePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.respawn.WakingStoneBlockEntity.receive(payload.stone())));
        registrar.playToClient(team.useless.therift.dimension.respawn.WakingMapPayload.TYPE, team.useless.therift.dimension.respawn.WakingMapPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.menu.WakingMapScreen.receive(payload)));
        registrar.playToClient(team.useless.therift.dimension.respawn.WakingChartPayload.TYPE, team.useless.therift.dimension.respawn.WakingChartPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.menu.WakingChartClient.receive(payload)));
        registrar.playToClient(team.useless.therift.dimension.respawn.WakingDetailPayload.TYPE, team.useless.therift.dimension.respawn.WakingDetailPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.menu.WakingDetailClient.receive(payload)));
        registrar.playToServer(team.useless.therift.dimension.respawn.WakingDetailPayload.Ask.TYPE, team.useless.therift.dimension.respawn.WakingDetailPayload.Ask.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.respawn.WakingDetail.asked((ServerPlayer) ctx.player(), payload)));
        registrar.playToServer(team.useless.therift.dimension.respawn.WakingMapActionPayload.TYPE, team.useless.therift.dimension.respawn.WakingMapActionPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.respawn.WakingTrip.receive((ServerPlayer) ctx.player(), payload)));
        registrar.playToClient(team.useless.therift.dimension.respawn.WakingCocoonPayload.TYPE, team.useless.therift.dimension.respawn.WakingCocoonPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.WakingCocoonClient.receive(payload)));
        registrar.playToClient(TownPayload.TYPE, TownPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.menu.TownScreen.receive(payload)));
        registrar.playToServer(TownActionPayload.TYPE, TownActionPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() ->
                team.useless.therift.dimension.town.TownView.receive((ServerPlayer) ctx.player(), payload)));
        registrar.playToClient(TalkPayload.TYPE, TalkPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.TalkOverlay.show(payload)));
        registrar.playToClient(DistrictsPayload.TYPE, DistrictsPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.Districts.receive(payload)));
        registrar.playToClient(DistrictStatePayload.TYPE, DistrictStatePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.Districts.receive(payload)));
        registrar.playToClient(GazeEyesPayload.TYPE, GazeEyesPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.GazeClient.receive(payload)));
        registrar.playToClient(GazeStrainPayload.TYPE, GazeStrainPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.GazeClient.strain(payload.strain())));
        registrar.playToClient(ScenePayload.TYPE, ScenePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> team.useless.therift.dimension.client.SceneCamera.receive(payload)));
        registrar.playToClient(VoicePayload.TYPE, VoicePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> RiftVoiceOverlay.start(payload.lines(), payload.chat())));
    }
}

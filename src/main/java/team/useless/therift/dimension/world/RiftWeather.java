package team.useless.therift.dimension.world;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.DimensionConfig;
import team.useless.therift.dimension.api.RiftStormStrikeEvent;
import team.useless.therift.dimension.content.RiftCellItem;
import team.useless.therift.dimension.content.RiftPulse;
import team.useless.therift.dimension.network.RiftStatePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Weather of The Rift (23 December 2026, following the plan):
 * <ul>
 * <li>rift storms, rare: short dark fog, restless sky, lightning that hurts but recharges the cells left in the open
 * (items on the ground, chests under open sky), then {@link RiftStormStrikeEvent};</li>
 * <li>sleep: one sleeps only during the dark phase of the pulse; when enough players are sleeping (same rule as
 * Minecraft), the dark phase ends (shift of the cycle, {@link RiftPulse#time}).</li>
 * </ul> State in {@link RiftWorldData}, sent to the players of The Rift by {@link RiftStatePayload}. The client fields
 * are filled by this packet.
 */
public final class RiftWeather {
    /** Rise and fall of the storm, in ticks. */
    private static final int RAMP = 200;
    private static volatile long clientStart, clientEnd;

    private RiftWeather() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(RiftWeather::onLevelTick);
        NeoForge.EVENT_BUS.addListener(RiftWeather::onStarted);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> syncTo(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> syncTo(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> syncTo(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(RiftWeather::canSleep);
        NeoForge.EVENT_BUS.addListener(RiftWeather::canContinueSleeping);
        NeoForge.EVENT_BUS.addListener(RiftWeather::sleepFinished);
    }

    /** Called by the packet, on the client. */
    public static void receive(long pulseOffset, long stormStart, long stormEnd) {
        RiftPulse.setOffset(true, pulseOffset);
        clientStart = stormStart;
        clientEnd = stormEnd;
    }

    /** Strength of the storm, from 0 to 1 (10 s ramps), on client or server. */
    public static float storm(Level level, float partialTick) {
        if (level == null || level.dimension() != RiftWorld.LEVEL) {
            return 0f;
        }
        final long start, end;
        if (level instanceof ServerLevel server) {
            final RiftWorldData data = RiftWorldData.get(server);
            start = data.stormStart;
            end = data.stormEnd;
        } else {
            start = clientStart;
            end = clientEnd;
        }
        final float t = level.getGameTime() + partialTick;
        if (end <= start || t < start || t > end) {
            return 0f;
        }
        return Mth.clamp(Math.min((t - start) / RAMP, (end - t) / RAMP), 0f, 1f);
    }

    public static boolean stormActive(ServerLevel rift) {
        final RiftWorldData data = RiftWorldData.get(rift);
        final long now = rift.getGameTime();
        return data.stormEnd > data.stormStart && now >= data.stormStart && now < data.stormEnd;
    }

    private static void onStarted(ServerStartedEvent event) {
        final ServerLevel rift = event.getServer().getLevel(RiftWorld.LEVEL);
        RiftPulse.setOffset(false, rift == null ? 0 : RiftWorldData.get(rift).pulseOffset);
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel rift) || rift.dimension() != RiftWorld.LEVEL) {
            return;
        }
        final long now = rift.getGameTime();
        if (now % 20 != 0) {
            return;
        }
        final RiftWorldData data = RiftWorldData.get(rift);
        final RandomSource random = rift.getRandom();
        if (stormActive(rift)) {
            // lightning near players in the open, after the storm has risen
            final double chance = 1.0 / Math.max(1.0, DimensionConfig.STORM_STRIKE_SECONDS.get());
            if (now - data.stormStart > RAMP / 2) {
                for (ServerPlayer player : rift.players()) {
                    if (!player.isSpectator() && !underground(rift, player) && random.nextDouble() < chance) {
                        strikeNear(rift, player, random);
                    }
                }
            }
        } else if (data.stormEnd != 0 && now >= data.stormEnd) {
            data.stormStart = data.stormEnd = 0;
            data.setDirty();
            sync(rift);
        } else if (DimensionConfig.STORM_AVERAGE_MINUTES.get() > 0 && !rift.players().isEmpty()) {
            draw(rift, data);
            data.stormIn = Math.max(0, data.stormIn - 20);
            data.setDirty();
            if (data.stormIn == 0) {
                start(rift, 0);
            }
        }
        if (now % 200 == 0) {
            sync(rift);
        }
    }

    /** Draws the wait before the next storm, in advance so that the village spyglass can announce it; same randomness as a draw every second. */
    private static void draw(ServerLevel rift, RiftWorldData data) {
        if (data.stormIn <= 0) {
            data.stormIn = 40 + (long) (-Math.log(1 - rift.getRandom().nextDouble()) * DimensionConfig.STORM_AVERAGE_MINUTES.get() * 1200);
        }
    }

    /** Ticks before the next storm, 0 during a storm, -1 if they are turned off. */
    public static int untilStorm(ServerLevel rift) {
        final RiftWorldData data = RiftWorldData.get(rift);
        if (stormActive(rift)) {
            return 0;
        }
        if (DimensionConfig.STORM_AVERAGE_MINUTES.get() <= 0) {
            return -1;
        }
        draw(rift, data);
        return (int) data.stormIn;
    }

    /** Starts a storm ({@code seconds} = 0: random length from the config). */
    public static void start(ServerLevel rift, int seconds) {
        final RiftWorldData data = RiftWorldData.get(rift);
        final int min = DimensionConfig.STORM_MIN_SECONDS.get(), max = Math.max(min, DimensionConfig.STORM_MAX_SECONDS.get());
        final int length = seconds > 0 ? seconds : min + rift.getRandom().nextInt(max - min + 1);
        data.stormStart = rift.getGameTime();
        data.stormEnd = data.stormStart + length * 20L + RAMP;
        data.stormIn = 0;
        data.setDirty();
        sync(rift);
        TheRift.LOGGER.info("Tempete de faille : {} s", length);
    }

    /** Ends the storm in 10 s. */
    public static void stop(ServerLevel rift) {
        final RiftWorldData data = RiftWorldData.get(rift);
        if (stormActive(rift)) {
            data.stormEnd = Math.min(data.stormEnd, rift.getGameTime() + RAMP);
            data.stormStart = Math.min(data.stormStart, data.stormEnd - 2 * RAMP);
            data.setDirty();
            sync(rift);
        }
    }

    /** Underground: no sky light and no surface nearby. A closed house does not count: its chests outside recharge. */
    private static boolean underground(ServerLevel rift, ServerPlayer player) {
        final BlockPos eye = BlockPos.containing(player.getEyePosition());
        // the reef arenas have a glass roof
        return team.useless.therift.dimension.reef.ReefArena.inFight(rift, eye) || rift.getBrightness(LightLayer.SKY, eye) == 0
                && rift.getHeight(Heightmap.Types.MOTION_BLOCKING, eye.getX(), eye.getZ()) - eye.getY() > 12;
    }

    private static void strikeNear(ServerLevel rift, ServerPlayer player, RandomSource random) {
        final double angle = random.nextDouble() * Math.PI * 2, distance = 6 + random.nextDouble() * 36;
        final int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
        final int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
        final int y = rift.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (y <= rift.getMinBuildHeight() + 2) {
            return; // above the void
        }
        if (team.useless.therift.dimension.reef.ReefRules.isInside(rift, new BlockPos(x, y, z))) {
            return; // the reef dungeon is spared by the storm
        }
        strike(rift, new BlockPos(x, y, z));
    }

    /** Rift lightning: visible, without fire; hurts creatures within 3 blocks, recharges cells within 4 blocks. */
    public static void strike(ServerLevel rift, BlockPos pos) {
        final LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(rift);
        if (bolt != null) {
            bolt.moveTo(Vec3.atBottomCenterOf(pos));
            bolt.setVisualOnly(true);
            rift.addFreshEntity(bolt);
        }
        final Vec3 at = Vec3.atBottomCenterOf(pos);
        for (LivingEntity living : rift.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(3))) {
            if (living instanceof Player p && (p.isCreative() || p.isSpectator())) {
                continue;
            }
            if (living.position().distanceTo(at) <= 3.5) {
                living.hurt(rift.damageSources().lightningBolt(), DimensionConfig.STORM_DAMAGE.get().floatValue());
            }
        }
        int charged = 0;
        if (DimensionConfig.STORM_RECHARGE.get()) {
            for (ItemEntity item : rift.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4))) {
                if (recharge(item.getItem())) {
                    item.setItem(item.getItem().copy());
                    charged++;
                }
            }
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -2, -3), pos.offset(3, 1, 3))) {
                final BlockEntity be = rift.getBlockEntity(p);
                if (be instanceof Container container && rift.canSeeSky(p.above())) {
                    boolean changed = false;
                    for (int i = 0; i < container.getContainerSize(); i++) {
                        changed |= recharge(container.getItem(i));
                    }
                    if (changed) {
                        container.setChanged();
                        charged++;
                    }
                }
            }
        }
        if (charged > 0) {
            team.useless.therift.dimension.progress.Milestones.awardAround(rift, at, 32, "life/storm");
        }
        NeoForge.EVENT_BUS.post(new RiftStormStrikeEvent(rift, pos.immutable()));
        if (Boolean.getBoolean("therift.logRuins")) {
            TheRift.LOGGER.info("Eclair de faille en {} ({} recharges)", pos.toShortString(), charged);
        }
    }

    private static boolean recharge(ItemStack stack) {
        if (stack.getItem() instanceof RiftCellItem cell && RiftCellItem.charge(stack) < cell.capacity()) {
            RiftCellItem.setCharge(stack, cell.capacity());
            return true;
        }
        return false;
    }

    // ---- Sleep -------------------------------------------------------------------------------------------------

    /**
     * Bed in The Rift (fixed on 23 December 2026, the team: "beds don't work"): the dimension is not "natural" and its time is
     * frozen at noon, so Minecraft refused the bed without a message (NOT_POSSIBLE_HERE, before even the respawn point). The
     * bed checks are redone here (reach, room above), then: calm phase, refusal with the time left; dark phase, sleep allowed
     * unless a monster is near. The bed no longer sets the respawn point (asked by the team, 28 December 2026): that is the role of
     * the stone ({@code respawn/WakingStones}).
     */
    private static void canSleep(CanPlayerSleepEvent event) {
        if (event.getLevel().dimension() != RiftWorld.LEVEL || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        final Player.BedSleepingProblem vanilla = event.getVanillaProblem();
        if (vanilla != Player.BedSleepingProblem.NOT_POSSIBLE_HERE && vanilla != Player.BedSleepingProblem.NOT_POSSIBLE_NOW) {
            return; // already lying down, too far, bed blocked, monster: Minecraft's reason is enough
        }
        final Level level = event.getLevel();
        final BlockPos at = event.getPos();
        final BlockState bed = level.getBlockState(at);
        final Direction facing = bed.hasProperty(HorizontalDirectionalBlock.FACING)
                ? bed.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
        final BlockPos other = at.relative(facing.getOpposite());
        if (!reachable(player, at) && !reachable(player, other)) {
            event.setProblem(Player.BedSleepingProblem.TOO_FAR_AWAY);
            return;
        }
        if (level.getBlockState(at.above()).isSuffocating(level, at.above())
                || level.getBlockState(other.above()).isSuffocating(level, other.above())) {
            event.setProblem(Player.BedSleepingProblem.OBSTRUCTED);
            return;
        }
        if (RiftPulse.lit(level)) {
            final int ticks = RiftPulse.untilChange(level);
            final String wait = ticks >= 1200 ? Mth.ceil(ticks / 1200.0) + " min" : Mth.ceil(ticks / 20.0) + " s";
            event.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
            player.displayClientMessage(Component.translatable("message.therift.sleep_calm", wait), true);
            return;
        }
        if (!player.isCreative()) {
            final Vec3 c = Vec3.atBottomCenterOf(at);
            if (!level.getEntitiesOfClass(Monster.class, new AABB(c.x - 8, c.y - 5, c.z - 8, c.x + 8, c.y + 5, c.z + 8),
                    m -> m.isPreventingPlayerRest(player)).isEmpty()) {
                event.setProblem(Player.BedSleepingProblem.NOT_SAFE);
                return;
            }
        }
        event.setProblem(null);
    }

    private static boolean reachable(Player player, BlockPos pos) {
        final Vec3 c = Vec3.atBottomCenterOf(pos);
        return Math.abs(player.getX() - c.x) <= 3 && Math.abs(player.getY() - c.y) <= 2 && Math.abs(player.getZ() - c.z) <= 3;
    }

    /** Minecraft wakes a sleeper when it is day (always, here): they are kept lying down during the dark phase. */
    private static void canContinueSleeping(CanContinueSleepingEvent event) {
        if (event.getEntity().level().dimension() == RiftWorld.LEVEL) {
            final boolean lit = RiftPulse.lit(event.getEntity().level());
            event.setContinueSleeping(!lit);
            if (lit && event.getEntity() instanceof ServerPlayer player && player.isSleepingLongEnough()) {
                team.useless.therift.dimension.progress.Milestones.award(player, "life/sleep");
            }
        }
    }

    private static void sleepFinished(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel rift) || rift.dimension() != RiftWorld.LEVEL || RiftPulse.lit(rift)) {
            return;
        }
        rift.players().stream().filter(ServerPlayer::isSleepingLongEnough).forEach(p -> team.useless.therift.dimension.progress.Milestones.award(p, "life/sleep"));
        skipDark(rift);
    }

    /** Immediate end of the dark phase: the cycle starts again at the beginning of the calm phase. */
    public static void skipDark(ServerLevel rift) {
        final RiftWorldData data = RiftWorldData.get(rift);
        final long phase = Math.floorMod(RiftPulse.time(rift), RiftPulse.PERIOD);
        if (phase < RiftPulse.PERIOD - RiftPulse.DARK) {
            return;
        }
        data.pulseOffset += RiftPulse.PERIOD - phase;
        data.setDirty();
        RiftPulse.setOffset(false, data.pulseOffset);
        sync(rift);
        TheRift.LOGGER.info("Phase sombre passee par le sommeil (decalage {})", data.pulseOffset);
    }

    /** Debug: moves the cycle forward to the beginning of the dark phase. */
    public static void toDark(ServerLevel rift) {
        final RiftWorldData data = RiftWorldData.get(rift);
        final long phase = Math.floorMod(RiftPulse.time(rift), RiftPulse.PERIOD);
        final long target = RiftPulse.PERIOD - RiftPulse.DARK;
        data.pulseOffset += Math.floorMod(target - phase, RiftPulse.PERIOD);
        data.setDirty();
        RiftPulse.setOffset(false, data.pulseOffset);
        sync(rift);
    }

    // ---- Sending to clients --------------------------------------------------------------------------------------

    private static RiftStatePayload payload(ServerLevel rift) {
        final RiftWorldData data = RiftWorldData.get(rift);
        return new RiftStatePayload(data.pulseOffset, data.stormStart, data.stormEnd);
    }

    public static void sync(ServerLevel rift) {
        PacketDistributor.sendToPlayersInDimension(rift, payload(rift));
    }

    private static void syncTo(Player player) {
        if (player instanceof ServerPlayer server && server.serverLevel().dimension() == RiftWorld.LEVEL) {
            PacketDistributor.sendToPlayer(server, payload(server.serverLevel()));
        }
    }
}

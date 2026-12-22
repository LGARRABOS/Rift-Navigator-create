package fr.luc.therift.dimension.rift;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.DimensionConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Apparition des failles naturelles : tirage chaque seconde pour chaque joueur en survie ou aventure, une faille a la fois
 * par joueur, en surface et a ciel ouvert, dans des tronçons deja charges ({@link DimensionConfig}).
 */
public final class NaturalRifts {
    private static final int MIN_DISTANCE = 24;
    private static final int MAX_DISTANCE = 48;
    private static final int ATTEMPTS = 16;

    /** Derniere faille ouverte pour chaque joueur. */
    private static final Map<UUID, NaturalRiftEntity> OPEN = new HashMap<>();
    private static String lastAttempt = "none";

    private NaturalRifts() {
    }

    static void onServerTick(ServerTickEvent.Post event) {
        final MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        OPEN.values().removeIf(rift -> !rift.isOpen());
        if (!DimensionConfig.naturalRifts()) {
            return;
        }
        final double chance = 1.0 / (DimensionConfig.NATURAL_AVERAGE_MINUTES.get() * 60.0);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (server.overworld().random.nextDouble() < chance) {
                attempt(player);
            }
        }
    }

    /** Raison pour laquelle aucune faille ne peut s'ouvrir pour ce joueur, ou null. */
    @Nullable
    public static String refusal(ServerPlayer player) {
        final ServerLevel level = player.serverLevel();
        if (!DimensionConfig.naturalRifts()) {
            return "naturalRifts.enabled is false in " + DimensionConfig.FILE;
        }
        if (DimensionConfig.NATURAL_REQUIRE_DRAGON.get() && !dragonDefeated(level.getServer())) {
            return "the Ender Dragon has not been defeated";
        }
        if (!DimensionConfig.naturalRiftsIn(level)) {
            return "dimension " + level.dimension().location() + " is not in the list";
        }
        if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
            return "player is dead, in creative or in spectator";
        }
        final BlockPos spawn = level.getSharedSpawnPos();
        final double fromSpawn = Math.sqrt(Mth.square(player.getX() - spawn.getX()) + Mth.square(player.getZ() - spawn.getZ()));
        if (fromSpawn < DimensionConfig.NATURAL_MIN_SPAWN_DISTANCE.get()) {
            return "only " + (int) fromSpawn + " blocks from the world spawn";
        }
        final NaturalRiftEntity open = OPEN.get(player.getUUID());
        return open != null && open.isOpen() ? "a rift is already open for this player" : null;
    }

    public static boolean dragonDefeated(MinecraftServer server) {
        final ServerLevel end = server.getLevel(Level.END);
        return end != null && end.getDragonFight() != null && end.getDragonFight().hasPreviouslyKilledDragon();
    }

    /** Essaie d'ouvrir une faille pres du joueur, avec toutes les conditions. */
    public static boolean attempt(ServerPlayer player) {
        String result = refusal(player);
        if (result == null) {
            final Vec3 floor = findPlace(player);
            if (floor == null) {
                result = "no open place found";
            } else {
                openFor(player, floor);
                result = null;
            }
        }
        lastAttempt = player.getScoreboardName() + ": " + (result == null ? "opened at " + OPEN.get(player.getUUID()).blockPosition()
                .toShortString() : result);
        return result == null;
    }

    public static NaturalRiftEntity openFor(ServerPlayer player, Vec3 floor) {
        final float yaw = (float) Math.toDegrees(Math.atan2(-(player.getX() - floor.x), player.getZ() - floor.z));
        final NaturalRiftEntity rift = NaturalRiftEntity.open(player.serverLevel(), floor, yaw,
                DimensionConfig.NATURAL_LIFETIME.get() * 20, DimensionConfig.NATURAL_PULL_RADIUS.get());
        OPEN.put(player.getUUID(), rift);
        TheRift.LOGGER.info("Faille naturelle ouverte en {} pour {}", rift.blockPosition().toShortString(), player.getScoreboardName());
        return rift;
    }

    @Nullable
    private static Vec3 findPlace(ServerPlayer player) {
        final ServerLevel level = player.serverLevel();
        final RandomSource random = level.random;
        for (int i = 0; i < ATTEMPTS; i++) {
            final double angle = random.nextDouble() * Math.PI * 2;
            final double d = Mth.lerp(random.nextDouble(), MIN_DISTANCE, MAX_DISTANCE);
            final BlockPos column = BlockPos.containing(player.getX() + Math.cos(angle) * d, 0, player.getZ() + Math.sin(angle) * d);
            if (!level.isPositionEntityTicking(column)) {
                continue;
            }
            final BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
            if (fits(level, feet)) {
                return Vec3.atBottomCenterOf(feet);
            }
        }
        return null;
    }

    private static boolean fits(ServerLevel level, BlockPos feet) {
        final BlockPos ground = feet.below();
        final BlockState floor = level.getBlockState(ground);
        final BlockPos spawn = level.getSharedSpawnPos();
        final int protection = level.dimension() == Level.OVERWORLD ? level.getServer().getSpawnProtectionRadius() : 0;
        if (Math.max(Math.abs(feet.getX() - spawn.getX()), Math.abs(feet.getZ() - spawn.getZ())) <= protection
                || !level.getWorldBorder().isWithinBounds(feet) || level.isOutsideBuildHeight(feet.above(5))) {
            return false;
        }
        return level.canSeeSky(feet) && floor.isFaceSturdy(level, ground, net.minecraft.core.Direction.UP)
                && floor.getFluidState().isEmpty() && level.getFluidState(feet).isEmpty()
                && level.noCollision(new AABB(feet).inflate(1, 0, 1).expandTowards(0, 3, 0).deflate(0.01));
    }

    public static String status(ServerPlayer player) {
        final String refusal = refusal(player);
        return "enabled: " + DimensionConfig.naturalRifts()
                + ", dragon defeated: " + dragonDefeated(player.server) + ", average: " + DimensionConfig.NATURAL_AVERAGE_MINUTES.get()
                + " min\n" + player.getScoreboardName() + ": " + (refusal == null ? "ready" : refusal)
                + "\nentry point: " + RiftTravel.entry(player).map(e -> e.level().location() + " " + BlockPos.containing(e.pos())
                .toShortString()).orElse("none") + "\nlast attempt: " + lastAttempt;
    }
}

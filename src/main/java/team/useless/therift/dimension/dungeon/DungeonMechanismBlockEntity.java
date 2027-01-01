package team.useless.therift.dimension.dungeon;

import team.useless.therift.dimension.content.DungeonContent;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.content.DungeonMechanismBlock;
import team.useless.therift.dimension.content.DungeonMechanismBlock.State;
import team.useless.therift.dimension.world.RiftWorld;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Heart of the temple ({@link DungeonHeart}): shows the progress and takes the great door apart. Placed elsewhere, it does
 * nothing.
 */
public final class DungeonMechanismBlockEntity extends BlockEntity {
    public DungeonMechanismBlockEntity(BlockPos pos, BlockState state) {
        super(DungeonContent.DUNGEON_MECHANISM_BE.get(), pos, state);
    }

    /** Distance from the seal up to which the great door has already come apart. */
    private double opened;
    /** The door waits to be looked at this long before opening (ticks). */
    private static final int GAZE = 8;
    private int watched;
    /** Ticks before the door starts coming apart: the cinematic settles in ({@link DoorScene}). */
    private int curtain;
    private static final BlockPos SEAL = new BlockPos(127, ForestDungeon.H2 + 5, 127);
    /** Points of the door to look at, every other block: the heart of the temple often hides part of it. */
    private static final List<BlockPos> SEEN = ForestDungeon.DOOR.keySet().stream()
            .filter(p -> p.getX() + p.getZ() == 253 && p.getX() % 2 == 0 && p.getY() % 2 == 0).toList();
    /** Cosine of the angle between the look and a point of the door (30 degrees). */
    private static final double SIGHT = 0.866;

    private static BlockPos door(DungeonSite site) {
        return site.toWorld(SEAL);
    }

    public void tick() {
        final long time = level.getGameTime();
        if (time % 2 != 0 || !(level instanceof ServerLevel server) || !RiftWorld.isRift(level)) {
            return;
        }
        final DungeonSite site = DungeonSite.at(worldPosition.getX(), worldPosition.getZ());
        if (site == null || !site.toLocal(worldPosition).equals(ForestDungeon.MECHANISM)) {
            return;
        }
        final DungeonData.State state = DungeonData.get(server).of(site);
        if (state.open && opened < 12) {
            // the door waits for a player to look at it (asked by the team, 26 December 2026), then everyone in the dungeon
            // sees it open
            if (opened > 0) {
                openDoor(server, site);
            } else if (curtain > 0) {
                curtain -= 2;
                if (curtain < 26 && curtain % 4 == 0) {
                    // the seal awakens
                    DoorScene.particles(server, ParticleContent.SAP_GLOW.get(), DoorScene.point(site, 1.2, 0, 5.5), 5, 0.9, 0.05);
                }
                if (curtain <= 0) {
                    DoorScene.sound(server, door(site), SoundContent.DUNGEON_DOOR_OPEN.get(), 3f, 0.8f);
                    DoorScene.particles(server, ParticleContent.HEART_FLARE.get(), DoorScene.point(site, 1.2, 0, 5.5), 1, 0, 0);
                    openDoor(server, site);
                }
            } else {
                watched = watched(server, site) ? watched + 2 : 0;
                if (watched >= GAZE && DoorScene.ready(server, site)) {
                    if (isShut(server, site)) {
                        DoorScene.play(server, site);
                        curtain = DoorScene.OPENING;
                    } else {
                        // already started before a restart
                        openDoor(server, site);
                    }
                }
            }
        } else if (!state.open) {
            opened = watched = curtain = 0;
        }
        if (time % 10 == 0 && !state.defeated && level.hasNearbyAlivePlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 48)) {
            DungeonHeart.refresh(server, site, state);
            DungeonHeart.sparks(server, site, state);
        }
    }

    /** Is the seal of the great door still in place? */
    static boolean isShut(ServerLevel level, DungeonSite site) {
        return !level.getBlockState(door(site)).isAir();
    }

    /**
     * Debug: closes the great door, ready to reopen as soon as it is looked at. False if the heart of the temple is
     * missing.
     */
    public static boolean replay(ServerLevel level, DungeonSite site) {
        if (!(level.getBlockEntity(site.toWorld(ForestDungeon.MECHANISM)) instanceof DungeonMechanismBlockEntity heart)) {
            return false;
        }
        final DungeonPlan plan = ForestDungeon.plan(site);
        for (BlockPos local : ForestDungeon.DOOR.keySet()) {
            final short code = plan.code(local.getX(), local.getY(), local.getZ());
            if (code > DungeonPlan.AIR) {
                level.setBlock(site.toWorld(local), plan.state(code), Block.UPDATE_ALL);
            }
        }
        heart.opened = heart.watched = heart.curtain = 0;
        final DungeonData data = DungeonData.get(level);
        data.of(site).open = true;
        data.setDirty();
        return true;
    }

    /** A player is in the temple with the great door before their eyes. */
    private static boolean watched(ServerLevel level, DungeonSite site) {
        for (ServerPlayer player : level.players()) {
            final BlockPos at = site.toLocal(player.blockPosition());
            if (!player.isAlive() || player.isSpectator() || at.getX() < 96 || at.getX() > 132 || at.getZ() < 96 || at.getZ() > 132
                    || at.getY() < ForestDungeon.H2 - 1 || at.getY() > ForestDungeon.H2 + 14) {
                continue;
            }
            final Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
            for (BlockPos point : SEEN) {
                final Vec3 to = Vec3.atCenterOf(site.toWorld(point));
                if (look.dot(to.subtract(eye).normalize()) > SIGHT && ForestDungeon.DOOR.containsKey(site.toLocal(level.clip(new ClipContext(eye, to,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getBlockPos()))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The great door comes apart in rings, from the seal to the edges. Resumes after a restart. */
    private void openDoor(ServerLevel server, DungeonSite site) {
        final double from = opened;
        opened += 0.2;
        final DungeonPlan plan = ForestDungeon.plan(site);
        boolean any = false;
        for (var cell : ForestDungeon.DOOR.entrySet()) {
            final BlockPos local = cell.getKey();
            if (cell.getValue() < from || cell.getValue() >= opened) {
                continue;
            }
            final BlockPos pos = site.toWorld(local);
            final BlockState state = level.getBlockState(pos);
            final short code = plan.code(local.getX(), local.getY(), local.getZ());
            if (code > DungeonPlan.AIR && state.is(plan.state(code).getBlock())) {
                any = true;
                level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                final Vec3 middle = Vec3.atCenterOf(pos);
                DoorScene.particles(server, new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, state), middle, 6, 0.3, 0.05);
                DoorScene.particles(server, ParticleContent.CRYSTAL_SHARD.get(), middle, 2, 0.3, 0.12);
                DoorScene.particles(server, ParticleContent.RIFT_DUST_PUFF.get(), middle, 1, 0.3, 0.02);
            }
        }
        if (any && level.getGameTime() % 8 == 0) {
            DoorScene.sound(server, door(site), SoundContent.DUNGEON_MECHANISM_REPAIRED.get(), 1.5f, 0.5f + (float) opened * 0.06f);
        }
    }
}

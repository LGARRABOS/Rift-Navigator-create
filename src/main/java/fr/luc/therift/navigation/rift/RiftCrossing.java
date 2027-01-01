package fr.luc.therift.navigation.rift;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import fr.luc.therift.navigation.RiftConfig;
import fr.luc.therift.TheRift;
import fr.luc.therift.navigation.content.RiftConsoleBlockEntity;
import fr.luc.therift.navigation.content.RiftEmitterBlockEntity;
import fr.luc.therift.navigation.jump.ArrivalAlert;
import fr.luc.therift.navigation.jump.JumpService;
import fr.luc.therift.navigation.jump.Passage;
import fr.luc.therift.navigation.warp.ShipGroup;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3d;

import java.util.List;
import java.util.UUID;

/**
 * Crossing a departure rift: as soon as part of the ship touches the plane of the rift, the whole ship jumps (even if
 * it sticks out of the rift). The jump leaves at the next tick, outside the entity's tick.
 */
public final class RiftCrossing {

    /** Beyond this distance between the ship and its rift, the rift closes. */
    private static final double MAX_DISTANCE = 160.0;

    private RiftCrossing() {
    }

    static void tick(ServerLevel level, RiftEntity rift) {
        final ServerSubLevel ship = rift.ship();
        if (ship == null || ship.isRemoved()) {
            rift.close();
            return;
        }
        final BoundingBox3dc box = ship.boundingBox();
        final AABB shipBox = new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
        if (shipBox.getCenter().distanceTo(rift.position()) > MAX_DISTANCE) {
            tell(level, ship, Component.translatable("message.therift.rift.lost").withStyle(ChatFormatting.RED),
                    false);
            rift.close();
            return;
        }
        if (touches(shipBox, rift)) {
            rift.release();
        }
        if (rift.tickCount % 20 == 1) {
            final JumpService.ShipState state = JumpService.inspect(ship);
            final RiftEmitterBlockEntity emitter = state.emitter();
            if (state.generator() != null && state.console() != null && rift.anchorId() != null) {
                ArrivalAlert.imminent(level.getServer(), rift.anchorId(), state.generator(), state.console().shipName(),
                        rift.normal());
            }
            if (emitter != null) {
                // Beam of the emitter stretched to the plane of the rift.
                final Vec3 from = Sable.HELPER.projectOutOfSubLevel(level, Vec3.atCenterOf(emitter.getBlockPos()));
                final float length = (float) Math.max(1.0, rift.position().subtract(from).dot(rift.normal()) - 0.5);
                emitter.setBeam(RiftEmitterBlockEntity.BEAM_RIFT, 1f, rift.color(), Math.min(48f, length));
            }
            JumpService.keepArrivalLoaded(level.getServer(), rift.anchorId(), box);
            JumpService.keepDepartureLoaded(ship);
            final int emitterTier = state.emitterTier();
            final List<ServerSubLevel> group = ShipGroup.carried(ship);
            for (Player player : Passage.around(level, group)) {
                if (RiftPassengers.atRisk(player, emitterTier, group)) {
                    // Standing on the deck: they will be torn apart. Instruction in the middle of the screen and alarm.
                    final Component sit = Component.translatable("message.therift.rift.sit_down_open")
                            .withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                    fr.luc.therift.navigation.jump.RiftHud.banner(player, sit, 1);
                    player.displayClientMessage(sit, true);
                    if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                        serverPlayer.playNotifySound(fr.luc.therift.navigation.content.RiftSounds.RIFT_WARNING.get(),
                                net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
                    }
                } else {
                    player.displayClientMessage(Component.translatable("message.therift.rift.open",
                            rift.ticksLeft() / 20).withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
            }
            // The open rift rumbles: looping sound on the client (RiftEntity.tick).
        }
        if (rift.tickCount == rift.crossableAt()) {
            // The rift becomes crossable: same announcement in the middle of the screen as the imminent arrival.
            for (Player player : Passage.around(level, ShipGroup.carried(ship))) {
                fr.luc.therift.navigation.jump.RiftHud.banner(player, Component.translatable("message.therift.rift.open",
                        rift.ticksLeft() / 20).withStyle(ChatFormatting.LIGHT_PURPLE), 3);
            }
        }
        if (rift.isCrossable()) {
            pull(level, ship, shipBox, rift);
            transit(level, rift, ship);
        }
        if (rift.isCrossable() && touches(shipBox, rift) && rift.markCrossed()) {
            final MinecraftServer server = level.getServer();
            final UUID anchorId = rift.anchorId();
            final Vec3 normal = rift.normal();
            server.tell(new TickTask(server.getTickCount(), () -> cross(level, rift, ship, anchorId, normal)));
        }
    }

    /**
     * Pull: once the rift is formed, the ship is drawn towards it at constant speed (reached in 1 s), recentred on its
     * axis and stabilised in rotation. Without this, a ship without propellers would stay where it is.
     */
    private static void pull(ServerLevel level, ServerSubLevel ship, AABB shipBox, RiftEntity rift) {
        final double speed = RiftConfig.RIFT_PULL_SPEED.get();
        final SubLevelPhysicsSystem system = SubLevelPhysicsSystem.get(level);
        if (speed <= 0 || system == null) {
            return;
        }
        final PhysicsPipeline pipeline = system.getPipeline();
        final Vector3d current = pipeline.getLinearVelocity(ship, new Vector3d());
        final Vector3d angular = pipeline.getAngularVelocity(ship, new Vector3d());
        if (current == null) {
            return;
        }
        final Vec3 n = rift.normal();
        final Vec3 toRift = rift.position().subtract(shipBox.getCenter());
        // Offset from the centre of the rift, in its plane: corrected in about one second, 4 blocks/s at most.
        Vec3 lateral = toRift.subtract(n.scale(toRift.dot(n)));
        if (lateral.length() > 4.0) {
            lateral = lateral.normalize().scale(4.0);
        }
        final double ramp = Math.min(1.0, (rift.tickCount - rift.crossableAt()) / 20.0);
        final double along = Math.max(current.dot(n.x, n.y, n.z), speed * ramp);
        final Vec3 target = n.scale(along).add(lateral);
        final Vector3d linear = new Vector3d(
                current.x + (target.x - current.x) * 0.25,
                current.y + (target.y - current.y) * 0.25,
                current.z + (target.z - current.z) * 0.25);
        // Rotation: brought back to level (heading kept), otherwise the drag tips the ship over.
        final Vector3d level0 = fr.luc.therift.navigation.warp.ShipStabilizer.correction(ship.logicalPose().orientation());
        // Rotation around the vertical cut: the drag (daughter ship docked on the side) turned the heading by about 1
        // degree at each jump (measured on the server).
        final Vector3d spin = angular == null ? level0 : angular.mul(1, 0, 1).lerp(level0, 0.3);
        pipeline.resetVelocity(ship);
        pipeline.addLinearAndAngularVelocity(ship, linear, spin);
        pipeline.wakeUp(ship);
    }

    private static void cross(ServerLevel level, RiftEntity rift, ServerSubLevel ship, UUID anchorId, Vec3 normal) {
        final BoundingBox3dc box = ship.boundingBox();
        final AABB shipBox = new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
        final List<? extends Player> aboard = ship.isRemoved() ? List.of() : Passage.aboard(level, ship);
        final JumpService.ShipState state = ship.isRemoved() ? null : JumpService.inspect(ship);
        final RiftConsoleBlockEntity console = state == null ? null : state.console();
        if (state != null && state.emitter() != null) {
            state.emitter().setBeam(RiftEmitterBlockEntity.BEAM_OFF, 0f, rift.color());
        }
        if (state != null && state.generator() != null) {
            // The announcement crack closes: the arrival rift opens in its place.
            ArrivalAlert.end(state.generator());
        }
        final JumpService.Outcome outcome = console == null
                ? new JumpService.Outcome(false, Component.translatable("message.therift.jump.failed",
                        Component.translatable("status.therift.no_console")).withStyle(ChatFormatting.RED))
                : JumpService.jump(level.getServer(), console, anchorId, normal, rift.position());
        rift.close();
        if (!outcome.success()) {
            TheRift.LOGGER.info("Traversee de faille refusee : {}", outcome.message().getString());
        }
        for (Player player : outcome.silent() ? List.<Player>of() : aboard) {
            player.displayClientMessage(outcome.message(), false);
            if (outcome.success()) {
                fr.luc.therift.navigation.jump.RiftHud.banner(player, outcome.message(), 3);
            }
        }
    }

    /**
     * Lone travellers: what goes through the open rift without being aboard the ship. Items, arrows, falling blocks
     * (and spared living beings: Creative, tag rift_immune, non-lethal rift) come out above the anchor with their
     * speed; other living beings are torn apart, bosses pushed back.
     */
    private static void transit(ServerLevel level, RiftEntity rift, ServerSubLevel ship) {
        final Vec3 n = rift.normal();
        final Vec3 c = rift.position();
        final Vec3[] axes = RiftEntity.axes(n);
        final double hw = rift.riftWidth() / 2.0;
        final double hh = rift.riftHeight() / 2.0;
        final List<AABB> aboard = ShipGroup.carried(ship).stream().map(s -> s.boundingBox().toMojang().inflate(2.0)).toList();
        final List<Entity> crossing = level.getEntities(rift, rift.riftBox().inflate(2.0), e -> e.isAlive()
                && !(e instanceof RiftEntity) && !e.isPassenger() && !e.isSpectator()
                && !Sable.HELPER.isInPlotGrid(e) && aboard.stream().noneMatch(e.getBoundingBox()::intersects));
        if (crossing.isEmpty()) {
            return;
        }
        for (Entity e : crossing) {
            final Vec3 now = e.position().add(0, e.getBbHeight() / 2, 0);
            final Vec3 before = new Vec3(e.xo, e.yo + e.getBbHeight() / 2, e.zo);
            final double d1 = now.subtract(c).dot(n);
            final double d0 = before.subtract(c).dot(n);
            if (d0 == d1 || Math.signum(d0) == Math.signum(d1) && d1 != 0) {
                continue;
            }
            final Vec3 rel = now.subtract(c);
            final double u = rel.dot(axes[0]) / hw;
            final double v = rel.dot(axes[1]) / hh;
            // Spindle shape: we accept the inscribed ellipse.
            if (u * u + v * v > 1.0) {
                continue;
            }
            switch (RiftPassengers.fate(e)) {
                case KILL -> RiftPassengers.kill(level, (net.minecraft.world.entity.LivingEntity) e, null);
                case REPEL -> RiftPassengers.repel(e, n, d1 - d0);
                case SAFE -> EntityTransit.send(level, e, rift, rel.subtract(n.scale(rel.dot(n))), d1 - d0);
            }
        }
    }

    static void expired(ServerLevel level, RiftEntity rift) {
        final ServerSubLevel ship = rift.ship();
        if (ship == null || ship.isRemoved()) {
            return;
        }
        tell(level, ship, Component.translatable("message.therift.rift.closed").withStyle(ChatFormatting.RED), false);
    }

    /** Does the ship touch the plane of the rift, inside its surface? */
    static boolean touches(AABB shipBox, RiftEntity rift) {
        if (!shipBox.intersects(rift.riftBox())) {
            return false;
        }
        final Vec3 n = rift.normal();
        final Vec3 c = rift.position();
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            final double x = (i & 1) == 0 ? shipBox.minX : shipBox.maxX;
            final double y = (i & 2) == 0 ? shipBox.minY : shipBox.maxY;
            final double z = (i & 4) == 0 ? shipBox.minZ : shipBox.maxZ;
            final double d = (x - c.x) * n.x + (y - c.y) * n.y + (z - c.z) * n.z;
            min = Math.min(min, d);
            max = Math.max(max, d);
        }
        return min <= 0 && max >= 0;
    }

    private static void tell(ServerLevel level, ServerSubLevel ship, Component message, boolean actionBar) {
        for (Player player : Passage.around(level, ShipGroup.carried(ship))) {
            player.displayClientMessage(message, actionBar);
        }
    }

    /**
     * Size of a rift for a ship going through it along {@code normal}: its cross-section, plus a margin, capped at the
     * maximum side of the portal. Returns {width, height, half-depth of the ship}.
     */
    public static float[] size(BoundingBox3dc box, Vec3 normal, int maxSide) {
        final double ex = (box.maxX() - box.minX()) / 2;
        final double ey = (box.maxY() - box.minY()) / 2;
        final double ez = (box.maxZ() - box.minZ()) / 2;
        final Vec3[] axes = RiftEntity.axes(normal);
        final double sectionW = 2 * (Math.abs(axes[0].x) * ex + Math.abs(axes[0].y) * ey + Math.abs(axes[0].z) * ez);
        final double sectionH = 2 * (Math.abs(axes[1].x) * ex + Math.abs(axes[1].y) * ey + Math.abs(axes[1].z) * ez);
        final double depth = Math.abs(normal.x) * ex + Math.abs(normal.y) * ey + Math.abs(normal.z) * ez;
        final double scale = fr.luc.therift.navigation.RiftConfig.RIFT_SIZE_SCALE.get();
        // Width: cross-section + 4 blocks, +25%. Height: the tear tapers at the top and bottom, it must be much taller
        // than the ship (x 1.8) and never lower than 90% of its width nor than 10 blocks.
        final double w = (sectionW + 4) * 1.25 * scale;
        final double h = Math.max(Math.max((sectionH + 4) * 1.8, w * 0.9), 10) * scale;
        return new float[]{(float) Math.min(maxSide, w), (float) Math.min(maxSide * 1.6, h), (float) depth};
    }
}

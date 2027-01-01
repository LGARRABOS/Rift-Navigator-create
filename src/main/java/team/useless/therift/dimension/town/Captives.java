package team.useless.therift.dimension.town;

import javax.annotation.Nullable;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.progress.Milestones;
import team.useless.therift.dimension.content.SoundContent;
import team.useless.therift.dimension.network.NoticePayload;
import team.useless.therift.dimension.temple.VillageRiftEntity;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * The crew of the Albatros, locked up by the Creature (the team, 1 January 2027). Whoever builds a prison only needs three calls: {@link #isFree} to know if the cell is
 * empty, {@link #hold} every second while someone may see the prisoner, and {@link #release} when the way out opens. The town takes over from there: it wakes up
 * with the captain, and everyone set free walks in ({@link Town}).
 */
public final class Captives {
    /** Ticks without {@link #hold} before the body goes away. */
    private static final int FORGOTTEN = 60;
    /** The release, tick by tick: a few words, the rift, a few steps, gone. */
    private static final int SPEAKS = 10, RIFT = 50, LEAVES = 95, GONE = 190, EARSHOT = 24;

    private static final class Cell {
        final String id;
        Resident body;
        BlockPos spot;
        Direction facing;
        long seen;
        /** Set once the release has begun. */
        Vec3 exit;
        int age;

        Cell(String id) {
            this.id = id;
        }
    }

    private static final Map<String, Cell> CELLS = new HashMap<>();

    private Captives() {
    }

    /** Set free, already living in the town, or town turned off in the config: the cell is empty. */
    public static boolean isFree(ServerLevel rift, String id) {
        final TownData data = TownData.get(rift);
        return !Town.isOn() || data.freed.contains(id) || data.folk(id) != null && (data.open || data.isAwake() && !Roster.CAPTIVES.subList(0, 3).contains(id));
    }

    /** The cage in the sky, for the compass; {@code null} while it does not hang there. */
    @Nullable
    public static BlockPos cage(ServerLevel rift) {
        return SkyCage.place(rift);
    }

    /** True once the captain is free: the quest for the others has begun. */
    public static boolean isQuestOn(ServerLevel rift) {
        final TownData data = TownData.get(rift);
        return Town.isOn() && data.freed.contains(Roster.CAPTAIN) && !data.open;
    }

    /** Shows the prisoner standing there. To be called again at least every two seconds; does nothing once he is free. */
    public static void hold(ServerLevel rift, String id, BlockPos spot, Direction facing) {
        final Cell known = CELLS.get(id);
        if (isFree(rift, id) || known != null && known.exit != null || !RiftWorld.settled(rift, spot.getX() >> 4, spot.getZ() >> 4)) {
            return;
        }
        if (known != null && known.body != null && !known.body.isRemoved() && !spot.equals(known.spot) && known.body.level().hasNearbyAlivePlayer(known.body.getX(), known.body.getY(), known.body.getZ(), 48)) {
            // the same prisoner in another dungeon: someone is looking at him there
            return;
        }
        final Cell cell = CELLS.computeIfAbsent(id, Cell::new);
        cell.seen = rift.getGameTime();
        if (cell.body == null || cell.body.isRemoved() || !spot.equals(cell.spot)) {
            if (cell.body != null) {
                cell.body.discard();
            }
            cell.spot = spot.immutable();
            cell.facing = facing;
            cell.body = TownContent.RESIDENT.get().create(rift);
            if (cell.body == null) {
                return;
            }
            cell.body.captive = true;
            cell.body.become(id);
            cell.body.moveTo(spot.getX() + 0.5, Route.feet(rift, spot), spot.getZ() + 0.5, facing.toYRot(), 0);
            cell.body.yBodyRot = cell.body.yHeadRot = facing.toYRot();
            rift.addFreshEntity(cell.body);
        }
    }

    /**
     * He thanks the players, a rift opens at {@code exit} (floor level) and he leaves through it. He counts as free at once: a server stopped halfway changes nothing.
     * Safe to call again.
     */
    public static void release(ServerLevel rift, String id, BlockPos spot, Direction facing, Vec3 exit) {
        if (isFree(rift, id)) {
            return;
        }
        final String milestone = switch (id) {
            case "ferren", "reed", "lowe" -> "town_room";
            case "vale" -> "town_flame";
            case "sorel" -> "town_cage";
            default -> null;
        };
        if (milestone != null) {
            rift.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.position().closerThan(spot.getCenter(), 48)).forEach(p -> Milestones.award(p, "adventure/" + milestone));
        }
        hold(rift, id, spot, facing);
        final Cell cell = CELLS.get(id);
        if (cell == null || cell.body == null) {
            free(rift, id);
            return;
        }
        cell.exit = exit;
        set(rift, id);
    }

    /** Free without any scene. */
    public static void free(ServerLevel rift, String id) {
        if (Town.isOn() && Roster.CAPTIVES.contains(id) && set(rift, id)) {
            announce(rift, id);
        }
    }

    private static boolean set(ServerLevel rift, String id) {
        final TownData data = TownData.get(rift);
        if (!data.freed.add(id)) {
            return false;
        }
        data.write("freed_" + id, "#resident.therift." + id);
        data.nextArrival = Math.min(data.nextArrival, data.seconds + 20);
        TheRift.LOGGER.info("Captive set free: {}", id);
        return true;
    }

    private static void announce(ServerLevel rift, String id) {
        Town.tell(rift, "town_freed", Component.translatable("resident.therift." + id));
    }

    static boolean holds(Resident resident) {
        return resident.captive;
    }

    /** The captain lends her spyglass to everyone who speaks to her, and again to whoever lost it, while someone is still locked up. */
    static void equip(ServerPlayer player, TownData data) {
        if (!isQuestOn(player.serverLevel()) || data.freed.containsAll(Roster.CAPTIVES)
                || player.getInventory().contains(s -> s.is(ItemContent.CAPTAIN_SPYGLASS.get()))) {
            return;
        }
        final ItemStack glass = new ItemStack(ItemContent.CAPTAIN_SPYGLASS.get());
        if (!player.getInventory().add(glass)) {
            player.drop(glass, false);
        }
        NoticePayload.show(player, "town_spyglass");
    }

    // ------------------------------------------------------------------ the bodies

    static void tick(ServerLevel rift) {
        if (CELLS.isEmpty()) {
            return;
        }
        CELLS.values().removeIf(cell -> {
            if (cell.body == null || cell.body.isRemoved()) {
                if (cell.exit != null) {
                    announce(rift, cell.id);
                }
                return true;
            }
            if (cell.exit != null) {
                return leave(rift, cell);
            }
            if (rift.getGameTime() - cell.seen > FORGOTTEN) {
                cell.body.discard();
                return true;
            }
            return false;
        });
    }

    private static boolean leave(ServerLevel rift, Cell cell) {
        final Resident body = cell.body;
        final int age = cell.age++;
        if (age == SPEAKS) {
            for (ServerPlayer player : rift.players()) {
                if (!player.isSpectator() && player.distanceToSqr(body) < EARSHOT * EARSHOT) {
                    Talk.say(player, cell.id, cell.id + ".released");
                }
            }
        } else if (age == RIFT) {
            final Vec3 way = cell.exit.subtract(body.position());
            final float yaw = (float) Math.toDegrees(Math.atan2(way.x, -way.z));
            VillageRiftEntity.passage(rift, cell.exit.add(0, 1.5, 0), yaw, 1.9f, 3.2f, GONE - RIFT);
            rift.playSound(null, BlockPos.containing(cell.exit), SoundContent.RIFT_OPEN.get(), SoundSource.NEUTRAL, 0.8f, 1.2f);
        } else if (age >= LEAVES) {
            body.getMoveControl().setWantedPosition(cell.exit.x, cell.exit.y, cell.exit.z, 0.8);
            if (body.position().subtract(cell.exit).horizontalDistanceSqr() < 0.6 || age >= GONE) {
                rift.sendParticles(ParticleTypes.REVERSE_PORTAL, body.getX(), body.getY() + 1, body.getZ(), 40, 0.25, 0.6, 0.25, 0.05);
                body.discard();
                announce(rift, cell.id);
                return true;
            }
        }
        return false;
    }

    static void clear() {
        CELLS.clear();
    }

    static void dismiss() {
        CELLS.values().forEach(cell -> {
            if (cell.body != null) {
                cell.body.discard();
            }
        });
        CELLS.clear();
    }
}

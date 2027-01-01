package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.invasion.District.State;
import team.useless.therift.dimension.invasion.District.Status;
import team.useless.therift.dimension.network.DistrictStatePayload;
import team.useless.therift.dimension.network.DistrictsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The village quarters as this client knows them; empty outside The Rift. For the display in town, and the council table. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class Districts {
    private static final int CALM = 0xBFEFFF;

    /** One cell edge, between inside and outside; {@code floor} is looked up the first time it is drawn. */
    static final class Edge {
        final int x, z;
        final Direction out;
        double floor = Double.NaN;

        Edge(int x, int z, Direction out) {
            this.x = x;
            this.z = z;
            this.out = out;
        }
    }

    public static final class District {
        public final String id, service;
        public final BlockPos heart;
        public final BoundingBox box;
        /** The quarter's own colour. */
        public final int color;
        final List<BlockPos> useful;
        final List<Edge> edges = new ArrayList<>();
        private final List<String> mask;
        private Status status;

        private District(DistrictsPayload.Shape shape) {
            id = shape.id();
            service = shape.service();
            heart = shape.heart();
            box = shape.box();
            color = shape.color();
            mask = shape.mask();
            useful = shape.useful();
            status = new Status(State.CALM, null, 0, 0, 0, heart, false, 0, false);
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        if (inside(x, z) && !inside(x + side.getStepX(), z + side.getStepZ())) {
                            edges.add(new Edge(x, z, side));
                        }
                    }
                }
            }
        }

        public Component name() {
            return Component.translatable("quarter.therift." + id);
        }

        public boolean inside(double x, double z) {
            final int row = (int) Math.floor(z) - box.minZ(), column = (int) Math.floor(x) - box.minX();
            return row >= 0 && column >= 0 && row < box.getZSpan() && column < box.getXSpan()
                    && (mask.isEmpty() || row < mask.size() && column < mask.get(row).length() && mask.get(row).charAt(column) == '#');
        }

        /** Emblem of the quarter, 16 x 16, light: to be tinted with its colour. */
        public ResourceLocation emblem() {
            return TheRift.id("textures/gui/quarter/" + service + ".png");
        }

        public State state() {
            return status.state();
        }

        /** Still a ruin: nothing announces it to whoever walks through. */
        public boolean isSilent() {
            return status.isSilent();
        }

        public Status status() {
            return status;
        }

        /** Colour of what is happening there: the attacker's, or its own if it is free. */
        public int stateColor() {
            return status.attacker() == null ? color : status.attacker().color;
        }

        /** From 0 to 1: what is progressing right now (growing graft, alert). */
        public float progress(float partial) {
            final Level level = Minecraft.getInstance().level;
            return level == null || status.until() <= status.since() ? 0 : Math.clamp((level.getGameTime() + partial - status.since()) / (status.until() - status.since()), 0, 1);
        }
    }

    private static List<District> all = List.of();
    @Nullable
    private static Level last;

    private Districts() {
    }

    public static List<District> all() {
        return all;
    }

    @Nullable
    public static District at(double x, double z) {
        for (District one : all) {
            if (one.inside(x, z)) {
                return one;
            }
        }
        return null;
    }

    /** The quarter whose entrance this post marks: it sometimes stands just outside. */
    static int colorNear(BlockPos pos, boolean state) {
        District best = null;
        double least = 12 * 12;
        for (District one : all) {
            final int dx = Math.max(0, Math.max(one.box.minX() - pos.getX(), pos.getX() - one.box.maxX())), dz = Math.max(0, Math.max(one.box.minZ() - pos.getZ(), pos.getZ() - one.box.maxZ()));
            final double d = one.inside(pos.getX(), pos.getZ()) ? -1 : dx * dx + dz * dz;
            if (d < least) {
                least = d;
                best = one;
            }
        }
        return best == null ? CALM : state ? best.stateColor() : best.color;
    }

    public static void receive(DistrictsPayload payload) {
        last = Minecraft.getInstance().level;
        all = payload.shapes().stream().map(District::new).toList();
    }

    public static void receive(DistrictStatePayload payload) {
        for (int i = 0; i < all.size() && i < payload.states().size(); i++) {
            all.get(i).status = payload.states().get(i);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level != last) {
            last = Minecraft.getInstance().level;
            all = List.of();
        }
    }
}

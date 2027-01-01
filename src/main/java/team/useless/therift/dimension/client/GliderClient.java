package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.network.GliderPayload;
import team.useless.therift.dimension.travel.RiftGlider;
import team.useless.therift.dimension.travel.RiftGrapple;
import team.useless.therift.dimension.world.RiftWorld;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Rift glider on the client: player movement (like any movement on foot, computed here and checked by the server),
 * raised arms and wing above the head.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class GliderClient {
    /** Looking level: 5 blocks/s (slower than sprinting), 2.4 blocks/s of descent, i.e. 2 blocks of distance per block of height. */
    private static final double SPEED = 0.25, SINK = 0.12;
    /** Diving (45 degrees) and pulling up (30 degrees). Pulling up brakes, it never makes you climb. */
    private static final double DIVE_SPEED = 0.36, DIVE_SINK = 0.30, SLOW_SPEED = 0.15, SLOW_SINK = 0.10;
    /** Outside The Rift, normal gravity brings you down faster. */
    private static final double HEAVY = 1.3;
    /** Speed gained per tick up to the wanted pace, and share of the excess speed kept each tick. */
    private static final double GAIN = 0.015, KEEP = 0.92;
    /** Only the grapple's momentum fades gently, in speed as well as climb. */
    private static final double KEEP_SLUNG = 0.97;
    /** The pull of the grapple is much faster than flight: on opening, the sail first brakes down to this speed. */
    private static final double SLUNG_SPEED = 0.65, SLUNG_BRAKE = 0.9;
    private static final double TURN = 0.09, SETTLE = 0.2, SETTLE_UP = 0.07;
    /** Air drag Minecraft applies after each movement: it is undone to keep the momentum. */
    private static final double DRAG = 0.91, DRAG_Y = 0.98;
    /**
     * Grapple released: the glider opens by itself as soon as it can, during this time and with this much void
     * underfoot.
     */
    private static final int AFTER_GRAPPLE = 40;
    private static final double AFTER_GRAPPLE_ABOVE = 1.5;
    /** Two jump presses at most this far apart open the glider, the second one in the air. */
    private static final int DOUBLE_TAP = 10;
    /** In a real free fall (faster than at the end of a jump, with this much void below), a single press is enough. */
    private static final double FREE_FALL = 0.5, FREE_FALL_ABOVE = 3;
    /** The server has not confirmed the opening after this time: it is folded. */
    private static final int UNCONFIRMED = 40;

    /**
     * Opened coming off the grapple: it is still climbing ({@code launched}), it is still going faster than its pace ({@code
     * slung}).
     */
    private static boolean launched, slung;
    private static boolean gliding, pulled;
    private static int openFor, unconfirmed, presses, sinceTap = DOUBLE_TAP + 1;

    private GliderClient() {
    }

    static boolean isOpen() {
        return gliding;
    }

    /** Carried by the glider or the grapple, or has just released the grapple. */
    static boolean lifted() {
        return gliding || pulled || openFor > 0;
    }

    /** End of a scene that cut it in mid-flight: it reopens by itself, as when coming off the grapple. */
    static void reopen() {
        openFor = AFTER_GRAPPLE;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        if (SceneHold.active()) {
            // frozen by a scene: the server has already folded the glider
            gliding = pulled = launched = slung = false;
            openFor = unconfirmed = presses = 0;
            sinceTap = DOUBLE_TAP + 1;
            return;
        }
        final Vec3 v = player.getDeltaMovement();
        // the press that makes you jump is only seen once the player is in the air: alone, it must open nothing
        final boolean tap = presses > 0, twice = presses > 1 || tap && sinceTap <= DOUBLE_TAP;
        presses = 0;
        sinceTap = tap ? 0 : Math.min(sinceTap + 1, DOUBLE_TAP + 1);
        final boolean pulledNow = RiftGrapple.pulled(player);
        openFor = pulled && !pulledNow ? AFTER_GRAPPLE : player.onGround() ? 0 : Math.max(0, openFor - 1);
        pulled = pulledNow;

        final boolean before = gliding, can = RiftGlider.canGlide(player);
        gliding = can && (gliding || twice
                || tap && v.y < -FREE_FALL && RiftGlider.clear(player, FREE_FALL_ABOVE)
                || openFor > 0 && RiftGlider.clear(player, AFTER_GRAPPLE_ABOVE));
        unconfirmed = !gliding || RiftGlider.gliding(player) ? 0 : unconfirmed + 1;
        if (unconfirmed > UNCONFIRMED) {
            gliding = false;
            unconfirmed = 0;
        }
        if (gliding != before) {
            sinceTap = DOUBLE_TAP + 1;
            launched = slung = gliding && openFor > 0;
            openFor = 0;
            PacketDistributor.sendToServer(new GliderPayload(gliding));
        }
        if (gliding) {
            player.setDeltaMovement(fly(player, new Vec3(v.x / DRAG, v.y / DRAG_Y, v.z / DRAG)));
        }
    }

    /** Real jump presses: read once per tick, two very quick presses counted as one, and auto-jump counted. */
    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (event.getAction() == GLFW.GLFW_PRESS && Minecraft.getInstance().options.keyJump.matches(event.getKey(), event.getScanCode())) {
            pressed();
        }
    }

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Post event) {
        if (event.getAction() == GLFW.GLFW_PRESS && Minecraft.getInstance().options.keyJump.matchesMouse(event.getButton())) {
            pressed();
        }
    }

    private static void pressed() {
        if (Minecraft.getInstance().screen == null) {
            presses++;
        }
    }

    /**
     * In flight, the walking keys do not push: Minecraft added their speed every tick, and since air drag is undone
     * here, it piled up (29 blocks/s without ever slowing).
     */
    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        if (event.getEntity() instanceof LocalPlayer && gliding) {
            event.getInput().leftImpulse = 0;
            event.getInput().forwardImpulse = 0;
        }
    }

    /** Speed of the next tick: a pace and a descent chosen by the look. No speed turns into height. */
    private static Vec3 fly(LocalPlayer player, Vec3 v) {
        final double pitch = Mth.clamp(player.getXRot(), -30, 45);
        final double dive = Math.max(0, pitch / 45), climb = Math.max(0, -pitch / 30);
        final boolean brakes = player.input != null && player.input.down;
        double cruise = climb > 0 ? Mth.lerp(climb, SPEED, SLOW_SPEED) : Mth.lerp(dive, SPEED, DIVE_SPEED);
        double sink = climb > 0 ? Mth.lerp(climb, SINK, SLOW_SINK) : Mth.lerp(dive, SINK, DIVE_SINK);
        if (brakes) {
            cruise *= 0.35;
        }
        if (!RiftWorld.isRift(player.level())) {
            sink *= HEAVY;
        }
        double speed = v.horizontalDistance();
        slung &= speed > cruise;
        if (slung && speed > SLUNG_SPEED) {
            speed = SLUNG_SPEED + (speed - SLUNG_SPEED) * SLUNG_BRAKE;
        }
        speed = speed > cruise ? cruise + (speed - cruise) * (brakes ? 0.9 : slung ? KEEP_SLUNG : KEEP) : Math.min(cruise, speed + GAIN);

        final float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        final Vec3 look = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        final Vec3 flat = new Vec3(v.x, 0, v.z);
        final Vec3 way = flat.lengthSqr() < 1.0E-4 ? look : flat.normalize().lerp(look, TURN);
        // U-turn: the sail brakes
        speed *= 1 - 0.03 * (1 - way.normalize().dot(look));
        final Vec3 heading = way.lengthSqr() < 1.0E-3 ? look : way.normalize();
        launched &= v.y > 0;
        return new Vec3(heading.x * speed, Mth.lerp(launched ? SETTLE_UP : SETTLE, v.y, -sink), heading.z * speed);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ItemContent.RIFT_GLIDER.get(), TheRift.id("gliding"),
                (stack, level, entity, seed) -> entity != null && RiftGlider.gliding(entity) ? 1 : 0));
    }

    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return RiftGlider.gliding(entity) ? GliderPose.GLIDING.getValue() : null;
            }
        }, ItemContent.RIFT_GLIDER.get());
    }
}

package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ItemContent;
import fr.luc.therift.dimension.network.GliderPayload;
import fr.luc.therift.dimension.travel.RiftGlider;
import fr.luc.therift.dimension.travel.RiftGrapple;
import fr.luc.therift.dimension.world.RiftWorld;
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
 * Planeur de faille chez le client : mouvement du joueur (comme tout deplacement a pied, calcule ici et verifie par le
 * serveur), bras leves et aile au-dessus de la tete.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class GliderClient {
    /** Regard a l'horizontale : 5 blocs/s (moins que la course), 2,4 blocs/s de descente, soit 2 blocs de distance par bloc de hauteur. */
    private static final double SPEED = 0.25, SINK = 0.12;
    /** En piquant (45 degres) et en cabrant (30 degres). Cabrer freine, il ne fait jamais monter. */
    private static final double DIVE_SPEED = 0.36, DIVE_SINK = 0.30, SLOW_SPEED = 0.15, SLOW_SINK = 0.10;
    /** Hors de The Rift, la gravite normale fait descendre plus vite. */
    private static final double HEAVY = 1.3;
    /** Vitesse gagnee par tick jusqu'a l'allure voulue, et part de la vitesse en trop gardee a chaque tick. */
    private static final double GAIN = 0.015, KEEP = 0.92;
    /** Seul l'elan du grappin se perd doucement, en vitesse comme en montee. */
    private static final double KEEP_SLUNG = 0.97;
    /** La traction du grappin est bien plus rapide que le vol : a l'ouverture, la voile freine d'abord jusqu'a cette vitesse. */
    private static final double SLUNG_SPEED = 0.65, SLUNG_BRAKE = 0.9;
    private static final double TURN = 0.09, SETTLE = 0.2, SETTLE_UP = 0.07;
    /** Freinage de l'air que Minecraft applique apres chaque deplacement : on le defait pour garder l'elan. */
    private static final double DRAG = 0.91, DRAG_Y = 0.98;
    /** Grappin lache : le planeur s'ouvre seul des qu'il le peut, pendant ce temps et avec ce vide sous les pieds. */
    private static final int AFTER_GRAPPLE = 40;
    private static final double AFTER_GRAPPLE_ABOVE = 1.5;
    /** Deux appuis sur saut separes de ce temps au plus ouvrent le planeur, le second en l'air. */
    private static final int DOUBLE_TAP = 10;
    /** En vraie chute libre (plus vite qu'a la fin d'un saut, avec ce vide dessous), un seul appui suffit. */
    private static final double FREE_FALL = 0.5, FREE_FALL_ABOVE = 3;
    /** Le serveur n'a pas confirme l'ouverture apres ce temps : on le replie. */
    private static final int UNCONFIRMED = 40;

    /** Ouvert en sortie de grappin : il monte encore ({@code launched}), il va encore plus vite que son allure ({@code slung}). */
    private static boolean launched, slung;
    private static boolean gliding, pulled;
    private static int openFor, unconfirmed, presses, sinceTap = DOUBLE_TAP + 1;

    private GliderClient() {
    }

    static boolean isOpen() {
        return gliding;
    }

    /** Porte par le planeur ou le grappin, ou vient de lacher le grappin. */
    static boolean lifted() {
        return gliding || pulled || openFor > 0;
    }

    /** Fin d'une scene qui l'a coupe en plein vol : il se rouvre seul, comme en sortie de grappin. */
    static void reopen() {
        openFor = AFTER_GRAPPLE;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        if (SceneHold.active()) {
            // fige par une scene : le serveur a deja replie le planeur
            gliding = pulled = launched = slung = false;
            openFor = unconfirmed = presses = 0;
            sinceTap = DOUBLE_TAP + 1;
            return;
        }
        final Vec3 v = player.getDeltaMovement();
        // l'appui qui fait sauter n'est vu qu'une fois le joueur en l'air : seul, il ne doit rien ouvrir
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

    /** Vrais appuis sur saut : lus une fois par tick, deux appuis tres rapides n'en faisaient qu'un, et le saut automatique comptait. */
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
     * En vol, les touches de marche ne poussent pas : Minecraft ajoutait leur vitesse a chaque tick, et
     * comme le freinage de l'air est defait ici, elle s'accumulait (29 blocs/s sans jamais ralentir).
     */
    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        if (event.getEntity() instanceof LocalPlayer && gliding) {
            event.getInput().leftImpulse = 0;
            event.getInput().forwardImpulse = 0;
        }
    }

    /** Vitesse du tick suivant : une allure et une descente choisies par le regard. Aucune vitesse ne se change en hauteur. */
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
        // demi-tour : la voile freine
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

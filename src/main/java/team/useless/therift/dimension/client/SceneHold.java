package team.useless.therift.dimension.client;

import com.mojang.blaze3d.platform.InputConstants;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.network.SceneOverPayload;
import team.useless.therift.dimension.network.VoiceSkipPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Player frozen during a scene ({@link RiftVoiceOverlay}, {@link SceneCamera}): no movement, look, action or inventory; the server
 * protects them ({@code rift/RiftVoice}). Holding Escape skips the scene (asked by the team, 26 December 2026).
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
final class SceneHold {
    /** Skip the scene: Escape held for this many ticks; released earlier than {@link #TAP_TICKS}, it opens the pause menu as usual. */
    private static final int SKIP_TICKS = 50;
    private static final int TAP_TICKS = 6;
    private static final int TEXT = 0xF0C8FF, LINE = 0xF066F0, LINE_DARK = 0x7A3FD0;

    private static boolean active;
    /** Early end of the current scene; null when it is already ending. */
    @Nullable
    private static Runnable skip;
    private static boolean escape;
    private static int skipping;
    /**
     * Player caught in mid-flight or falling: held at this place, then given their momentum back. Null if they are on
     * the ground.
     */
    @Nullable
    private static Vec3 heldAt;
    private static Vec3 momentum = Vec3.ZERO;
    /** They were flying with the glider or the grapple: the glider reopens by itself at the end, if they have one. */
    private static boolean flown;
    private static boolean gliding;
    /** Ticks left, once released, during which a double jump must not grant the creative flight lent by the server. */
    private static int released;

    private SceneHold() {
    }

    static boolean active() {
        return active;
    }

    /**
     * A scene is coming: remember whether they are flying now, because the server folds the glider at once and the scene may start
     * later.
     */
    static void prepare() {
        flown = GliderClient.lifted();
        gliding = GliderClient.isOpen();
    }

    static void begin(Runnable onSkip) {
        begin(onSkip, false);
    }

    /** @param aboard on board a moving ship: do not hold them in place */
    static void begin(Runnable onSkip, boolean aboard) {
        final Minecraft mc = Minecraft.getInstance();
        active = true;
        NoticeOverlay.hold();
        skip = onSkip;
        if (mc.player != null && mc.screen instanceof AbstractContainerScreen<?>) {
            mc.player.closeContainer();
        }
        heldAt = !aboard && mc.player != null && inTheAir(mc.player) ? mc.player.position() : null;
        if (!flown) {
            prepare();
        }
        // the pull of the grapple must not throw them into the void at the end
        momentum = heldAt == null || flown && !gliding ? Vec3.ZERO : mc.player.getDeltaMovement();
    }

    /** Another scene takes over, the player stays frozen. */
    static void resume(Runnable onSkip) {
        skip = onSkip;
    }

    /** The scene is ending: there is nothing left to skip. */
    static void closing() {
        skip = null;
    }

    static void end() {
        active = false;
        skip = null;
        final LocalPlayer player = Minecraft.getInstance().player;
        if (heldAt != null && player != null) {
            player.setDeltaMovement(momentum);
            released = 40;
        }
        if (player != null) {
            PacketDistributor.sendToServer(new SceneOverPayload());
            if (flown && heldAt != null) {
                GliderClient.reopen();
            }
        }
        flown = false;
        heldAt = null;
    }

    /**
     * Called when Minecraft wants to open the pause menu ({@code mixin/MinecraftPauseMixin}): true if Escape is being used to skip the scene.
     * Stays true until released, because a held key repeats.
     */
    static boolean keepsEscape() {
        if (!escapeDown() || !escape && skip == null && !active) {
            return false;
        }
        escape = true;
        return true;
    }

    private static boolean escapeDown() {
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), InputConstants.KEY_ESCAPE);
    }

    private static void onSkipTick(Minecraft mc) {
        if (!escape) {
            skipping = Math.max(0, skipping - 2);
        } else if (!escapeDown()) {
            escape = false;
            // scene already over: the key was only used to skip it
            if (skipping < TAP_TICKS && skip != null) {
                mc.pauseGame(false);
            }
        } else if (mc.screen == null && skip != null && ++skipping >= SKIP_TICKS) {
            final Runnable now = skip;
            skip = null;
            now.run();
            PacketDistributor.sendToServer(new VoiceSkipPayload());
        }
    }

    /** Gliding, or above more than 3 blocks of void (a simple jump lands by itself). */
    private static boolean inTheAir(LocalPlayer player) {
        return !player.onGround() && !player.isInWater() && !player.isPassenger() && !player.getAbilities().flying
                && (player.isFallFlying() || player.level().noCollision(player, player.getBoundingBox().expandTowards(0, -3, 0)));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        onSkipTick(mc);
        if (mc.isPaused()) {
            return;
        }
        if (released > 0) {
            released--;
            if (mc.player.getAbilities().flying && !mc.player.getAbilities().mayfly) {
                mc.player.getAbilities().flying = false;
                mc.player.onUpdateAbilities();
            }
        }
        if (heldAt != null) {
            // Dead or teleported by something else: they are not brought back.
            if (!mc.player.isAlive() || mc.player.position().distanceToSqr(heldAt) > 16) {
                heldAt = null;
            } else {
                mc.player.setPos(heldAt);
                mc.player.setDeltaMovement(Vec3.ZERO);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        active = false;
        skip = null;
        heldAt = null;
        flown = false;
        released = 0;
        escape = false;
        skipping = 0;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMove(MovementInputUpdateEvent event) {
        if (active) {
            final var input = event.getInput();
            input.forwardImpulse = 0f;
            input.leftImpulse = 0f;
            input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        }
    }

    /** Sensitivity that cancels all movement: Minecraft computes (s x 0.6 + 0.2) cubed. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLook(CalculatePlayerTurnEvent event) {
        if (active) {
            event.setMouseSensitivity(-1.0 / 3.0);
        }
    }

    @SubscribeEvent
    public static void onAction(InputEvent.InteractionKeyMappingTriggered event) {
        if (active) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onScreen(ScreenEvent.Opening event) {
        if (active && event.getNewScreen() instanceof AbstractContainerScreen<?>) {
            event.setCanceled(true);
        }
    }

    /** Keys that act without going through {@link #onAction}: drop, swap hands, hotbar, inventory. */
    @SubscribeEvent
    public static void onKeys(ClientTickEvent.Pre event) {
        if (!active) {
            return;
        }
        final Options options = Minecraft.getInstance().options;
        drain(options.keyDrop);
        drain(options.keySwapOffhand);
        drain(options.keyInventory);
        for (KeyMapping key : options.keyHotbarSlots) {
            drain(key);
        }
    }

    private static void drain(KeyMapping key) {
        while (key.consumeClick()) {
            // forgotten press
        }
    }

    /** Discreet reminder at the bottom right; it brightens and a line underlines it while the key is held. */
    static void drawSkip(GuiGraphics g, int w, int h, float open, float partial) {
        final float part = Mth.clamp((escape ? skipping + partial : skipping) / SKIP_TICKS, 0f, 1f);
        final float alpha = open * (part > 0f ? 1f : 0.5f);
        if (alpha < 0.05f) {
            return;
        }
        final Font font = Minecraft.getInstance().font;
        final Component hint = Component.translatable("voice.therift.skip");
        final int wide = font.width(hint);
        final int x = w - 12 - wide;
        // small window: above the hotbar and the hearts
        final int y = x < w / 2 + 95 ? h - 72 : h - 22;
        g.drawString(font, hint, x, y, argb(alpha, TEXT), true);
        if (part > 0f) {
            g.fill(x, y + 11, x + wide, y + 13, argb(0.6f * open, LINE_DARK));
            g.fill(x + wide - Math.round(wide * part), y + 11, x + wide, y + 13, argb(open, LINE));
        }
    }

    static int argb(float alpha, int rgb) {
        return Mth.clamp((int) (alpha * 255f), 0, 255) << 24 | rgb;
    }
}

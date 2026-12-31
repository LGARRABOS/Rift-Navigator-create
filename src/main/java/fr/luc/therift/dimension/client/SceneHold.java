package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.platform.InputConstants;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.network.SceneOverPayload;
import fr.luc.therift.dimension.network.VoiceSkipPayload;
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
 * Joueur fige pendant une scene ({@link RiftVoiceOverlay}, {@link SceneCamera}) : ni deplacement, ni regard, ni action, ni inventaire ; le
 * serveur le protege ({@code rift/RiftVoice}). Echap maintenu passe la scene (demande de Luc, 26 decembre 2026).
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
final class SceneHold {
    /** Passer la scene : Echap maintenu ce nombre de ticks ; relache plus tot que {@link #TAP_TICKS}, il ouvre le menu pause comme d'habitude. */
    private static final int SKIP_TICKS = 50;
    private static final int TAP_TICKS = 6;
    private static final int TEXT = 0xF0C8FF, LINE = 0xF066F0, LINE_DARK = 0x7A3FD0;

    private static boolean active;
    /** Fin anticipee de la scene en cours ; null quand elle finit deja. */
    @Nullable
    private static Runnable skip;
    private static boolean escape;
    private static int skipping;
    /** Joueur pris en plein vol ou en chute : tenu a cette place, puis rendu a son elan. Null s'il est pose. */
    @Nullable
    private static Vec3 heldAt;
    private static Vec3 momentum = Vec3.ZERO;
    /** Il volait au planeur ou au grappin : le planeur se rouvre seul a la fin, s'il en a un. */
    private static boolean flown;
    private static boolean gliding;
    /** Ticks restants, une fois lache, ou un double saut ne doit pas donner le vol creatif prete par le serveur. */
    private static int released;

    private SceneHold() {
    }

    static boolean active() {
        return active;
    }

    /** Une scene arrive : retenir s'il vole maintenant, car le serveur replie aussitot le planeur et la scene peut commencer apres. */
    static void prepare() {
        flown = GliderClient.lifted();
        gliding = GliderClient.isOpen();
    }

    static void begin(Runnable onSkip) {
        begin(onSkip, false);
    }

    /** @param aboard a bord d'un vaisseau qui bouge : ne pas le tenir en place */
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
        // la traction du grappin ne doit pas le lancer dans le vide a la fin
        momentum = heldAt == null || flown && !gliding ? Vec3.ZERO : mc.player.getDeltaMovement();
    }

    /** Une autre scene prend la suite, le joueur reste fige. */
    static void resume(Runnable onSkip) {
        skip = onSkip;
    }

    /** La scene se termine : il n'y a plus rien a passer. */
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
     * Appele quand Minecraft veut ouvrir le menu pause ({@code mixin/MinecraftPauseMixin}) : vrai si Echap sert a passer la scene. Reste vrai
     * jusqu'au relachement, car une touche maintenue se repete.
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
            // scene deja finie : la touche ne servait qu'a la passer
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

    /** En vol plane, ou au-dessus de plus de 3 blocs de vide (un simple saut retombe tout seul). */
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
            // Mort ou teleporte par autre chose : on ne le ramene pas.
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

    /** Sensibilite qui annule tout mouvement : Minecraft calcule (s x 0,6 + 0,2) au cube. */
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

    /** Touches qui agissent sans passer par {@link #onAction} : jeter, changer de main, barre d'acces rapide, inventaire. */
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
            // appui oublie
        }
    }

    /** Rappel discret en bas a droite ; il s'eclaire et un fil le souligne tant qu'on tient la touche. */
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
        // petite fenetre : au-dessus de la barre d'acces rapide et des coeurs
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

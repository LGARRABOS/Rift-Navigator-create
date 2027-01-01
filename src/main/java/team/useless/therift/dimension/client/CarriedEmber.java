package team.useless.therift.dimension.client;

import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ParticleContent;
import team.useless.therift.dimension.network.EmberPayload;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Ember carried in the temple: a flame in the hand, which sinks then smokes. It follows the hand, so the client draws it itself. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class CarriedEmber {
    /** Player to {what is left out of 100, ticks without news}. */
    private static final Map<Integer, int[]> EMBERS = new HashMap<>();
    private static final int SILENT = 12;

    private CarriedEmber() {
    }

    public static void receive(EmberPayload payload) {
        if (payload.life() <= 0) {
            EMBERS.remove(payload.player());
            return;
        }
        EMBERS.put(payload.player(), new int[]{payload.life(), 0});
    }

    static void tick(Minecraft mc) {
        if (mc.level == null) {
            EMBERS.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        EMBERS.values().removeIf(e -> e[1]++ > SILENT);
        EMBERS.forEach((id, ember) -> {
            final Entity entity = mc.level.getEntity(id);
            if (entity instanceof Player player) {
                burn(mc, player, ember[0]);
            }
        });
    }

    /** The flame is drawn on the torch; here, the embers it scatters, and its smoke when it weakens. */
    private static void burn(Minecraft mc, Player player, int life) {
        final boolean own = player == mc.player && mc.options.getCameraType().isFirstPerson();
        if (own || player.tickCount % 3 != 0) {
            return;
        }
        final float yaw = (float) Math.toRadians(player.yBodyRot);
        final Vec3 hand = player.position().add(-Math.sin(yaw) * 0.5 - Math.cos(yaw) * 0.36, 1.5, Math.cos(yaw) * 0.5 - Math.sin(yaw) * 0.36);
        if (life > 30) {
            mc.level.addParticle(ParticleContent.TEMPLE_SPARK.get(), hand.x, hand.y, hand.z, 0, 0.04, 0);
        } else {
            mc.level.addParticle(ParticleTypes.SMOKE, hand.x, hand.y, hand.z, 0, 0.03, 0);
        }
    }

    /**
     * What is left of the flame: a thread of ember under the crosshair, shrinking towards its middle and pulsing at the
     * end.
     */
    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        final int[] ember = mc.player == null || mc.options.hideGui ? null : EMBERS.get(mc.player.getId());
        if (ember == null || ember[0] <= 0 || SceneHold.active()) {
            return;
        }
        final GuiGraphics g = event.getGuiGraphics();
        final int cx = g.guiWidth() / 2, y = g.guiHeight() / 2 + 14, wide = 32;
        final float left = ember[0] / 100f;
        final int half = Math.max(1, Math.round(left * wide));
        final boolean low = left < 0.35f;
        final int beat = low ? (int) (45 * Math.sin(Util.getMillis() / 80.0)) : 0;
        g.fill(cx - wide - 1, y - 1, cx + wide + 1, y + 3, 0x90100B16);
        g.fill(cx - half, y, cx + half, y + 2, low ? 0xFF000000 | 205 + beat << 16 | 60 + beat / 2 << 8 | 30 : 0xFFFFA63C);
        g.fill(cx - half / 2, y, cx + half / 2, y + 1, low ? 0xFFFFA63C : 0xFFFFE9A8);
    }
}

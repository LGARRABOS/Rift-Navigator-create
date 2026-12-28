package fr.luc.therift.dimension.client;

import fr.luc.therift.dimension.network.EmberPayload;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Braise portee dans le temple : une flamme dans la main, qui baisse puis fume. Elle suit la main, donc le client la dessine lui-meme. */
public final class CarriedEmber {
    /** Joueur vers {reste sur 100, ticks sans nouvelle}. */
    private static final Map<Integer, int[]> EMBERS = new HashMap<>();
    private static final int SILENT = 12;

    private CarriedEmber() {
    }

    public static void receive(EmberPayload payload) {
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

    private static void burn(Minecraft mc, Player player, int life) {
        final boolean own = player == mc.player && mc.options.getCameraType().isFirstPerson();
        final float yaw = (float) Math.toRadians(own ? player.getYRot() : player.yBodyRot);
        final Vec3 ahead = own ? player.getLookAngle() : new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        final Vec3 hand = own ? player.getEyePosition().add(ahead.scale(0.8)).add(right.scale(0.38)).add(0, -0.34, 0)
                : player.position().add(ahead.scale(0.5)).add(right.scale(0.36)).add(0, 1.0, 0);
        // la flamme avance avec le joueur, sinon elle reste derriere lui
        final Vec3 way = new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo);
        final var random = player.getRandom();
        if (life > 55 || player.tickCount % (life > 25 ? 2 : 4) == 0) {
            mc.level.addParticle(life > 40 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME, hand.x + (random.nextDouble() - 0.5) * 0.06, hand.y,
                    hand.z + (random.nextDouble() - 0.5) * 0.06, way.x * 0.95, way.y * 0.9 + 0.012, way.z * 0.95);
        }
        if (life < 40 && player.tickCount % 3 == 0) {
            mc.level.addParticle(ParticleTypes.SMOKE, hand.x, hand.y + 0.08, hand.z, way.x, 0.02, way.z);
        }
    }
}

package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.InvasionContent;
import team.useless.therift.dimension.invasion.Attacker;
import team.useless.therift.dimension.invasion.InvasionRift;
import team.useless.therift.dimension.invasion.InvasionRift.State;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Breach the invaders come out of (the team, 29 December 2026: the old, flat rift seemed to follow the player's eyes). A real volume fixed in the world,
 * specific to each biome: {@code blockbench/invasion/breach_*.bbmodel}, exported by {@code tools/make_invasion.py}.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class BreachRenderer extends EntityRenderer<InvasionRift> {
    private static final Map<Attacker, ClipMesh> MESHES = new EnumMap<>(Attacker.class);

    static {
        for (Attacker each : Attacker.values()) {
            MESHES.put(each, new ClipMesh("breach_" + each.getSerializedName()));
        }
    }

    private BreachRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(InvasionContent.RIFT.get(), BreachRenderer::new);
    }

    @Override
    public void render(InvasionRift rift, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        final float age = rift.tickCount + partial, since = rift.since(partial);
        final List<ClipMesh.Play> plays = new ArrayList<>();
        float shine = 1;
        final State state = rift.state();
        if (state == State.OPEN) {
            if (since < InvasionRift.OPENING) {
                plays.add(new ClipMesh.Play("open", since / 20));
            }
        } else if (rift.wasOpen() && since < InvasionRift.SHUTTING) {
            plays.add(new ClipMesh.Play("shut", since / 20));
        } else if (state == State.GONE) {
            final float left = (since - (rift.wasOpen() ? InvasionRift.SHUTTING : 0)) / 20;
            plays.add(new ClipMesh.Play("sink", left));
            shine = 1 - Mth.clamp(left - 0.4f, 0, 1);
        } else if (!rift.wasOpen() && age < InvasionRift.RISING) {
            plays.add(new ClipMesh.Play("rise", age / 20));
            shine = 0.3f + 0.4f * age / InvasionRift.RISING;
        } else {
            // it breathes while waiting: the light pulses between the claws
            plays.add(new ClipMesh.Play("bud", age / 20 % 4));
            shine = 0.75f + 0.25f * Mth.sin(age / 20 * Mth.PI);
        }
        plays.add(new ClipMesh.Play("idle", age / 20 % 12));
        final float spit = rift.sinceSpit(partial);
        if (spit < 16) {
            plays.add(new ClipMesh.Play("spit", spit / 20));
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - rift.getYRot()));
        final ClipMesh mesh = MESHES.get(rift.kind());
        final PoseStack.Pose[] bones = mesh.draw(pose, buffers, LevelRenderer.getLightColor(rift.level(), BlockPos.containing(rift.mouth().add(0, 2, 0))), shine, plays.toArray(ClipMesh.Play[]::new));
        // the open maw shows the biome they come from (the team, 29 December 2026)
        final PoseStack.Pose view = state == State.OPEN || rift.wasOpen() && since < InvasionRift.SHUTTING ? mesh.bone(bones, "view") : null;
        if (view != null) {
            BreachView.draw(rift.kind(), view, buffers, age / 20);
        }
        pose.popPose();
        super.render(rift, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(InvasionRift entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}

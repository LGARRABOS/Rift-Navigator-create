package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import team.useless.therift.TheRift;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.entity.RiftCreatures;
import team.useless.therift.dimension.network.GrapplePayload;
import team.useless.therift.dimension.travel.RiftGrapple;
import team.useless.therift.dimension.travel.RiftGrappleHook;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Rift grapple on the client: pulling the player, hook and energy line. */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class GrappleClient {
    private static final ModelResourceLocation HOOK = ModelResourceLocation.standalone(TheRift.id("block/rift_grapple_hook"));
    /**
     * Pulling speed (blocks per tick), distance at which it starts slowing, distance at which the player stays hanging.
     */
    private static final double SPEED = 1.0, SLOWS_AT = 5, HANGS_AT = 0.6;
    /** Share of the wanted speed taken each tick: low from afar (the player gathers momentum), high near the hook. */
    private static final double GRIP_FAR = 0.08, GRIP_NEAR = 0.3;
    /** Impulse when the hook lands: it is the grapple that launches the player, and the glider then keeps this momentum. */
    private static final double KICK = 0.75, KICK_PER_BLOCK = 0.12;
    private static final double DRAG = 0.91, DRAG_Y = 0.98;
    /** Momentum of the jump that releases the grapple. */
    private static final double LEAP = 0.45, LEAP_FORWARD = 0.1;

    /** Hook the player has just released: the server's answer is not awaited. */
    private static int released = -1;
    /** Hook that has already given its impulse. */
    private static int kicked = -1;
    private static boolean jumped;
    private static RiftGrappleHook last;
    private static final Set<Integer> FIRED = new HashSet<>();

    /** Key that fires or releases the grapple, worn or in hand. */
    private static final KeyMapping KEY = new KeyMapping("key.therift.grapple", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.therift");
    /**
     * Time the arm takes to move forward before the shot, and wait for the hook afterwards (the server may refuse).
     */
    private static final int RAISE = 4, AWAIT = 12;
    /** Right click held: Minecraft repeats it every 4 ticks, only the first one counts. */
    private static final int HELD_CLICK = 7;
    private static int raising, awaiting, clicked = -100;
    private static float raised, raisedBefore, recoil, recoilBefore;

    private GrappleClient() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        if (SceneHold.active()) {
            return;
        }
        final boolean jump = player.input != null && player.input.jumping;
        final boolean leaps = jump && !jumped;
        jumped = jump;
        final RiftGrappleHook hook = hook(player);
        final Vec3 anchor = hook == null ? null : hook.anchor();
        if (anchor == null) {
            return;
        }
        final Vec3 v = player.getDeltaMovement();
        if (player.isShiftKeyDown()) {
            released = hook.getId();
            return;
        }
        if (leaps && !player.onGround()) {
            released = hook.getId();
            PacketDistributor.sendToServer(new GrapplePayload(false));
            final float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            player.setDeltaMovement(v.x - Mth.sin(yaw) * LEAP_FORWARD, Math.max(v.y, 0) * 0.8 + LEAP, v.z + Mth.cos(yaw) * LEAP_FORWARD);
            return;
        }
        final Vec3 way = anchor.subtract(RiftGrappleHook.grip(player));
        final double distance = way.length();
        if (kicked != hook.getId()) {
            kicked = hook.getId();
            if (distance > HANGS_AT) {
                final Vec3 kick = way.scale(Math.min(KICK, distance * KICK_PER_BLOCK) / distance);
                final Vec3 flung = v.scale(0.3).add(kick);
                // on the ground: take off, otherwise friction eats the impulse
                player.setDeltaMovement(flung.x, player.onGround() && way.y > -1 ? Math.max(flung.y, 0.3) : flung.y, flung.z);
                return;
            }
        }
        Vec3 wanted = distance < HANGS_AT ? Vec3.ZERO : way.scale(SPEED * Math.min(1, distance / SLOWS_AT) / distance);
        if (distance > HANGS_AT && (player.horizontalCollision || player.onGround()) && way.y > -1) {
            // a step or a ledge in the way: go over it
            wanted = new Vec3(wanted.x, Math.max(wanted.y, 0.3), wanted.z);
        }
        final double grip = distance < SLOWS_AT ? GRIP_NEAR : GRIP_FAR;
        player.setDeltaMovement(Mth.lerp(grip, v.x / DRAG, wanted.x), Mth.lerp(grip, v.y / DRAG_Y, wanted.y),
                Mth.lerp(grip, v.z / DRAG, wanted.z));
    }

    /** Players whose hook is out: the launcher in hand is empty and the arm stretched. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        FIRED.clear();
        final ClientLevel level = Minecraft.getInstance().level;
        final LocalPlayer player = Minecraft.getInstance().player;
        if (level == null || player == null) {
            raising = awaiting = 0;
            raised = raisedBefore = recoil = recoilBefore = 0;
            last = null;
            return;
        }
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof RiftGrappleHook hook && hook.getOwner() != null) {
                FIRED.add(hook.getOwner().getId());
            }
        }
        // a scene freezes the player, or the vortex hides the screen: the press is forgotten, and so is the shot being
        // prepared
        final boolean busy = SceneHold.active() || RiftPassage.active();
        if (busy) {
            raising = awaiting = 0;
        }
        while (KEY.consumeClick()) {
            if (!busy) {
                trigger(player);
            }
        }
        arm(player);
    }

    /** Fires, or releases the hook if it is out. */
    private static void trigger(LocalPlayer player) {
        if (fired(player)) {
            if (last != null) {
                released = last.getId();
            }
            PacketDistributor.sendToServer(new GrapplePayload(false));
        } else if (raising == 0 && awaiting == 0 && RiftGrapple.canFire(player)) {
            raising = RAISE;
        }
    }

    private static void click() {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            final int since = player.tickCount - clicked;
            clicked = player.tickCount;
            if (since < 0 || since >= HELD_CLICK) {
                trigger(player);
            }
        }
    }

    /** The arm moves forward, the shot goes off, the arm stays stretched while the hook is out. */
    private static void arm(LocalPlayer player) {
        final boolean out = fired(player);
        if (raising > 0 && --raising == 0 && RiftGrapple.canFire(player)) {
            PacketDistributor.sendToServer(new GrapplePayload(true));
            awaiting = AWAIT;
        }
        recoilBefore = recoil;
        recoil *= 0.6f;
        if (awaiting > 0) {
            awaiting--;
            if (out) {
                awaiting = 0;
                recoil = 1;
            }
        }
        raisedBefore = raised;
        raised = raising > 0 || awaiting > 0 || out ? Math.min(1, raised + 1f / RAISE) : Math.max(0, raised - 0.17f);
    }

    static float raised(float partial) {
        return Mth.lerp(partial, raisedBefore, raised);
    }

    static float recoil(float partial) {
        return Mth.lerp(partial, recoilBefore, recoil);
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    static boolean fired(LivingEntity entity) {
        return entity != null && FIRED.contains(entity.getId());
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        RiftGrapple.trigger = GrappleClient::click;
        event.enqueueWork(() -> ItemProperties.register(ItemContent.RIFT_GRAPPLE.get(), TheRift.id("fired"),
                (stack, level, entity, seed) -> fired(entity) ? 1 : 0));
    }

    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return fired(entity) ? GliderPose.GRAPPLING.getValue() : null;
            }
        }, ItemContent.RIFT_GRAPPLE.get());
    }

    /** This player's attached hook, or null. */
    private static RiftGrappleHook hook(LocalPlayer player) {
        if (last != null && !last.isRemoved() && last.level() == player.level() && last.getOwner() == player && last.attached()
                && last.getId() != released) {
            return last;
        }
        last = null;
        if (player.isPassenger() || !player.isAlive() || !RiftGrapple.pulled(player)) {
            return null;
        }
        for (RiftGrappleHook hook : player.level().getEntitiesOfClass(RiftGrappleHook.class,
                player.getBoundingBox().inflate(RiftGrappleHook.RANGE + 10))) {
            if (hook.getOwner() == player && hook.attached() && hook.getId() != released) {
                last = hook;
                return hook;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional event) {
        event.register(HOOK);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(RiftCreatures.RIFT_GRAPPLE_HOOK.get(), HookRenderer::new);
    }

    private static final class HookRenderer extends EntityRenderer<RiftGrappleHook> {
        /** Same reduction as the launcher ({@code tools/make_travel.py}). */
        private static final float HOOK_SIZE = 0.7f;

        HookRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        /** The line is visible even when the hook is off screen. */
        @Override
        public boolean shouldRender(RiftGrappleHook hook, Frustum frustum, double x, double y, double z) {
            return true;
        }

        @Override
        public void render(RiftGrappleHook hook, float entityYaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(hook.getViewYRot(partial) + 180));
            pose.mulPose(Axis.XP.rotationDegrees(hook.getViewXRot(partial)));
            // tip of the model at z -1 (in the block hit), eyelet where the line attaches at z 15
            final float back = hook.attached() ? -0.05f : -0.5f;
            pose.translate(0, 0, back);
            pose.scale(HOOK_SIZE, HOOK_SIZE, HOOK_SIZE);
            pose.translate(-0.5, -0.5, 0);
            final Minecraft minecraft = Minecraft.getInstance();
            minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                    buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)), null,
                    minecraft.getModelManager().getModel(HOOK), 1, 1, 1, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            if (hook.getOwner() instanceof Player player) {
                final Vec3 eye = new Vec3(new Vector3f(0, 0, 15 / 16f * HOOK_SIZE + back)
                        .rotate(Axis.XP.rotationDegrees(hook.getViewXRot(partial)))
                        .rotate(Axis.YP.rotationDegrees(hook.getViewYRot(partial) + 180)));
                pose.pushPose();
                pose.translate(eye.x, eye.y, eye.z);
                beam(pose.last(), buffers.getBuffer(RenderType.lightning()),
                        hand(player, partial).subtract(hook.getPosition(partial)).subtract(eye), hook.tickCount + partial);
                pose.popPose();
            }
            super.render(hook, entityYaw, partial, pose, buffers, light);
        }

        /** Muzzle of the launcher, where it has just been drawn; failing that (invisible player), roughly the hand. */
        private Vec3 hand(Player player, float partial) {
            final boolean firstPerson = player == Minecraft.getInstance().player && entityRenderDispatcher.options.getCameraType().isFirstPerson();
            final Vec3 muzzle = GrappleArm.muzzle(player, partial, firstPerson);
            if (muzzle != null) {
                return muzzle;
            }
            final boolean right = (player.getMainArm() == HumanoidArm.RIGHT)
                    == player.getMainHandItem().is(ItemContent.RIFT_GRAPPLE.get());
            final double side = right ? 1 : -1;
            final Vec3 look = player.getViewVector(partial);
            final float yaw = player.getViewYRot(partial) * Mth.DEG_TO_RAD;
            final Vec3 across = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw)).scale(side);
            final Vec3 up = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw)).cross(look);
            final Vec3 eyes = player.getEyePosition(partial);
            if (firstPerson) {
                return eyes.add(look.scale(1.2)).add(across.scale(0.32)).add(up.scale(-0.24));
            }
            // shoulder, then the arm stretched along the look, then the muzzle of the launcher above the hand
            return eyes.add(across.scale(0.31)).add(0, -0.33, 0).add(look.scale(0.76)).add(up.scale(0.3));
        }

        /** Energy line: a light core in a pulsing purple halo, two crossed ribbons. */
        private static void beam(PoseStack.Pose pose, VertexConsumer out, Vec3 to, float time) {
            if (to.lengthSqr() < 0.01) {
                return;
            }
            final Vec3 way = to.normalize();
            final Vec3 a = way.cross(Math.abs(way.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), b = way.cross(a);
            final double pulse = 0.05 + 0.012 * Mth.sin(time * 0.9f);
            for (Vec3 side : new Vec3[]{a, b}) {
                ribbon(pose, out, to, side.scale(pulse), 0.63f, 0.28f, 1f, 0.55f);
                ribbon(pose, out, to, side.scale(0.018), 1f, 0.85f, 1f, 0.9f);
            }
        }

        private static void ribbon(PoseStack.Pose pose, VertexConsumer out, Vec3 to, Vec3 half, float r, float g, float b, float alpha) {
            final Vec3[] corners = {half, half.scale(-1), to.subtract(half), to.add(half)};
            for (int i = 0; i < 8; i++) {
                final Vec3 corner = corners[i < 4 ? i : 7 - i];
                out.addVertex(pose, (float) corner.x, (float) corner.y, (float) corner.z).setColor(r, g, b, alpha);
            }
        }

        @Override
        public ResourceLocation getTextureLocation(RiftGrappleHook hook) {
            return TextureAtlas.LOCATION_BLOCKS;
        }
    }
}

package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.travel.RiftGrapple;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Grappin fixe a l'avant-bras. Porte, il est sur le bras qui ne tient pas l'arme. En premiere personne, l'avant-bras s'avance
 * dans l'ecran avant le tir et y reste tant que le crochet est sorti.
 * <p>
 * Repere du modele, en pixels : le bras occupe x 6 a 10, y 4 a 8, z 2 (bout de la main) a 14.
 */
public final class GrappleArm<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ModelResourceLocation LOADED = ModelResourceLocation.standalone(TheRift.id("item/rift_grapple_held"));
    private static final ModelResourceLocation FIRED = ModelResourceLocation.standalone(TheRift.id("item/rift_grapple_fired_held"));
    private static final float PX = 1 / 16f;
    /** Bout de la main en premiere personne (cote, hauteur, profondeur) : hors de l'ecran, tenu en main au repos, pret a tirer. */
    private static final float[] AWAY = {0.66f, -1.25f, -0.6f}, HELD = {0.64f, -0.64f, -0.9f}, READY = {0.36f, -0.43f, -1.05f};
    /** Le lanceur est plus gros que la main : a sa vraie taille, il boucherait l'ecran. */
    private static final float CLOSE_UP = 0.62f;
    /** Bouche du lanceur, d'ou part le trait, en pixels du modele reduit par {@code tools/make_travel.py}. */
    private static final Vector3f MUZZLE = new Vector3f(8 * PX, 9.7f * PX, -2.9f * PX);
    /** A la 3e personne, le lanceur est contre le cote exterieur du bras, loin de la tete. */
    private static final float OUTWARD = 110;

    /** Bouche du lanceur a la derniere image : par joueur, ecart avec sa position ; et en premiere personne, dans le repere de la camera. */
    private static final Map<Integer, Muzzle> MUZZLES = new HashMap<>();
    private static Muzzle ownMuzzle;
    private static float ownZoom;
    /** Vrai pendant le dessin du monde : le joueur est aussi dessine dans l'inventaire, dans un autre repere. */
    private static boolean inWorld;

    private record Muzzle(Vec3 at, long time) {
        boolean fresh() {
            return Util.getMillis() - time < 250;
        }
    }

    private GrappleArm(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    private static boolean isWorn(LivingEntity entity) {
        return !RiftGrapple.isHeld(entity) && !RiftGrapple.worn(entity).isEmpty();
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbAmount,
                       float partial, float age, float yaw, float pitch) {
        final boolean worn = isWorn(entity);
        if (entity.isInvisible() || !worn && !RiftGrapple.isHeld(entity)) {
            return;
        }
        final HumanoidArm arm = worn ? entity.getMainArm().getOpposite() : heldArm(entity);
        final boolean fired = GrappleClient.fired(entity);
        pose.pushPose();
        getParentModel().translateToHand(arm, pose);
        toModel(pose, arm, true);
        if (fired && inWorld) {
            final Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            MUZZLES.put(entity.getId(), new Muzzle(muzzle(pose).add(camera).subtract(entity.getPosition(partial)), Util.getMillis()));
        }
        if (worn) {
            launcher(pose, buffers, light, fired);
        }
        pose.popPose();
    }

    private static HumanoidArm heldArm(LivingEntity entity) {
        return entity instanceof Player player && RiftGrapple.held(player) == InteractionHand.OFF_HAND
                ? entity.getMainArm().getOpposite() : entity.getMainArm();
    }

    private static Vec3 muzzle(PoseStack pose) {
        return new Vec3(pose.last().pose().transformPosition(MUZZLE, new Vector3f()));
    }

    /** Bouche du lanceur de ce joueur dans le monde, la ou elle a ete dessinee, ou null si on ne le voit pas. */
    static Vec3 muzzle(Player player, float partial, boolean firstPerson) {
        if (!firstPerson) {
            final Muzzle muzzle = MUZZLES.get(player.getId());
            return muzzle != null && muzzle.fresh() ? player.getPosition(partial).add(muzzle.at) : null;
        }
        if (ownMuzzle == null || !ownMuzzle.fresh()) {
            return null;
        }
        // la main est dessinee avec son propre champ de vision : meme point de l'ecran dans celui du monde
        final Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        final double wider = ownZoom / RenderSystem.getProjectionMatrix().m11();
        final Vector3f at = new Vector3f((float) (ownMuzzle.at.x * wider), (float) (ownMuzzle.at.y * wider), (float) ownMuzzle.at.z)
                .rotate(camera.rotation());
        return camera.getPosition().add(at.x, at.y, at.z);
    }

    /** Du repere du bras (pivot a l'epaule, y vers la main) a celui du modele : dessus, ou contre le cote exterieur. */
    private static void toModel(PoseStack pose, HumanoidArm arm, boolean outside) {
        final int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        // meme repere que les objets tenus en main : bout de la main, nord du modele vers la main
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate(side * PX, 2 * PX, -10 * PX);
        if (outside) {
            pose.translate(0, -2 * PX, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(-OUTWARD * side));
            pose.translate(0, 2 * PX, 0);
        }
        pose.translate(-8 * PX, -8 * PX, -2 * PX);
    }

    private static void launcher(PoseStack pose, MultiBufferSource buffers, int light, boolean fired) {
        final Minecraft minecraft = Minecraft.getInstance();
        minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)), null,
                minecraft.getModelManager().getModel(fired ? FIRED : LOADED), 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
    }

    @EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
    public static final class Events {
        @SubscribeEvent
        public static void models(ModelEvent.RegisterAdditional event) {
            event.register(LOADED);
            event.register(FIRED);
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.AddLayers event) {
            event.getSkins().forEach(skin -> add(event.getSkin(skin)));
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static void add(Object renderer) {
            if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel) {
                living.addLayer(new GrappleArm(living));
            }
        }

        /** Le bras tendu : la pose est choisie par l'objet tenu, il faut la donner quand le grappin est porte. */
        @SubscribeEvent(priority = EventPriority.LOW)
        public static void arms(RenderLivingEvent.Pre<?, ?> event) {
            final LivingEntity entity = event.getEntity();
            if (inWorld && GrappleClient.fired(entity)) {
                // le corps fait face au tir : sinon le bras tendu passe devant ou derriere la tete
                entity.yBodyRot = entity.yHeadRot;
                entity.yBodyRotO = entity.yHeadRotO;
            }
            if (event.getRenderer().getModel() instanceof HumanoidModel<?> model && GrappleClient.fired(entity) && isWorn(entity)) {
                if (entity.getMainArm() == HumanoidArm.RIGHT) {
                    model.leftArmPose = GliderPose.GRAPPLING.getValue();
                } else {
                    model.rightArmPose = GliderPose.GRAPPLING.getValue();
                }
            }
        }

        @SubscribeEvent
        public static void stage(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
                inWorld = true;
                MUZZLES.values().removeIf(muzzle -> !muzzle.fresh());
            } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
                inWorld = false;
            }
        }

        @SubscribeEvent
        public static void hand(RenderHandEvent event) {
            final Minecraft minecraft = Minecraft.getInstance();
            final LocalPlayer player = minecraft.player;
            if (player == null || player.isInvisible()) {
                return;
            }
            final boolean held = RiftGrapple.isHeld(player);
            final boolean here = held ? RiftGrapple.held(player) == event.getHand()
                    : event.getHand() == InteractionHand.OFF_HAND && isWorn(player);
            final float raised = GrappleClient.raised(event.getPartialTick());
            if (!here || !held && raised <= 0) {
                return;
            }
            event.setCanceled(true);
            final HumanoidArm arm = event.getHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
            final int side = arm == HumanoidArm.RIGHT ? 1 : -1;
            final float ready = raised * raised * (3 - 2 * raised), recoil = GrappleClient.recoil(event.getPartialTick());
            final float[] rest = held ? HELD : AWAY;
            final PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(side * Mth.lerp(ready, rest[0], READY[0]),
                    Mth.lerp(ready, rest[1], READY[1]) - (held ? event.getEquipProgress() * 0.6f : 0),
                    Mth.lerp(ready, rest[2], READY[2]) + recoil * 0.18f);
            pose.mulPose(Axis.YP.rotationDegrees(side * 22));
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(ready, 24, 16) + recoil * 9));
            pose.scale(CLOSE_UP, CLOSE_UP, CLOSE_UP);
            // vers le repere du bras : y vers la main (devant), face avant du bras vers le haut
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.translate(side * PX, -10 * PX, 0);
            pose.pushPose();
            toModel(pose, arm, false);
            launcher(pose, event.getMultiBufferSource(), event.getPackedLight(), GrappleClient.fired(player));
            final Vector3f muzzle = muzzle(pose).toVector3f().rotate(minecraft.gameRenderer.getMainCamera().rotation().conjugate(new Quaternionf()));
            ownMuzzle = new Muzzle(new Vec3(muzzle), Util.getMillis());
            ownZoom = RenderSystem.getProjectionMatrix().m11();
            pose.popPose();
            if (minecraft.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer) {
                // Minecraft place le bras a l'epaule et l'ecarte de 0,1 radian : on le defait
                pose.mulPose(Axis.ZP.rotation(-0.1f * side));
                pose.translate(side * 5 * PX, -2 * PX, 0);
                if (side > 0) {
                    renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
                } else {
                    renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
                }
            }
            pose.popPose();
        }
    }
}

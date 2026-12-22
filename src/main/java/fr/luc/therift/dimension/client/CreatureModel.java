package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

/**
 * Modele d'une creature : os generes ({@link CreatureMeshes}) remis a leur pose de repos a chaque image, puis animes par
 * une fonction de {@link CreatureAnimations}.
 */
final class CreatureModel<T extends Mob> extends EntityModel<T> {

    /** Ce qu'une animation peut lire, et de quoi bouger les os par leur nom (un os absent est ignore). */
    static final class Pose {
        private final ModelPart root;
        private final Map<String, ModelPart> parts = new HashMap<>();
        /** Marche : position et ampleur du pas. */
        float step, stride;
        /** Age en ticks, avec la fraction de l'image. */
        float age;
        /** Tete par rapport au corps, en radians. */
        float headYaw, headPitch;
        /** Coup porte, de 0 a 1. */
        float attack;
        /** Opacite du corps (le calque lumineux reste entier) ; 0 : rien n'est dessine. */
        float alpha;
        /** Fraction de tick de l'image. */
        float partial;

        Pose(ModelPart root) {
            this.root = root;
        }

        @Nullable
        private ModelPart part(String name) {
            if (!parts.containsKey(name)) {
                parts.put(name, root.getAllParts().filter(p -> p.hasChild(name)).findFirst().map(p -> p.getChild(name)).orElse(null));
            }
            return parts.get(name);
        }

        void rot(String name, float x, float y, float z) {
            final ModelPart part = part(name);
            if (part != null) {
                part.xRot += x;
                part.yRot += y;
                part.zRot += z;
            }
        }

        void move(String name, float x, float y, float z) {
            final ModelPart part = part(name);
            if (part != null) {
                part.x += x;
                part.y += y;
                part.z += z;
            }
        }

        /** Battement symetrique d'une paire d'os {@code <nom>_left} et {@code <nom>_right}. */
        void pair(String name, float x, float y, float z) {
            rot(name + "_left", x, y, z);
            rot(name + "_right", x, -y, -z);
        }

        void visible(String name, boolean visible) {
            final ModelPart part = part(name);
            if (part != null) {
                part.visible = visible;
            }
        }

        /** Quatre pattes au trot : diagonales ensemble. */
        void walk(float reach) {
            final float swing = Mth.cos(step * 0.6662f) * reach * stride;
            rot("leg_front_left", swing, 0, 0);
            rot("leg_back_right", swing, 0, 0);
            rot("leg_front_right", -swing, 0, 0);
            rot("leg_back_left", -swing, 0, 0);
        }

        float wave(float speed, float phase) {
            return Mth.sin(age * speed + phase);
        }
    }

    interface Animation<T extends Mob> {
        void animate(T entity, Pose pose);
    }

    private final ModelPart root;
    private final Pose pose;
    private final Animation<? super T> animation;

    CreatureModel(ModelPart root, Animation<? super T> animation) {
        super(RenderType::entityTranslucent);
        this.root = root;
        this.animation = animation;
        this.pose = new Pose(root);
    }

    @Override
    public void prepareMobModel(T entity, float step, float stride, float partial) {
        pose.partial = partial;
    }

    @Override
    public void setupAnim(T entity, float step, float stride, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        pose.step = step;
        pose.stride = stride;
        pose.age = age + (entity.getId() % 64) * 7; // une nuee ne bat pas des ailes d'un seul coup
        pose.headYaw = headYaw * Mth.DEG_TO_RAD;
        pose.headPitch = headPitch * Mth.DEG_TO_RAD;
        pose.attack = attackTime;
        pose.alpha = 1f;
        animation.animate(entity, pose);
    }

    @Override
    public void renderToBuffer(PoseStack stack, VertexConsumer buffer, int light, int overlay, int color) {
        if (pose.alpha > 0) {
            root.render(stack, buffer, light, overlay, pose.alpha >= 1 ? color
                    : FastColor.ARGB32.color(Math.round(FastColor.ARGB32.alpha(color) * pose.alpha), color));
        }
    }
}

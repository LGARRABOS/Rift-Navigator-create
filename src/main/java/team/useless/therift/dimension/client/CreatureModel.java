package team.useless.therift.dimension.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimations;
import org.joml.Vector3f;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

/**
 * Model of a creature: generated bones ({@link CreatureMeshes}) reset to their rest pose every frame, then animated by a
 * function of {@link CreatureAnimations}.
 */
final class CreatureModel<T extends Mob> extends HierarchicalModel<T> {

    /** What an animation can read, and the means to move bones by name (a missing bone is ignored). */
    static final class Pose {
        private final ModelPart root;
        private final HierarchicalModel<?> model;
        private final Vector3f animationVector = new Vector3f();
        private Mob currentEntity;
        float entityAge;
        private final Map<String, ModelPart> parts = new HashMap<>();
        private final Map<Mob, DistanceWalkCycle> walkCycles = new java.util.WeakHashMap<>();
        private final Map<Mob, AttackClipClock> attackClocks = new java.util.WeakHashMap<>();
        /** Walk: position and amplitude of the step. */
        float step, stride;
        /** Age in ticks, with the frame fraction. */
        float age;
        /** Head relative to the body, in radians. */
        float headYaw, headPitch;
        /** Blow struck, from 0 to 1. */
        float attack;
        /** Opacity of the body (the glowing layer stays whole); 0: nothing is drawn. */
        float alpha;
        /** Tick fraction of the frame. */
        float partial;

        Pose(ModelPart root, HierarchicalModel<?> model) {
            this.root = root;
            this.model = model;
        }

        /** Clock relative to the action, independent for each rendered entity. */
        private final Map<java.util.UUID, ActionClock> actionClocks = new java.util.LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<java.util.UUID, ActionClock> entry) {
                return size() > 256;
            }
        };

        private record ActionClock(String action, float started) { }

        float actionTime(String name) {
            var clock = actionClocks.get(currentEntity.getUUID());
            if (clock == null || !clock.action().equals(name) || entityAge < clock.started()) {
                clock = new ActionClock(name, entityAge);
                actionClocks.put(currentEntity.getUUID(), clock);
            }
            return entityAge - clock.started();
        }

        void play(@Nullable AnimationDefinition clip, float ticks, float weight) {
            if (clip != null && weight > 0) {
                KeyframeAnimations.animate(model, clip, (long) (Math.max(0, ticks) * 50), weight, animationVector);
            }
        }

        /** Blockbench clip ({@link CreatureClips}); bones found by {@link #part}, "root" included. */
        void clip(@Nullable AnimationDefinition clip, float ticks, float weight) {
            if (clip != null && weight > 0) {
                CreatureClips.apply(clip, ticks, weight, this::part, animationVector);
            }
        }

        float locomotionPhase(float blocksPerCycle, boolean walking) {
            final var position = currentEntity.getPosition(partial);
            final var clock = walkCycles.computeIfAbsent(currentEntity, ignored -> new DistanceWalkCycle());
            final double phase = clock.update(position.x, position.z, entityAge, walking,
                    blocksPerCycle * currentEntity.getAgeScale());
            return (float) phase;
        }

        float attackTime(AnimationDefinition clip) {
            return attackClocks.computeIfAbsent(currentEntity, ignored -> new AttackClipClock())
                    .update(entityAge, attack, clip.lengthInSeconds() * 20);
        }

        /** Temporarily replaces the clip's bones instead of adding up two jaw poses. */
        void playOverride(AnimationDefinition clip, float ticks, float weight) {
            if (weight <= 0) {
                return;
            }
            final Map<ModelPart, float[]> base = new HashMap<>();
            clip.boneAnimations().keySet().forEach(name -> {
                final ModelPart part = part(name);
                if (part != null) {
                    base.put(part, new float[] {part.x, part.y, part.z, part.xRot, part.yRot, part.zRot,
                            part.xScale, part.yScale, part.zScale});
                    part.resetPose();
                }
            });
            play(clip, ticks, 1);
            base.forEach((part, pose) -> {
                part.x = Mth.lerp(weight, pose[0], part.x);
                part.y = Mth.lerp(weight, pose[1], part.y);
                part.z = Mth.lerp(weight, pose[2], part.z);
                part.xRot = Mth.lerp(weight, pose[3], part.xRot);
                part.yRot = Mth.lerp(weight, pose[4], part.yRot);
                part.zRot = Mth.lerp(weight, pose[5], part.zRot);
                part.xScale = Mth.lerp(weight, pose[6], part.xScale);
                part.yScale = Mth.lerp(weight, pose[7], part.yScale);
                part.zScale = Mth.lerp(weight, pose[8], part.zScale);
            });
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

        /** Symmetric beat of a pair of bones {@code <name>_left} and {@code <name>_right}. */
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

        /** Four legs trotting: diagonals together. */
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
        // back faces culled: a flat fin or wing (cube of thickness 0) has two faces in the same place, which flickered without this
        super(RenderType::entityTranslucentCull);
        this.root = root;
        this.animation = animation;
        this.pose = new Pose(root, this);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(T entity, float step, float stride, float partial) {
        pose.partial = partial;
    }

    @Override
    public void setupAnim(T entity, float step, float stride, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        pose.step = step;
        pose.currentEntity = entity;
        pose.entityAge = age;
        pose.stride = stride;
        pose.age = age + (entity.getId() % 64) * 7; // a swarm does not flap its wings all at once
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

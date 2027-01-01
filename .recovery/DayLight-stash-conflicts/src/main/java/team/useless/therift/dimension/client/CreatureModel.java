package team.useless.therift.dimension.client;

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
        String creatureId;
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
<<<<<<< Updated upstream
=======
            this.model = model;
        }

        /** Horloge relative a l'action, independante pour chaque entite rendue. */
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

        boolean clip(String action, float ticks, float weight) {
            var clips = BlockbenchCreatures.CLIPS.get(creatureId);
            if (clips == null || !clips.containsKey(action)) {
                return false;
            }
            play(clips.get(action), ticks, weight);
            return true;
        }

        boolean walkClip(float weight) {
            var clips = BlockbenchCreatures.CLIPS.get(creatureId);
            var walk = clips == null ? null : clips.get("walk");
            if (walk == null) {
                return false;
            }
            float phase = (step * 0.6662f / Mth.TWO_PI) % 1;
            play(walk, (phase < 0 ? phase + 1 : phase) * walk.lengthInSeconds() * 20, weight);
            return true;
        }

        boolean hasClip(String action) {
            var clips = BlockbenchCreatures.CLIPS.get(creatureId);
            return clips != null && clips.containsKey(action);
        }

        boolean attackClip() {
            var clips = BlockbenchCreatures.CLIPS.get(creatureId);
            var attackClip = clips == null ? null : clips.get("attack");
            if (attackClip == null) return false;
            play(attackClip, attack * attackClip.lengthInSeconds() * 20, 1);
            return true;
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

        /** Remplace temporairement les os du clip au lieu d'additionner deux poses de machoire. */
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
>>>>>>> Stashed changes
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
    private final String creatureId;

    CreatureModel(ModelPart root, Animation<? super T> animation, String creatureId) {
        super(RenderType::entityTranslucent);
        this.root = root;
        this.animation = animation;
<<<<<<< Updated upstream
        this.pose = new Pose(root);
=======
        this.creatureId = creatureId;
        this.pose = new Pose(root, this);
    }

    @Override
    public ModelPart root() {
        return root;
>>>>>>> Stashed changes
    }

    @Override
    public void prepareMobModel(T entity, float step, float stride, float partial) {
        pose.partial = partial;
    }

    @Override
    public void setupAnim(T entity, float step, float stride, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        pose.step = step;
<<<<<<< Updated upstream
=======
        pose.currentEntity = entity;
        pose.creatureId = creatureId;
        pose.entityAge = age;
>>>>>>> Stashed changes
        pose.stride = stride;
        pose.age = age + (entity.getId() % 64) * 7; // une nuee ne bat pas des ailes d'un seul coup
        pose.headYaw = headYaw * Mth.DEG_TO_RAD;
        pose.headPitch = headPitch * Mth.DEG_TO_RAD;
        pose.attack = attackTime;
        pose.alpha = 1f;
        if (!CreatureAnimations.blockbench(entity, pose, creatureId)) {
            animation.animate(entity, pose);
        }
    }

    @Override
    public void renderToBuffer(PoseStack stack, VertexConsumer buffer, int light, int overlay, int color) {
        if (pose.alpha > 0) {
            root.render(stack, buffer, light, overlay, pose.alpha >= 1 ? color
                    : FastColor.ARGB32.color(Math.round(FastColor.ARGB32.alpha(color) * pose.alpha), color));
        }
    }
}

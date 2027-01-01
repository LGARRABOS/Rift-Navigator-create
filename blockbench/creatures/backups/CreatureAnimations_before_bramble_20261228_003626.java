package team.useless.therift.dimension.client;

import team.useless.therift.dimension.client.CreatureModel.Pose;
import team.useless.therift.dimension.entity.AbyssProwler;
import team.useless.therift.dimension.entity.ProwlerGait;
import team.useless.therift.dimension.entity.CloudBird;
import team.useless.therift.dimension.entity.CrystalBramble;
import team.useless.therift.dimension.entity.CrystalShooter;
import team.useless.therift.dimension.entity.CrystalTurtle;
import team.useless.therift.dimension.entity.RiftRay;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/** Computed animations of The Rift's creatures. */
final class CreatureAnimations {

    private CreatureAnimations() {
    }

    /** Blockbench clips for ordinary movement. Special states keep their own controller. */
    static boolean blockbench(Mob mob, Pose p, String id) {
        if (p.attack > 0) {
            return switch (id) {
                case "bark_larva", "petrified_sentinel", "prismatic_strider", "torn_shade" -> p.attackClip();
                default -> false;
            };
        }
        switch (id) {
            case "abyss_prowler", "rift_ray_saddle" -> { return false; }
            case "rift_ray" -> {
                if (!(mob instanceof RiftRay ray)) return false;
                return p.clip(ray.landed() ? "landed" : ray.tired() ? "fly_tired" : "fly", p.age, 1);
            }
            case "crystal_bramble" -> {
                if (!(mob instanceof CrystalBramble bramble) || bramble.phase() != CrystalBramble.OUT
                        || bramble.since(p.partial) < 4) return false;
            }
            case "crystal_shooter" -> {
                if (!(mob instanceof CrystalShooter shooter) || shooter.aim() > 0) return false;
            }
            case "rift_fish" -> { return p.clip(mob.isInWater() ? "swim" : "flop", p.age, 1); }
            case "rift_firefly", "prism_moth" -> { return p.clip("fly", p.age, 1); }
            case "isle_glider" -> { return p.clip("glide", p.age, 1); }
            case "sky_whale" -> { return p.clip("swim", p.age, 1); }
            case "cloud_bird", "rift_gleaner", "crystal_turtle", "bark_larva", "petrified_sentinel",
                    "prismatic_strider", "shard_swarm", "void_jelly", "torn_shade" -> { }
            default -> { return false; }
        }
        if (id.equals("cloud_bird") && !mob.onGround()) {
            return p.clip("fly", p.age, 1);
        }
        float moving = p.hasClip("walk") ? Mth.clamp(p.stride * 4, 0, 1) : 0;
        if (!p.clip("idle", p.age, 1 - moving)) {
            return false;
        }
        if (moving > 0 && !p.walkClip(moving)) {
            return false;
        }
        p.rot("head", p.headPitch, p.headYaw, 0);
        return true;
    }

    static void gleaner(Mob mob, Pose p) {
        p.walk(1.2f);
        p.rot("head", p.headPitch, p.headYaw, 0);
        p.move("body", 0, p.wave(0.1f, 0) * 0.15f, 0);
        // grazes from time to time, when it is not walking
        final float graze = Mth.clamp((p.wave(0.012f, 1) - 0.75f) * 8, 0, 1) * (1 - Math.min(1, p.stride * 4));
        p.rot("head", graze * (0.7f + p.wave(0.5f, 0) * 0.08f), 0, 0);
        p.move("head", 0, graze * 3, 0);
    }

    static void bird(CloudBird bird, Pose p) {
        p.rot("head", p.headPitch, p.headYaw, 0);
        if (bird.onGround()) {
            final float swing = Mth.cos(p.step * 1.1f) * 1.1f * p.stride;
            p.rot("leg_left", swing, 0, 0);
            p.rot("leg_right", -swing, 0, 0);
            final float peck = Math.max(0, p.wave(0.03f, 2) - 0.85f) * 6;
            p.rot("head", peck * (0.6f + p.wave(0.8f, 0) * 0.3f), 0, 0);
        } else {
            p.pair("wing", 0, 0, -0.9f + p.wave(1.3f, 0) * 0.8f);
            p.rot("leg_left", 0.8f, 0, 0);
            p.rot("leg_right", 0.8f, 0, 0);
            p.rot("tail", p.wave(1.3f, 1) * 0.15f, 0, 0);
        }
    }

    static void turtle(CrystalTurtle turtle, Pose p) {
        p.walk(0.9f);
        p.rot("head", p.headPitch * 0.6f, p.headYaw * 0.6f, 0);
        p.rot("tail", 0, p.wave(0.08f, 0) * 0.2f, 0);
        p.rot("shell", 0, 0, Mth.cos(p.step * 0.6662f) * 0.05f * p.stride);
        p.visible("crystals", turtle.hasCrystals());
    }

    static void fish(Mob fish, Pose p) {
        final boolean wet = fish.isInWater();
        final float speed = wet ? 0.6f : 1.3f;
        p.rot("body", 0, p.wave(speed, 0) * 0.12f, wet ? 0 : Mth.HALF_PI);
        p.rot("tail", 0, p.wave(speed, -1) * 0.5f, 0);
        p.rot("head", 0, p.wave(speed, 1) * 0.1f, 0);
        if (!wet) {
            p.move("body", 0, 3, 0);
        }
    }

    static void firefly(Mob mob, Pose p) {
        p.move("body", 0, p.wave(0.15f, 0) * 0.8f, 0);
        p.pair("wing", 0, 0, p.wave(2.2f, 0) * 0.7f);
        p.pair("antenna", p.wave(0.2f, 0) * 0.15f, 0, 0);
    }

    static void moth(Mob mob, Pose p) {
        p.move("body", 0, p.wave(0.6f, 1.5f) * 0.6f, 0);
        p.rot("body", -0.15f, 0, 0);
        p.pair("wing_front", 0, 0, -0.2f + p.wave(0.6f, 0) * 0.9f);
        p.pair("wing_back", 0, 0, -0.1f + p.wave(0.6f, -0.5f) * 0.7f);
        p.pair("antenna", p.wave(0.1f, 0) * 0.1f, 0, 0);
    }

    static void glider(Mob mob, Pose p) {
        p.rot("body", p.headPitch * 0.7f, 0, Mth.clamp(bank(mob, p) * 0.12f, -0.5f, 0.5f));
        final float flap = p.wave(0.12f, 0) * 0.12f + Math.max(0, p.wave(0.03f, 0) - 0.6f) * p.wave(0.45f, 0) * 0.8f;
        p.pair("membrane", 0, 0, flap);
        p.pair("leg_front", 0, 0, flap);
        p.pair("leg_back", 0, 0, flap);
        p.rot("neck", 0, p.wave(0.05f, 0) * 0.1f, 0);
        p.rot("tail", p.wave(0.1f, 1) * 0.08f, p.wave(0.07f, 0) * 0.15f, 0);
        p.rot("tail_end", p.wave(0.1f, 0) * 0.1f, p.wave(0.07f, -1) * 0.2f, 0);
        p.pair("frill", 0, p.wave(0.06f, 0) * 0.15f, 0);
    }

    static void ray(RiftRay ray, Pose p) {
        final boolean landed = ray.landed();
        final float pace = ray.tired() ? 0.12f : 0.2f;
        final float reach = landed ? 0.06f : 0.35f;
        p.rot("body", landed ? 0 : p.headPitch * 0.6f, 0, landed ? 0 : Mth.clamp(bank(ray, p) * 0.08f, -0.45f, 0.45f));
        p.pair("wing", 0, 0, p.wave(pace, 0) * reach);
        // the tip follows the wing with a delay; once landed, it drags on the ground
        p.rot("wing_left_tip", 0, 0, p.wave(pace, -0.9f) * reach * 1.2f);
        p.rot("wing_right_tip", 0, 0, -p.wave(pace, -0.9f) * reach * 1.2f);
        p.rot("tail", p.wave(pace, 1) * 0.12f, p.wave(0.08f, 0) * 0.15f, 0);
        p.rot("tail_end", p.wave(pace, 0) * 0.15f, p.wave(0.08f, -1) * 0.25f, 0);
        p.pair("lobe", 0, p.wave(0.1f, 0) * 0.12f, 0);
    }

    static void whale(Mob mob, Pose p) {
        p.rot("body", p.headPitch * 0.5f, 0, Mth.clamp(bank(mob, p) * 0.1f, -0.2f, 0.2f));
        p.move("body", 0, p.wave(0.04f, 0) * 1.5f, 0);
        p.pair("fin", 0, 0, p.wave(0.05f, 0) * 0.3f);
        p.rot("fin_left_tip", 0, 0, p.wave(0.05f, -0.9f) * 0.35f);
        p.rot("fin_right_tip", 0, 0, -p.wave(0.05f, -0.9f) * 0.35f);
        p.rot("tail", p.wave(0.05f, 0.5f) * 0.12f, 0, 0);
        p.rot("tail_mid", p.wave(0.05f, 0) * 0.16f, 0, 0);
        p.rot("fluke", p.wave(0.05f, -0.6f) * 0.25f, 0, 0);
        p.rot("jaw", Math.max(0, p.wave(0.013f, 0) - 0.8f), 0, 0);
        // islet: the tree bends a little, the lantern swings with a delay
        p.rot("tree", p.wave(0.04f, 0.6f) * 0.03f, 0, p.wave(0.05f, 0) * 0.025f);
        p.rot("lantern", p.wave(0.05f, -0.8f) * 0.12f, 0, p.wave(0.06f, 0) * 0.1f);
    }

    // ------------------------------------------------------------------ hostiles

    static void sentinel(Mob mob, Pose p) {
        p.walk(0.7f);
        p.rot("leg_front_left_lower", Math.max(0, -Mth.cos(p.step * 0.6662f)) * 0.5f * p.stride, 0, 0);
        p.rot("leg_front_right_lower", Math.max(0, Mth.cos(p.step * 0.6662f)) * 0.5f * p.stride, 0, 0);
        p.rot("neck", p.wave(0.05f, 0) * 0.04f, p.headYaw * 0.5f, 0);
        p.rot("head", p.headPitch, p.headYaw * 0.5f, 0);
        p.rot("tail", 0, p.wave(0.08f, 0) * 0.2f, 0);
        // hit: the neck comes down, antlers first
        final float hit = Mth.sin(p.attack * Mth.PI);
        p.rot("neck", hit * 1.1f, 0, 0);
        p.rot("head", hit * 0.5f, 0, 0);
    }

    static void bramble(CrystalBramble bramble, Pose p) {
        final float since = bramble.since(p.partial);
        final float out = switch (bramble.phase()) {
            case CrystalBramble.OUT -> Math.min(1, since / 4f);
            case CrystalBramble.WARNING -> 0.12f + p.wave(1.5f, 0) * 0.04f;
            default -> 1 - Math.min(1, since / 8f);
        };
        if (out <= 0) {
            p.alpha = 0;
            return;
        }
        for (String part : new String[] {"base", "stalk"}) {
            p.move(part, 0, (1 - out) * 30, 0);
        }
        final float grab = 1 - out;
        for (int i = 1; i <= 6; i++) {
            p.move("tendril_" + i, 0, (1 - out) * 30, 0);
            p.rot("tendril_" + i, -0.15f - grab * 0.8f + p.wave(0.12f, i) * 0.08f, 0, 0);
            p.rot("tendril_" + i + "_tip", p.wave(0.15f, i * 2) * 0.2f - 0.3f, 0, 0);
        }
        p.rot("stalk", p.wave(0.09f, 0) * 0.08f + Mth.sin(p.attack * Mth.PI) * 0.6f, 0, p.wave(0.07f, 1) * 0.08f);
        p.rot("head", 0, p.headYaw * 0.6f, 0);
        p.rot("jaw", 0.15f + p.wave(0.2f, 0) * 0.15f, 0, 0);
    }

    static void larva(Mob mob, Pose p) {
        // ripple from head to tail; the segments are chained
        for (int i = 1; i <= 7; i++) {
            p.rot("segment_" + i, 0, Mth.cos(p.step * 0.9f - i * 0.9f) * 0.16f * p.stride + p.wave(0.08f, -i) * 0.02f, 0);
        }
        for (int i = 1; i <= 6; i++) {
            final float swing = Mth.cos(p.step * 1.6f - i) * 0.6f * p.stride;
            p.rot("leg_" + i + "_left", 0, swing, 0);
            p.rot("leg_" + i + "_right", 0, swing, 0);
        }
        p.rot("head", p.headPitch * 0.5f, p.headYaw * 0.4f, 0);
        p.pair("antenna", p.wave(0.2f, 0) * 0.15f, 0, 0);
        p.pair("mandible", 0, p.wave(0.25f, 0) * 0.1f - Mth.sin(p.attack * Mth.PI) * 0.6f, 0);
    }

    static void swarm(Mob mob, Pose p) {
        p.move("core", 0, p.wave(0.2f, 0) * 0.8f, 0);
        p.rot("core", p.age * 0.07f, p.age * 0.11f, 0);
        p.rot("ring_1", 0, p.age * 0.3f, 0);
        p.rot("ring_2", 0, -p.age * 0.24f, 0);
    }

    static void strider(Mob mob, Pose p) {
        for (int i = 1; i <= 4; i++) {
            final float phase = p.step * 0.5f + (i % 2) * Mth.PI;
            p.rot("leg_" + i, 0, Mth.cos(phase) * 0.35f * p.stride, 0);
            p.rot("leg_" + i + "_upper", -Math.max(0, Mth.sin(phase)) * 0.45f * p.stride, 0, 0);
        }
        p.move("body", 0, p.wave(0.08f, 0) * 0.6f, 0);
        p.rot("body", 0, p.age * 0.02f, 0);
        final float hit = Mth.sin(p.attack * Mth.PI);
        p.rot("leg_1_upper", -hit * 0.9f, 0, 0);
        p.rot("leg_4_upper", -hit * 0.9f, 0, 0);
    }

    static void shooter(CrystalShooter shooter, Pose p) {
        final int aim = shooter.aim();
        final float open = aim > 0 ? Math.min(1, (CrystalShooter.AIM_TICKS - aim + p.partial) / 10f) : 0;
        p.move("root", 0, p.wave(0.08f, 0) * 1.2f, 0);
        for (String side : new String[] {"north", "east", "south", "west"}) {
            p.rot("petal_" + side, 0.45f - open * 0.55f + p.wave(0.06f, 0) * 0.04f, 0, 0);
        }
        p.rot("core", 0, p.age * (0.05f + open * 0.25f), 0);
        p.rot("orbit", 0, p.age * 0.06f, 0);
    }

    static void prowler(AbyssProwler prowler, Pose p) {
        // from afar, only the eyes and the spines are visible
        final double far = Math.sqrt(net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .distanceToSqr(prowler.position()));
        p.alpha = prowler.crouched() || prowler.hurtTime > 0 ? 1f : (float) Mth.clamp(1.0 - (far - 6) / 10, 0.25, 1);
        final var clips = GuardianModels.ABYSS_PROWLER;
        final var walkClip = clips.get("walk");
        final var runClip = clips.get("run");
        final var attackClip = clips.get("attack");
        final float attackTicks = attackClip == null ? -1 : p.attackTime(attackClip);
        // walkAnimation.speed is a distance per tick, multiplied by four and smoothed.
        final float speed = Math.max(0, p.stride * 5);
        final float moving = Mth.clamp((float) (speed / ProwlerGait.WALK_BLOCKS_PER_SECOND), 0, 1);
        final float running = Mth.clamp((float) ((speed - ProwlerGait.WALK_BLOCKS_PER_SECOND)
                / (ProwlerGait.RUN_BLOCKS_PER_SECOND - ProwlerGait.WALK_BLOCKS_PER_SECOND)), 0, 1);
        final float distance = Mth.lerp(running, GuardianModels.ABYSS_PROWLER_WALK_BLOCKS_PER_CYCLE,
                GuardianModels.ABYSS_PROWLER_RUN_BLOCKS_PER_CYCLE);
        final float phase = p.locomotionPhase(distance, prowler.onGround() && !prowler.crouched());
        if (!prowler.onGround()) {
            // The leap clip stays in Blockbench for reference, but is not played in game.
            p.actionTime("air");
            p.play(clips.get("idle"), p.entityAge, 1);
        } else if (prowler.crouched()) {
            p.play(clips.get("crouch"), p.actionTime("crouch"), 1);
        } else {
            p.actionTime("ground");
            p.play(clips.get("idle"), p.entityAge, 1 - moving);
            if (walkClip != null) {
                p.play(walkClip, phase * walkClip.lengthInSeconds() * 20, moving * (1 - running));
            }
            if (runClip != null) {
                p.play(runClip, phase * runClip.lengthInSeconds() * 20, moving * running);
            }
            if (attackClip != null && attackTicks >= 0) {
                final float remaining = attackClip.lengthInSeconds() * 20 - attackTicks;
                final float blend = Mth.clamp(Math.min(attackTicks / 1.2f, remaining / 2.4f), 0, 1);
                p.playOverride(attackClip, attackTicks, blend);
            }
        }
        // The clips hold the poses; only the look stays dynamic.
        p.rot("neck", p.headPitch * 0.5f, p.headYaw * 0.5f, 0);
        p.rot("head", p.headPitch * 0.5f, p.headYaw * 0.5f, 0);
    }

    static void jelly(Mob mob, Pose p) {
        final float pulse = p.wave(0.1f, 0);
        p.move("bell", 0, -pulse * 1.2f, 0);
        for (int i = 1; i <= 8; i++) {
            // tentacles arranged in a circle: each one swings outwards
            final float a = i * Mth.TWO_PI / 8;
            final float sway = 0.08f + p.wave(0.1f, -0.8f) * 0.12f;
            p.move("tentacle_" + i, 0, -pulse * 1.2f, 0);
            p.rot("tentacle_" + i, Mth.cos(a) * sway + p.wave(0.05f, i) * 0.05f, 0, Mth.sin(a) * sway);
            p.rot("tentacle_" + i + "_end", p.wave(0.09f, i - 1) * 0.18f, 0, p.wave(0.07f, i) * 0.15f);
        }
        for (int i = 1; i <= 4; i++) {
            p.move("arm_" + i, 0, -pulse * 1.2f, 0);
            p.rot("arm_" + i, p.wave(0.08f, i) * 0.12f, 0, p.wave(0.06f, i * 2) * 0.1f);
        }
    }

    static void shade(Mob mob, Pose p) {
        p.alpha = 0.85f + p.wave(0.23f, 0) * p.wave(0.31f, 1) * 0.15f;
        for (String part : new String[] {"body", "head", "arm_left", "arm_right"}) {
            p.move(part, 0, p.wave(0.07f, 0) * 1.2f, 0);
        }
        p.rot("head", p.headPitch, p.headYaw, p.wave(0.05f, 0) * 0.06f);
        p.rot("body", p.stride * 0.3f, 0, 0);
        final float raise = mob.isAggressive() ? -1.1f : 0;
        final float hit = Mth.sin(p.attack * Mth.PI) * 1.2f;
        p.rot("arm_left", raise - hit + p.wave(0.08f, 0) * 0.08f, 0, 0);
        p.rot("arm_right", raise - hit + p.wave(0.08f, 1) * 0.08f, 0, 0);
        for (int i = 1; i <= 4; i++) {
            p.rot("tatter_" + i, p.wave(0.12f, i * 1.3f) * 0.2f + p.stride * 0.4f, 0, 0);
        }
    }

    /** Current turn, in degrees per tick: the body leans towards the side it turns to. */
    static float bank(Mob mob, Pose p) {
        return Mth.wrapDegrees(mob.yBodyRot - mob.yBodyRotO);
    }
}

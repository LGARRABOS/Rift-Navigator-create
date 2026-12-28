package fr.luc.therift.dimension.client;

import fr.luc.therift.dimension.client.CreatureModel.Pose;
import fr.luc.therift.dimension.entity.AbyssProwler;
import fr.luc.therift.dimension.entity.ProwlerGait;
import fr.luc.therift.dimension.entity.CloudBird;
import fr.luc.therift.dimension.entity.CrystalBramble;
import fr.luc.therift.dimension.entity.CrystalShooter;
import fr.luc.therift.dimension.entity.CrystalTurtle;
import fr.luc.therift.dimension.entity.RiftRay;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/** Animations calculees des creatures de The Rift. */
final class CreatureAnimations {

    private CreatureAnimations() {
    }

    // Les mouvements sont des clips faits dans Blockbench (blockbench/creatures/<id>.bbmodel, exportes par
    // tools/make_creature_clips.py, lus par CreatureClips). Ici ne reste que ce qui depend du jeu en direct : quel clip,
    // a quel moment, avec quel poids ; regard, inclinaison dans les virages, transparence.

    /** Clip en boucle sur l'age de la creature. */
    private static void loop(Pose p, String creature, String clip, float weight) {
        p.clip(CreatureClips.get(creature, clip), p.age, weight);
    }

    /** Clip de marche : un cycle quand la position du pas avance de 2 pi / {@code rate} ; poids = ampleur du pas. */
    private static void walk(Pose p, String creature, String clip, float rate) {
        p.clip(CreatureClips.get(creature, clip), p.step * rate * 20 / Mth.TWO_PI, p.stride);
    }

    /** Coup de 6 ticks, suivant l'attaque de Minecraft. */
    private static void attack(Pose p, String creature) {
        if (p.attack > 0) {
            p.clip(CreatureClips.get(creature, "attack"), p.attack * 6, 1);
        }
    }

    static void gleaner(Mob mob, Pose p) {
        walk(p, "rift_gleaner", "walk", 0.6662f);
        p.rot("head", p.headPitch, p.headYaw, 0);
        loop(p, "rift_gleaner", "idle", 1);
        // broute de temps en temps, quand il ne marche pas
        loop(p, "rift_gleaner", "graze", 1 - Math.min(1, p.stride * 4));
    }

    static void bird(CloudBird bird, Pose p) {
        p.rot("head", p.headPitch, p.headYaw, 0);
        if (bird.onGround()) {
            walk(p, "cloud_bird", "walk", 1.1f);
            loop(p, "cloud_bird", "idle", 1);
        } else {
            loop(p, "cloud_bird", "fly", 1);
        }
    }

    static void turtle(CrystalTurtle turtle, Pose p) {
        walk(p, "crystal_turtle", "walk", 0.6662f);
        p.rot("head", p.headPitch * 0.6f, p.headYaw * 0.6f, 0);
        loop(p, "crystal_turtle", "idle", 1);
        p.visible("crystals", turtle.hasCrystals());
    }

    static void fish(Mob fish, Pose p) {
        loop(p, "rift_fish", fish.isInWater() ? "swim" : "flop", 1);
    }

    static void firefly(Mob mob, Pose p) {
        loop(p, "rift_firefly", "fly", 1);
        loop(p, "rift_firefly", "flap", 1);
    }

    static void moth(Mob mob, Pose p) {
        loop(p, "prism_moth", "fly", 1);
    }

    static void glider(Mob mob, Pose p) {
        p.rot("body", p.headPitch * 0.7f, 0, Mth.clamp(bank(mob, p) * 0.12f, -0.5f, 0.5f));
        loop(p, "isle_glider", "glide", 1);
    }

    static void ray(RiftRay ray, Pose p) {
        final boolean landed = ray.landed();
        p.rot("body", landed ? 0 : p.headPitch * 0.6f, 0, landed ? 0 : Mth.clamp(bank(ray, p) * 0.08f, -0.45f, 0.45f));
        loop(p, "rift_ray", (landed ? "landed" : "fly") + (ray.tired() ? "_tired" : ""), 1);
    }

    static void whale(Mob mob, Pose p) {
        p.rot("body", p.headPitch * 0.5f, 0, Mth.clamp(bank(mob, p) * 0.1f, -0.2f, 0.2f));
        loop(p, "sky_whale", "swim", 1);
    }

    // ------------------------------------------------------------------ hostiles

    static void sentinel(Mob mob, Pose p) {
        walk(p, "petrified_sentinel", "walk", 0.6662f);
        p.rot("neck", 0, p.headYaw * 0.5f, 0);
        p.rot("head", p.headPitch, p.headYaw * 0.5f, 0);
        loop(p, "petrified_sentinel", "idle", 1);
        attack(p, "petrified_sentinel");
    }

    static void bramble(CrystalBramble bramble, Pose p) {
        final float since = bramble.since(p.partial);
        final int phase = bramble.phase();
        final float out = switch (phase) {
            case CrystalBramble.OUT -> Math.min(1, since / 4f);
            case CrystalBramble.WARNING -> 0.12f + p.wave(1.5f, 0) * 0.04f;
            default -> 1 - Math.min(1, since / 8f);
        };
        if (out <= 0) {
            p.alpha = 0;
            return;
        }
        loop(p, "crystal_bramble", "idle", 1);
        switch (phase) {
            case CrystalBramble.OUT -> p.clip(CreatureClips.get("crystal_bramble", "emerge"), since, 1);
            case CrystalBramble.WARNING -> loop(p, "crystal_bramble", "warning", 1);
            default -> p.clip(CreatureClips.get("crystal_bramble", "retreat"), since, 1);
        }
        p.rot("head", 0, p.headYaw * 0.6f, 0);
        attack(p, "crystal_bramble");
    }

    static void larva(Mob mob, Pose p) {
        walk(p, "bark_larva", "walk", 0.9f);
        walk(p, "bark_larva", "walk_legs", 1.6f);
        p.rot("head", p.headPitch * 0.5f, p.headYaw * 0.4f, 0);
        loop(p, "bark_larva", "idle", 1);
        attack(p, "bark_larva");
    }

    static void swarm(Mob mob, Pose p) {
        loop(p, "shard_swarm", "idle", 1);
    }

    static void strider(Mob mob, Pose p) {
        walk(p, "prismatic_strider", "walk", 0.5f);
        loop(p, "prismatic_strider", "idle", 1);
        attack(p, "prismatic_strider");
    }

    static void shooter(CrystalShooter shooter, Pose p) {
        final int aim = shooter.aim();
        loop(p, "crystal_shooter", "idle", 1);
        if (aim > 0) {
            final float since = CrystalShooter.AIM_TICKS - aim + p.partial;
            p.clip(CreatureClips.get("crystal_shooter", "aim"), since, 1);
            loop(p, "crystal_shooter", "aim_spin", Math.min(1, since / 10f));
        }
    }

    static void prowler(AbyssProwler prowler, Pose p) {
        // de loin, seuls les yeux et les epines se voient
        final double far = Math.sqrt(net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .distanceToSqr(prowler.position()));
        p.alpha = prowler.crouched() || prowler.hurtTime > 0 ? 1f : (float) Mth.clamp(1.0 - (far - 6) / 10, 0.25, 1);
        final var clips = GuardianModels.ABYSS_PROWLER;
        final var walkClip = clips.get("walk");
        final var runClip = clips.get("run");
        final var attackClip = clips.get("attack");
        final float attackTicks = attackClip == null ? -1 : p.attackTime(attackClip);
        // walkAnimation.speed est une distance par tick multipliee par quatre et lissee.
        final float speed = Math.max(0, p.stride * 5);
        final float moving = Mth.clamp((float) (speed / ProwlerGait.WALK_BLOCKS_PER_SECOND), 0, 1);
        final float running = Mth.clamp((float) ((speed - ProwlerGait.WALK_BLOCKS_PER_SECOND)
                / (ProwlerGait.RUN_BLOCKS_PER_SECOND - ProwlerGait.WALK_BLOCKS_PER_SECOND)), 0, 1);
        final float distance = Mth.lerp(running, GuardianModels.ABYSS_PROWLER_WALK_BLOCKS_PER_CYCLE,
                GuardianModels.ABYSS_PROWLER_RUN_BLOCKS_PER_CYCLE);
        final float phase = p.locomotionPhase(distance, prowler.onGround() && !prowler.crouched());
        if (!prowler.onGround()) {
            // Le clip leap reste dans Blockbench pour reference, sans etre joue en jeu.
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
        // Les clips contiennent les poses ; seul le regard reste dynamique.
        p.rot("neck", p.headPitch * 0.5f, p.headYaw * 0.5f, 0);
        p.rot("head", p.headPitch * 0.5f, p.headYaw * 0.5f, 0);
    }

    static void jelly(Mob mob, Pose p) {
        loop(p, "void_jelly", "idle", 1);
    }

    static void shade(Mob mob, Pose p) {
        p.alpha = 0.85f + p.wave(0.23f, 0) * p.wave(0.31f, 1) * 0.15f;
        p.rot("head", p.headPitch, p.headYaw, 0);
        loop(p, "torn_shade", "idle", 1);
        loop(p, "torn_shade", "walk", p.stride);
        if (mob.isAggressive()) {
            loop(p, "torn_shade", "aggressive", 1);
        }
        attack(p, "torn_shade");
    }

    /** Virage en cours, en degres par tick : le corps s'incline du cote ou elle tourne. */
    static float bank(Mob mob, Pose p) {
        return Mth.wrapDegrees(mob.yBodyRot - mob.yBodyRotO);
    }
}

package fr.luc.therift.dimension.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.WorkshopContent;
import fr.luc.therift.dimension.entity.SylvanGuardian;
import fr.luc.therift.dimension.network.ZonePayload;
import fr.luc.therift.dimension.network.ZonePayload.Shape;
import fr.luc.therift.dimension.network.ZonePayload.Tint;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Dessin des zones de combat des boss (paquets {@link ZonePayload}) : marques au sol qui se remplissent jusqu'au coup, ondes,
 * traits d'energie et bobines sous tension. Textures blanches de {@code textures/effect}, teintees ici.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class ZoneRenderer {
    /** Hauteur de la crete du souffle, en blocs. */
    private static final double CREST = 3.2;
    private static final List<Zone> ZONES = new ArrayList<>();
    private static final List<Shard> SHARDS = new ArrayList<>();
    private static final RandomSource RANDOM = RandomSource.create();
    /** Hauteur au-dessus du sol : au-dessus des tapis de mousse et du lichen. */
    private static final double LIFT = 0.07;
    private static final double CROWN = 10.4, HEART = 4.1, ELECTRIC_INNER = 5.5;
    /** Ticks de l'eclat, une fois la zone pleine. */
    private static final int FLASH = 4;
    /** Le serveur renvoie le temps d'une enigme chaque seconde : sans nouvelles depuis ce nombre de ticks, elle est finie. */
    private static final int CLOCK_SILENCE = 100;

    private static final class Zone {
        final ZonePayload data;
        final int seed = RANDOM.nextInt(1 << 20);
        int age;
        @Nullable
        SylvanGuardian.Action during;
        /** Souffle : directions ou un pilier l'arrete. */
        final boolean[] blocked = new boolean[72];

        Zone(ZonePayload data) {
            this.data = data;
        }
    }

    private static final class Shard {
        Vec3 pos, old, speed;
        final int color, life;
        int age;

        Shard(Vec3 pos, Vec3 speed, int color, int life) {
            this.pos = pos;
            this.old = pos;
            this.speed = speed;
            this.color = color;
            this.life = life;
        }
    }

    /** Mains du Gardien reactive, la ou elles viennent d'etre dessinees. */
    private static final java.util.Map<SylvanGuardian, Hands> HANDS = new java.util.WeakHashMap<>();

    private record Hands(Vec3 left, Vec3 right, int tick) {
    }

    private ZoneRenderer() {
    }

    /** @param left  bout du poing gauche, par rapport a la camera */
    static void hands(SylvanGuardian guardian, org.joml.Vector3f left, org.joml.Vector3f right) {
        final Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        HANDS.put(guardian, new Hands(eye.add(left.x, left.y, left.z), eye.add(right.x, right.y, right.z), guardian.tickCount));
    }

    /** Hors de l'ecran il n'est pas dessine : bras tendu devant lui. */
    private static Hands handsOf(SylvanGuardian guardian, float partial) {
        final Hands hands = HANDS.get(guardian);
        if (hands != null && guardian.tickCount - hands.tick <= 1) {
            return hands;
        }
        final Vec3 ahead = Vec3.directionFromRotation(0, guardian.yBodyRot), right = Vec3.directionFromRotation(0, guardian.yBodyRot + 90);
        final Vec3 front = guardian.getPosition(partial).add(ahead.scale(3.7)).add(0, 4.3, 0);
        // le poing « right » du modele est du cote gauche de son regard
        return new Hands(front.add(right.scale(0.66)), front.subtract(right.scale(0.66)), guardian.tickCount);
    }

    /** Etincelles du Gardien reactive, selon son attaque. */
    private static void crackle(ClientLevel level, SylvanGuardian guardian) {
        final Hands hands = handsOf(guardian, 1);
        final float since = guardian.since(0);
        final Vec3 heart = guardian.position().add(Vec3.directionFromRotation(0, guardian.yBodyRot).scale(1.6)).add(0, HEART, 0);
        switch (guardian.action()) {
            case RAIN -> {
                if (since > 6 && since < 72) {
                    spark(level, hands.left, 0.35);
                    spark(level, hands.right, 0.35);
                }
            }
            case SPIRAL -> {
                if (since > 15 && since < 120) {
                    spark(level, hands.left, 0.4);
                    spark(level, hands.right, 0.4);
                }
            }
            case OVERLOAD -> {
                for (int i = 0; i < 1 + 4 * load(since); i++) {
                    spark(level, heart, 0.6);
                }
            }
            case RECHARGE -> spark(level, heart, 0.5);
            default -> {
            }
        }
    }

    private static void spark(ClientLevel level, Vec3 at, double spread) {
        level.addParticle(fr.luc.therift.dimension.content.ParticleContent.ELECTRIC_SPARK.get(), at.x + RANDOM.nextGaussian() * spread, at.y + RANDOM.nextGaussian() * spread,
                at.z + RANDOM.nextGaussian() * spread, RANDOM.nextGaussian() * 0.04, RANDOM.nextGaussian() * 0.04, RANDOM.nextGaussian() * 0.04);
    }

    /** Dalles electrifiees : charge avant chacune des deux decharges, 0 entre les deux. */
    private static float load(float since) {
        return since < 32 ? Mth.clamp((since - 9) / 23, 0, 1) : since < 50 ? 0 : since < 82 ? (since - 50) / 32 : 0;
    }

    /** Arcs qui partent de ses mains : vers le plafond pendant la pluie, au ras du sol avant une decharge. */
    private static void arcs(SylvanGuardian guardian, Pen pen, float partial) {
        final float since = guardian.since(partial);
        final Hands hands = handsOf(guardian, partial);
        final RandomSource dice = RandomSource.create(guardian.getId() * 31L + (int) (since / 2));
        final Vec3 at = guardian.getPosition(partial);
        if (guardian.action() == SylvanGuardian.Action.RAIN && since > 6 && since < 72) {
            for (Vec3 hand : new Vec3[]{hands.left, hands.right}) {
                final Vec3 up = new Vec3(at.x + (hand.x - at.x) * 0.4, hand.y + 2.6, at.z + (hand.z - at.z) * 0.4);
                pen.arc(Type.BOLT, hand, up, 0.35, 0, 3, dice.nextInt(1000), 0xFFFFFF, 1);
            }
        } else if (guardian.action() == SylvanGuardian.Action.OVERLOAD && load(since) > 0) {
            final float load = load(since);
            for (Vec3 hand : new Vec3[]{hands.left, hands.right}) {
                final Vec3 foot = new Vec3(hand.x, at.y + 0.2, hand.z);
                for (int i = 0; i < 1 + (int) (3 * load); i++) {
                    final double a = dice.nextDouble() * Math.PI * 2, r = 0.6 + 1.7 * load;
                    pen.arc(Type.BOLT, foot, foot.add(Math.cos(a) * r, 0, Math.sin(a) * r), 0.3, 0.15, 2, dice.nextInt(1000), 0xFFFFFF, 1);
                }
            }
        }
    }

    public static void add(ZonePayload data) {
        if (data.shape() == Shape.COIL || data.shape() == Shape.CLOCK) {
            // renvoyee de temps en temps : elle remplace la precedente
            ZONES.removeIf(z -> z.data.shape() == data.shape() && Math.abs(z.data.x() - data.x()) < 0.1 && Math.abs(z.data.z() - data.z()) < 0.1);
        } else if (data.shape() == Shape.BEAM) {
            ZONES.removeIf(z -> z.data.shape() == Shape.BEAM && z.data.owner() == data.owner());
        }
        ZONES.add(new Zone(data));
    }

    /** Temps de l'enigme en cours autour de ce joueur : ticks restants et total, ou null. */
    @Nullable
    static int[] clock(Entity viewer) {
        for (Zone zone : ZONES) {
            final ZonePayload z = zone.data;
            if (z.shape() == Shape.CLOCK && Math.hypot(viewer.getX() - z.clipX(), viewer.getZ() - z.clipZ()) < z.clipR() + 20 && Math.abs(viewer.getY() - z.y()) < 24) {
                return new int[]{Math.max(0, z.ticks() - zone.age), z.total()};
            }
        }
        return null;
    }

    // --- Vie des zones ---

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ZONES.clear();
            SHARDS.clear();
            HANDS.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        SHARDS.removeIf(shard -> {
            shard.old = shard.pos;
            shard.pos = shard.pos.add(shard.speed);
            shard.speed = shard.speed.scale(0.93).add(0, -0.03, 0);
            return ++shard.age > shard.life;
        });
        ZONES.removeIf(zone -> over(mc.level, zone));
        HANDS.keySet().removeIf(g -> g.isRemoved() || g.level() != mc.level);
        for (SylvanGuardian guardian : HANDS.keySet()) {
            if (guardian.isAlive()) {
                crackle(mc.level, guardian);
            }
        }
    }

    private static boolean over(ClientLevel level, Zone zone) {
        final ZonePayload z = zone.data;
        zone.age++;
        if (z.shape() == Shape.CLOCK && zone.age > CLOCK_SILENCE) {
            return true;
        }
        if (z.owner() != 0) {
            final Entity owner = level.getEntity(z.owner());
            if (owner == null && z.shape() == Shape.CLOCK) {
                // le Gardien n'est pas encore connu de ce client : le temps s'affiche quand meme
                return zone.age > z.ticks();
            }
            if (owner == null || !owner.isAlive()) {
                return true;
            }
            // le changement d'attaque arrive un instant apres la zone
            if (owner instanceof SylvanGuardian guardian && zone.age >= 3 && zone.age <= z.ticks()) {
                if (zone.during == null) {
                    zone.during = guardian.action();
                } else if (zone.during != guardian.action() && zone.age < z.ticks() - 1) {
                    return true;
                }
            }
        }
        switch (z.shape()) {
            case COIL -> {
                final BlockState state = level.getBlockState(BlockPos.containing(z.x() - 0.4, z.y() + 1.5, z.z() - 0.4));
                final boolean lit = state.hasProperty(WorkshopContent.SWITCH) && state.getValue(WorkshopContent.SWITCH).powered();
                if (zone.age >= 3 && !lit) {
                    shatter(z, state.isAir() ? 90 : 40);
                    return true;
                }
                if (RANDOM.nextInt(3) == 0) {
                    final double a = RANDOM.nextDouble() * Math.PI * 2;
                    SHARDS.add(new Shard(new Vec3(z.x() + Math.cos(a) * 1.2, z.y() + 1 + RANDOM.nextDouble() * 9, z.z() + Math.sin(a) * 1.2),
                            new Vec3(Math.cos(a) * 0.08, 0.1, Math.sin(a) * 0.08), z.tint().color, 14));
                }
                return zone.age > z.ticks();
            }
            case BURST -> {
                final double reach = z.size() + z.width() * zone.age;
                final Vec3 heart = new Vec3(z.x(), z.y() + HEART, z.z());
                for (int i = 0; i < zone.blocked.length; i++) {
                    final double a = i * Math.PI * 2 / zone.blocked.length;
                    zone.blocked[i] |= level.clip(new ClipContext(heart, new Vec3(z.x() + Math.cos(a) * reach, z.y() + 1.2, z.z() + Math.sin(a) * reach),
                            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() != HitResult.Type.MISS;
                }
                return zone.age > z.ticks();
            }
            case WAVE, BEAM, CLOCK -> {
                return zone.age > z.ticks();
            }
            default -> {
                return zone.age > z.ticks() + FLASH;
            }
        }
    }

    /** Bobine coupee, eteinte ou brisee : une gerbe d'eclats. */
    private static void shatter(ZonePayload z, int count) {
        for (int i = 0; i < count; i++) {
            final double a = RANDOM.nextDouble() * Math.PI * 2, v = 0.1 + RANDOM.nextDouble() * 0.35;
            SHARDS.add(new Shard(new Vec3(z.x() + Math.cos(a) * 1.1, z.y() + 1 + RANDOM.nextDouble() * 9.5, z.z() + Math.sin(a) * 1.1),
                    new Vec3(Math.cos(a) * v, RANDOM.nextDouble() * 0.35, Math.sin(a) * v), z.tint().color, 16 + RANDOM.nextInt(16)));
        }
    }

    // --- Dessin ---

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        final Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || mc.level == null || ZONES.isEmpty() && SHARDS.isEmpty() && HANDS.isEmpty()) {
            return;
        }
        final Vec3 eye = event.getCamera().getPosition();
        final float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        final MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        final PoseStack stack = event.getPoseStack();
        final Pen pen = new Pen(stack.last().pose(), buffers, eye, new Vec3(event.getCamera().getLeftVector()), new Vec3(event.getCamera().getUpVector()));
        for (Zone zone : ZONES) {
            draw(mc.level, zone, pen, partial);
        }
        for (SylvanGuardian guardian : HANDS.keySet()) {
            if (guardian.isAlive()) {
                arcs(guardian, pen, partial);
            }
        }
        for (Shard shard : SHARDS) {
            final float gone = (shard.age + partial) / shard.life;
            pen.billboard(Type.SPARK, shard.old.lerp(shard.pos, partial), 0.22 * (1 - gone * 0.6), shard.color, 1 - gone);
        }
        buffers.endBatch();
    }

    private static void draw(ClientLevel level, Zone zone, Pen pen, float partial) {
        final ZonePayload z = zone.data;
        final float time = Math.max(0, zone.age + partial);
        final float full = Mth.clamp(time / Math.max(1, z.ticks()), 0, 1);
        double x = z.x(), zz = z.z(), yaw = z.yaw();
        final double y = z.y() + LIFT + (zone.seed % 16) * 0.001;
        if (z.anchored()) {
            final Entity owner = level.getEntity(z.owner());
            if (owner == null) {
                return;
            }
            yaw = Math.toRadians(owner.getViewYRot(partial) + 90);
            final Vec3 at = owner.getPosition(partial);
            x = at.x + Math.cos(yaw) * z.x();
            zz = at.z + Math.sin(yaw) * z.x();
        }
        final int color = z.tint().color;
        // elle apparait en trois ticks, palpite, puis eclate quand le coup part
        final float flash = time > z.ticks() ? 1 - (time - z.ticks()) / FLASH : 0;
        final float in = Math.min(1, time / 3), outline = (time > z.ticks() ? flash : in * (0.75f + 0.25f * Mth.sin(time * (0.35f + full * 0.5f))));
        final float inside = time > z.ticks() ? flash : in * 0.6f;
        final int hot = flash > 0 ? mix(color, 0xFFFFFF, 0.6f) : color;
        switch (z.shape()) {
            case CIRCLE -> {
                if (z.safe().length > 0) {
                    pen.sheet(z, y, z.size(), hot, outline);
                    pen.sheet(z, y + 0.01, z.size() * full, hot, inside);
                    pen.rims(z, y + 0.02, hot, outline);
                    return;
                }
                if (z.target() != 0 && flash == 0 && ZONES.stream().noneMatch(b -> b.data.shape() == Shape.BEAM && b.data.owner() == z.target())) {
                    return;
                }
                pen.disc(Type.CIRCLE, x, y, zz, z.size(), 0, 0, Math.PI * 2, hot, outline);
                pen.disc(Type.CIRCLE, x, y + 0.01, zz, z.size() * full, 0, 0, Math.PI * 2, hot, inside);
            }
            case CONE -> {
                pen.disc(Type.CONE, x, y, zz, z.size(), 0, yaw - z.width(), yaw + z.width(), hot, outline);
                pen.disc(Type.CONE, x, y + 0.01, zz, z.size() * full, 0, yaw - z.width(), yaw + z.width(), hot, inside);
                pen.edge(x, y + 0.02, zz, yaw - z.width(), 0, z.size(), hot, outline);
                pen.edge(x, y + 0.02, zz, yaw + z.width(), 0, z.size(), hot, outline);
            }
            case LANE -> {
                final double length = reach(x, zz, yaw, z);
                pen.lane(x, y, zz, yaw, z.width(), length, time * 0.12, hot, outline);
                pen.lane(x, y + 0.01, zz, yaw, z.width(), length * full, time * 0.12, hot, inside);
            }
            case ELECTRIC -> {
                // elle gresille de plus en plus, puis se decharge
                final float jitter = flash > 0 ? flash : in * (0.25f + 0.55f * full) * (0.7f + 0.3f * Mth.sin(time * 2.3f + zone.seed));
                pen.tiles(x, y, zz, ELECTRIC_INNER, z.size(), yaw - z.width() + 0.03, yaw + z.width() - 0.03, (int) (time / 2) % 4, hot, jitter);
                pen.edge(x, y + 0.02, zz, yaw - z.width() + 0.03, ELECTRIC_INNER, z.size(), hot, outline);
                pen.edge(x, y + 0.02, zz, yaw + z.width() - 0.03, ELECTRIC_INNER, z.size(), hot, outline);
                // les arcs restent dans la dalle : la ou ils courent, ca touche
                final RandomSource dice = RandomSource.create(zone.seed * 31L + (int) (time / 2));
                final int count = flash > 0 ? 9 : (int) (full * 4);
                for (int i = 0; i < count; i++) {
                    final double[] p = new double[4];
                    for (int k = 0; k < 4; k += 2) {
                        final double a = yaw + (dice.nextDouble() * 2 - 1) * z.width() * 0.85, r = ELECTRIC_INNER + 0.5 + dice.nextDouble() * (z.size() - ELECTRIC_INNER - 1);
                        p[k] = x + Math.cos(a) * r;
                        p[k + 1] = zz + Math.sin(a) * r;
                    }
                    final Vec3 from = new Vec3(p[0], z.y() + 0.25, p[1]), to = new Vec3(p[2], z.y() + 0.25, p[3]);
                    pen.arc(Type.BOLT, from, to, 0.45, flash > 0 ? 0.8 : 0.1, Math.max(1, (int) (from.distanceTo(to) / 1.8)), dice.nextInt(1000), 0xFFFFFF, flash > 0 ? 1 : 0.8f);
                }
            }
            case WAVE -> pen.quake(z, z.size() + z.width() * time, time);
            case BURST -> {
                if (z.tint() == ZonePayload.Tint.LIGHT) {
                    pen.crest(z, z.size() + z.width() * time, zone.blocked, time);
                } else {
                    pen.wave(z, z.size() + z.width() * time, 3.2, zone.blocked, time, 0.9f);
                }
            }
            case BEAM -> {
                final Entity owner = level.getEntity(z.owner()), prey = level.getEntity(z.target());
                if (owner != null && prey != null) {
                    final Vec3 to = prey.getPosition(partial).add(0, prey.getBbHeight() * 0.5, 0);
                    final Vec3 hand = owner instanceof SylvanGuardian guardian ? handsOf(guardian, partial).right : owner.getPosition(partial).add(0, HEART, 0);
                    final int moment = (int) (Util.getMillis() / 60);
                    pen.beam(hand, to, 0.4, moment % 4);
                    pen.arc(Type.BOLT, hand, to, 0.4, 0, Math.max(2, (int) (hand.distanceTo(to) / 2)), zone.seed + moment, 0xFFFFFF, 0.8f);
                }
            }
            case COIL -> coil(level, zone, pen, partial, time);
            case CLOCK -> {
                final float more = z.ticks() - time, left = Mth.clamp(more / Math.max(1, z.total()), 0, 1);
                // les dix dernieres secondes : rouge, et il bat
                final boolean hurry = more <= 200;
                final int tint = hurry ? Tint.DANGER.color : color;
                final float beat = hurry ? 0.7f + 0.3f * Mth.sin(more * 0.6f) : 1;
                final Vec3 at = new Vec3(z.x(), z.y(), z.z());
                pen.dial(at, yaw, z.size(), 0, 1, tint, 0.3f);
                pen.dial(at, yaw, z.size(), 1 - left, 1, mix(tint, 0xFFFFFF, 0.35f), beat);
                pen.dial(at, yaw, z.size() * 0.72, 1 - left, 1, tint, 0.6f * beat);
            }
        }
    }

    /** Longueur d'un couloir jusqu'au mur de l'arene. */
    private static double reach(double x, double zz, double yaw, ZonePayload z) {
        final double dx = x - z.clipX(), dz = zz - z.clipZ(), along = dx * Math.cos(yaw) + dz * Math.sin(yaw);
        final double inside = along * along - (dx * dx + dz * dz - z.clipR() * z.clipR());
        return inside <= 0 ? 0 : Mth.clamp(-along + Math.sqrt(inside), 0, z.size());
    }

    private static void coil(ClientLevel level, Zone zone, Pen pen, float partial, float time) {
        final ZonePayload z = zone.data;
        final int color = z.tint().color;
        final float left = Mth.clamp((z.ticks() - time) / Math.max(1, z.total()), 0, 1);
        // la fin approche : tout s'accelere
        final float hurry = left < 0.25f ? 1 : 0, beat = 0.75f + 0.25f * Mth.sin(time * (0.25f + hurry * 0.5f));
        final double y = z.y() + LIFT;
        // compte a rebours : l'anneau se vide
        pen.disc(Type.RING, z.x(), y, z.z(), 2.9, 0, 0, Math.PI * 2, color, 0.3f);
        pen.disc(Type.RING, z.x(), y + 0.01, z.z(), 2.9, 0, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * left, mix(color, 0xFFFFFF, 0.35f), beat);
        final Vec3 foot = new Vec3(z.x(), z.y(), z.z()), crown = foot.add(0, CROWN, 0);
        pen.billboard(Type.HALO, crown, 2.6 * beat, color, 0.75f * beat);
        pen.billboard(Type.HALO, foot.add(0, 5, 0), 2.2, color, 0.35f * beat);
        // arcs qui courent sur la bobine, renouveles tous les trois ticks
        final int moment = (int) (time / 3);
        final RandomSource dice = RandomSource.create(zone.seed * 31L + moment);
        for (int i = 0; i < 4; i++) {
            final double a = dice.nextDouble() * Math.PI * 2, b = a + 0.8 + dice.nextDouble(), h = 1.5 + dice.nextDouble() * 7;
            pen.arc(foot.add(Math.cos(a) * 1.35, h, Math.sin(a) * 1.35), foot.add(Math.cos(b) * 1.35, h + 1 + dice.nextDouble() * 2, Math.sin(b) * 1.35),
                    0.3, 0, 2, dice.nextInt(1000), color, 0.9f);
        }
        final double a = dice.nextDouble() * Math.PI * 2;
        pen.arc(crown, foot.add(Math.cos(a) * 2.7, 0.1, Math.sin(a) * 2.7), 0.4, 0, 5, dice.nextInt(1000), color, 0.8f);
        // et le flux qui nourrit le gardien
        final Entity owner = z.owner() == 0 ? null : level.getEntity(z.owner());
        if (owner != null) {
            final Vec3 heart = owner.getPosition(partial).add(0, HEART, 0);
            pen.arc(Type.BOLT, crown, heart, 0.7, 2.2, 8, zone.seed + moment, 0xFFFFFF, 0.95f * beat);
            pen.arc(Type.BOLT, crown, heart, 0.4, 2.2, 10, zone.seed + 500 + moment, 0xFFFFFF, 0.9f);
            pen.billboard(Type.HALO, heart, 1.6 * beat, BossEffects.BLUE & 0xFFFFFF, 0.4f);
        }
    }

    /** Marque d'une racine qui va percer, dessinee avec elle ({@code pose} au pied de la racine). */
    static void root(PoseStack pose, MultiBufferSource buffers, float full) {
        final Pen pen = new Pen(pose.last().pose(), buffers, Vec3.ZERO, Vec3.ZERO, Vec3.ZERO);
        pen.disc(Type.ROOT, 0, LIFT, 0, 0.95, 0, 0, Math.PI * 2, Tint.DANGER.color, 0.55f);
        pen.disc(Type.ROOT, 0, LIFT + 0.01, 0, 0.95 * full, 0, 0, Math.PI * 2, mix(Tint.DANGER.color, 0xFFFFFF, full * 0.4f), 1);
    }

    private static int mix(int a, int b, float part) {
        return net.minecraft.util.FastColor.ARGB32.lerp(part, 0xFF000000 | a, 0xFF000000 | b) & 0xFFFFFF;
    }

    // --- Outils ---

    /** Geometrie, en coordonnees du monde. */
    private record Pen(Matrix4f pose, MultiBufferSource buffers, Vec3 eye, Vec3 toLeft, Vec3 toUp) {
        private void put(VertexConsumer to, double x, double y, double z, double u, double v, int color, float alpha) {
            to.addVertex(pose, (float) (x - eye.x), (float) (y - eye.y), (float) (z - eye.z)).setUv((float) u, (float) v)
                    .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (Mth.clamp(alpha, 0, 1) * 255));
        }

        /** Part d'un disque texture, de {@code a0} a {@code a1}. */
        void disc(RenderType type, double x, double y, double z, double r, double inner, double a0, double a1, int color, float alpha) {
            if (r <= 0.01 || alpha <= 0.01f || a1 <= a0) {
                return;
            }
            final VertexConsumer to = buffers.getBuffer(type);
            final int parts = Math.max(1, (int) Math.ceil((a1 - a0) / (Math.PI / 24)));
            for (int i = 0; i < parts; i++) {
                final double a = a0 + (a1 - a0) * i / parts, b = a0 + (a1 - a0) * (i + 1) / parts;
                // un peu plus grand que le disque, pour ne pas rogner son bord entre deux sommets
                final double out = 1 / Math.cos((b - a) / 2);
                put(to, x, y, z, 0.5, 0.5, color, alpha);
                for (double t : new double[]{a, b}) {
                    put(to, x + Math.cos(t) * r * out, y, z + Math.sin(t) * r * out, Mth.clamp(0.5 + Math.cos(t) * 0.5 * out, 0, 1), Mth.clamp(0.5 + Math.sin(t) * 0.5 * out, 0, 1), color, alpha);
                }
                put(to, x, y, z, 0.5, 0.5, color, alpha);
            }
        }

        private static boolean safe(ZonePayload z, int n, int i, int j) {
            final int k = j * n + i;
            return i >= 0 && j >= 0 && i < n && j < n && (z.safe()[k >> 3] >> (k & 7) & 1) != 0;
        }

        /** Disque de rayon {@code r} au milieu de l'arene, sans les cases a l'abri. */
        void sheet(ZonePayload z, double y, double r, int color, float alpha) {
            if (r <= 0.01 || alpha <= 0.01f) {
                return;
            }
            final VertexConsumer to = buffers.getBuffer(Type.CIRCLE);
            final int n = ZonePayload.cells(z.clipR());
            final double side = n / 4.0;
            for (int j = 0; j < n; j++) {
                final double za = Math.max(-r, j / 2.0 - side), zb = Math.min(r, (j + 1) / 2.0 - side);
                if (za >= zb) {
                    continue;
                }
                for (int i = 0; i < n; i++) {
                    if (safe(z, n, i, j)) {
                        continue;
                    }
                    final int start = i;
                    while (i + 1 < n && !safe(z, n, i + 1, j)) {
                        i++;
                    }
                    final double xa = Math.max(-r, start / 2.0 - side), xb = Math.min(r, (i + 1) / 2.0 - side);
                    if (xa < xb) {
                        for (double[] c : new double[][]{{xa, za}, {xb, za}, {xb, zb}, {xa, zb}}) {
                            put(to, z.clipX() + c[0], y, z.clipZ() + c[1], 0.5 + c[0] / r / 2, 0.5 + c[1] / r / 2, color, alpha);
                        }
                    }
                }
            }
        }

        /** Trait au bord des abris, du cote touche. */
        void rims(ZonePayload z, double y, int color, float alpha) {
            final VertexConsumer to = buffers.getBuffer(Type.PLAIN);
            final int n = ZonePayload.cells(z.clipR());
            final double side = n / 4.0, w = 0.12;
            for (int j = 0; j < n; j++) {
                for (int i = 0; i < n; i++) {
                    final double x0 = i / 2.0 - side, z0 = j / 2.0 - side, x1 = x0 + 0.5, z1 = z0 + 0.5;
                    if (safe(z, n, i, j) || Math.hypot(x0 + 0.25, z0 + 0.25) > z.clipR() - 0.3) {
                        continue;
                    }
                    if (safe(z, n, i - 1, j)) {
                        flat(to, z, y, x0, z0, x0 + w, z1, color, alpha);
                    }
                    if (safe(z, n, i + 1, j)) {
                        flat(to, z, y, x1 - w, z0, x1, z1, color, alpha);
                    }
                    if (safe(z, n, i, j - 1)) {
                        flat(to, z, y, x0, z0, x1, z0 + w, color, alpha);
                    }
                    if (safe(z, n, i, j + 1)) {
                        flat(to, z, y, x0, z1 - w, x1, z1, color, alpha);
                    }
                }
            }
        }

        private void flat(VertexConsumer to, ZonePayload z, double y, double xa, double za, double xb, double zb, int color, float alpha) {
            for (double[] c : new double[][]{{xa, za}, {xb, za}, {xb, zb}, {xa, zb}}) {
                put(to, z.clipX() + c[0], y, z.clipZ() + c[1], 0.5, 0.5, color, alpha);
            }
        }

        /** Part d'un anneau dresse face a {@code yaw}, de {@code from} a {@code to} (0 a 1, depuis le haut, dans le sens des aiguilles). */
        void dial(Vec3 at, double yaw, double r, double from, double to, int color, float alpha) {
            if (to - from < 0.001) {
                return;
            }
            final double rx = Math.sin(yaw), rz = -Math.cos(yaw);
            final VertexConsumer out = buffers.getBuffer(Type.RING);
            final int parts = Math.max(1, (int) Math.ceil((to - from) * 48));
            for (int i = 0; i < parts; i++) {
                final double a = (from + (to - from) * i / parts) * Math.PI * 2, b = (from + (to - from) * (i + 1) / parts) * Math.PI * 2;
                put(out, at.x, at.y, at.z, 0.5, 0.5, color, alpha);
                for (double t : new double[]{a, b}) {
                    put(out, at.x + rx * Math.sin(t) * r, at.y + Math.cos(t) * r, at.z + rz * Math.sin(t) * r, 0.5 + Math.sin(t) * 0.5, 0.5 - Math.cos(t) * 0.5, color, alpha);
                }
                put(out, at.x, at.y, at.z, 0.5, 0.5, color, alpha);
            }
        }

        /** Trait plein, bord droit d'un secteur. */
        void edge(double x, double y, double z, double yaw, double start, double length, int color, float alpha) {
            final double cx = Math.cos(yaw), cz = Math.sin(yaw), w = 0.1;
            final VertexConsumer to = buffers.getBuffer(Type.PLAIN);
            put(to, x + cx * start - cz * w, y, z + cz * start + cx * w, 0.5, 0.5, color, alpha);
            put(to, x + cx * length - cz * w, y, z + cz * length + cx * w, 0.5, 0.5, color, alpha);
            put(to, x + cx * length + cz * w, y, z + cz * length - cx * w, 0.5, 0.5, color, alpha);
            put(to, x + cx * start + cz * w, y, z + cz * start - cx * w, 0.5, 0.5, color, alpha);
        }

        void lane(double x, double y, double z, double yaw, double half, double length, double slide, int color, float alpha) {
            if (length < 0.05) {
                return;
            }
            final double cx = Math.cos(yaw), cz = Math.sin(yaw), v = length / (half * 2);
            final VertexConsumer to = buffers.getBuffer(Type.LINE);
            put(to, x - cz * half, y, z + cx * half, 1, slide, color, alpha);
            put(to, x + cx * length - cz * half, y, z + cz * length + cx * half, 1, slide - v, color, alpha);
            put(to, x + cx * length + cz * half, y, z + cz * length - cx * half, 0, slide - v, color, alpha);
            put(to, x + cz * half, y, z - cx * half, 0, slide, color, alpha);
        }

        /** Dalle : la texture se repete tous les deux blocs, decalee a chaque {@code step} pour crepiter. */
        void tiles(double x, double y, double z, double inner, double outer, double a0, double a1, int step, int color, float alpha) {
            final VertexConsumer to = buffers.getBuffer(Type.ELECTRIC);
            final int parts = 8;
            final double shift = step * 0.25;
            for (int i = 0; i < parts; i++) {
                final double a = a0 + (a1 - a0) * i / parts, b = a0 + (a1 - a0) * (i + 1) / parts;
                final double[][] corners = {{a, inner}, {a, outer}, {b, outer}, {b, inner}};
                for (double[] c : corners) {
                    final double px = Math.cos(c[0]) * c[1], pz = Math.sin(c[0]) * c[1];
                    put(to, x + px, y, z + pz, px / 2 + shift, pz / 2 + shift, color, alpha);
                }
            }
        }

        /** Anneau dresse, et sa trainee au sol. */
        void wave(ZonePayload w, double r, double height, @Nullable boolean[] blocked, float time, float alpha) {
            final int parts = blocked == null ? 96 : blocked.length;
            final double turn = Math.PI * 2 / parts, back = Math.max(0, r - 1.6);
            final int color = w.tint().color, pale = mix(color, 0xFFFFFF, 0.55f);
            for (int i = 0; i < parts; i++) {
                final double a = i * turn, b = a + turn, mid = a + turn / 2;
                if (blocked != null && blocked[i] || Math.hypot(w.x() + Math.cos(mid) * r - w.clipX(), w.z() + Math.sin(mid) * r - w.clipZ()) > w.clipR()) {
                    continue;
                }
                final double ax = w.x() + Math.cos(a) * r, az = w.z() + Math.sin(a) * r, bx = w.x() + Math.cos(b) * r, bz = w.z() + Math.sin(b) * r;
                final double u = i * Math.max(1, Math.round(r / 6)) / 4.0 + time * 0.05, u2 = u + Math.max(1, Math.round(r / 6)) / 4.0;
                VertexConsumer to = buffers.getBuffer(Type.WAVE);
                put(to, ax, w.y() + 0.02, az, u, 1, pale, alpha);
                put(to, bx, w.y() + 0.02, bz, u2, 1, pale, alpha);
                put(to, bx, w.y() + height, bz, u2, 0, color, alpha);
                put(to, ax, w.y() + height, az, u, 0, color, alpha);
                to = buffers.getBuffer(Type.PLAIN);
                put(to, ax, w.y() + LIFT, az, 0.5, 0.5, color, alpha * 0.7f);
                put(to, bx, w.y() + LIFT, bz, 0.5, 0.5, color, alpha * 0.7f);
                put(to, w.x() + Math.cos(b) * back, w.y() + LIFT, w.z() + Math.sin(b) * back, 0.5, 0.5, color, 0);
                put(to, w.x() + Math.cos(a) * back, w.y() + LIFT, w.z() + Math.sin(a) * back, 0.5, 0.5, color, 0);
            }
        }

        /** Onde a sauter : des dalles soulevees sur deux rangs, et le danger en rouge au sol derriere elles. */
        void quake(ZonePayload w, double r, float time) {
            final int parts = 96, red = w.tint().color;
            final double turn = Math.PI * 2 / parts, height = 1.05, back = Math.max(0, r - 1.6);
            final int frame = (int) (time / 2) % 4;
            // le sol d'abord : rien n'ecrit la profondeur, le rouge passerait devant les dalles
            for (int rank = 2; rank >= 0; rank--) {
                final double at = rank == 2 ? r : Math.max(0.5, r - rank * 0.35), top = frame / 4.0 + 0.002, low = (frame + 1) / 4.0 - 0.002;
                final double repeat = Math.max(1, Math.round(Math.PI * 2 * at / (height * 64 / 48))) / (double) parts;
                final int color = rank == 0 ? 0xFFFFFF : 0xB4B4B4;
                for (int i = 0; i < parts; i++) {
                    final double a = i * turn, b = a + turn, mid = a + turn / 2;
                    if (Math.hypot(w.x() + Math.cos(mid) * r - w.clipX(), w.z() + Math.sin(mid) * r - w.clipZ()) > w.clipR()) {
                        continue;
                    }
                    final double ax = w.x() + Math.cos(a) * at, az = w.z() + Math.sin(a) * at, bx = w.x() + Math.cos(b) * at, bz = w.z() + Math.sin(b) * at;
                    final double u = i * repeat + rank * 0.4;
                    if (rank == 2) {
                        final VertexConsumer to = buffers.getBuffer(Type.PLAIN);
                        put(to, ax, w.y() + LIFT, az, 0.5, 0.5, red, 0.7f);
                        put(to, bx, w.y() + LIFT, bz, 0.5, 0.5, red, 0.7f);
                        put(to, w.x() + Math.cos(b) * back, w.y() + LIFT, w.z() + Math.sin(b) * back, 0.5, 0.5, red, 0);
                        put(to, w.x() + Math.cos(a) * back, w.y() + LIFT, w.z() + Math.sin(a) * back, 0.5, 0.5, red, 0);
                        continue;
                    }
                    final VertexConsumer to = buffers.getBuffer(Type.QUAKE);
                    put(to, ax, w.y(), az, u, low, color, 1);
                    put(to, bx, w.y(), bz, u + repeat, low, color, 1);
                    put(to, bx, w.y() + height, bz, u + repeat, top, color, 1);
                    put(to, ax, w.y() + height, az, u, top, color, 1);
                }
            }
        }

        /** Crete de cristal du souffle : elle sort du sol, puis balaie l'arene ; un second rang plus bas lui donne de l'epaisseur. */
        void crest(ZonePayload w, double r, boolean[] blocked, float time) {
            final double turn = Math.PI * 2 / blocked.length;
            final int frame = time < 1.5f ? 0 : time < 3 ? 1 : 2 + (int) (time / 2) % 2;
            for (int rank = 1; rank >= 0; rank--) {
                final double at = Math.max(0.5, r - rank * 0.9), height = CREST * (rank == 0 ? 1 : 0.7), tile = CREST * 64 / 48;
                // un nombre entier de motifs sur le tour, sinon un raccord se voit
                final double repeat = Math.max(1, Math.round(Math.PI * 2 * at / tile)) / (double) blocked.length;
                final VertexConsumer to = buffers.getBuffer(Type.CREST);
                final int color = rank == 0 ? 0xFFFFFF : 0xB48CB4;
                for (int i = 0; i < blocked.length; i++) {
                    final double a = i * turn, b = a + turn, mid = a + turn / 2;
                    if (blocked[i] || Math.hypot(w.x() + Math.cos(mid) * at - w.clipX(), w.z() + Math.sin(mid) * at - w.clipZ()) > w.clipR()) {
                        continue;
                    }
                    final double u = i * repeat + rank * 0.4, top = frame / 4.0 + 0.002, low = (frame + 1) / 4.0 - 0.002;
                    final double ax = w.x() + Math.cos(a) * at, az = w.z() + Math.sin(a) * at, bx = w.x() + Math.cos(b) * at, bz = w.z() + Math.sin(b) * at;
                    put(to, ax, w.y(), az, u, low, color, 1);
                    put(to, bx, w.y(), bz, u + repeat, low, color, 1);
                    put(to, bx, w.y() + height, bz, u + repeat, top, color, 1);
                    put(to, ax, w.y() + height, az, u, top, color, 1);
                }
            }
        }

        /** Eclair de {@code from} a {@code to}, face a la camera, en {@code parts} morceaux brises, releve au milieu de {@code sag} blocs. */
        void arc(Vec3 from, Vec3 to, double half, double sag, int parts, int seed, int color, float alpha) {
            arc(Type.ARC, from, to, half, sag, parts, seed, color, alpha);
        }

        void arc(RenderType type, Vec3 from, Vec3 to, double half, double sag, int parts, int seed, int color, float alpha) {
            final VertexConsumer buffer = buffers.getBuffer(type);
            final RandomSource dice = RandomSource.create(seed * 7919L);
            final double shake = from.distanceTo(to) / parts * 0.22;
            final Vec3[] points = new Vec3[parts + 1];
            for (int i = 0; i <= parts; i++) {
                final double t = i / (double) parts;
                points[i] = from.lerp(to, t).add(0, Math.sin(t * Math.PI) * sag, 0);
                if (i > 0 && i < parts) {
                    points[i] = points[i].add((dice.nextDouble() - 0.5) * 2 * shake, (dice.nextDouble() - 0.5) * 2 * shake, (dice.nextDouble() - 0.5) * 2 * shake);
                }
            }
            for (int i = 0; i < parts; i++) {
                final Vec3 a = points[i], b = points[i + 1];
                final Vec3 side = b.subtract(a).cross(eye.subtract(a.lerp(b, 0.5))).normalize().scale(half);
                final double v = dice.nextInt(4) / 4.0;
                put(buffer, a.x + side.x, a.y + side.y, a.z + side.z, 0, v, color, alpha);
                put(buffer, b.x + side.x, b.y + side.y, b.z + side.z, 1, v, color, alpha);
                put(buffer, b.x - side.x, b.y - side.y, b.z - side.z, 1, v + 0.25, color, alpha);
                put(buffer, a.x - side.x, a.y - side.y, a.z - side.z, 0, v + 0.25, color, alpha);
            }
        }

        /** Trait droit et plein, face a la camera ; la texture se repete, deux fois plus longue que haute. */
        void beam(Vec3 from, Vec3 to, double half, int frame) {
            final Vec3 way = to.subtract(from);
            final Vec3 side = way.cross(eye.subtract(from.lerp(to, 0.5))).normalize().scale(half);
            final double end = way.length() / (half * 4), top = frame / 4.0, low = top + 0.25;
            final VertexConsumer buffer = buffers.getBuffer(Type.BEAM);
            put(buffer, from.x + side.x, from.y + side.y, from.z + side.z, 0, top, 0xFFFFFF, 1);
            put(buffer, to.x + side.x, to.y + side.y, to.z + side.z, end, top, 0xFFFFFF, 1);
            put(buffer, to.x - side.x, to.y - side.y, to.z - side.z, end, low, 0xFFFFFF, 1);
            put(buffer, from.x - side.x, from.y - side.y, from.z - side.z, 0, low, 0xFFFFFF, 1);
        }

        void billboard(RenderType type, Vec3 at, double half, int color, float alpha) {
            final Vec3 left = toLeft.scale(half), up = toUp.scale(half);
            final VertexConsumer to = buffers.getBuffer(type);
            put(to, at.x + left.x + up.x, at.y + left.y + up.y, at.z + left.z + up.z, 0, 0, color, alpha);
            put(to, at.x + left.x - up.x, at.y + left.y - up.y, at.z + left.z - up.z, 0, 1, color, alpha);
            put(to, at.x - left.x - up.x, at.y - left.y - up.y, at.z - left.z - up.z, 1, 1, color, alpha);
            put(to, at.x - left.x + up.x, at.y - left.y + up.y, at.z - left.z + up.z, 1, 0, color, alpha);
        }
    }

    /** Types de rendu : textures sans eclairage, visibles des deux cotes, sans ecrire la profondeur. */
    private static final class Type extends RenderType {
        private static final Function<ResourceLocation, RenderType> FLAT = Util.memoize(t -> make("therift_zone", t, TRANSLUCENT_TRANSPARENCY));
        private static final Function<ResourceLocation, RenderType> BRIGHT = Util.memoize(t -> make("therift_spark", t, LIGHTNING_TRANSPARENCY));
        static final RenderType CIRCLE = zone("circle"), CONE = zone("cone"), LINE = zone("line"), ROOT = zone("root"),
                WAVE = zone("wave"), CREST = FLAT.apply(TheRift.id("textures/effect/crystal_wave.png")), ELECTRIC = BRIGHT.apply(TheRift.id("textures/effect/zone/electric.png")),
                QUAKE = FLAT.apply(TheRift.id("textures/effect/quake_wave.png")), BEAM = FLAT.apply(TheRift.id("textures/effect/grasp_beam.png")),
                BOLT = BRIGHT.apply(TheRift.id("textures/effect/electric_arc.png")),
                PLAIN = FLAT.apply(ResourceLocation.withDefaultNamespace("textures/misc/white.png")),
                ARC = coil("arc"), HALO = coil("halo"), RING = coil("ring"), SPARK = coil("spark");

        private static RenderType zone(String name) {
            return FLAT.apply(TheRift.id("textures/effect/zone/" + name + ".png"));
        }

        private static RenderType coil(String name) {
            return BRIGHT.apply(TheRift.id("textures/effect/coil/" + name + ".png"));
        }

        private static RenderType make(String name, ResourceLocation texture, RenderStateShard.TransparencyStateShard transparency) {
            return create(name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 4096, false, false, CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
                    .setTransparencyState(transparency)
                    .setCullState(NO_CULL)
                    .setLightmapState(NO_LIGHTMAP)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));
        }

        private Type(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }
}

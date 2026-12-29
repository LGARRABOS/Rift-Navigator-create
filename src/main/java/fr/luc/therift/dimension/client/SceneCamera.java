package fr.luc.therift.dimension.client;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.network.ScenePayload;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Cinematique : fondu au noir, la camera suit un trajet donne par le serveur ({@link ScenePayload}), bandes noires et interface cachee, puis
 * retour au joueur, fige pendant ce temps ({@link SceneHold}). Seule la camera bouge ({@code mixin/CameraMixin}) : le joueur reste aux
 * commandes de son corps pour le serveur, sinon il serait expulse pour vol s'il etait en plein saut.
 */
@EventBusSubscriber(modid = TheRift.MOD_ID, value = Dist.CLIENT)
public final class SceneCamera {
    /** Fondu, et noir garde ensuite le temps que le decor de la-bas se dessine (ticks). */
    private static final int FADE = 8, BLACK = 10;
    /** Noir garde apres un changement de lieu, le temps que le nouveau decor se dessine (ticks). */
    private static final int CUT_BLACK = 14;
    /** Troncons qui doivent etre la autour de la camera, puis autour du joueur au retour. */
    private static final int DECOR = 6, HOME = 4;
    /** Noir garde en plus, au debut, au changement de lieu puis au retour, tant que le decor n'est pas pret (ticks, au plus). */
    private static final int WAIT = 40;
    /** Le meme au changement de lieu, ou la scene s'arrete : rien n'est perdu a attendre (ticks, au plus ; moins que {@code SceneView.PAUSE}). */
    private static final int PLACE = 70;
    /** Le nouveau plan est tout pres du precedent ({@link #CLOSE} blocs) : son terrain est deja la, un noir plus long gene plus qu'il ne sert (ticks). */
    private static final int BESIDE = 24, CLOSE = 96;
    /** Images de suite ou tout doit etre dessine, et ticks au moins au changement de lieu : le decor se decouvre de proche en proche. */
    private static final int STEADY = 4, CALM = 5;
    private static long calm;
    /** Champ de vision, le meme pour tout le monde ; hauteur des bandes noires, en part de l'ecran. */
    private static final double FOV = 70;
    private static final float BARS = 0.11f;

    /** Vue de la camera a cet instant. */
    public record View(Vec3 at, float yaw, float pitch) {
    }

    @Nullable
    private static ScenePayload scene;
    private static ClientLevel level;
    private static int age;
    /** Heure du monde au debut de la scene : le client en saute des ticks sous 2 images par seconde, pas le serveur. */
    private static long origin;
    /** Ecart avec l'heure du monde a partir duquel la scene se recale (ticks). */
    private static final int DRIFT = 5;
    /** Moment du trajet montre a l'image precedente, temps du jeu a cette image, duree moyenne d'une image et duree de la derniere (ticks). */
    private static float shown, clock, frame, last;
    /** Au-dela de cette duree d'image, le PC est lent ; retard que la camera ne depasse alors jamais longtemps (ticks). */
    private static final float SLOW = 2, LATE = 3;
    private static long lastNano;
    /** Etapes suivies maintenant ; la scene a change de lieu ; le joueur l'a passee, elle ne change plus de lieu. */
    private static List<ScenePayload.Key> path = List.of();
    private static boolean moved, leaving;
    /** Moment ou le noir du changement de lieu se leve, -1 avant ; ticks passes dans le noir de la fin ; le decor du joueur est revenu. */
    private static float lifted;
    private static int waited;
    private static boolean home;
    /** Moment ou le noir du debut se leve, -1 avant ; le terrain a suivi la camera loin du joueur, il faudra attendre le sien au retour. */
    private static float opened;
    private static boolean strayed;
    /** Le serveur sait que la scene est arretee. */
    private static boolean told;
    /** Troncons complets autour de la camera, en rangs ; -1 hors cinematique. */
    private static int whole = -1;
    /** Troncons autour de la camera qui ont ete dessines au moins une fois depuis qu'ils sont recus ; vide au debut d'une scene. */
    private static LongSet drawn = new LongOpenHashSet();
    /** Ticks depuis la fin de la derniere scene. */
    private static int since = Integer.MAX_VALUE;
    /** Heure du monde ou le noir du changement de lieu a commence a durer plus que prevu ; -1 : pas encore. */
    private static long stalled;
    /** Images de suite ou le decor etait pret. */
    private static int steady;
    /** Centre des troncons envoyes par le serveur, en troncons. */
    private static int centerX, centerZ;
    private static boolean centered;
    /** Fin d'une scene qui a une suite : ticks passes dans le noir a l'attendre ; -1 : pas encore. */
    private static int asked = -1;
    /** Scene qui attend la fin du vortex. */
    @Nullable
    private static ScenePayload pending;

    private SceneCamera() {
    }

    /** {@link SceneHold#keepsEscape}, pour {@code mixin/MinecraftPauseMixin}. */
    public static boolean keepsEscape() {
        return SceneHold.keepsEscape();
    }

    public static void receive(ScenePayload payload) {
        if (payload.entry() == ScenePayload.Entry.VORTEX) {
            pending = payload;
        } else {
            start(payload, 0);
        }
    }

    /** Le vortex s'ouvre sur l'arrivee : la scene prend la place des yeux du joueur sous l'eclat blanc. */
    private static void startPending(Minecraft mc) {
        if (pending == null || mc.level == null || RiftPassage.hides()) {
            return;
        }
        final ScenePayload next = pending;
        final long late = next.start() < 0 ? 0 : Math.max(0, mc.level.getGameTime() - next.start());
        pending = null;
        if (late > next.length() / 2 || SceneHold.active() || mc.player == null || !mc.player.isAlive()) {
            // chargement trop long : il ne reste rien a voir, le joueur est rendu tout de suite
            if (!SceneHold.active()) {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new fr.luc.therift.dimension.network.SceneOverPayload());
            }
            return;
        }
        start(next, (int) late);
    }

    /** Une scene va prendre la place des yeux du joueur : le vortex doit couvrir l'ecran jusque-la. */
    static boolean waiting() {
        return pending != null;
    }

    /** Le vortex couvre l'ecran : la scene en cours s'arrete net. */
    static void cut() {
        pending = null;
        stop();
    }

    private static void start(ScenePayload payload, int from) {
        final Minecraft mc = Minecraft.getInstance();
        final boolean follows = scene != null && asked >= 0;
        if (payload.keys().isEmpty() || mc.level == null || SceneHold.active() && !follows) {
            return;
        }
        asked = -1;
        scene = payload;
        level = mc.level;
        whole = -1;
        drawn = new LongOpenHashSet();
        age = from;
        origin = mc.level.getGameTime() - from;
        shown = clock = frame = last = 0;
        lastNano = 0;
        moved = leaving = home = false;
        lifted = -1;
        opened = sharp() ? 0 : -1;
        strayed = told = false;
        stalled = -1;
        waited = steady = 0;
        path = payload.cut() < 0 ? payload.keys() : payload.keys().stream().filter(k -> k.tick() < payload.cut()).toList();
        if (follows) {
            SceneHold.resume(SceneCamera::leave);
            return;
        }
        SceneHold.begin(SceneCamera::leave, payload.aboard());
        RiftPassage.uncover();
    }

    /** Fondu de sortie, tout de suite. */
    private static void leave() {
        leaving = true;
        opened = Math.max(opened, 0);
        steady = 0;
        age = Math.max(age, scene.length() - FADE);
    }

    private static boolean away() {
        return scene != null && (age >= FADE || sharp()) && age < scene.length();
    }

    /** La camera d'une scene montre un lieu : la tempete ne doit pas le cacher ({@link RiftStormClient#felt}). */
    static boolean shows() {
        return away();
    }

    /** Sans fondu d'entree. */
    private static boolean sharp() {
        return scene.entry() != ScenePayload.Entry.FADE;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        final Minecraft mc = Minecraft.getInstance();
        startPending(mc);
        if (scene == null && since < Integer.MAX_VALUE) {
            since++;
        }
        if (scene == null || mc.isPaused()) {
            return;
        }
        strayed |= scene.cut() >= 0 || mc.player != null && centered && !near(mc);
        whole = around(mc);
        final int before = age++;
        final long due = mc.level.getGameTime() - origin;
        if (due > age + DRIFT) {
            age = (int) Math.min(due, scene.length() + FADE);
        }
        if (age > scene.cut() + CUT_BLACK && lifted < 0 && waitsForPlace(mc)) {
            // la scene attend le decor sous le noir : le second lieu reste visible aussi longtemps que sur un PC rapide
            if (stalled < 0) {
                stalled = mc.level.getGameTime();
                tell(true);
            }
            age = scene.cut() + CUT_BLACK;
            origin = mc.level.getGameTime() - age;
            if (mc.level.getGameTime() - stalled >= patience()) {
                lifted = age;
            }
        }
        if (told && (lifted >= 0 || leaving)) {
            tell(false);
        }
        if (scene.more() && !leaving && !home && age >= scene.length()) {
            // noir complet jusqu'a la suite, que le serveur envoie
            if (asked < 0) {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new fr.luc.therift.dimension.network.SceneOverPayload());
            }
            if (asked++ < 2 * WAIT) {
                asked = Math.max(asked, 0);
                age = scene.length();
                origin = mc.level.getGameTime() - age;
                return;
            }
            asked = -1;
            home = true;
            age = scene.length() + 1;
        }
        if (strayed && !home && age >= scene.length()) {
            // retour au joueur : noir complet jusqu'a ce que son decor soit revenu
            if (before < scene.length()) {
                steady = 0;
            }
            if (waited++ < WAIT && (steady < STEADY || waited <= 4)) {
                age = scene.length();
            } else {
                home = true;
                age = scene.length() + 1;
            }
            origin = mc.level.getGameTime() - age;
        }
        if (before < scene.length() - FADE && age >= scene.length() - FADE) {
            SceneHold.closing();
        }
        if (age >= scene.length() + FADE || mc.level != level || mc.player == null || !mc.player.isAlive()) {
            stop();
        }
    }

    /**
     * Le temps de la scene peut s'arreter a son changement de lieu : il y a quelque chose a voir ensuite, et le serveur n'y fait rien a heure
     * fixe ({@link ScenePayload#timed}).
     */
    private static boolean waitsForPlace(Minecraft mc) {
        return scene.cut() >= 0 && !scene.timed() && !leaving && scene.length() - scene.cut() - CUT_BLACK > 2 * FADE && mc.player != null;
    }

    /** Ticks a attendre au plus sous le noir du changement de lieu. */
    private static int patience() {
        ScenePayload.Key before = null, after = null;
        for (ScenePayload.Key key : scene.keys()) {
            if (key.tick() < scene.cut()) {
                before = key;
            } else if (after == null) {
                after = key;
            }
        }
        return before != null && after != null && before.at().distanceTo(after.at()) < CLOSE ? BESIDE : PLACE;
    }

    /** Le terrain recu est centre sur le joueur, a un troncon pres. */
    private static boolean near(Minecraft mc) {
        return Math.abs(centerX - mc.player.chunkPosition().x) <= 1 && Math.abs(centerZ - mc.player.chunkPosition().z) <= 1;
    }

    /** Le serveur arrete ou reprend la scene avec nous : le terrain doit partir et revenir au bon moment. */
    private static void tell(boolean paused) {
        told = paused;
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new fr.luc.therift.dimension.network.ScenePausePayload(paused));
    }

    /** Rangs de troncons recus et dessines tout autour de la camera, jusqu'a la distance d'affichage ; -1 si la vue est celle du joueur. */
    private static int around(Minecraft mc) {
        if (!away()) {
            return -1;
        }
        final ChunkPos at = new ChunkPos(mc.gameRenderer.getMainCamera().getBlockPosition());
        final int view = mc.options.getEffectiveRenderDistance();
        remember(mc, at, view);
        for (int r = 0; r <= view; r++) {
            for (int i = -r; i <= r; i++) {
                if (undrawn(mc, at, i, -r, view) || undrawn(mc, at, i, r, view) || undrawn(mc, at, -r, i, view) || undrawn(mc, at, r, i, view)) {
                    return r;
                }
            }
        }
        return view + 1;
    }

    /**
     * Recu ne veut pas dire dessine : le terrain lointain doit rester dessous jusque-la, sinon il se perce autour de la camera. Mais un troncon
     * dessine une fois le reste : une flamme ou une lampe qui change fait redessiner un bout de terrain a tout moment, et tout le decor
     * clignotait (Luc, 28 decembre 2026). Pas de delai, et ceux qui sont la au debut d'une scene ne comptent pas d'office : un troncon tenu
     * trop tot pour dessine laisse un trou, alors que le terrain lointain ne se voit jamais devant celui de Minecraft.
     */
    private static void remember(Minecraft mc, ChunkPos at, int view) {
        final LongSet now = new LongOpenHashSet();
        for (int i = -view; i <= view; i++) {
            for (int j = -view; j <= view; j++) {
                final int x = at.x + i, z = at.z + j;
                if (!mc.level.getChunkSource().hasChunk(x, z)) {
                    continue;
                }
                final long key = ChunkPos.asLong(x, z);
                if (drawn.contains(key) || ground(mc, x, z)) {
                    now.add(key);
                }
            }
        }
        drawn = now;
    }

    /** Minecraft ne dessine pas ce que la camera ne voit pas : un troncon hors du champ n'est pas en retard. */
    private static boolean inSight(Minecraft mc, int x, int z) {
        return mc.levelRenderer.getFrustum().isVisible(new AABB(x * 16 - 8, mc.level.getMinBuildHeight(), z * 16 - 8, x * 16 + 24, mc.level.getMaxBuildHeight(), z * 16 + 24));
    }

    /** Le dessus de son terrain est dessine, au milieu et pres des coins. */
    private static boolean ground(Minecraft mc, int x, int z) {
        for (int k = 0; k < 5; k++) {
            final int px = x * 16 + (k == 4 ? 8 : k % 2 * 13 + 1), pz = z * 16 + (k == 4 ? 8 : k / 2 * 13 + 1);
            final int y = mc.level.getHeight(Heightmap.Types.WORLD_SURFACE, px, pz) - 1;
            if (y >= mc.level.getMinBuildHeight() && !mc.levelRenderer.isSectionCompiled(new BlockPos(px, y, pz))) {
                return false;
            }
        }
        return true;
    }

    private static boolean undrawn(Minecraft mc, ChunkPos at, int i, int j, int view) {
        final int x = at.x + i, z = at.z + j;
        return ChunkTrackingView.isInViewDistance(0, 0, view, i, j) && !drawn.contains(ChunkPos.asLong(x, z))
                && (!mc.level.getChunkSource().hasChunk(x, z) || inSight(mc, x, z));
    }

    /** Une cinematique se joue, ou vient de finir : la camera a saute d'un lieu a l'autre ({@code compat/DimensionDistantHorizons}). */
    public static boolean recent() {
        return scene != null || since < 60;
    }

    /** Les coins, hors de la distance d'affichage, ne sont jamais envoyes. */
    private static boolean missing(Minecraft mc, int x, int z, int i, int j, int view) {
        return ChunkTrackingView.isInViewDistance(0, 0, view, i, j) && !mc.level.getChunkSource().hasChunk(x + i, z + j);
    }

    /**
     * Pendant une cinematique, distance en blocs jusqu'ou le terrain est complet autour de la camera ; au-dela, un mod de terrain lointain
     * doit boucher les trous ({@code compat/DimensionDistantHorizons}). Negatif hors cinematique.
     */
    public static int whole() {
        return scene == null || whole < 0 ? -1 : Math.max(0, whole - 1) * 16;
    }

    private static void stop() {
        if (scene != null) {
            scene = null;
            level = null;
            since = 0;
            asked = -1;
            SceneHold.end();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        pending = null;
        scene = null;
        level = null;
    }

    /** Vue a donner a la camera de Minecraft, ou null hors cinematique. */
    @Nullable
    public static View view(float partial) {
        if (!away()) {
            return null;
        }
        final float passed = elapsed();
        if (scene.cut() >= 0 && !moved && !leaving && age + partial >= scene.cut()) {
            // sous le noir : le second trajet part a l'heure
            moved = true;
            steady = 0;
            path = scene.keys().stream().filter(k -> k.tick() >= scene.cut()).toList();
            shown = clock = age + partial;
        }
        return view(path, Minecraft.getInstance().isPaused() ? shown : advance(age + partial, passed));
    }

    /** Centre recu du serveur ({@code mixin/ClientChunkCacheMixin}). */
    public static void center(int x, int z) {
        centerX = x;
        centerZ = z;
        centered = true;
    }

    /** Centre des troncons dessines : celui du serveur, qui suit la camera et non le joueur ({@code rift/SceneView}). */
    public static double middleX(double own) {
        return scene == null && pending == null || !centered ? own : centerX * 16 + 8;
    }

    public static double middleZ(double own) {
        return scene == null && pending == null || !centered ? own : centerZ * 16 + 8;
    }

    /** Une fois par image, sous le noir : le decor autour de la camera est-il recu et dessine ? */
    private static void watch(float time) {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        final boolean back = strayed && age >= scene.length(), opening = opened < 0 && away();
        if (!back && !opening && (!moved || leaving || lifted >= 0)) {
            return;
        }
        final BlockPos at = back ? BlockPos.containing(mc.player.getEyePosition()) : mc.gameRenderer.getMainCamera().getBlockPosition();
        final boolean drawn = opening ? shows(mc, at, BlockPos.containing(scene.keys().getFirst().look()), DECOR)
                : back ? shows(mc, at, mc.player.blockPosition().below(), HOME) : ready(mc, at);
        steady = drawn ? steady + 1 : 0;
        if (steady <= 1) {
            calm = mc.level.getGameTime();
        }
        if (opening) {
            // le temps de la scene continue : le serveur la joue a heure fixe
            if (steady >= STEADY && time >= FADE + BLACK || time >= FADE + BLACK + WAIT || scene.cut() >= 0 && time >= scene.cut() - FADE) {
                opened = time;
                steady = 0;
            }
        } else if (!back && (steady >= STEADY && mc.level.getGameTime() - calm >= CALM && time >= scene.cut() + CUT_BLACK || time >= scene.cut() + CUT_BLACK + WAIT)) {
            lifted = time;
        }
    }

    /**
     * Au debut et au retour, l'endroit est le plus souvent deja dessine : la camera et ce qu'elle regarde suffisent. Attendre que plus rien ne soit
     * a dessiner, comme {@link #ready}, prendrait tout le delai des que la camera bouge, et mangeait le premier plan.
     */
    private static boolean shows(Minecraft mc, BlockPos at, BlockPos seen, int around) {
        return received(mc, at, around) && mc.levelRenderer.isSectionCompiled(at) && mc.levelRenderer.isSectionCompiled(seen);
    }

    /**
     * Tout ce que la camera voit, jusqu'un peu derriere ce qu'elle regarde. Pas « plus rien a dessiner » : un lac qui baisse redessine sans cesse
     * et le noir durait jusqu'au bout du delai ; pas seulement les environs : la statue des recifs, a 110 blocs, manquait (29 decembre 2026).
     */
    private static boolean ready(Minecraft mc, BlockPos at) {
        final ScenePayload.Key first = path.isEmpty() ? scene.keys().getLast() : path.getFirst();
        final double away = first.at().subtract(first.look()).horizontalDistance();
        // au-dela, un morceau visible dont le voisin n'est pas envoye ne se dessine jamais
        final double range = Math.min(away + (away > 64 ? 32 : 24), (mc.options.getEffectiveRenderDistance() - 2) * 16);
        return received(mc, at, Math.max(DECOR, (int) Math.ceil(range / 16))) && mc.levelRenderer.isSectionCompiled(at)
                && ((SectionWatch) mc.levelRenderer).therift$drawn(first.at(), range);
    }

    private static boolean received(Minecraft mc, BlockPos at, int around) {
        final int reach = Math.min(around, mc.options.getEffectiveRenderDistance() - 2);
        final int x = at.getX() >> 4, z = at.getZ() >> 4;
        for (int i = -reach; i <= reach; i++) {
            for (int j = -reach; j <= reach; j++) {
                if (missing(mc, x, z, i, j, reach)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Temps ecoule depuis l'image precedente, en ticks, mesure a l'horloge fine : celle de Minecraft compte en millisecondes entieres. */
    private static float elapsed() {
        final long nano = System.nanoTime();
        final float ticks = lastNano == 0 ? 0 : (nano - lastNano) / 1e6f / level.tickRateManager().millisecondsPerTick();
        lastNano = nano;
        return ticks;
    }

    /**
     * Moment du trajet a montrer. La camera avance a chaque image d'une duree d'image moyenne, donc du meme pas, au lieu de suivre les ticks ou
     * une mesure qui varie d'une image a l'autre ; elle se recale sur le temps du jeu en allant au plus 15 % plus ou moins vite. Une image en
     * retard ne la fait donc pas sauter (Luc, 27 decembre 2026 : saccades, puis tremblement).
     *
     * <p>Sur un PC lent (deux images de suite de plus de {@link #SLOW} ticks), la duree moyenne prend tout de suite la bonne valeur, et un
     * retard de plus de {@link #LATE} ticks se rattrape vite : la camera arrive au bout avec la scene.
     *
     * @param now    temps du jeu depuis le debut de la scene, en ticks
     * @param passed temps ecoule depuis l'image precedente, en ticks
     */
    static float advance(float now, float passed) {
        if (now == clock) {
            // meme image dessinee deux fois
            return shown;
        }
        clock = now;
        if (frame == 0) {
            // les deux premieres images, encore sous le noir, donnent la duree d'une image
            shown = now;
            frame = Math.min(passed, 1);
            return shown;
        }
        final float shorter = Math.min(passed, last), longer = Math.max(passed, last);
        last = passed;
        if (shorter > SLOW && shorter > frame) {
            frame = shorter;
        } else if (frame > SLOW && longer < frame / 2) {
            frame = longer;
        } else {
            frame += (Math.min(passed, frame * 2) - frame) * 0.1f;
        }
        shown += frame * (1 + Mth.clamp((now - shown) * 0.1f, -0.15f, 0.15f));
        if (now - shown > LATE) {
            final float excess = (now - shown - LATE) * (1 - (float) Math.exp(-frame / 6));
            // image fluide : une acceleration douce ; PC lent : tout de suite
            shown += frame > SLOW ? excess : Math.min(excess, frame * 0.25f);
        }
        // temps du jeu arrete ou tres ralenti : ne pas partir devant
        shown = Math.min(shown, now + 3);
        return shown;
    }

    static View view(List<ScenePayload.Key> keys, float time) {
        int i = 0;
        while (i < keys.size() - 2 && time >= keys.get(i + 1).tick()) {
            i++;
        }
        final Vec3 to = along(keys, i, time, ScenePayload.Key::look);
        Vec3 at = along(keys, i, time, ScenePayload.Key::at);
        final Vec3 sight = to.subtract(at);
        final float shake = shake(keys, i, time);
        if (shake > 0) {
            // deplace la camera sans tourner le regard
            at = at.add(shake * Mth.sin(time * 0.47f), shake * Mth.sin(time * 0.61f + 1), shake * Mth.sin(time * 0.53f + 2));
        }
        return new View(at, (float) Math.toDegrees(Math.atan2(sight.z, sight.x)) - 90,
                (float) -Math.toDegrees(Math.atan2(sight.y, sight.horizontalDistance())));
    }

    private static float shake(List<ScenePayload.Key> keys, int i, float time) {
        final ScenePayload.Key a = keys.get(i), b = keys.get(Math.min(i + 1, keys.size() - 1));
        return b.tick() <= a.tick() ? b.shake() : Mth.clampedLerp(a.shake(), b.shake(), (time - a.tick()) / (b.tick() - a.tick()));
    }

    /** Point du trajet entre les etapes {@code i} et {@code i + 1} : courbe qui passe par chaque etape sans a-coup de vitesse. */
    private static Vec3 along(List<ScenePayload.Key> keys, int i, float time, Function<ScenePayload.Key, Vec3> point) {
        final ScenePayload.Key a = keys.get(i), b = keys.get(Math.min(i + 1, keys.size() - 1));
        final double span = b.tick() - a.tick();
        if (span <= 0) {
            return point.apply(b);
        }
        final double t = Mth.clamp((time - a.tick()) / span, 0, 1), t2 = t * t, t3 = t2 * t;
        return point.apply(a).scale(2 * t3 - 3 * t2 + 1).add(point.apply(b).scale(3 * t2 - 2 * t3))
                .add(speed(keys, i, point).scale((t3 - 2 * t2 + t) * span)).add(speed(keys, i + 1, point).scale((t3 - t2) * span));
    }

    /** Vitesse au passage d'une etape : nulle au depart, a l'arrivee, avant ou apres une pause et a un demi-tour, donc jamais de depassement. */
    private static Vec3 speed(List<ScenePayload.Key> keys, int i, Function<ScenePayload.Key, Vec3> point) {
        if (i <= 0 || i >= keys.size() - 1) {
            return Vec3.ZERO;
        }
        final ScenePayload.Key a = keys.get(i - 1), b = keys.get(i), c = keys.get(i + 1);
        final Vec3 in = point.apply(b).subtract(point.apply(a)).scale(1.0 / Math.max(1, b.tick() - a.tick()));
        final Vec3 out = point.apply(c).subtract(point.apply(b)).scale(1.0 / Math.max(1, c.tick() - b.tick()));
        return new Vec3(between(in.x, out.x), between(in.y, out.y), between(in.z, out.z));
    }

    private static double between(double in, double out) {
        return in * out <= 0 ? 0 : 2 * in * out / (in + out);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (away()) {
            event.setFOV(FOV);
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (away()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHighlight(RenderHighlightEvent.Block event) {
        if (away()) {
            event.setCanceled(true);
        }
    }

    /** Les bannieres (succes, recettes, aide) se dessinent apres l'interface : celles qui attendent passent apres la scene ({@code mixin/ToastComponentMixin}). */
    public static boolean hidesToasts() {
        return away();
    }

    /** Pendant le trajet, rien d'autre a l'ecran que l'image. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGui(RenderGuiEvent.Pre event) {
        if (away()) {
            draw(event.getGuiGraphics(), partial(event));
            // l'eclat du vortex se dessine normalement apres l'interface
            RiftPassage.overlay(event.getGuiGraphics(), event.getPartialTick());
            event.setCanceled(true);
        }
    }

    /** Les deux fondus, chez le joueur, couvrent aussi l'interface. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void afterGui(RenderGuiEvent.Post event) {
        if (scene != null && !away()) {
            draw(event.getGuiGraphics(), partial(event));
        }
    }

    private static float partial(RenderGuiEvent event) {
        return Minecraft.getInstance().isPaused() ? 0 : event.getPartialTick().getGameTimeDeltaPartialTick(false);
    }

    /** Noir de l'ecran, de 0 a 1. */
    private static float darkness(float time) {
        final int end = scene.length(), cut = scene.cut();
        final float in = sharp() ? 0 : Mth.clamp(opened < 0 ? time / FADE : 1 - (time - opened) / FADE, 0, 1);
        if (cut >= 0 && !leaving && time > cut - FADE && (lifted < 0 || time < lifted + FADE)) {
            return time < cut ? Math.max(in, 1 - (cut - time) / FADE) : lifted < 0 ? 1 : Mth.clamp(1 - (time - lifted) / FADE, 0, 1);
        }
        if ((strayed || scene.more() && !leaving) && !home && age >= end) {
            return 1;
        }
        return Math.max(in, Mth.clamp(1 - Math.abs(time - end) / FADE, 0, 1));
    }

    private static void draw(GuiGraphics g, float partial) {
        final int w = g.guiWidth(), h = g.guiHeight();
        watch(age + partial);
        final float dark = darkness(age + partial);
        g.pose().pushPose();
        g.pose().translate(0, 0, 1000);
        if (away()) {
            final int bar = Math.round(h * BARS);
            g.fill(0, 0, w, bar, 0xFF000000);
            g.fill(0, h - bar, w, h, 0xFF000000);
            SceneHold.drawSkip(g, w, h, 1 - dark, partial);
        }
        if (dark > 0.004f) {
            g.fill(0, 0, w, h, SceneHold.argb(dark, 0x000000));
        }
        g.flush();
        g.pose().popPose();
    }
}

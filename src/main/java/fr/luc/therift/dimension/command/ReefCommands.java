package fr.luc.therift.dimension.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.reef.ReefArena;
import fr.luc.therift.dimension.reef.ReefData;
import fr.luc.therift.dimension.reef.ReefDungeon;
import fr.luc.therift.dimension.reef.ReefPlan;
import fr.luc.therift.dimension.reef.ReefRegrow;
import fr.luc.therift.dimension.reef.ReefScene;
import fr.luc.therift.dimension.reef.ReefSite;
import fr.luc.therift.dimension.reef.ReefWorks;
import fr.luc.therift.dimension.world.GiantIslands;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Debug du donjon des recifs : {@code /rift reef} (le plus proche et son avancement), {@code generate} (genere tous ses tronçons),
 * {@code visit <lieu>}, {@code valve <0-3>}, {@code boss first|deep} (combat a refaire, joueur devant), {@code rebuild} (terrain et donjon remis a neuf, comme {@code /rift dungeon rebuild} quand c'est le plus proche).
 */
public final class ReefCommands {
    private static final ArrayDeque<int[]> TODO = new ArrayDeque<>();
    private static final Map<String, Function<ReefSite, Vec3>> PLACES = new LinkedHashMap<>();
    private static CommandSourceStack asked;

    static {
        PLACES.put("shore", s -> s.point(0, ReefDungeon.SURFACE + 2, -ReefDungeon.R - 5));
        for (int i = 0; i < 4; i++) {
            final int lesson = i;
            PLACES.put("lesson" + (i + 1), s -> {
                final ReefPlan.Lesson l = ReefDungeon.plan(s).lessons[lesson];
                return Vec3.atBottomCenterOf(s.toWorld(l.back()));
            });
            PLACES.put("valve" + (i + 1), s -> Vec3.atBottomCenterOf(s.toWorld(ReefDungeon.plan(s).valves[lesson]).above()));
        }
        PLACES.put("temple", s -> s.point(8, ReefDungeon.FLOOR + 1, 0));
        PLACES.put("arena", s -> ReefArena.outside(s, false));
        PLACES.put("fountain", s -> Vec3.atBottomCenterOf(s.toWorld(ReefDungeon.fountain()).above()));
        PLACES.put("cistern", s -> ReefArena.outside(s, true));
        PLACES.put("pearls", s -> Vec3.atBottomCenterOf(s.toWorld(ReefDungeon.plan(s).shells.getFirst()).above()));
    }

    private ReefCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        final LiteralArgumentBuilder<CommandSourceStack> visit = Commands.literal("visit"), valve = Commands.literal("valve"), boss = Commands.literal("boss");
        PLACES.forEach((name, place) -> visit.then(Commands.literal(name).executes(ctx -> with(ctx, (level, site, player) -> {
            final Vec3 at = place.apply(site);
            if (player != null) {
                player.stopRiding();
                player.teleportTo(level, at.x, at.y, at.z, player.getYRot(), player.getXRot());
            }
            return name + " : " + BlockPos.containing(at).toShortString();
        }))));
        for (int i = 0; i < 4; i++) {
            final int k = i;
            valve.then(Commands.literal(Integer.toString(i + 1)).executes(ctx -> with(ctx, (level, site, player) -> {
                ReefWorks.closeGreatValve(level, site, k, player);
                return "Great valve " + (k + 1) + " shut";
            })));
        }
        for (boolean deep : new boolean[]{false, true}) {
            boss.then(Commands.literal(deep ? "deep" : "first").executes(ctx -> with(ctx, (level, site, player) -> {
                ReefScene.skip(level, site, deep);
                final Vec3 at = ReefArena.outside(site, deep);
                if (player != null) {
                    player.stopRiding();
                    player.teleportTo(level, at.x, at.y, at.z, player.getYRot(), 0);
                }
                return "Hermit ready again, you are at its door (the lake empties first)";
            })));
        }
        return Commands.literal("reef").executes(ctx -> with(ctx, (level, site, player) -> state(level, site)))
                .then(visit).then(valve).then(boss)
                .then(Commands.literal("generate").executes(ctx -> with(ctx, (level, site, player) -> start(site, ctx.getSource()))))
                .then(Commands.literal("rebuild").executes(ctx -> with(ctx, (level, site, player) -> ReefRegrow.start(level, site, ctx.getSource()))));
    }

    private interface Job {
        String run(ServerLevel level, ReefSite site, @Nullable ServerPlayer player);
    }

    private static int with(CommandContext<CommandSourceStack> ctx, Job job) {
        final CommandSourceStack source = ctx.getSource();
        final ServerLevel level = source.getServer().getLevel(RiftWorld.LEVEL);
        final ReefSite site = level == null ? null : closest(BlockPos.containing(source.getPosition()));
        if (site == null) {
            source.sendFailure(Component.literal("No reef dungeon nearby"));
            return 0;
        }
        final String done = job.run(level, site, source.getPlayer());
        source.sendSuccess(() -> Component.literal(done), true);
        return 1;
    }

    @Nullable
    static ReefSite closest(BlockPos at) {
        ReefSite best = null;
        double distance = Double.MAX_VALUE;
        final int ci = Math.floorDiv(at.getX(), GiantIslands.CELL), cj = Math.floorDiv(at.getZ(), GiantIslands.CELL);
        for (int i = ci - 4; i <= ci + 4; i++) {
            for (int j = cj - 4; j <= cj + 4; j++) {
                final ReefSite site = ReefSite.of(GiantIslands.inCell(i, j));
                if (site != null && Math.hypot(site.cx() - at.getX(), site.cz() - at.getZ()) < distance) {
                    distance = Math.hypot(site.cx() - at.getX(), site.cz() - at.getZ());
                    best = site;
                }
            }
        }
        return best;
    }

    private static String state(ServerLevel level, ReefSite site) {
        final ReefData.State s = ReefData.get(level).of(site);
        final BlockPos shore = BlockPos.containing(PLACES.get("shore").apply(site));
        return "Reef dungeon at " + site.cx() + " " + site.cz() + ", turn " + site.turn() + ", shore " + shore.toShortString() + " ; valves " + Integer.toBinaryString(s.valves)
                + ", lake " + s.water + ", lessons " + Integer.toBinaryString(s.lessons) + ", seals " + Integer.toBinaryString(s.seals) + ", curtains " + s.curtains
                + ", wheels " + s.wheels + ", first " + (s.defeated ? "beaten" : "alive") + ", slab " + s.slab + ", second " + (s.deepDefeated ? "beaten" : "alive");
    }

    private static String start(ReefSite site, CommandSourceStack source) {
        if (!TODO.isEmpty()) {
            return "Already working";
        }
        final int r = (ReefSite.REACH >> 4) + 1;
        for (int i = -r; i <= r; i++) {
            for (int j = -r; j <= r; j++) {
                TODO.add(new int[]{(site.cx() >> 4) + i, (site.cz() >> 4) + j});
            }
        }
        asked = source;
        return "Generating " + TODO.size() + " chunks";
    }

    /** {@code /rift dungeon rebuild|generate} : vrai si le donjon des recifs est plus pres que {@code other}, celui de la foret. */
    static boolean isCloser(BlockPos at, @Nullable BlockPos other) {
        final ReefSite site = closest(at);
        return site != null && (other == null || Math.hypot(site.cx() - at.getX(), site.cz() - at.getZ()) < Math.hypot(other.getX() - at.getX(), other.getZ() - at.getZ()));
    }

    static int rebuild(CommandContext<CommandSourceStack> ctx) {
        return with(ctx, (level, site, player) -> ReefRegrow.start(level, site, ctx.getSource()));
    }

    static int generate(CommandContext<CommandSourceStack> ctx) {
        return with(ctx, (level, site, player) -> start(site, ctx.getSource()));
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        ReefRegrow.tick(event.getServer());
        if (TODO.isEmpty()) {
            return;
        }
        final ServerLevel level = event.getServer().getLevel(RiftWorld.LEVEL);
        for (int k = 0; k < 2 && !TODO.isEmpty() && level != null; k++) {
            final int[] c = TODO.poll();
            level.getChunk(c[0], c[1]);
        }
        if (TODO.isEmpty()) {
            TheRift.LOGGER.info("Donjon des recifs genere");
            asked.sendSuccess(() -> Component.literal("Reef dungeon ready"), true);
        }
    }
}

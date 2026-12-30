package fr.luc.therift.dimension.reef;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.world.ReefSea;
import fr.luc.therift.dimension.world.RiftWorld;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Donjon des recifs refait sur place dans un monde deja explore, avec le terrain autour (retour de Luc, 29 decembre 2026 : recopier le seul
 * plan laissait le donjon sur un socle). Le terrain nu de chaque tronçon est recalcule a cote, puis seuls les blocs differents sont changes :
 * lumiere et clients suivent d'eux-memes. Viennent ensuite plantes et ruines, puis le plan. Un tronçon lointain dont le relief n'a pas
 * change reste tel quel. Ce qui etait construit sur les autres est perdu.
 */
public final class ReefRegrow {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("therift_reef_rebuild", Comparator.comparingLong(ChunkPos::toLong));
    private static final TagKey<Block> TERRAIN = TagKey.create(Registries.BLOCK, TheRift.id("carver_replaceable"));
    /** Portee du relief que le donjon change ; blocs de relief differents a partir desquels un tronçon est refait. */
    private static final int AROUND = 250, CHANGED = 160, AT_ONCE = 10;
    private static final long BUDGET = 35_000_000L;

    private static final class Work {
        final ServerLevel level;
        final ReefSite site;
        final CommandSourceStack asked;
        final long started = System.currentTimeMillis();
        final ArrayDeque<ChunkPos> needed = new ArrayDeque<>(), terrain = new ArrayDeque<>(), life = new ArrayDeque<>(), plan = new ArrayDeque<>();
        final List<ChunkPos> held = new ArrayList<>(), coming = new ArrayList<>();
        final Map<ChunkPos, CompletableFuture<ProtoChunk>> bare = new HashMap<>();
        /** Le plan prend une ou deux secondes : il se dessine a cote. */
        final CompletableFuture<?> drawn;
        /** Tronçons refaits et leurs voisins : au bord, un corail a cheval perd son pied. */
        final ArrayDeque<ChunkPos> edge = new ArrayDeque<>();
        final Set<ChunkPos> renewed = new HashSet<>();
        int regrown, step;

        Work(ServerLevel level, ReefSite site, CommandSourceStack asked) {
            this.level = level;
            this.site = site;
            this.asked = asked;
            this.drawn = CompletableFuture.runAsync(() -> ReefDungeon.plan(site), Util.backgroundExecutor());
        }
    }

    @Nullable
    private static Work work;

    private ReefRegrow() {
    }

    /** Ce donjon est en cours de reconstruction. */
    static boolean busy(ReefSite site) {
        return work != null && work.site.equals(site);
    }

    public static String start(ServerLevel level, ReefSite site, CommandSourceStack source) {
        if (work != null) {
            return "Already rebuilding";
        }
        final Work w = new Work(level, site, source);
        final int r = (AROUND >> 4) + 1;
        for (int i = -r; i <= r; i++) {
            for (int j = -r; j <= r; j++) {
                final ChunkPos c = new ChunkPos((site.cx() >> 4) + i, (site.cz() >> 4) + j);
                final double d = Math.hypot(c.getMiddleBlockX() - site.cx(), c.getMiddleBlockZ() - site.cz());
                if (d < AROUND || Math.max(Math.abs(i), Math.abs(j)) <= (ReefSite.REACH >> 4) + 1) {
                    w.terrain.add(c);
                }
                if (Math.max(Math.abs(i), Math.abs(j)) <= (ReefSite.REACH >> 4) + 1) {
                    w.plan.add(c);
                }
                w.needed.add(c);
            }
        }
        work = w;
        return "Rebuilding the reef dungeon and the land around it, about a minute. Anything built there will be lost";
    }

    public static void tick(MinecraftServer server) {
        final Work w = work;
        if (w == null) {
            return;
        }
        if (w.level.getServer() != server || server.getLevel(RiftWorld.LEVEL) != w.level) {
            work = null; // autre partie ouverte entre-temps
            return;
        }
        w.coming.removeIf(c -> w.level.getChunkSource().getChunkNow(c.x, c.z) != null);
        while (w.coming.size() < AT_ONCE && !w.needed.isEmpty()) {
            final ChunkPos c = w.needed.poll();
            w.level.getChunkSource().addRegionTicket(TICKET, c, 0, c);
            w.held.add(c);
            w.coming.add(c);
        }
        if (!w.coming.isEmpty() || !w.needed.isEmpty() || !w.drawn.isDone()) {
            return;
        }
        final long until = System.nanoTime() + BUDGET;
        if (w.step == 0) {
            w.step = 1;
            biomes(w);
            ReefWorks.forget(w.level, w.site);
            clear(w);
        }
        while (System.nanoTime() < until) {
            if (!w.terrain.isEmpty() || !w.bare.isEmpty()) {
                for (ChunkPos c : w.terrain) {
                    if (w.bare.size() >= AT_ONCE) {
                        break;
                    }
                    w.bare.computeIfAbsent(c, k -> bare(w.level, k));
                }
                w.terrain.removeAll(w.bare.keySet());
                final ChunkPos done = w.bare.keySet().stream().filter(c -> w.bare.get(c).isDone()).findFirst().orElse(null);
                if (done == null) {
                    return;
                }
                if (lay(w, done, w.bare.remove(done).join())) {
                    w.regrown++;
                    w.life.add(done);
                    w.renewed.add(done);
                }
            } else if (!w.life.isEmpty()) {
                final ChunkPos c = w.life.poll();
                // les ruines et les plantes lisent la hauteur du terrain nu, que le jeu ne garde pas dans un tronçon fini
                ChunkPos.rangeClosed(c, 1).forEach(n -> {
                    final LevelChunk chunk = w.level.getChunk(n.x, n.z);
                    if (!chunk.hasPrimedHeightmap(Heightmap.Types.OCEAN_FLOOR_WG) || !chunk.hasPrimedHeightmap(Heightmap.Types.WORLD_SURFACE_WG)) {
                        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
                    }
                });
                w.level.getChunkSource().getGenerator().applyBiomeDecoration(w.level, w.level.getChunk(c.x, c.z), w.level.structureManager());
            } else if (!w.plan.isEmpty()) {
                ReefWorks.paste(w.level, w.site, w.plan.poll());
            } else if (w.step == 1) {
                w.step = 2;
                w.held.stream().filter(c -> ChunkPos.rangeClosed(c, 1).anyMatch(w.renewed::contains)).forEach(w.edge::add);
            } else if (!w.edge.isEmpty()) {
                trim(w.level, w.edge.poll());
            } else {
                finish(w);
                return;
            }
        }
    }

    private static final int LARGEST = 500, CRUMB = 12;

    /** Retire les coraux et les miettes de roche que plus rien ne porte dans ce tronçon. Nuages, ilots et constructions des joueurs restent. */
    private static void trim(ServerLevel level, ChunkPos c) {
        final Set<BlockPos> known = new HashSet<>();
        for (BlockPos start : BlockPos.betweenClosed(c.getMinBlockX(), 60, c.getMinBlockZ(), c.getMaxBlockX(), 200, c.getMaxBlockZ())) {
            if (known.contains(start) || level.getBlockState(start).getCollisionShape(level, start).isEmpty()) {
                continue;
            }
            final Set<BlockPos> piece = new HashSet<>();
            final ArrayDeque<BlockPos> todo = new ArrayDeque<>();
            piece.add(start.immutable());
            todo.add(start.immutable());
            boolean loose = true;
            int rock = 0;
            while (loose && !todo.isEmpty()) {
                final BlockPos at = todo.poll();
                final BlockState state = level.getBlockState(at);
                rock += state.is(TERRAIN) ? 1 : 0;
                loose = piece.size() < LARGEST && !state.hasBlockEntity() && !state.is(fr.luc.therift.dimension.content.MechanicsContent.RIFT_CLOUD.get())
                        && BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(TheRift.MOD_ID);
                for (BlockPos near : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                    if (known.contains(near) || !level.isLoaded(near)) {
                        loose = false;
                    } else if (!piece.contains(near) && !level.getBlockState(near).getCollisionShape(level, near).isEmpty()) {
                        piece.add(near.immutable());
                        todo.add(near.immutable());
                    }
                }
            }
            if (loose && (rock * 2 < piece.size() || piece.size() < CRUMB)) {
                for (BlockPos p : piece) {
                    // avec les plantes accrochees dessus
                    for (BlockPos near : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                        final BlockState plant = level.getBlockState(near);
                        if (piece.contains(near) || !plant.isAir() && plant.getFluidState().isEmpty() && plant.getCollisionShape(level, near).isEmpty()) {
                            level.setBlock(near, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), ReefWorks.QUIET);
                        }
                    }
                }
            } else {
                known.addAll(piece);
            }
        }
    }

    private static AABB area(Work w, int reach) {
        return new AABB(w.site.cx() - reach, 0, w.site.cz() - reach, w.site.cx() + reach, 256, w.site.cz() + reach);
    }

    /** Creatures du donjon : elles reviendront avec lui. */
    private static void clear(Work w) {
        for (Entity e : w.level.getEntitiesOfClass(Mob.class, area(w, ReefSite.REACH), m -> m.isPersistenceRequired() && !m.hasCustomName() && !m.isPassenger() && !m.isVehicle()
                && !(m instanceof net.minecraft.world.entity.OwnableEntity o && o.getOwnerUUID() != null) && m.getBlockY() < ReefDungeon.SURFACE + 40
                && BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getNamespace().equals(TheRift.MOD_ID))) {
            e.discard();
        }
    }

    /** Le biome des recifs couvre tout le donjon, arene comprise, aussi dans un monde d'avant. */
    private static void biomes(Work w) {
        final var source = w.level.getChunkSource().getGenerator().getBiomeSource();
        final var sampler = w.level.getChunkSource().randomState().sampler();
        final List<net.minecraft.world.level.chunk.ChunkAccess> chunks = new ArrayList<>();
        for (ChunkPos c : w.plan) {
            final LevelChunk chunk = w.level.getChunk(c.x, c.z);
            chunk.fillBiomesFromNoise(source, sampler);
            chunk.setUnsaved(true);
            chunks.add(chunk);
        }
        w.level.getChunkSource().chunkMap.resendBiomesForChunks(chunks);
    }

    private static void finish(Work w) {
        work = null;
        ReefWorks.refresh(w.level, w.site);
        w.level.getEntitiesOfClass(ItemEntity.class, area(w, AROUND), i -> i.getAge() < 20 * (System.currentTimeMillis() - w.started) / 1000).forEach(Entity::discard);
        for (ServerPlayer player : w.level.getEntitiesOfClass(ServerPlayer.class, area(w, AROUND), p -> !p.isSpectator() && p.isInWall())) {
            final Vec3 at = w.site.point(0, ReefDungeon.SURFACE + 2, -ReefDungeon.R - 8);
            player.teleportTo(at.x, at.y, at.z);
        }
        w.held.forEach(c -> w.level.getChunkSource().removeRegionTicket(TICKET, c, 0, c));
        TheRift.LOGGER.info("Donjon des recifs refait en {} s, {} tronçons de terrain", (System.currentTimeMillis() - w.started) / 1000, w.regrown);
        w.asked.sendSuccess(() -> Component.literal("Reef dungeon rebuilt"), true);
    }

    // --- Terrain nu ---

    /** Terrain de ce tronçon tel que le generateur le ferait aujourd'hui, sans plantes ni ruines. */
    private static CompletableFuture<ProtoChunk> bare(ServerLevel level, ChunkPos pos) {
        final NoiseBasedChunkGenerator generator = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        final RandomState random = level.getChunkSource().randomState();
        // aucune structure ne modele le relief dans The Rift ; celles du monde ne se lisent pas depuis un autre fil
        final StructureManager none = new StructureManager(level, null, null) {
            @Override
            public List<StructureStart> startsForStructure(ChunkPos at, Predicate<Structure> wanted) {
                return List.of();
            }
        };
        final BiomeManager biomes = level.getBiomeManager().withDifferentSource((x, y, z) -> generator.getBiomeSource().getNoiseBiome(x, y, z, random.sampler()));
        final ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, level, level.registryAccess().registryOrThrow(Registries.BIOME), null);
        return generator.fillFromNoise(Blender.empty(), random, none, chunk).thenApplyAsync(done -> {
            generator.buildSurface(chunk, new WorldGenerationContext(generator, level), random, none, biomes, level.registryAccess().registryOrThrow(Registries.BIOME), Blender.empty());
            carve(level, generator, random, biomes, chunk);
            ReefSea.fill(chunk);
            return chunk;
        }, Util.backgroundExecutor());
    }

    /** Comme {@code NoiseBasedChunkGenerator.applyCarvers}, qui demande un tronçon en cours de generation et ses voisins. */
    private static void carve(ServerLevel level, NoiseBasedChunkGenerator generator, RandomState random, BiomeManager biomes, ProtoChunk chunk) {
        final WorldgenRandom draw = new WorldgenRandom(new LegacyRandomSource(0));
        final NoiseChunk noise = chunk.getOrCreateNoiseChunk(c -> {
            throw new IllegalStateException();
        });
        final CarvingContext context = new CarvingContext(generator, level.registryAccess(), chunk.getHeightAccessorForGeneration(), noise, random,
                generator.generatorSettings().value().surfaceRule());
        final var mask = chunk.getOrCreateCarvingMask(GenerationStep.Carving.AIR);
        for (int i = -8; i <= 8; i++) {
            for (int j = -8; j <= 8; j++) {
                final ChunkPos from = new ChunkPos(chunk.getPos().x + i, chunk.getPos().z + j);
                final var settings = generator.getBiomeGenerationSettings(generator.getBiomeSource()
                        .getNoiseBiome(QuartPos.fromBlock(from.getMinBlockX()), 0, QuartPos.fromBlock(from.getMinBlockZ()), random.sampler()));
                int index = 0;
                for (Holder<ConfiguredWorldCarver<?>> carver : settings.getCarvers(GenerationStep.Carving.AIR)) {
                    draw.setLargeFeatureSeed(level.getSeed() + index++, from.x, from.z);
                    if (carver.value().isStartChunk(draw)) {
                        carver.value().carve(context, chunk, biomes::getBiome, draw, noise.aquifer(), from, mask);
                    }
                }
            }
        }
    }

    /** Remet le tronçon a son terrain nu ; faux, sans rien toucher, si son relief est deja le bon. */
    private static boolean lay(Work w, ChunkPos c, ProtoChunk bare) {
        final LevelChunk chunk = w.level.getChunk(c.x, c.z);
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        final int x0 = c.getMinBlockX(), z0 = c.getMinBlockZ(), y0 = w.level.getMinBuildHeight(), y1 = w.level.getMaxBuildHeight();
        final boolean inside = Math.abs(c.getMiddleBlockX() - w.site.cx()) < ReefSite.REACH + 9 && Math.abs(c.getMiddleBlockZ() - w.site.cz()) < ReefSite.REACH + 9;
        final List<BlockPos> changes = new ArrayList<>();
        int relief = 0;
        for (int y = y1 - 1; y >= y0; y--) {
            for (int x = x0; x < x0 + 16; x++) {
                for (int z = z0; z < z0 + 16; z++) {
                    final BlockState old = chunk.getBlockState(pos.set(x, y, z)), wanted = bare.getBlockState(pos);
                    if (old != wanted) {
                        changes.add(pos.immutable());
                        if (wanted.isAir() ? old.is(TERRAIN) : old.isAir() && wanted.is(TERRAIN)) {
                            relief++;
                        }
                    }
                }
            }
        }
        if (!inside && relief < CHANGED) {
            return false;
        }
        // d'abord les coffres : casses, ils lacheraient leur contenu
        List.copyOf(chunk.getBlockEntities().keySet()).forEach(chunk::removeBlockEntity);
        for (BlockPos p : changes) {
            w.level.setBlock(p, bare.getBlockState(p), ReefWorks.QUIET);
        }
        return true;
    }
}

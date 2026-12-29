package fr.luc.therift.dimension.temple;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
import net.minecraft.core.registries.BuiltInRegistries;
import fr.luc.therift.dimension.rift.RiftTravel;
import fr.luc.therift.dimension.rift.RiftVoice;
import fr.luc.therift.dimension.rift.SceneView;
import fr.luc.therift.dimension.world.RiftGate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Retour au village (Luc, 29 decembre 2026 : « un moyen rapide de revenir au village »). Une arche brisee sort du sol a droite de l'autel quand
 * le sommet se rallume, puis une vraie faille se dechire entre ses deux montants ({@link VillageRiftEntity}) : dessin choisi par Luc, qui
 * trouvait la porte de faille d'avant « vraiment moche ». Aller simple, incassable. Posee par le jeu, donc aussi dans un monde ou le sommet
 * brule deja, a la place de l'ancienne porte.
 */
final class TempleReturn {
    static final String UP = "arche_village";
    /** Au plus tot, quand personne ne la regarde se dresser dans la scene du sommet ({@link TempleScene#GATE}). */
    private static final int RISES = 150, ROW = 6, OPENS = 60;
    /** Du premier bloc a la faille grande ouverte, en ticks. */
    static final int LENGTH = OPENS + VillageRiftEntity.FORMING;
    private static final double NEAR = 24;
    /** Montants, un bloc par hauteur : ecart au milieu. Celui du sud est casse plus bas. */
    private static final int[] POST = {4, 4, 4, 4, 4, 4, 3, 3, 2};
    private static final int NORTH = 9, SOUTH = 7;
    private static Map<BlockPos, BlockState> cells;
    /** L'ancienne porte, posee la quelques heures : a retirer. */
    private static Map<BlockPos, BlockState> old;
    private static Vec3 rift;
    private static AABB passage;

    private TempleReturn() {
    }

    private static BlockState block(String name) {
        return BuiltInRegistries.BLOCK.get(TheRift.id(name)).defaultBlockState();
    }

    private static BlockState stairs(Direction high, Half half) {
        return block("temple_stone_stairs").setValue(StairBlock.FACING, high).setValue(StairBlock.HALF, half);
    }

    private static Map<BlockPos, BlockState> cells() {
        if (cells == null) {
            final BlockPos altar = TempleLayout.get().summit.get(4);
            // milieu du dallage de l'arche, au ras du sol
            final BlockPos o = new BlockPos(altar.getX() + 8, TempleLayout.get().belvedere.getY() - 1, altar.getZ() + 4);
            final Map<BlockPos, BlockState> m = new LinkedHashMap<>();
            for (int z = -6; z <= 6; z++) {
                for (int x = -4; x <= 1; x++) {
                    final double r = Math.hypot(z / 6.3, x / 4.4);
                    // ni l'herbe du bord, ni la trappe de l'escalier et les dalles que Luc a posees autour
                    if (r <= 1 && !(z >= 3 && x <= -3) && !(z >= 5 && x == -2)) {
                        m.put(o.offset(x, 0, z), block(r > 0.8 ? "temple_bricks" : "temple_tiles"));
                    }
                }
            }
            for (int s : new int[] {-1, 1}) {
                final Direction in = s > 0 ? Direction.NORTH : Direction.SOUTH, out = in.getOpposite();
                final int height = s < 0 ? NORTH : SOUTH;
                for (int y = 1; y <= height; y++) {
                    m.put(o.offset(0, y, s * POST[y - 1]), y == height ? block("temple_stone") : y % 3 == 0 ? block("temple_brass_trim").setValue(BlockStateProperties.AXIS, Direction.Axis.Z)
                            : block("temple_bricks"));
                }
                for (int y = 1; y <= 4; y++) {
                    m.put(o.offset(0, y, s * 5), block("temple_bricks"));
                }
                m.put(o.offset(0, 5, s * 5), stairs(in, Half.BOTTOM));
                for (int x = -1; x <= 1; x += 2) {
                    m.put(o.offset(x, 1, s * 4), block("temple_bricks"));
                    m.put(o.offset(x, 2, s * 4), block("temple_bricks"));
                    m.put(o.offset(x, 3, s * 4), stairs(x < 0 ? Direction.EAST : Direction.WEST, Half.BOTTOM));
                }
                m.put(o.offset(0, 7, s * 4), stairs(in, Half.BOTTOM));
                m.put(o.offset(0, 6, s * 3), stairs(out, Half.TOP));
                if (height > 8) {
                    m.put(o.offset(0, 9, s * 3), stairs(in, Half.BOTTOM));
                    m.put(o.offset(0, 8, s * 2), stairs(out, Half.TOP));
                }
                m.put(o.offset(1, 1, s * 5), block("medium_rift_crystal_cluster"));
                m.put(o.offset(-2, 1, s * 4), block("medium_rift_crystal_cluster"));
                m.put(o.offset(-1, 1, s * 3), block("small_rift_crystal_cluster"));
            }
            // au sud, le parapet du belvedere tient deja cette place
            m.put(o.offset(-1, 1, -5), block("large_rift_crystal_cluster"));
            m.put(o.offset(0, 1, -6), block("small_rift_crystal_cluster"));
            m.put(o.offset(1, 1, 6), block("large_rift_crystal_cluster"));
            rift = Vec3.atBottomCenterOf(o).add(0, 5.1, 0);
            passage = new AABB(rift.x - 0.3, o.getY() + 1, rift.z - 2.2, rift.x + 0.3, o.getY() + 8, rift.z + 2.2);
            old = RiftGate.repaired(o.offset(0, 0, 2), Direction.WEST);
            cells = m;
        }
        return cells;
    }

    static boolean holds(ServerLevel level, BlockPos pos) {
        return cells().containsKey(pos) && TempleData.get(level).time(Temple.SUMMIT) != null;
    }

    /** Pendant une repetition, l'arche ne s'inscrit pas dans l'etat du temple : heure ou elle s'est dressee, -1 avant. */
    private static long rehearsed = -1;

    private static Long opened(TempleData data) {
        return data.rehearsal < 0 ? data.events.get(UP) : rehearsed < 0 ? null : Long.valueOf(rehearsed);
    }

    /**
     * {@code /rift scene summit} quand le sommet est froid (Luc, 29 decembre 2026 : l'arche n'apparaissait pas apres une « Nouvelle aventure ») :
     * feu, visage et arche se montrent, puis tout s'eteint quand plus personne n'est la. L'aventure en cours n'en sait rien.
     */
    static void rehearse(ServerLevel level) {
        final TempleData data = TempleData.get(level);
        close(level);
        if (!data.has(Temple.SUMMIT)) {
            data.rehearsal = level.getGameTime() + TempleScene.SUMMIT_AT;
            Temple.unsettle();
        }
    }

    /** L'etat seulement : les blocs se retirent au prochain passage d'un joueur ({@link #tick}), le lieu n'est peut-etre plus charge. */
    static void endRehearsal(ServerLevel level) {
        final TempleData data = TempleData.get(level);
        if (data.rehearsal >= 0) {
            data.rehearsal = -1;
            rehearsed = -1;
            step = -1;
            Temple.unsettle();
        }
    }

    /** Tout le monde est parti : la repetition finit, meme si le sommet n'est plus actif. */
    static void leave(ServerLevel level, TempleData data) {
        cells();
        if (data.rehearsal >= 0 && level.getGameTime() > data.rehearsal && level.players().stream().noneMatch(p -> p.position().distanceTo(rift) < 2 * NEAR)) {
            endRehearsal(level);
        }
    }

    /** Debug : dressee, prete, ou ce qui occupe sa place. */
    static String status(ServerLevel level) {
        if (!level.isPositionEntityTicking(cells().keySet().iterator().next())) {
            return "far";
        }
        final TempleData data = TempleData.get(level);
        final List<String> taken = cells().entrySet().stream().filter(e -> !fits(level, e.getKey(), e.getValue()))
                .map(e -> e.getKey().toShortString() + " " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(e.getKey()).getBlock())).limit(5).toList();
        return (data.rehearsal >= 0 ? "rehearsal " : "") + (opened(data) != null ? "up" : !taken.isEmpty() ? "blocked by " + taken : data.time(Temple.SUMMIT) == null ? "summit cold" : "waiting");
    }

    static void tick(ServerLevel level, TempleData data) {
        final Map<BlockPos, BlockState> gate = cells();
        final long now = level.getGameTime();
        final Vec3 middle = rift;
        if (!level.isPositionEntityTicking(BlockPos.containing(middle))) {
            return;
        }
        if (now % 4 == 0) {
            final Long lit = data.time(Temple.SUMMIT);
            if (lit == null) {
                // remise a zero : l'etat est deja oublie, il reste les blocs
                step = -1;
                close(level, gate);
                return;
            }
            if (opened(data) == null && (step >= 0 || shown(level) || now >= lit + RISES && !busy(level, middle))) {
                rise(level, gate);
            }
        }
        final Long opened = opened(data);
        if (opened == null) {
            return;
        }
        if (now % 4 == 0 && level.getEntitiesOfClass(VillageRiftEntity.class, AABB.ofSize(middle, 2, 2, 2)).isEmpty()) {
            VillageRiftEntity.open(level, middle, opened);
        }
        if (now < opened + VillageRiftEntity.FORMING) {
            return;
        }
        if (now % 40 == 0 && level.players().stream().anyMatch(p -> p.position().distanceTo(middle) < NEAR)) {
            // le village se charge d'avance : on n'attend pas en passant
            RiftTravel.preloadVillage(level);
        }
        for (ServerPlayer p : level.players()) {
            if (p.isAlive() && !p.isSpectator() && p.getBoundingBox().intersects(passage)) {
                RiftTravel.toVillage(p);
                return;
            }
        }
    }

    private static int step = -1;

    static void forget() {
        step = -1;
        rehearsed = -1;
    }

    /** Un joueur en est au plan de la porte. */
    private static boolean shown(ServerLevel level) {
        return level.players().stream().anyMatch(p -> SceneView.time(p, TempleScene.GATE) >= TempleScene.GATE_AT);
    }

    /** Quelqu'un est ici mais regarde une scene : elle attend de se dresser devant lui. */
    private static boolean busy(ServerLevel level, Vec3 middle) {
        return level.players().stream().anyMatch(p -> RiftVoice.frozen(p) && p.position().distanceTo(middle) < 2 * NEAR);
    }

    /** Aucun bloc de joueur a sa place, et elle n'est pas deja la. */
    static boolean free(ServerLevel level) {
        return opened(TempleData.get(level)) == null && cells().entrySet().stream().allMatch(e -> fits(level, e.getKey(), e.getValue()));
    }

    private static boolean fits(ServerLevel level, BlockPos pos, BlockState want) {
        final BlockState now = level.getBlockState(pos);
        return pos.getY() < TempleLayout.get().belvedere.getY() || now.canBeReplaced() || now.is(want.getBlock()) || old.containsKey(pos) && now.is(old.get(pos).getBlock());
    }

    /** Debug : la scene la montre de nouveau se dresser. */
    static void close(ServerLevel level) {
        step = -1;
        rehearsed = -1;
        close(level, cells());
        Temple.stop(level, UP);
    }

    private static void rise(ServerLevel level, Map<BlockPos, BlockState> gate) {
        final int ground = TempleLayout.get().belvedere.getY() - 1;
        if (step < 0) {
            // un joueur a bati la : elle attend que la place soit libre
            if (!free(level)) {
                return;
            }
            clear(level, old);
            step = 0;
        }
        step += 4;
        boolean done = true;
        for (Map.Entry<BlockPos, BlockState> e : gate.entrySet()) {
            final BlockPos pos = e.getKey();
            if (level.getBlockState(pos).is(e.getValue().getBlock())) {
                continue;
            }
            if (step < (pos.getY() - ground) * ROW || pos.getY() > ground && !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) {
                done = false;
                continue;
            }
            level.setBlock(pos, e.getValue(), Block.UPDATE_ALL);
            Temple.particles(level, ParticleContent.RIFT_DUST_PUFF.get(), Vec3.atCenterOf(pos), 4, 0.4, 0.03);
            if (level.random.nextInt(3) == 0) {
                Temple.sound(level, pos, SoundEvents.DEEPSLATE_BRICKS_PLACE, 1.2f, 0.6f);
            }
        }
        if (done && step >= OPENS) {
            step = -1;
            if (TempleData.get(level).rehearsal >= 0) {
                rehearsed = level.getGameTime();
            } else {
                Temple.start(level, UP, 0);
            }
            Temple.sound(level, BlockPos.containing(rift), SoundContent.RIFT_OPEN.get(), 2, 0.9f);
        }
    }

    /** {@code /rift temple reset} : le sommet est froid de nouveau. */
    private static void close(ServerLevel level, Map<BlockPos, BlockState> gate) {
        clear(level, gate);
        clear(level, old);
        level.getEntitiesOfClass(VillageRiftEntity.class, AABB.ofSize(rift, 2, 2, 2)).forEach(Entity::discard);
    }

    private static void clear(ServerLevel level, Map<BlockPos, BlockState> gate) {
        final int ground = TempleLayout.get().belvedere.getY() - 1;
        gate.forEach((pos, state) -> {
            if (level.getBlockState(pos).is(state.getBlock())) {
                // une case du bord est de l'herbe
                level.setBlock(pos, pos.getY() == ground ? block(pos.equals(BlockPos.containing(rift.x + 1, ground, rift.z + 1)) ? "rift_grass_block" : "temple_stone") : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        });
    }
}

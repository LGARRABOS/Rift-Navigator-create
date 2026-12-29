package fr.luc.therift.dimension.temple;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.RiftGateVeilBlock;
import fr.luc.therift.dimension.content.SoundContent;
import net.minecraft.core.registries.BuiltInRegistries;
import fr.luc.therift.dimension.rift.RiftTravel;
import fr.luc.therift.dimension.world.RiftGate;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Porte de faille du sommet (Luc, 29 decembre 2026 : « un moyen rapide de revenir au village »). Elle sort du sol a droite de l'autel quand le
 * sommet se rallume, tournee vers lui, le village derriere elle. On la franchit a pied ; aller simple. Posee par le jeu, donc aussi dans un
 * monde ou le sommet brule deja. Incassable.
 */
final class TempleReturn {
    static final String UP = "porte_village";
    /** La camera de la scene du sommet est alors loin, devant le visage. */
    private static final int RISES = 150, ROW = 8, VEIL = 24;
    private static final double NEAR = 24;
    private static Map<BlockPos, BlockState> cells;
    private static AABB veil;

    private TempleReturn() {
    }

    private static Map<BlockPos, BlockState> cells() {
        if (cells == null) {
            // le socle prend la place du sol : on passe sans marche
            final BlockPos altar = TempleLayout.get().summit.get(4);
            final BlockPos origin = new BlockPos(altar.getX() + 8, TempleLayout.get().belvedere.getY() - 1, altar.getZ() + 6);
            cells = RiftGate.repaired(origin, Direction.WEST);
            veil = cells.entrySet().stream().filter(e -> e.getValue().getBlock() instanceof RiftGateVeilBlock).map(e -> new AABB(e.getKey())).reduce(AABB::minmax).orElseThrow()
                    .deflate(0.3, 0, 0);
        }
        return cells;
    }

    static boolean holds(ServerLevel level, BlockPos pos) {
        return cells().containsKey(pos) && TempleData.get(level).has(Temple.SUMMIT);
    }

    static void tick(ServerLevel level, TempleData data) {
        final Map<BlockPos, BlockState> gate = cells();
        final long now = level.getGameTime();
        final Vec3 middle = veil.getCenter();
        if (!level.isPositionEntityTicking(BlockPos.containing(middle))) {
            return;
        }
        if (now % 4 == 0) {
            final Long lit = data.events.get(Temple.SUMMIT);
            if (lit == null) {
                // remise a zero : l'etat est deja oublie, il reste les blocs
                step = -1;
                clear(level, gate);
                return;
            }
            if (!data.has(UP) && now >= lit + RISES) {
                rise(level, gate, data);
            }
        }
        if (!data.has(UP)) {
            return;
        }
        if (now % 40 == 0 && level.players().stream().anyMatch(p -> p.position().distanceTo(middle) < NEAR)) {
            // le village se charge d'avance : on n'attend pas en passant
            RiftTravel.preloadVillage(level);
        }
        for (ServerPlayer p : level.players()) {
            if (p.isAlive() && !p.isSpectator() && p.getBoundingBox().intersects(veil) && level.getBlockState(BlockPos.containing(middle)).getBlock() instanceof RiftGateVeilBlock) {
                RiftTravel.toVillage(p);
                return;
            }
        }
    }

    private static int step = -1;

    static void forget() {
        step = -1;
    }

    private static void rise(ServerLevel level, Map<BlockPos, BlockState> gate, TempleData data) {
        final int ground = TempleLayout.get().belvedere.getY() - 1;
        if (step < 0) {
            // un joueur a bati la : elle attend que la place soit libre
            if (gate.keySet().stream().anyMatch(p -> p.getY() > ground && !level.getBlockState(p).canBeReplaced() && !level.getBlockState(p).is(gate.get(p).getBlock()))) {
                return;
            }
            step = 0;
        }
        step += 4;
        boolean done = true;
        for (Map.Entry<BlockPos, BlockState> e : gate.entrySet()) {
            final BlockPos pos = e.getKey();
            if (level.getBlockState(pos).is(e.getValue().getBlock())) {
                continue;
            }
            final boolean energy = e.getValue().getBlock() instanceof RiftGateVeilBlock;
            if (step < (energy ? 7 * ROW + VEIL : (pos.getY() - ground) * ROW) || !energy && !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) {
                done = false;
                continue;
            }
            level.setBlock(pos, e.getValue(), Block.UPDATE_ALL);
            Temple.particles(level, ParticleContent.RIFT_DUST_PUFF.get(), Vec3.atCenterOf(pos), energy ? 1 : 4, 0.4, 0.03);
            if (!energy && level.random.nextInt(2) == 0) {
                Temple.sound(level, pos, SoundEvents.DEEPSLATE_BRICKS_PLACE, 1.2f, 0.6f);
            }
        }
        if (done) {
            step = -1;
            Temple.start(level, UP, 0);
            Temple.sound(level, BlockPos.containing(veil.getCenter()), SoundContent.RIFT_TRANSIT.get(), 1.2f, 1.3f);
        }
    }

    /** {@code /rift temple reset} : le sommet est froid de nouveau. */
    private static void clear(ServerLevel level, Map<BlockPos, BlockState> gate) {
        final int ground = TempleLayout.get().belvedere.getY() - 1;
        gate.forEach((pos, state) -> {
            if (level.getBlockState(pos).is(state.getBlock())) {
                level.setBlock(pos, pos.getY() == ground ? BuiltInRegistries.BLOCK.get(TheRift.id("temple_stone")).defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        });
    }
}

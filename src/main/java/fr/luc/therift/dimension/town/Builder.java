package fr.luc.therift.dimension.town;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.TerrainContent;
import fr.luc.therift.dimension.content.FloraContent;
import fr.luc.therift.dimension.invasion.Invasion;
import fr.luc.therift.dimension.village.Quarter;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pose les blocs d'un chantier au rythme de son avancement, et les retire si la ville est remise a zero. Rien de ce qu'un joueur a bati n'est
 * remplace : le chantier attend, et l'ecran de la ville montre la place genee.
 */
final class Builder {
    /** Ni mise a jour des voisins : une porte ou une fleur d'a cote tomberait. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int PER_TICK = 6, CATCHING_UP = 60, AIRSHIP = 16;

    /** Ce qui gene le chantier de ce quartier. */
    private static final Map<String, BlockPos> OBSTACLES = new HashMap<>();

    private Builder() {
    }

    static void clear() {
        OBSTACLES.clear();
    }

    @Nullable
    static BlockPos obstacle(String quarter) {
        return OBSTACLES.get(quarter);
    }

    /** Vrai : les blocs suivent l'avancement ; faux : gene, trop loin d'un joueur, ou quartier attaque. */
    static void tick(ServerLevel level, TownData data) {
        final TownData.Site ship = data.site(TownPlan.AIRSHIP);
        if (ship.old) {
            correct(level, data, ship, TownPlan.AIRSHIP);
        } else if (ship.shown > ship.level || ship.shown == ship.level && ship.step > 0) {
            undo(level, data, ship, TownPlan.AIRSHIP);
        } else if (ship.shown < ship.level) {
            repair(level, data, ship);
        }
        for (String id : TownPlan.ids()) {
            final TownData.Site site = data.site(id);
            final TownData.Yard yard = data.yard != null && data.yard.quarter.equals(id) ? data.yard : null;
            if (site.old && Invasion.isFree(level, id) && !attacked(id)) {
                correct(level, data, site, id);
            }
            if (site.old || site.shown == site.level && site.step == 0 && yard == null || !Invasion.isFree(level, id) || attacked(id)) {
                continue;
            }
            if (site.shown > site.level || site.shown == site.level && yard == null) {
                undo(level, data, site, id);
            } else {
                build(level, data, site, id, yard != null && yard.level == site.shown + 1 ? yard : null);
            }
        }
    }

    private static boolean attacked(String id) {
        final Quarter target = Invasion.target();
        return target != null && target.id().equals(id);
    }

    private static void build(ServerLevel level, TownData data, TownData.Site site, String id, @Nullable TownData.Yard yard) {
        final TownPlan.Works works = TownPlan.works(level.getServer().getResourceManager(), id, site.shown + 1);
        final List<TownPlan.Change> all = works.changes();
        final TownPlan.Level goal = TownPlan.level(id, site.shown + 1);
        if (goal == null) {
            site.shown = site.level;
            site.step = 0;
            return;
        }
        if (yard != null && !site.scaffold && near(level, all, 0)) {
            works.scaffold().forEach(c -> {
                if (RiftWorld.here(level, c.pos()) && level.getBlockState(c.pos()).isAir()) {
                    level.setBlock(c.pos(), c.to(), QUIET);
                }
            });
            site.scaffold = true;
            data.setDirty();
        }
        // les derniers blocs tombent avec la fin du chantier
        final int wanted = yard == null ? all.size() : Math.min(all.size(), (int) (all.size() * yard.done / goal.work()));
        int left = yard == null || wanted - site.step > 400 ? CATCHING_UP : PER_TICK;
        while (site.step < wanted && left-- > 0) {
            final TownPlan.Change c = all.get(site.step);
            if (!RiftWorld.settled(level, c.pos().getX() >> 4, c.pos().getZ() >> 4)) {
                return;
            }
            final BlockState now = level.getBlockState(c.pos());
            if (!now.is(c.to().getBlock()) || now.isAir() != c.to().isAir()) {
                if (!yields(now, c.from(), works) && !(soil(now) && soil(c.to()))) {
                    if (site.back) {
                        site.step++;
                        continue;
                    }
                    if (OBSTACLES.put(id, c.pos()) == null) {
                        TheRift.LOGGER.info("Chantier de {} gene en {} par {}", id, c.pos().toShortString(), now.getBlock());
                    }
                    if (level.getGameTime() % 20 == 0) {
                        level.sendParticles(ParticleContent.HEART_FLARE.get(), c.pos().getX() + 0.5, c.pos().getY() + 1.1, c.pos().getZ() + 0.5, 3, 0.3, 0.2, 0.3, 0.01);
                    }
                    return;
                }
                if (blocked(level, c)) {
                    return;
                }
            }
            OBSTACLES.remove(id);
            if (!keeps(level, c.pos(), now)) {
                level.setBlock(c.pos(), c.to(), QUIET);
            }
            site.step++;
            if (yard != null && left == 0) {
                final BlockState shown = c.to().isAir() ? now : c.to();
                level.playSound(null, c.pos(), shown.getSoundType(level, c.pos(), null).getPlaceSound(), SoundSource.BLOCKS, 0.7f, 0.9f);
                level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), c.pos().getX() + 0.5, c.pos().getY() + 0.6, c.pos().getZ() + 0.5, 3, 0.4, 0.3, 0.4, 0.01);
            }
        }
        data.setDirty();
        if (yard == null && site.step >= all.size()) {
            dismantle(level, works);
            site.scaffold = site.back = false;
            site.shown++;
            site.step = 0;
            TheRift.LOGGER.info("Quartier {} : blocs du niveau {} poses", id, site.shown);
        }
    }

    /** Le dirigeable, un peu a la fois et du bas vers le haut. Une case qu'un joueur a prise est laissee : rien ne l'attend. */
    private static void repair(ServerLevel level, TownData data, TownData.Site ship) {
        final TownPlan.Works works = TownPlan.works(level.getServer().getResourceManager(), TownPlan.AIRSHIP, ship.shown + 1);
        final List<TownPlan.Change> all = works.changes();
        BlockState last = null;
        for (int left = AIRSHIP; left > 0 && ship.step < all.size(); ) {
            final TownPlan.Change c = all.get(ship.step);
            if (!RiftWorld.settled(level, c.pos().getX() >> 4, c.pos().getZ() >> 4) || blocked(level, c)) {
                break;
            }
            final BlockState now = level.getBlockState(c.pos());
            if (now != c.to() && yields(now, c.from(), works) && !keeps(level, c.pos(), now)) {
                level.setBlock(c.pos(), c.to(), QUIET);
                last = c.to().isAir() ? now : c.to();
                left--;
            }
            ship.step++;
        }
        if (last != null) {
            data.setDirty();
            final BlockPos at = all.get(ship.step - 1).pos();
            if (level.getGameTime() % 8 == 0) {
                level.playSound(null, at, last.getSoundType(level, at, null).getPlaceSound(), SoundSource.BLOCKS, 0.8f, 0.9f);
                level.sendParticles(ParticleContent.RIFT_DUST_PUFF.get(), at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5, 4, 0.5, 0.3, 0.5, 0.01);
            }
        }
        if (ship.step >= all.size()) {
            ship.shown++;
            ship.step = 0;
            data.setDirty();
            TheRift.LOGGER.info("Dirigeable : blocs du palier {} poses", ship.shown);
        }
    }

    /**
     * Ce que la ville avait rebati d'apres d'anciens plans redevient la ruine d'aujourd'hui, puis le chantier normal remonte tout, sans rien demander.
     * Jamais un bloc de joueur. Attend que toute la place soit chargee.
     */
    private static void correct(ServerLevel level, TownData data, TownData.Site site, String id) {
        final List<TownPlan.Change> all = TownPlan.works(level.getServer().getResourceManager(), id, 0).changes();
        if (all.stream().map(c -> new net.minecraft.world.level.ChunkPos(c.pos())).distinct().anyMatch(c -> !RiftWorld.settled(level, c.x, c.z))) {
            return;
        }
        // d'abord ce qui part : une banniere ou un tapis ne se pose que sur ce qui reste
        for (boolean air : new boolean[]{true, false}) {
            for (TownPlan.Change c : all) {
                final BlockState now = level.getBlockState(c.pos());
                if (c.to().isAir() == air && (now.is(c.from().getBlock()) || soil(now) && soil(c.from())) && now != c.to() && !keeps(level, c.pos(), now)) {
                    level.setBlock(c.pos(), c.to(), QUIET);
                }
            }
        }
        site.shown = site.step = 0;
        site.scaffold = site.old = false;
        site.back = true;
        data.setDirty();
        TheRift.LOGGER.info("Ville : {} remis a la ruine d'aujourd'hui, {} etats connus", id, all.size());
    }

    /** La mise a jour de l'ile a remis la ruine par endroits : ce que la ville avait rebati revient. Les blocs des joueurs restent. */
    static void again(ServerLevel level, TownData data) {
        for (Map.Entry<String, TownData.Site> entry : data.sites.entrySet()) {
            final Map<BlockPos, BlockState> ruin = new HashMap<>(), town = new HashMap<>();
            for (int n = 1; !entry.getValue().old && n <= entry.getValue().shown; n++) {
                for (TownPlan.Change c : TownPlan.works(level.getServer().getResourceManager(), entry.getKey(), n).changes()) {
                    ruin.putIfAbsent(c.pos(), c.from());
                    town.put(c.pos(), c.to());
                }
            }
            town.forEach((pos, state) -> {
                if (RiftWorld.settled(level, pos.getX() >> 4, pos.getZ() >> 4) && (level.getBlockState(pos).is(ruin.get(pos).getBlock()) || soil(level.getBlockState(pos)) && soil(ruin.get(pos))) && !keeps(level, pos, level.getBlockState(pos))) {
                    level.setBlock(pos, state, QUIET);
                }
            });
        }
    }

    private static boolean near(ServerLevel level, List<TownPlan.Change> all, int i) {
        return !all.isEmpty() && RiftWorld.settled(level, all.get(i).pos().getX() >> 4, all.get(i).pos().getZ() >> 4);
    }

    private static void dismantle(ServerLevel level, TownPlan.Works works) {
        for (int i = works.scaffold().size() - 1; i >= 0; i--) {
            final TownPlan.Change c = works.scaffold().get(i);
            if (RiftWorld.here(level, c.pos()) && level.getBlockState(c.pos()).is(c.to().getBlock())) {
                level.setBlock(c.pos(), Blocks.AIR.defaultBlockState(), QUIET);
            }
        }
    }

    /** Retour en arriere, pour une aventure remise a neuf. */
    private static void undo(ServerLevel level, TownData data, TownData.Site site, String id) {
        if (site.step == 0) {
            site.step = TownPlan.works(level.getServer().getResourceManager(), id, site.shown).changes().size();
            site.shown--;
        }
        final TownPlan.Works works = TownPlan.works(level.getServer().getResourceManager(), id, site.shown + 1);
        for (int i = 0; i < CATCHING_UP * 2 && site.step > 0; i++) {
            final TownPlan.Change c = works.changes().get(site.step - 1);
            if (!RiftWorld.settled(level, c.pos().getX() >> 4, c.pos().getZ() >> 4)) {
                return;
            }
            final BlockState now = level.getBlockState(c.pos());
            // la terre de la ville a pu verdir ou se tasser entre-temps
            if ((now.is(c.to().getBlock()) || soil(now) && soil(c.to()) || now.is(TownContent.STOCK.get())) && !keeps(level, c.pos(), now) || now.is(TownContent.DESK.get())) {
                level.setBlock(c.pos(), c.from(), QUIET);
            }
            site.step--;
        }
        data.setDirty();
        if (site.step == 0) {
            dismantle(level, works);
            site.scaffold = false;
        }
    }

    /** Ce bloc laisse-t-il la place ? Le decor de la ville, une plante, une case vide : oui. */
    private static boolean yields(BlockState now, BlockState from, TownPlan.Works works) {
        return now.isAir() || now.is(from.getBlock()) || now.canBeReplaced() || now.is(TownContent.STOCK.get()) || now.getBlock() instanceof CropBlock || soil(now) && soil(from)
                || works.scaffold().stream().anyMatch(s -> s.to().is(now.getBlock()));
    }

    /** Un coffre de la ruine garde ce qu'il contient ; vide, il laisse la place. */
    private static boolean keeps(ServerLevel level, BlockPos pos, BlockState now) {
        if (!now.hasBlockEntity() || now.getBlock() instanceof BedBlock || now.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock || now.getBlock() instanceof net.minecraft.world.level.block.AbstractBannerBlock) {
            return false;
        }
        return !(level.getBlockEntity(pos) instanceof net.minecraft.world.Container box) || box instanceof RandomizableContainerBlockEntity chest && chest.getLootTable() != null || !box.isEmpty();
    }

    private static boolean soil(BlockState state) {
        return state.is(TerrainContent.RIFT_DIRT) || state.is(TerrainContent.RIFT_GRASS_BLOCK) || state.is(FloraContent.RIFT_FARMLAND);
    }

    /** Pas de mur a travers un joueur : il se pousse d'abord. */
    private static boolean blocked(ServerLevel level, TownPlan.Change c) {
        final AABB box = new AABB(c.pos());
        return !c.to().isAir() && !c.to().getCollisionShape(level, c.pos()).isEmpty() && level.players().stream().anyMatch(p -> !p.isSpectator() && p.getBoundingBox().intersects(box));
    }

    /** Ce que la ville a maintenant dans ce quartier, par-dessus la ruine des tuiles : les invasions ne changent et ne rendent que cela. */
    static void overlay(ServerLevel level, TownData data, Quarter quarter, Map<BlockPos, BlockState> tiles) {
        final TownData.Site site = data.sites.get(quarter.id());
        for (int n = 1; site != null && !site.old && n <= site.shown + 1 && n <= TownPlan.top(quarter.id()); n++) {
            final List<TownPlan.Change> all = TownPlan.works(level.getServer().getResourceManager(), quarter.id(), n).changes();
            for (TownPlan.Change c : all.subList(0, n <= site.shown ? all.size() : Math.min(site.step, all.size()))) {
                if (!quarter.contains(c.pos())) {
                    continue;
                }
                if (c.to().isAir()) {
                    tiles.remove(c.pos());
                } else {
                    tiles.put(c.pos(), c.to());
                }
            }
        }
    }
}

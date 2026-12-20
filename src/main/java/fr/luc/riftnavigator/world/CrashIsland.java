package fr.luc.riftnavigator.world;

import fr.luc.riftnavigator.RiftNavigator;
import fr.luc.riftnavigator.content.TerrainContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Ile de crash de la Dechirure (jalon 6a) : structure faite a la main, decoupee en tuiles de {@link #TILE} x
 * {@link #TILE} colonnes ({@code structure/crash_island/tile_<i>_<j>.nbt}, i le long de x, j le long de z, toute la
 * hauteur dans chaque tuile). Base generee par {@code tools/make_island.js}, retouchee en jeu par Luc.
 * <p>
 * L'air n'est pas enregistre : l'ile se pose dans le vide. Les reperes sont des blocs de structure en mode DATA dont
 * le champ metadata vaut {@code riftnavigator:landing_center}, {@code riftnavigator:village_spawn} ou
 * {@code riftnavigator:condenser} ; {@link #place} les retire et rend leurs positions, sauf en mode retouche.
 * <p>
 * Export : {@link StructureTemplateManager#save} ecrit dans {@code <monde>/generated/riftnavigator/structures/}, et ces
 * fichiers passent avant ceux du mod dans ce monde. Pour les garder, les copier dans
 * {@code src/main/resources/data/riftnavigator/structure/crash_island/}.
 */
public final class CrashIsland {

    public static final int TILE = 64;
    private static final String PREFIX = "crash_island/tile_";
    public static final String LANDING_CENTER = RiftNavigator.MOD_ID + ":landing_center";

    private CrashIsland() {
    }

    public record Marker(String id, BlockPos pos) {
    }

    public record Placed(int tiles, Vec3i size, List<Marker> markers) {
    }

    private static ResourceLocation tileId(int i, int j) {
        return ResourceLocation.fromNamespaceAndPath(RiftNavigator.MOD_ID, PREFIX + i + "_" + j);
    }

    private static Optional<StructureTemplate> tile(StructureTemplateManager manager, int i, int j) {
        return manager.get(tileId(i, j));
    }

    /** Taille de l'ile d'apres les tuiles presentes (0 si aucune). */
    public static Vec3i size(ServerLevel level) {
        final StructureTemplateManager manager = level.getStructureManager();
        int sx = 0, sy = 0, sz = 0;
        for (int i = 0; ; i++) {
            final Optional<StructureTemplate> t = tile(manager, i, 0);
            if (t.isEmpty()) {
                break;
            }
            sx += t.get().getSize().getX();
            sy = Math.max(sy, t.get().getSize().getY());
        }
        for (int j = 0; ; j++) {
            final Optional<StructureTemplate> t = tile(manager, 0, j);
            if (t.isEmpty()) {
                break;
            }
            sz += t.get().getSize().getZ();
        }
        return new Vec3i(sx, sy, sz);
    }

    /**
     * Pose l'ile avec son coin nord-ouest du bas en {@code origin}. Les blocs deja la et absents de l'ile ne sont pas
     * touches. L'eau recoit un tick pour couler (cascade). Sans {@code keepMarkers}, les blocs de structure des
     * reperes sont retires (herbe pour le centre de l'aire, air pour les autres) ; leurs positions sont rendues.
     */
    public static Placed place(ServerLevel level, BlockPos origin, boolean keepMarkers) {
        final StructureTemplateManager manager = level.getStructureManager();
        final StructurePlaceSettings settings = new StructurePlaceSettings().setIgnoreEntities(false);
        final List<Marker> markers = new ArrayList<>();
        int count = 0;
        int sx = 0, sy = 0, sz = 0;
        for (int i = 0; tile(manager, i, 0).isPresent(); i++) {
            for (int j = 0; ; j++) {
                final Optional<StructureTemplate> t = tile(manager, i, j);
                if (t.isEmpty()) {
                    break;
                }
                final BlockPos at = origin.offset(i * TILE, 0, j * TILE);
                t.get().placeInWorld(level, at, at, settings, level.getRandom(), Block.UPDATE_CLIENTS);
                for (StructureTemplate.StructureBlockInfo info : t.get().filterBlocks(at, settings, Blocks.WATER)) {
                    level.scheduleTick(info.pos(), Fluids.WATER, 1);
                }
                for (StructureTemplate.StructureBlockInfo info
                        : t.get().filterBlocks(at, settings, TerrainContent.RIFT_WATER_BLOCK.get())) {
                    level.scheduleTick(info.pos(), TerrainContent.RIFT_WATER.get(), 1);
                }
                for (StructureTemplate.StructureBlockInfo info : t.get().filterBlocks(at, settings, Blocks.STRUCTURE_BLOCK)) {
                    if (info.nbt() != null && info.nbt().getString("metadata").startsWith(RiftNavigator.MOD_ID + ":")) {
                        final String id = info.nbt().getString("metadata");
                        markers.add(new Marker(id, info.pos()));
                        if (!keepMarkers) {
                            level.setBlock(info.pos(), (id.equals(LANDING_CENTER) ? TerrainContent.RIFT_GRASS_BLOCK.get() : Blocks.AIR)
                                    .defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                }
                final Vec3i ts = t.get().getSize();
                if (j == 0) {
                    sx += ts.getX();
                }
                if (i == 0) {
                    sz += ts.getZ();
                }
                sy = Math.max(sy, ts.getY());
                // ~20 millions de blocs en tout : ne pas garder les tuiles posees dans le cache du serveur
                manager.remove(tileId(i, j));
                count++;
            }
        }
        return new Placed(count, new Vec3i(sx, sy, sz), markers);
    }

    /**
     * Enregistre la zone {@code origin} .. {@code origin + size} en tuiles, sans l'air ni les entites. Renvoie le
     * nombre de tuiles ecrites.
     */
    public static int export(ServerLevel level, BlockPos origin, Vec3i size) {
        final StructureTemplateManager manager = level.getStructureManager();
        int count = 0;
        for (int i = 0; i * TILE < size.getX(); i++) {
            for (int j = 0; j * TILE < size.getZ(); j++) {
                final Vec3i tileSize = new Vec3i(Math.min(TILE, size.getX() - i * TILE), size.getY(),
                        Math.min(TILE, size.getZ() - j * TILE));
                final ResourceLocation id = tileId(i, j);
                final StructureTemplate template = manager.getOrCreate(id);
                template.fillFromWorld(level, origin.offset(i * TILE, 0, j * TILE), tileSize, false, Blocks.AIR);
                template.setAuthor(RiftNavigator.MOD_ID);
                if (manager.save(id)) {
                    count++;
                }
            }
        }
        return count;
    }
}

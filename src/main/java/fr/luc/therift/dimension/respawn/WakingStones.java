package fr.luc.therift.dimension.respawn;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.ParticleContent;
import fr.luc.therift.dimension.content.SoundContent;
import fr.luc.therift.dimension.content.WakingStoneContent;
import fr.luc.therift.dimension.dungeon.DungeonRules;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.world.RiftWorld;
import fr.luc.therift.dimension.world.RiftWorldData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Pierres de reapparition (demandes de Luc, 28 decembre 2026) : un clic fait de la pierre le point de reapparition du joueur. Dans The Rift,
 * elles seules le fixent ; un lit n'y sert plus qu'a passer la phase sombre. Pierre detruite : le village ({@code rift/RiftDeath}).
 * <p>
 * Le jeu en pose dans le refuge du village, a l'entree des donjons et devant la porte des boss. Elles ne sont ni dans les tuiles de l'ile ni
 * dans les plans : elles sont posees quand un joueur approche, donc aussi dans les mondes deja explores, et reviennent apres un
 * {@code rebuild}. Nouveau donjon : l'ajouter a {@link DungeonRules#wakingPlaces}.
 */
public final class WakingStones {
    /** Milieu du renfoncement au sud du refuge, depuis le coin de l'ile. */
    private static final BlockPos REFUGE = new BlockPos(703, 107, 380);
    private static final int PERIOD = 20, NEAR = 40, SEARCH = 8, SEARCH_UP = 5;
    /** Derniere pierre envoyee a chaque joueur. */
    private static final Map<UUID, Optional<GlobalPos>> SENT = new HashMap<>();

    /** Blocs des petits lieux batis autour des pierres, incassables ; reconnus au premier passage d'un joueur. */
    private static final Map<BlockPos, Block> SHRINES = new HashMap<>();

    /**
     * Endroit ou le jeu pose une pierre : dans son petit lieu a elle, ou, s'il ne peut pas etre bati (un coffre de joueur dans le passage), au
     * plus pres de {@code center}, parmi les cases permises.
     */
    public record Place(String id, BlockPos center, Predicate<BlockPos> allowed, WakingShrine shrine) {
    }

    private WakingStones() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(WakingStones::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(WakingStones::onSetSpawn);
        WakingTrip.register();
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> SENT.remove(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            SHRINES.clear();
            WakingDetail.stop();
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> SENT.remove(event.getEntity().getUUID()));
    }

    /** Bloc d'un petit lieu bati autour d'une pierre. */
    public static boolean isShrine(ServerLevel level, BlockPos pos) {
        final Block block = SHRINES.get(pos);
        return block != null && RiftWorld.isRift(level) && level.getBlockState(pos).is(block);
    }

    static void wake(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        final Vec3 center = Vec3.atCenterOf(pos);
        if (WakingAtlas.aboard(level, pos)) {
            NoticePayload.show(player, "waking_stone_aboard");
            return;
        }
        // sinon une pierre apportee dans une arene ramenerait en plein combat
        if (!state.getValue(WakingStoneBlock.NATURAL) && DungeonRules.isInside(level, pos)) {
            NoticePayload.show(player, "waking_stone_dungeon");
            return;
        }
        meet(level, pos, state, player);
        if (pos.equals(player.getRespawnPosition()) && player.getRespawnDimension() == level.dimension()) {
            NoticePayload.show(player, "waking_stone_already");
            return;
        }
        player.setRespawnPosition(level.dimension(), pos.immutable(), player.getYRot(), false, false);
        if (!pos.equals(player.getRespawnPosition())) {
            return; // refuse par un autre mod
        }
        level.playSound(null, pos, SoundContent.WAKING_STONE.get(), SoundSource.BLOCKS, 0.9f, 1);
        level.sendParticles(player, state.is(WakingStoneContent.WAYFARER) ? ParticleContent.CRYSTAL_SHARD.get() : ParticleContent.TEMPLE_EMBER.get(), false, center.x, center.y + 0.6, center.z, 14, 0.3, 0.2, 0.3, 0.08);
        NoticePayload.show(player, "waking_stone_set");
        fr.luc.therift.dimension.progress.Milestones.award(player, "life/waking");
        sync(player);
    }

    /** Touchee : elle est desormais sur la carte de ce joueur. */
    private static void meet(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        if (state.getValue(WakingStoneBlock.NATURAL)) {
            placed(level).forEach((id, at) -> {
                if (at.equals(pos)) {
                    WakingAtlas.learn(player, id);
                }
            });
        } else {
            WakingAtlas.made(level, pos, player, "");
            WakingAtlas.learn(player, WakingAtlas.key(pos));
        }
    }

    /** Pierres posees par le jeu : nom du lieu, place. */
    public static Map<String, BlockPos> placed(ServerLevel level) {
        return RiftWorld.isRift(level) ? Placed.get(level).stones : Map.of();
    }

    /** Dans The Rift, un lit ne change plus le point de reapparition. */
    private static void onSetSpawn(PlayerSetSpawnEvent event) {
        if (event.getSpawnLevel() == RiftWorld.LEVEL && event.getNewSpawn() != null && RiftWorld.isRift(event.getEntity().level())
                && event.getEntity().level().getBlockState(event.getNewSpawn()).getBlock() instanceof BedBlock) {
            event.setCanceled(true);
        }
    }

    private static void sync(ServerPlayer player) {
        final Optional<GlobalPos> now = Optional.ofNullable(player.getRespawnPosition()).map(pos -> GlobalPos.of(player.getRespawnDimension(), pos));
        if (!now.equals(SENT.put(player.getUUID(), now))) {
            PacketDistributor.sendToPlayer(player, new WakingStonePayload(now));
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        WakingDetail.tick(player);
        if (player.tickCount % PERIOD != 1) {
            return;
        }
        follow(player);
        sync(player);
        WakingAtlas.look(player);
        WakingChart.survey(player);
        WakingAtlas.follow(player);
        if (!RiftWorld.isRift(player.level())) {
            return;
        }
        final ServerLevel level = player.serverLevel();
        final List<Place> places = new ArrayList<>(DungeonRules.wakingPlaces(level, player.blockPosition()));
        RiftWorldData.get(level).marker(TheRift.MOD_ID + ":village_spawn").ifPresent(center ->
                // le milieu du refuge reste libre : on y reapparait sans pierre
                places.add(new Place("village", center, pos -> Math.abs(pos.getY() - center.getY()) <= 1 && pos.distSqr(center) >= 5,
                        WakingShrine.refuge(RiftWorld.ISLAND_ORIGIN.offset(REFUGE)))));
        for (Place place : places) {
            if (place.shrine().stone().closerToCenterThan(player.position(), NEAR) && loaded(level, place.center()) && loaded(level, place.shrine().stone())) {
                keep(level, place);
            }
        }
    }

    private static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.hasChunksAt(pos.offset(-SEARCH - 1, 0, -SEARCH - 1), pos.offset(SEARCH + 1, 0, SEARCH + 1));
    }

    private static void keep(ServerLevel level, Place place) {
        final Placed placed = Placed.get(level);
        final BlockPos known = placed.stones.get(place.id());
        if (build(level, place.shrine())) {
            final BlockPos at = place.shrine().stone();
            if (level.getBlockState(at).is(WakingStoneContent.STONE) && !level.getChunkAt(at).getBlockEntities().containsKey(at)) {
                // un rebuild a refait la case sous la pierre : sans son entite, le joueur n'en verrait que le socle ; reposee a la seconde suivante
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                return;
            }
            if (!at.equals(known) || !level.getBlockState(at).is(WakingStoneContent.STONE)) {
                if (known != null && !at.equals(known)) {
                    // posee par une version d'avant, sans rien autour : ceux qui y reapparaissaient suivent
                    if (isNatural(level.getBlockState(known))) {
                        level.removeBlock(known, false);
                    }
                    placed.moved.put(known, at);
                }
                put(level, placed, place.id(), at);
            }
            return;
        }
        if (known != null && !level.getBlockState(known).isAir()) {
            return; // en place, ou case prise par un joueur
        }
        final BlockPos at = known != null && place.allowed().test(known) && around(level, known, false) >= 0 ? known : find(level, place);
        if (at != null) {
            put(level, placed, place.id(), at);
        }
    }

    private static void put(ServerLevel level, Placed placed, String id, BlockPos at) {
        level.setBlock(at, WakingStoneContent.STONE.get().defaultBlockState().setValue(WakingStoneBlock.NATURAL, true), Block.UPDATE_ALL);
        placed.stones.put(id, at);
        placed.setDirty();
        TheRift.LOGGER.info("Pierre de reapparition posee ({}) en {}", id, at.toShortString());
    }

    private static boolean isNatural(BlockState state) {
        return state.is(WakingStoneContent.STONE) && state.getValue(WakingStoneBlock.NATURAL);
    }

    /**
     * Batit ou repare le petit lieu ; faux si la place de la pierre est prise. Un coffre ou une machine n'est jamais remplace, et au refuge rien
     * de ce qu'un joueur a pose.
     */
    private static boolean build(ServerLevel level, WakingShrine shrine) {
        final BlockState there = level.getBlockState(shrine.stone());
        if (!there.is(WakingStoneContent.STONE) && (there.hasBlockEntity() || shrine.gentle() && !there.canBeReplaced())) {
            return false;
        }
        shrine.blocks().forEach((pos, state) -> {
            final BlockState now = level.getBlockState(pos);
            if (!now.is(state.getBlock())) {
                if (now.hasBlockEntity() && !isNatural(now) || shrine.gentle() && !now.canBeReplaced()) {
                    return;
                }
                level.setBlock(pos, state, Block.UPDATE_ALL);
            }
            if (!state.isAir()) {
                SHRINES.put(pos, state.getBlock());
            }
        });
        return true;
    }

    /** Le point de reapparition d'un joueur suit une pierre que le jeu a deplacee. */
    private static void follow(ServerPlayer player) {
        if (player.getRespawnPosition() == null || player.getRespawnDimension() != RiftWorld.LEVEL) {
            return;
        }
        final ServerLevel rift = player.server.getLevel(RiftWorld.LEVEL);
        final BlockPos to = rift == null ? null : Placed.get(rift).moved.get(player.getRespawnPosition());
        if (to != null) {
            player.setRespawnPosition(RiftWorld.LEVEL, to, player.getRespawnAngle(), false, false);
        }
    }

    /**
     * D'abord un sol plat ou l'on passe tout autour, sinon le mieux degage. A defaut de sol plat (l'arene de l'Ermite n'a que des marches devant
     * sa porte), une marche contre un mur, pour laisser le passage.
     */
    @Nullable
    private static BlockPos find(ServerLevel level, Place place) {
        BlockPos best = null;
        int score = 0;
        for (BlockPos pos : BlockPos.betweenClosed(place.center().offset(-SEARCH, -SEARCH_UP, -SEARCH), place.center().offset(SEARCH, SEARCH_UP, SEARCH))) {
            if (!place.allowed().test(pos)) {
                continue;
            }
            final int flat = around(level, pos, false), steps = flat < 5 ? around(level, pos, true) : 0;
            final int found = flat >= 5 ? 10 + flat : steps >= 5 ? 10 - steps : 0;
            if (found > score || found > 0 && found == score && pos.distSqr(place.center()) < best.distSqr(place.center())) {
                best = pos.immutable();
                score = found;
            }
        }
        return best;
    }

    /** Combien des huit colonnes voisines ou se tenir, a la meme hauteur ou a une marche pres ; -1 si la pierre ne tient pas la. */
    private static int around(ServerLevel level, BlockPos pos, boolean steps) {
        if (!stands(level, pos) || !level.isEmptyBlock(pos.above(2))) {
            return -1;
        }
        int free = 0;
        for (BlockPos side : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            if (!side.equals(pos) && (stands(level, side) || steps && (stands(level, side.above()) || stands(level, side.below())))) {
                free++;
            }
        }
        return free;
    }

    private static boolean stands(ServerLevel level, BlockPos pos) {
        return level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    /** Pierres posees par le jeu. */
    private static final class Placed extends SavedData {
        private static final String MOVED = "moved";
        private final Map<String, BlockPos> stones = new HashMap<>();
        /** Anciennes places, vers les nouvelles. */
        private final Map<BlockPos, BlockPos> moved = new HashMap<>();

        static Placed get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Placed::new, (tag, registries) -> {
                final Placed data = new Placed();
                for (String id : tag.getAllKeys()) {
                    NbtUtils.readBlockPos(tag, id).ifPresent(pos -> data.stones.put(id, pos));
                }
                for (Tag entry : tag.getList(MOVED, Tag.TAG_COMPOUND)) {
                    NbtUtils.readBlockPos((CompoundTag) entry, "from").ifPresent(from -> NbtUtils.readBlockPos((CompoundTag) entry, "to").ifPresent(to -> data.moved.put(from, to)));
                }
                return data;
            }, null), "therift_waking_stones");
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            stones.forEach((id, pos) -> tag.put(id, NbtUtils.writeBlockPos(pos)));
            final ListTag list = new ListTag();
            moved.forEach((from, to) -> {
                final CompoundTag entry = new CompoundTag();
                entry.put("from", NbtUtils.writeBlockPos(from));
                entry.put("to", NbtUtils.writeBlockPos(to));
                list.add(entry);
            });
            tag.put(MOVED, list);
            return tag;
        }
    }
}

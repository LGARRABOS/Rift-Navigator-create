package fr.luc.therift.dimension.village;

import fr.luc.therift.TheRift;
import fr.luc.therift.dimension.content.QuarterContent;
import fr.luc.therift.dimension.content.RiftPulse;
import fr.luc.therift.dimension.invasion.District;
import fr.luc.therift.dimension.invasion.Invasion;
import fr.luc.therift.dimension.network.NoticePayload;
import fr.luc.therift.dimension.world.RiftWeather;
import fr.luc.therift.dimension.town.Town;
import fr.luc.therift.dimension.town.TownView;
import fr.luc.therift.dimension.world.RiftWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Interet de chaque quartier du village (demande de Luc, 29 decembre 2026), coupe tant qu'il est pris. Les blocs ne sont pas dans les tuiles de
 * l'ile : le jeu les pose dans les cases {@code useful} quand un joueur approche. Un cycle = une phase calme et une phase sombre, 13 minutes.
 */
public final class QuarterServices {
    public static final String SALVAGE = "salvage", LOOKOUT = "lookout", REPAIR = "repair", TRADE = "trade", GROWTH = "growth", FORECAST = "forecast",
            HEALING = "healing", ORE = "ore", MEAL = "meal", TIMBER = "timber", STORE = "store";

    private static final double NEAR = 80;
    /** Temps pour remettre a neuf un objet entierement use, en secondes. */
    private static final int REPAIR_SECONDS = 720;
    private static final double BASIN = 5.5;
    /** Marmite : ce qu'elle contient, ce que coute un repas, sortes d'aliments pour un repas complet, duree de l'effet. */
    private static final int POT = 18, SERVING = 3, VARIED = 3, MEAL_TICKS = 12_000;
    private static final int RUIN_SEEN = 40;
    private static final ResourceKey<LootTable> CRATES = ResourceKey.create(Registries.LOOT_TABLE, TheRift.id("chests/village_crates"));
    private static final ResourceKey<LootTable> TIMBERS = ResourceKey.create(Registries.LOOT_TABLE, TheRift.id("chests/village_timber"));
    private static final TagKey<Structure> RUINS = TagKey.create(Registries.STRUCTURE, TheRift.id("ruins"));
    private static final String[] VEINS = {"rift_iron_ore", "rift_iron_ore", "rift_iron_ore", "rift_iron_ore", "rift_copper_ore", "rift_copper_ore", "rift_zinc_ore",
            "rift_zinc_ore", "rift_gold_ore", "rift_redstone_ore", "rift_lapis_ore", "ember_crystal_ore", "ember_crystal_ore", "rich_rift_ore"};
    private static final String[] WINDS = {"s", "sw", "w", "nw", "n", "ne", "e", "se"};

    /** Recherche d'une ruine en cours, et ceux qui l'attendent, l'oeil a la lunette. */
    @Nullable
    private static CompletableFuture<Long> searching;
    private static final Set<UUID> WAITING = new HashSet<>();

    private QuarterServices() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && RiftWorld.isRift(level) && !Quarter.all().isEmpty()) {
                tick(level, level.getGameTime());
            }
        });
        NeoForge.EVENT_BUS.addListener((CropGrowEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                grown(level, event.getPos());
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            searching = null;
            WAITING.clear();
            Bartering.forget();
        });
    }

    static long cycle(ServerLevel level) {
        return Math.floorDiv(RiftPulse.time(level), RiftPulse.PERIOD);
    }

    /** La ville est-elle batie dans ce monde ? Une ile d'avant n'a que de l'herbe a cette place. */
    public static boolean built(ServerLevel level) {
        final Quarter.Proof proof = Quarter.proof();
        if (proof == null) {
            return true;
        }
        final ServiceData data = ServiceData.get(level);
        if (!data.built && RiftWorld.here(level, proof.pos()) && level.getBlockState(proof.pos()).is(proof.block())) {
            data.built = true;
            data.setDirty();
        }
        return data.built;
    }

    /** Un quartier rend ce service en ce moment. */
    public static boolean works(ServerLevel level, String service) {
        return Quarter.all().stream().anyMatch(q -> q.service().equals(service) && Invasion.isFree(level, q.id()) && !Town.isShut(level, q.id()));
    }

    // ------------------------------------------------------------------ a chaque seconde

    private static void tick(ServerLevel level, long now) {
        if (searching != null && searching.isDone()) {
            sighted(level);
        }
        if (now % 20 != 7) {
            return;
        }
        final ServiceData data = ServiceData.get(level);
        repair(level, data);
        removeFormerPosts(level);
        if (now % 40 == 7) {
            explore(level, data);
        }
        if (level.players().isEmpty() || !built(level)) {
            return;
        }
        for (Quarter quarter : Quarter.all()) {
            if (level.players().stream().noneMatch(p -> quarter.area().inflate(NEAR).contains(p.position()))) {
                continue;
            }
            posts(level, quarter);
            final boolean free = Invasion.isFree(level, quarter.id());
            if (quarter.service().equals(ORE)) {
                if (free) {
                    veins(level, data, quarter);
                }
                continue;
            }
            final Block block = QuarterContent.block(quarter.service());
            if (block == null) {
                continue;
            }
            if (Town.isShut(level, quarter.id())) {
                // en ruine, personne n'y travaille encore
                quarter.useful().stream().filter(p -> RiftWorld.here(level, p) && level.getBlockState(p).is(block)).forEach(p -> level.removeBlock(p, false));
                continue;
            }
            for (BlockPos pos : quarter.useful()) {
                if (keep(level, quarter, pos, block, free ? stage(level, data, quarter.service()) : 0) && free) {
                    alive(level, quarter.service(), pos, now);
                }
            }
        }
    }

    /** Minutes avant que ce service revienne ; 0 s'il attend quelqu'un, -1 s'il est vide sans qu'il y ait rien a attendre. */
    public static int wait(ServerLevel level, Quarter quarter) {
        final ServiceData data = ServiceData.get(level);
        return switch (quarter.service()) {
            case SALVAGE -> data.crates < cycle(level) ? 0 : minutes(RiftPulse.PERIOD - Math.floorMod(RiftPulse.time(level), RiftPulse.PERIOD));
            case TIMBER -> data.timber < cycle(level) ? 0 : minutes(RiftPulse.PERIOD - Math.floorMod(RiftPulse.time(level), RiftPulse.PERIOD));
            case MEAL -> data.pot.size() >= SERVING ? 0 : -1;
            default -> 0;
        };
    }

    /** Un trace a change : ses anciennes bornes partent. */
    private static void removeFormerPosts(ServerLevel level) {
        removePosts(level, Quarter.formerGates());
    }

    private static void removePosts(ServerLevel level, java.util.Collection<BlockPos> gates) {
        final Block block = QuarterContent.POST.get();
        for (BlockPos pos : gates) {
            if (!RiftWorld.settled(level, pos.getX() >> 4, pos.getZ() >> 4)) {
                continue;
            }
            for (BlockPos at : List.of(pos.above(), pos)) {
                if (level.getBlockState(at).is(block)) {
                    level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    /** Bornes aux entrees d'un quartier releve, jamais a la place de ce qu'un joueur a mis la. */
    private static void posts(ServerLevel level, Quarter quarter) {
        if (District.isSilent(level, quarter)) {
            removePosts(level, quarter.gates());
            return;
        }
        final int mark = District.mark(level, quarter);
        final Block block = QuarterContent.POST.get();
        for (BlockPos pos : quarter.gates()) {
            if (!RiftWorld.settled(level, pos.getX() >> 4, pos.getZ() >> 4)) {
                continue;
            }
            final BlockState low = level.getBlockState(pos), high = level.getBlockState(pos.above());
            if (low.is(block) && high.is(block)) {
                if (high.getValue(QuarterPostBlock.MARK) != mark) {
                    level.setBlock(pos.above(), high.setValue(QuarterPostBlock.MARK, mark), Block.UPDATE_ALL);
                }
                continue;
            }
            if (!low.is(block) && !free(low) || !high.is(block) && !free(high) || !free(level.getBlockState(pos.above(2)))) {
                continue;
            }
            final BlockPos to = quarter.heart().subtract(pos);
            final BlockState post = block.defaultBlockState().setValue(QuarterPostBlock.AXIS, Math.abs(to.getX()) > Math.abs(to.getZ()) ? Direction.Axis.X : Direction.Axis.Z);
            level.setBlock(pos, post.setValue(QuarterPostBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.setBlock(pos.above(), post.setValue(QuarterPostBlock.HALF, DoubleBlockHalf.UPPER).setValue(QuarterPostBlock.MARK, mark), Block.UPDATE_ALL);
        }
    }

    private static boolean free(BlockState state) {
        return state.canBeReplaced() && state.getFluidState().isEmpty();
    }

    private static int stage(ServerLevel level, ServiceData data, String service) {
        return switch (service) {
            case SALVAGE -> data.crates < cycle(level) ? 1 : 0;
            case TIMBER -> data.timber < cycle(level) ? 3 : 1 + (int) (2L * Math.floorMod(RiftPulse.time(level), RiftPulse.PERIOD) / RiftPulse.PERIOD);
            case MEAL -> Mth.positiveCeilDiv(data.pot.size() * 3, POT);
            default -> 1;
        };
    }

    /** Pose le bloc s'il manque, sans rien remplacer de ce qu'un joueur a mis la ; faux s'il n'y est pas. */
    private static boolean keep(ServerLevel level, Quarter quarter, BlockPos pos, Block block, int stage) {
        if (!RiftWorld.settled(level, pos.getX() >> 4, pos.getZ() >> 4)) {
            return false;
        }
        final BlockState now = level.getBlockState(pos);
        if (now.is(block)) {
            if (now.getValue(ServiceBlock.STAGE) != stage) {
                level.setBlock(pos, now.setValue(ServiceBlock.STAGE, stage), Block.UPDATE_ALL);
            }
            return true;
        }
        if (!now.canBeReplaced() || !now.getFluidState().isEmpty() && !quarter.service().equals(HEALING)) {
            return false;
        }
        level.setBlock(pos, block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, front(level, quarter, pos)).setValue(ServiceBlock.STAGE, stage), Block.UPDATE_ALL);
        TheRift.LOGGER.info("Service {} pose en {}", quarter.service(), pos.toShortString());
        return true;
    }

    /** Face avant : vers le coeur du quartier, sinon le cote degage le plus proche de cette direction. */
    private static Direction front(ServerLevel level, Quarter quarter, BlockPos pos) {
        final Vec3 to = Vec3.atLowerCornerOf(quarter.heart().subtract(pos));
        Direction best = Direction.NORTH;
        double score = -1e9;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            final BlockPos next = pos.relative(side);
            final double s = to.x * side.getStepX() + to.z * side.getStepZ() - (level.getBlockState(next).getCollisionShape(level, next).isEmpty() ? 0 : 10_000);
            if (s > score) {
                score = s;
                best = side;
            }
        }
        return best;
    }

    private static void alive(ServerLevel level, String service, BlockPos pos, long now) {
        if (service.equals(HEALING)) {
            heal(level, pos);
        } else if (service.equals(REPAIR) && now % 60 == 7) {
            // chacun ne voit que son propre objet au travail
            ServiceData.get(level).repairs.forEach((id, repair) -> {
                if (repair.stack.isDamaged() && level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer owner && owner.level() == level) {
                    level.sendParticles(owner, ParticleTypes.CRIT, false, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 5, 0.2, 0.05, 0.2, 0.1);
                }
            });
        } else if (service.equals(MEAL) && !ServiceData.get(level).pot.isEmpty()) {
            particles(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, pos, 1.1, 1, 0.1);
        }
    }

    // ------------------------------------------------------------------ un clic

    static void use(ServerPlayer player, BlockPos pos, BlockState state) {
        final ServerLevel level = player.serverLevel();
        final Quarter quarter = Quarter.all().stream().filter(q -> q.useful().contains(pos) && state.is(QuarterContent.block(q.service()))).findFirst().orElse(null);
        if (quarter == null || !RiftWorld.isRift(level)) {
            return;
        }
        final ServiceData data = ServiceData.get(level);
        final boolean free = Invasion.isFree(level, quarter.id());
        if (!free && !(quarter.service().equals(REPAIR) && giveBack(player, data, pos))) {
            NoticePayload.show(player, "quarter_taken", quarter.displayName());
            sound(level, pos, SoundEvents.CHAIN_HIT, 0.6f);
        }
        if (free) {
            switch (quarter.service()) {
                case SALVAGE -> salvage(player, data, pos, state);
                case TIMBER -> timber(player, data, pos, state);
                case LOOKOUT -> sound(level, pos, SoundEvents.BELL_BLOCK, 2, 1);
                case REPAIR -> bench(player, data, pos);
                case TRADE -> Bartering.open(player, pos, Component.translatable(state.getBlock().getDescriptionId()));
                case FORECAST -> watchSky(player, data, pos);
                case MEAL -> cook(player, data, pos);
                case STORE -> TownView.openStore(player, player.getMainHandItem());
                default -> {
                }
            }
        }
    }

    // ------------------------------------------------------------------ le port

    private static void salvage(ServerPlayer player, ServiceData data, BlockPos pos, BlockState state) {
        final ServerLevel level = player.serverLevel();
        final long cycle = cycle(level);
        if (data.crates >= cycle) {
            NoticePayload.show(player, "crates_empty", minutes(RiftPulse.PERIOD - Math.floorMod(RiftPulse.time(level), RiftPulse.PERIOD)));
            return;
        }
        data.crates = cycle;
        data.setDirty();
        level.setBlock(pos, state.setValue(ServiceBlock.STAGE, 0), Block.UPDATE_ALL);
        sound(level, pos, SoundEvents.BARREL_OPEN, 0.8f);
        spill(player, pos, state, CRATES);
    }

    // ------------------------------------------------------------------ le site de coupe

    private static void timber(ServerPlayer player, ServiceData data, BlockPos pos, BlockState state) {
        final ServerLevel level = player.serverLevel();
        final long cycle = cycle(level);
        if (data.timber >= cycle) {
            NoticePayload.show(player, "timber_empty", minutes(RiftPulse.PERIOD - Math.floorMod(RiftPulse.time(level), RiftPulse.PERIOD)));
            return;
        }
        data.timber = cycle;
        data.setDirty();
        level.setBlock(pos, state.setValue(ServiceBlock.STAGE, 1), Block.UPDATE_ALL);
        sound(level, pos, SoundEvents.WOOD_BREAK, 0.7f);
        spill(player, pos, state, TIMBERS);
    }

    /** Verse le butin d'une table devant le bloc. */
    private static void spill(ServerPlayer player, BlockPos pos, BlockState state, ResourceKey<LootTable> table) {
        final ServerLevel level = player.serverLevel();
        final Vec3 out = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(state.getValue(HorizontalDirectionalBlock.FACING).getNormal()).scale(0.8));
        final LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, out)
                .withOptionalParameter(LootContextParams.THIS_ENTITY, player).create(LootContextParamSets.CHEST);
        level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(params, stack -> {
            final ItemEntity item = new ItemEntity(level, out.x, out.y, out.z, stack);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        });
    }

    // ------------------------------------------------------------------ les artisans

    private static void bench(ServerPlayer player, ServiceData data, BlockPos pos) {
        final ItemStack held = player.getMainHandItem();
        final boolean worn = held.isDamaged();
        final ServiceData.Repair waiting = data.repairs.get(player.getUUID());
        if (waiting != null) {
            final ItemStack stack = waiting.stack;
            final int left = stack.getDamageValue() * REPAIR_SECONDS / Math.max(1, stack.getMaxDamage()) * 20;
            if (left > 0 && !player.isSecondaryUseActive() && !worn) {
                // un clic dit ou il en est ; accroupi, on le reprend tel quel
                NoticePayload.show(player, "bench_working", stack.getHoverName(), minutes(left));
                return;
            }
        }
        if (worn) {
            final ItemStack put = held.copyAndClear();
            giveBack(player, data, pos);
            data.repairs.put(player.getUUID(), new ServiceData.Repair(put, 0));
            data.setDirty();
            NoticePayload.show(player, "bench_working", put.getHoverName(), minutes(put.getDamageValue() * REPAIR_SECONDS / Math.max(1, put.getMaxDamage()) * 20));
            sound(player.serverLevel(), pos, SoundEvents.SMITHING_TABLE_USE, 0.9f);
        } else if (!giveBack(player, data, pos)) {
            NoticePayload.show(player, "bench_empty");
        }
    }

    private static boolean giveBack(ServerPlayer player, ServiceData data, BlockPos pos) {
        final ServiceData.Repair repair = data.repairs.remove(player.getUUID());
        if (repair == null) {
            return false;
        }
        data.setDirty();
        if (player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, repair.stack);
        } else if (!player.getInventory().add(repair.stack)) {
            player.drop(repair.stack, false);
        }
        sound(player.serverLevel(), pos, SoundEvents.ITEM_PICKUP, 1);
        return true;
    }

    /** Le travail avance meme sans personne au village. */
    private static void repair(ServerLevel level, ServiceData data) {
        if (data.repairs.isEmpty() || !works(level, REPAIR)) {
            return;
        }
        for (ServiceData.Repair repair : data.repairs.values()) {
            if (repair.stack.isDamaged()) {
                repair.part += (double) repair.stack.getMaxDamage() / REPAIR_SECONDS;
                final int whole = (int) repair.part;
                repair.part -= whole;
                repair.stack.setDamageValue(Math.max(0, repair.stack.getDamageValue() - whole));
                data.setDirty();
            }
        }
    }

    // ------------------------------------------------------------------ les jardins

    /** Une culture vient de pousser d'un stade : dans les jardins, elle en prend un second. */
    public static void grown(ServerLevel level, BlockPos pos) {
        if (!RiftWorld.isRift(level) || Quarter.all().stream().noneMatch(q -> q.service().equals(GROWTH) && q.contains(pos) && Invasion.isFree(level, q.id()) && !Town.isShut(level, q.id()))) {
            return;
        }
        final BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state)) {
            level.setBlock(pos, crop.getStateForAge(crop.getAge(state) + 1), Block.UPDATE_CLIENTS);
            particles(level, ParticleTypes.HAPPY_VILLAGER, pos, 0.4, 4, 0.3);
        } else if (state.getBlock() instanceof fr.luc.therift.dimension.content.RiftBerryBushBlock && !fr.luc.therift.dimension.content.RiftBerryBushBlock.isRipe(state)) {
            level.setBlock(pos, state.cycle(fr.luc.therift.dimension.content.RiftBerryBushBlock.AGE), Block.UPDATE_CLIENTS);
            particles(level, ParticleTypes.HAPPY_VILLAGER, pos, 0.4, 4, 0.3);
        }
    }

    // ------------------------------------------------------------------ l'observatoire

    private static void watchSky(ServerPlayer player, ServiceData data, BlockPos pos) {
        final ServerLevel level = player.serverLevel();
        sound(level, pos, SoundEvents.SPYGLASS_USE, 0.8f);
        if (data.ruin != ServiceData.NEVER) {
            sight(player, data.ruin, pos);
            return;
        }
        NoticePayload.show(player, storm(level));
        WAITING.add(player.getUUID());
        if (searching == null) {
            searching = RuinFinder.search(level, pos, data.found);
        }
    }

    private static Component storm(ServerLevel level) {
        final int left = RiftWeather.untilStorm(level);
        return left < 0 ? Component.translatable("message.therift.sky_calm") : left == 0 ? Component.translatable("message.therift.sky_storm")
                : Component.translatable("message.therift.sky_forecast", minutes(left));
    }

    private static void sighted(ServerLevel level) {
        final CompletableFuture<Long> done = searching;
        searching = null;
        final ServiceData data = ServiceData.get(level);
        if (done.isCompletedExceptionally()) {
            TheRift.LOGGER.error("Recherche de ruine interrompue", done.exceptionNow());
        } else {
            data.ruin = data.found.contains(done.join()) ? ServiceData.NEVER : done.join();
            data.setDirty();
        }
        if (data.ruin != ServiceData.NEVER) {
            for (Quarter quarter : Quarter.all()) {
                if (quarter.service().equals(FORECAST) && !quarter.useful().isEmpty()) {
                    level.players().stream().filter(p -> WAITING.contains(p.getUUID()) && p.blockPosition().closerThan(quarter.useful().getFirst(), 12))
                            .forEach(p -> sight(p, data.ruin, quarter.useful().getFirst()));
                }
            }
        }
        WAITING.clear();
    }

    private static void sight(ServerPlayer player, long ruin, BlockPos from) {
        final ChunkPos chunk = new ChunkPos(ruin);
        final double dx = chunk.getMiddleBlockX() - from.getX(), dz = chunk.getMiddleBlockZ() - from.getZ(), far = Math.hypot(dx, dz);
        // 0 = sud, comme le regard d'un joueur
        final int wind = Math.floorMod(Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45), 8);
        NoticePayload.show(player, Component.empty().append(storm(player.serverLevel())).append("\n")
                .append(Component.translatable("message.therift.sky_ruin", Component.translatable("wind.therift." + WINDS[wind]), Math.round(far / 10) * 10)));
        for (int i = 2; i < 26; i++) {
            player.serverLevel().sendParticles(player, ParticleTypes.END_ROD, true, from.getX() + 0.5 + dx / far * i * 0.9, from.getY() + 1.4 + i * 0.12, from.getZ() + 0.5 + dz / far * i * 0.9,
                    1, 0, 0, 0, 0);
        }
    }

    /** Une ruine ou quelqu'un est passe n'est plus a montrer. */
    private static void explore(ServerLevel level, ServiceData data) {
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            final BlockPos at = player.blockPosition();
            final StructureStart start = level.structureManager().getStructureWithPieceAt(at, RUINS);
            if (start.isValid() && data.found.add(start.getChunkPos().toLong())) {
                data.setDirty();
            }
            if (data.ruin != ServiceData.NEVER && (data.found.contains(data.ruin) || RuinFinder.flat(new ChunkPos(data.ruin), at) < RUIN_SEEN)) {
                data.found.add(data.ruin);
                data.ruin = ServiceData.NEVER;
                data.setDirty();
            }
        }
    }

    // ------------------------------------------------------------------ la chapelle

    private static void heal(ServerLevel level, BlockPos pos) {
        particles(level, ParticleTypes.END_ROD, pos, 1, 1, 0.3);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(BASIN, 3, BASIN))) {
            if (!player.isAlive() || player.isSpectator() || player.position().subtract(Vec3.atBottomCenterOf(pos)).horizontalDistance() > BASIN) {
                continue;
            }
            final List<MobEffectInstance> bad = new ArrayList<>(player.getActiveEffects().stream().filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).toList());
            bad.forEach(effect -> player.removeEffect(effect.getEffect()));
            if (player.getHealth() < player.getMaxHealth()) {
                player.heal(1);
                level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.9, player.getZ(), 1, 0.2, 0.1, 0.2, 0);
            } else if (bad.isEmpty()) {
                continue;
            }
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.4f, 1.4f);
        }
    }

    // ------------------------------------------------------------------ la carriere

    /** Les filons repoussent dans leurs cases a chaque cycle. */
    private static void veins(ServerLevel level, ServiceData data, Quarter quarter) {
        final long cycle = cycle(level);
        if (data.veins.getOrDefault(quarter.id(), ServiceData.NEVER) >= cycle || !quarter.useful().stream().allMatch(p -> RiftWorld.settled(level, p.getX() >> 4, p.getZ() >> 4))) {
            return;
        }
        final RandomSource random = level.random;
        for (BlockPos pos : quarter.useful()) {
            if (level.getBlockState(pos).isAir()) {
                level.setBlock(pos, BuiltInRegistries.BLOCK.get(TheRift.id(VEINS[random.nextInt(VEINS.length)])).defaultBlockState(), Block.UPDATE_ALL);
                particles(level, ParticleTypes.END_ROD, pos, 0.5, 3, 0.5);
            }
        }
        data.veins.put(quarter.id(), cycle);
        data.setDirty();
    }

    // ------------------------------------------------------------------ l'auberge

    private static void cook(ServerPlayer player, ServiceData data, BlockPos pos) {
        final ServerLevel level = player.serverLevel();
        final ItemStack held = player.getMainHandItem();
        final ResourceLocation id = BuiltInRegistries.ITEM.getKey(held.getItem());
        if (held.has(DataComponents.FOOD) || id.equals(TheRift.id("shard_wheat"))) {
            if (data.pot.size() >= POT) {
                NoticePayload.show(player, "pot_full");
                return;
            }
            data.pot.add(id.toString());
            held.consume(1, player);
            sound(level, pos, SoundEvents.GENERIC_SPLASH, 1.5f);
        } else if (data.pot.size() < SERVING) {
            NoticePayload.show(player, "pot_empty");
            return;
        } else {
            final MobEffectInstance hearts = player.getEffect(MobEffects.HEALTH_BOOST);
            if (hearts != null && hearts.getDuration() > MEAL_TICKS * 3 / 4 && !player.getFoodData().needsFood()) {
                NoticePayload.show(player, "pot_later");
                return;
            }
            final boolean varied = new HashSet<>(data.pot).size() >= VARIED;
            for (int i = 0; i < SERVING; i++) {
                // un de chaque sorte d'abord : la marmite reste variee plus longtemps
                data.pot.remove(most(data.pot));
            }
            player.getFoodData().eat(10, 0.8f);
            player.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, MEAL_TICKS, varied ? 1 : 0, false, false, true));
            player.heal(varied ? 8 : 4);
            sound(level, pos, SoundEvents.GENERIC_EAT, 1);
        }
        data.setDirty();
        final BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ServiceBlock) {
            level.setBlock(pos, state.setValue(ServiceBlock.STAGE, stage(level, data, MEAL)), Block.UPDATE_ALL);
        }
    }

    /** L'aliment le plus nombreux. */
    private static String most(List<String> pot) {
        return pot.stream().max(java.util.Comparator.comparingInt(name -> java.util.Collections.frequency(pot, name))).orElseThrow();
    }

    // ------------------------------------------------------------------ divers

    /** Le guet sonne au debut d'une alerte. */
    public static void ring(ServerLevel level) {
        for (Quarter quarter : Quarter.all()) {
            if (quarter.service().equals(LOOKOUT) && Invasion.isFree(level, quarter.id())) {
                quarter.useful().forEach(pos -> level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 8, 0.8f));
            }
        }
    }

    /** Remise a neuf ({@code /rift invasion reset}) ; les objets a l'etabli restent a leurs proprietaires. */
    public static void reset(ServerLevel level) {
        final ServiceData data = ServiceData.get(level);
        data.crates = data.offers = data.ruin = ServiceData.NEVER;
        data.uses = new int[0];
        data.veins.clear();
        data.pot.clear();
        data.found.clear();
        data.setDirty();
        Bartering.forget();
    }

    public static String status(ServerLevel level) {
        final ServiceData data = ServiceData.get(level);
        return "Built: " + built(level) + ", cycle " + cycle(level) + ", crates " + data.crates + ", offers used " + java.util.Arrays.toString(data.uses) + ", pot " + data.pot
                + ", repairs " + data.repairs.values().stream().map(r -> r.stack.getItem() + " -" + r.stack.getDamageValue()).toList()
                + ", ruin " + (data.ruin == ServiceData.NEVER ? "none" : new ChunkPos(data.ruin)) + " (" + data.found.size() + " seen), storm in " + RiftWeather.untilStorm(level) / 20 + " s";
    }

    private static int minutes(long ticks) {
        return (int) Math.max(1, Math.ceilDiv(ticks, 1200));
    }

    private static void sound(ServerLevel level, BlockPos pos, SoundEvent sound, float pitch) {
        sound(level, pos, sound, 0.7f, pitch);
    }

    private static void sound(ServerLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
    }

    private static void particles(ServerLevel level, ParticleOptions what, BlockPos pos, double up, int count, double spread) {
        level.sendParticles(what, pos.getX() + 0.5, pos.getY() + up, pos.getZ() + 0.5, count, spread, 0.1, spread, 0.01);
    }
}

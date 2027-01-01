package team.useless.therift.dimension.dungeon;

import com.mojang.datafixers.util.Either;
import team.useless.therift.dimension.content.DungeonContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Creature spawner of the dungeons: same engine as Minecraft's spawner (creatures called as long as a player is near),
 * stopped for good when it is broken.
 */
public final class CreatureGeneratorBlockEntity extends BlockEntity {
    private final BaseSpawner spawner = new BaseSpawner() {
        @Override
        public void broadcastEvent(Level level, BlockPos pos, int event) {
            level.blockEvent(pos, DungeonContent.CREATURE_GENERATOR.get(), event, 0);
        }

        @Override
        public Either<BlockEntity, Entity> getOwner() {
            return Either.left(CreatureGeneratorBlockEntity.this);
        }
    };

    public CreatureGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(DungeonContent.CREATURE_GENERATOR_BE.get(), pos, state);
    }

    public BaseSpawner spawner() {
        return spawner;
    }

    /** Settings of a dungeon spawner: groups of 2, at most 4 creatures around, 15 to 30 s of waiting. */
    public void setCreature(ResourceLocation type, int range) {
        final CompoundTag entity = new CompoundTag();
        entity.putString("id", type.toString());
        final CompoundTag data = new CompoundTag();
        data.put("entity", entity);
        final CompoundTag tag = new CompoundTag();
        tag.put("SpawnData", data);
        tag.putShort("Delay", (short) 60);
        tag.putShort("MinSpawnDelay", (short) 300);
        tag.putShort("MaxSpawnDelay", (short) 600);
        tag.putShort("SpawnCount", (short) 2);
        tag.putShort("MaxNearbyEntities", (short) 4);
        tag.putShort("RequiredPlayerRange", (short) range);
        tag.putShort("SpawnRange", (short) 5);
        spawner.load(null, worldPosition, tag);
        setChanged();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CreatureGeneratorBlockEntity entity) {
        if (level instanceof ServerLevel server) {
            if (DungeonRules.isDefeated(server, pos) || team.useless.therift.dimension.reef.ReefFoes.rests(server, pos)) {
                return;
            }
            entity.spawner.serverTick(server, pos);
        } else {
            entity.spawner.clientTick(level, pos);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        spawner.load(level, worldPosition, tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        spawner.save(tag);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        final CompoundTag tag = saveCustomOnly(registries);
        tag.remove("SpawnPotentials");
        return tag;
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        return level != null && spawner.onEventTriggered(level, id) || super.triggerEvent(id, param);
    }
}

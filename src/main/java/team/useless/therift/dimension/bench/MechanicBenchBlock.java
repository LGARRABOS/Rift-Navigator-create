package team.useless.therift.dimension.bench;

import team.useless.therift.dimension.content.BenchContent;
import team.useless.therift.dimension.content.BlueprintItem;
import team.useless.therift.dimension.content.ItemContent;
import team.useless.therift.dimension.network.NoticePayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Mechanic's bench: a blueprint clicked on it is pinned for good, for everyone who works there. The bench keeps its blueprints when it is broken. */
public final class MechanicBenchBlock extends BenchBlock implements EntityBlock {
    public MechanicBenchBlock(Properties properties, VoxelShape north) {
        super(properties, north, Bench.MECHANIC);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Board(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        final ResourceLocation machine = stack.get(ItemContent.BLUEPRINT_MACHINE.get());
        if (machine == null || !player.mayBuild() || !(level.getBlockEntity(pos) instanceof Board board)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide) {
            if (board.pin(machine)) {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1, 0.9f);
                NoticePayload.show(player, "blueprint_pinned");
            } else {
                NoticePayload.show(player, "blueprint_known");
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        for (final ResourceLocation machine : stack.getOrDefault(BenchContent.PINNED.get(), List.<ResourceLocation>of())) {
            tooltip.add(Component.translatable("item.therift.blueprint.machine", BlueprintItem.machineName(machine)).withStyle(ChatFormatting.GRAY));
        }
    }

    /** What is pinned on a bench. */
    public static final class Board extends BlockEntity {
        private static final String KEY = "blueprints";
        private List<ResourceLocation> pinned = List.of();

        public Board(BlockPos pos, BlockState state) {
            super(BenchContent.BOARD.get(), pos, state);
        }

        public List<ResourceLocation> pinned() {
            return pinned;
        }

        boolean pin(ResourceLocation machine) {
            if (pinned.contains(machine)) {
                return false;
            }
            final List<ResourceLocation> all = new ArrayList<>(pinned);
            all.add(machine);
            pinned = List.copyOf(all);
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            return true;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putString(KEY, String.join(" ", pinned.stream().map(ResourceLocation::toString).toList()));
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            pinned = tag.getString(KEY).lines().flatMap(l -> java.util.Arrays.stream(l.split(" "))).map(ResourceLocation::tryParse)
                    .filter(id -> id != null && !id.getPath().isEmpty()).toList();
        }

        @Override
        protected void collectImplicitComponents(DataComponentMap.Builder components) {
            super.collectImplicitComponents(components);
            if (!pinned.isEmpty()) {
                components.set(BenchContent.PINNED.get(), pinned);
            }
        }

        @Override
        protected void applyImplicitComponents(DataComponentInput input) {
            super.applyImplicitComponents(input);
            pinned = input.getOrDefault(BenchContent.PINNED.get(), List.of());
        }

        @Override
        public void removeComponentsFromTag(CompoundTag tag) {
            tag.remove(KEY);
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveCustomOnly(registries);
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}

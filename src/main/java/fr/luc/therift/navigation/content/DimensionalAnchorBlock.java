package fr.luc.therift.navigation.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.ryanhcode.sable.Sable;
import fr.luc.therift.navigation.anchor.AnchorKeyData;
import fr.luc.therift.navigation.anchor.AnchorRecord;
import fr.luc.therift.navigation.anchor.AnchorRegistry;
import fr.luc.therift.navigation.anchor.AnchorRules;
import fr.luc.therift.navigation.anchor.AccessMode;
import fr.luc.therift.navigation.network.ServerViews;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Ancre dimensionnelle, tier 1 ou 2. Posee au sol, elle marque une destination pour les generateurs de faille.
 * <ul>
 *     <li>Clic droit : ecran de reglage (proprietaire) ou fiche de l'ancre (autres joueurs).</li>
 *     <li>Clic droit avec une cle vierge : grave la cle.</li>
 * </ul>
 */
public class DimensionalAnchorBlock extends BaseEntityBlock {

    public static final MapCodec<DimensionalAnchorBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("tier").forGetter(b -> b.tier),
            propertiesCodec()
    ).apply(i, DimensionalAnchorBlock::new));

    public final int tier;
    /** Forme du modele : socle, plinthe, quatre piliers aux coins, cristal central et sa pointe. */
    private final VoxelShape shape;

    public DimensionalAnchorBlock(int tier, Properties properties) {
        super(properties);
        this.tier = tier;
        final double pillarTop = tier == 2 ? 16 : 15;
        final double c0 = tier == 2 ? 4.5 : 5;
        this.shape = tier == 3
                // Balise en laiton (fil des modeles) : socle plein, puis colonne, collier, cardan et cristal.
                ? Shapes.or(box(0, 0, 0, 16, 5, 16), box(2, 5, 2, 14, 16, 14))
                : Shapes.or(
                box(0, 0, 0, 16, 4, 16),
                box(tier == 2 ? 2 : 3, 4, tier == 2 ? 2 : 3, tier == 2 ? 14 : 13, 8, tier == 2 ? 14 : 13),
                box(0, 4, 0, 3, pillarTop, 3), box(13, 4, 0, 16, pillarTop, 3),
                box(0, 4, 13, 3, pillarTop, 16), box(13, 4, 13, 16, pillarTop, 16),
                box(c0, 8, c0, 16 - c0, 14, 16 - c0),
                box(7, 14, 7, 9, 16, 9)).optimize();
    }

    @Override
    protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                  CollisionContext context) {
        return shape;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DimensionalAnchorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
            Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        if (tier != 3 || level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, RiftContent.ANCHOR_BE.get(),
                (l, p, s, be) -> be.mothershipTick());
    }

    public static boolean canEdit(Player player, AnchorRecord record) {
        return record.isOwner(player.getUUID()) || (player.isCreative() && player.hasPermissions(2));
    }

    // --- Pose et retrait ---

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        final Level level = context.getLevel();
        final BlockPos pos = context.getClickedPos();
        final Player player = context.getPlayer();
        final boolean onShip = Sable.HELPER.isInPlotGrid(level, pos);
        if (tier == 3) {
            // Ancre de vaisseau-mere : seulement sur un vaisseau, et pas de regle d'espacement (elle bouge).
            if (!onShip) {
                if (player != null && !level.isClientSide) {
                    player.displayClientMessage(Component.translatable("message.therift.anchor.mothership_ground")
                            .withStyle(ChatFormatting.RED), true);
                }
                return null;
            }
            return super.getStateForPlacement(context);
        }
        if (onShip) {
            if (player != null && !level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.therift.anchor.on_ship")
                        .withStyle(ChatFormatting.RED), true);
            }
            return null;
        }
        if (level instanceof ServerLevel serverLevel) {
            final AnchorRecord near = AnchorRegistry.get(serverLevel.getServer())
                    .nearby(serverLevel.dimension(), pos, AnchorRules.minSpacing(), null);
            if (near != null) {
                if (player != null) {
                    final int dist = (int) Math.sqrt(near.pos.distSqr(pos));
                    player.displayClientMessage(Component.translatable("message.therift.anchor.too_close",
                            near.name, dist, AnchorRules.minSpacing()).withStyle(ChatFormatting.RED), true);
                }
                return null;
            }
        }
        return super.getStateForPlacement(context);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        placed(level, pos, placer, stack);
    }

    /** Pose par un joueur : fiche avec proprietaire (aussi pour l'ancre connecteur). */
    public static void placed(Level level, BlockPos pos, @Nullable LivingEntity placer, ItemStack stack) {
        if (!(level instanceof ServerLevel serverLevel)
                || !(level.getBlockEntity(pos) instanceof AnchorHolder be)) {
            return;
        }
        final AnchorRegistry registry = AnchorRegistry.get(serverLevel.getServer());
        if (be.getAnchorId() != null) {
            // Fiche provisoire creee au chargement de l'entite de bloc : on la remplace par une fiche avec proprietaire.
            registry.remove(be.getAnchorId());
        }
        final Component customName = stack.get(DataComponents.CUSTOM_NAME);
        final AnchorRecord record = registry.create(null, be.tier(), serverLevel.dimension(), pos,
                placer instanceof Player p ? p.getUUID() : null,
                placer instanceof Player p ? p.getGameProfile().getName() : "",
                customName != null ? customName.getString() : null, serverLevel.random);
        record.blockPos = pos.immutable();
        record.mobile = be.tier() == 4 && Sable.HELPER.isInPlotGrid(level, pos);
        be.setAnchorId(record.id);
        if (placer instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("message.therift.anchor.placed",
                    record.name, record.code).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        // Vaisseau-mere : Sable retire et repose les blocs quand il assemble ou change de monde ; la fiche n'est
        // effacee que si un joueur casse le bloc (AnchorProtection.onBreak).
        if (tier != 3 && !state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof AnchorHolder be && be.getAnchorId() != null) {
            AnchorRegistry.get(serverLevel.getServer()).remove(be.getAnchorId());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Interactions ---

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        return engrave(stack, level, pos, player, hand);
    }

    /** Clic droit avec une cle vierge : grave la cle (aussi pour l'ancre connecteur). */
    public static ItemInteractionResult engrave(ItemStack stack, Level level, BlockPos pos, Player player,
                                                InteractionHand hand) {
        if (!stack.is(RiftContent.ANCHOR_KEY.get()) || AnchorKeyItem.data(stack) != null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof AnchorHolder be)) {
            return ItemInteractionResult.FAIL;
        }
        final AnchorRecord record = be.record();
        if (record == null) {
            return ItemInteractionResult.FAIL;
        }
        if (record.access == AccessMode.PRIVATE && !canEdit(player, record)) {
            player.displayClientMessage(Component.translatable("message.therift.anchor.not_owner", record.ownerName)
                    .withStyle(ChatFormatting.RED), true);
            return ItemInteractionResult.FAIL;
        }
        final ItemStack engraved = new ItemStack(RiftContent.ANCHOR_KEY.get());
        engraved.set(RiftContent.ANCHOR_KEY_DATA.get(), AnchorKeyData.of(record));
        stack.consume(1, player);
        if (stack.isEmpty()) {
            player.setItemInHand(hand, engraved);
        } else if (!player.getInventory().add(engraved)) {
            player.drop(engraved, false);
        }
        level.playSound(null, pos, RiftSounds.ANCHOR_ENGRAVE.get(), SoundSource.BLOCKS, 0.8f, 1.0f);
        player.displayClientMessage(Component.translatable("message.therift.anchor.key_engraved",
                record.name, record.code).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return interact(level, pos, player);
    }

    /** Clic droit main vide : ecran de reglage (proprietaire) ou fiche de l'ancre. */
    public static InteractionResult interact(Level level, BlockPos pos, Player player) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)
                || !(level.getBlockEntity(pos) instanceof AnchorHolder be)) {
            return InteractionResult.PASS;
        }
        final AnchorRecord record = be.record();
        if (record == null) {
            player.displayClientMessage(Component.translatable("message.therift.anchor.inactive")
                    .withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        if (canEdit(player, record) || fr.luc.therift.navigation.wreck.Shipwreck.rescueOpen(serverPlayer.server, record)) {
            ServerViews.openAnchor(serverPlayer, record, pos);
        } else {
            player.displayClientMessage(Component.translatable("message.therift.anchor.info",
                    record.name, record.code, record.tier, record.ownerName,
                    Component.translatable(record.access == AccessMode.PUBLIC
                            ? "gui.therift.anchor.access.public" : "gui.therift.anchor.access.private")),
                    false);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(tier == 3 ? "block.therift.mothership_anchor.hint"
                        : "block.therift.dimensional_anchor.hint" + (tier == 2 ? "_t2" : ""))
                .withStyle(ChatFormatting.GRAY));
    }
}

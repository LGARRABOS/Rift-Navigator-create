package team.useless.therift.dimension.command;

import com.mojang.brigadier.context.CommandContext;
import team.useless.therift.dimension.content.DecoContent;
import team.useless.therift.dimension.content.ItemContent;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Rotations;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * {@code /rift stands [clear]} (debug, asked by the team on 20 December 2026): armour stands in front of the player, each on a
 * block of polished riftstone so as not to fall, turned towards them: full rift crystal armour (sword), full petrified bark
 * armour (pickaxe), glider and grapple held in hand. {@code clear} removes them with their blocks.
 */
final class StandShowcase {
    private static final String TAG = "rift_stands";
    private static final int SPACING = 2;

    private StandShowcase() {
    }

    private record Stand(String name, ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet, ItemStack hand,
                         boolean armsUp) {
    }

    private static List<Stand> stands() {
        ItemContent.Series c = ItemContent.CRYSTAL;
        ItemContent.Series b = ItemContent.BARK;
        return List.of(
                new Stand("Rift Crystal", s(c.helmet().get()), s(c.chestplate().get()), s(c.leggings().get()),
                        s(c.boots().get()), s(c.sword().get()), false),
                new Stand("Petrified Bark", s(b.helmet().get()), s(b.chestplate().get()), s(b.leggings().get()),
                        s(b.boots().get()), s(b.pickaxe().get()), false),
                new Stand("Rift Glider", ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
                        s(ItemContent.RIFT_GLIDER.get()), true),
                new Stand("Rift Grapple", ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
                        s(ItemContent.RIFT_GRAPPLE.get()), false));
    }

    private static ItemStack s(net.minecraft.world.item.Item item) {
        return new ItemStack(item);
    }

    static int run(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        clearAll(level);
        Direction forward = source.getEntity() != null ? source.getEntity().getDirection() : Direction.NORTH;
        Direction right = forward.getClockWise();
        List<Stand> stands = stands();
        BlockPos start = BlockPos.containing(source.getPosition()).relative(forward, 3)
                .relative(right, -(stands.size() - 1) * SPACING / 2);
        float yaw = forward.getOpposite().toYRot();
        int i = 0;
        for (Stand stand : stands) {
            BlockPos base = start.relative(right, i++ * SPACING);
            level.setBlock(base, DecoContent.POLISHED_RIFTSTONE.get().defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(base.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(base.above(2), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            ArmorStand entity = new ArmorStand(level, base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5);
            entity.setYRot(yaw);
            entity.setYBodyRot(yaw);
            entity.setYHeadRot(yaw);
            entity.setShowArms(true);
            entity.setItemSlot(EquipmentSlot.HEAD, stand.head());
            entity.setItemSlot(EquipmentSlot.CHEST, stand.chest());
            entity.setItemSlot(EquipmentSlot.LEGS, stand.legs());
            entity.setItemSlot(EquipmentSlot.FEET, stand.feet());
            entity.setItemSlot(EquipmentSlot.MAINHAND, stand.hand());
            if (stand.armsUp()) {
                entity.setRightArmPose(new Rotations(-10, 0, 10));
                entity.setLeftArmPose(new Rotations(-10, 0, -10));
            }
            entity.setCustomName(Component.literal(stand.name()));
            entity.setCustomNameVisible(true);
            entity.addTag(TAG);
            level.addFreshEntity(entity);
        }
        int count = stands.size();
        source.sendSuccess(() -> Component.literal(count + " armor stands placed"), true);
        return count;
    }

    static int clear(CommandContext<CommandSourceStack> ctx) {
        int count = clearAll(ctx.getSource().getLevel());
        ctx.getSource().sendSuccess(() -> Component.literal("Armor stands removed (" + count + ")"), true);
        return count;
    }

    private static int clearAll(ServerLevel level) {
        int count = 0;
        List<Entity> all = new java.util.ArrayList<>();
        level.getAllEntities().forEach(all::add);
        for (Entity entity : all) {
            if (entity instanceof ArmorStand && entity.getTags().contains(TAG)) {
                BlockPos below = entity.blockPosition().below();
                if (level.getBlockState(below).is(DecoContent.POLISHED_RIFTSTONE.get())) {
                    level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
                entity.discard();
                count++;
            }
        }
        return count;
    }
}

package team.useless.therift.dimension.bench;

import team.useless.therift.TheRift;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

/** Chests around a bench of level 2: what is in them counts as if the player carried it. */
final class BenchStock {
    private static final TagKey<Block> STORAGE = TagKey.create(Registries.BLOCK, TheRift.id("bench_storage"));
    private static final int REACH = 2, MOST = 24;

    private BenchStock() {
    }

    /** Each half of a double chest counts for itself. A chest still full of its loot, or locked, is left alone. */
    static List<Container> around(Level level, BlockPos pos) {
        final List<Container> found = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-REACH, -REACH, -REACH), pos.offset(REACH, REACH, REACH))) {
            if (found.size() < MOST && level.isLoaded(at) && level.getBlockState(at).is(STORAGE) && level.getBlockEntity(at) instanceof BaseContainerBlockEntity chest
                    && !(chest instanceof RandomizableContainerBlockEntity loot && loot.getLootTable() != null) && !chest.collectComponents().has(DataComponents.LOCK)) {
                found.add(chest);
            }
        }
        return found;
    }

    /** All that these chests hold, one entry per kind of item, whatever its number. */
    static NonNullList<ItemStack> merged(List<Container> chests) {
        final NonNullList<ItemStack> all = NonNullList.create();
        for (Container chest : chests) {
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                final ItemStack stack = chest.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                final ItemStack known = all.stream().filter(s -> ItemStack.isSameItemSameComponents(s, stack)).findFirst().orElse(null);
                if (known == null) {
                    all.add(stack.copy());
                } else {
                    known.grow(stack.getCount());
                }
            }
        }
        return all;
    }
}

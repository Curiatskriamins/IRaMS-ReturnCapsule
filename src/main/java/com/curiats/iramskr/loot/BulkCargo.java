package com.curiats.iramskr.loot;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.progress.SummonTier;
import com.curiats.iramskr.util.ItemInserter;
import com.curiats.iramskr.util.LootLimits;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

public final class BulkCargo {
    public static void fill(Container container, SummonTier tier, RandomSource random) {
        double target = Config.FILL_TARGET.get();
        if (target <= 0.0D) {
            return;
        }
        int size = container.getContainerSize();
        int goal = (int) Math.round(size * target);
        int remaining = Math.max(0, goal - occupied(container));
        ItemInserter inserter = new ItemInserter(container);
        for (int i = 0; i < remaining; i++) {
            ItemStack stack = ModItemPool.random(random, tier);
            if (stack.isEmpty()) {
                return;
            }
            stack.setCount(Math.max(1, Math.min(1 + random.nextInt(tier.maxLootStack()),
                    stack.getMaxStackSize())));
            if (LootLimits.isMusicDisc(stack)) {
                int left = 3 - LootLimits.musicDiscCount(container);
                if (left <= 0) {
                    continue;
                }
                stack.setCount(Math.min(stack.getCount(), left));
            }
            if (!inserter.insertNoMerge(stack)) {
                return;
            }
        }
        container.setChanged();
    }

    private static int occupied(Container container) {
        int count = 0;
        for (int i = 0, size = container.getContainerSize(); i < size; i++) {
            if (!container.getItem(i).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    private BulkCargo() {
    }
}

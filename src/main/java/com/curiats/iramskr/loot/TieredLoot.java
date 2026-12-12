package com.curiats.iramskr.loot;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.progress.SummonTier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;

public final class TieredLoot {
    public static boolean allowsGunLoot(SummonTier tier) {
        return tier != SummonTier.BASIC;
    }

    public static void fillModItems(Container container, SummonTier tier, RandomSource random) {
        ModItemPool.fill(container, tier, random, Config.MOD_ITEM_ROLLS.get());
    }

    private TieredLoot() {
    }
}

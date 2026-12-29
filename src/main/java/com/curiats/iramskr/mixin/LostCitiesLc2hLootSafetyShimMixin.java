package com.curiats.iramskr.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = "mcjty.lostcities.worldgen.LostCityTerrainFeature", remap = false)
public abstract class LostCitiesLc2hLootSafetyShimMixin {
    @Unique
    private static void iramskr$lc2hLootSafetyAnchor() {
    }
}

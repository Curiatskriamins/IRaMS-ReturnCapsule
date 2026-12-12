package com.curiats.iramskr.progress;

import com.curiats.iramskr.IramskrMod;
import net.minecraft.resources.ResourceLocation;

public enum SummonTier {
    BASIC("basic", "chests/supply_capsule"),
    ADVANCED("advanced", "chests/supply_capsule_advanced"),
    ELITE("elite", "chests/supply_capsule_elite");

    private final String id;
    private final ResourceLocation lootTable;

    SummonTier(String id, String lootTable) {
        this.id = id;
        this.lootTable = IramskrMod.id(lootTable);
    }

    public String id() {
        return this.id;
    }

    public ResourceLocation lootTable() {
        return this.lootTable;
    }

    public String containerKey() {
        return "container.iramskr.capsule." + this.id;
    }

    public int maxLootStack() {
        return switch (this) {
            case BASIC -> 3;
            case ADVANCED -> 8;
            case ELITE -> 16;
        };
    }

    public static SummonTier byName(String name) {
        for (SummonTier tier : values()) {
            if (tier.id.equals(name)) {
                return tier;
            }
        }
        return BASIC;
    }
}

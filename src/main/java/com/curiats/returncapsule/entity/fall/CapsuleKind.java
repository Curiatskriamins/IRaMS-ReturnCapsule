package com.curiats.returncapsule.entity.fall;

import com.curiats.returncapsule.progress.SummonTier;

public enum CapsuleKind {
    SUPPLY(1, 2, -1, true, false),

    MANNED(2, 3, 6, false, true);

    private final int radius;

    private final int height;

    private final int slots;

    private final boolean trueDamage;

    private final boolean spawnsHumanoid;

    CapsuleKind(int radius, int height, int slots, boolean trueDamage, boolean spawnsHumanoid) {
        this.radius = radius;
        this.height = height;
        this.slots = slots;
        this.trueDamage = trueDamage;
        this.spawnsHumanoid = spawnsHumanoid;
    }

    public int radius() {
        return this.radius;
    }

    public int height() {
        return this.height;
    }

    public int slots() {
        return this.slots;
    }

    public boolean trueDamage() {
        return this.trueDamage;
    }

    public boolean spawnsHumanoid() {
        return this.spawnsHumanoid;
    }

    public SummonTier defaultTier() {
        return SummonTier.BASIC;
    }
}

package com.curiats.returncapsule.util;

import net.minecraft.world.entity.LivingEntity;

/** Marks MobEffectInstance.tick, so a spawn performed by an effect can be recognised generically. */
public final class EffectTickContext {

    private static LivingEntity current;

    public static LivingEntity current() {
        return current;
    }

    public static void enter(LivingEntity entity) {
        current = entity;
    }

    public static void exit() {
        current = null;
    }

    private EffectTickContext() {
    }
}

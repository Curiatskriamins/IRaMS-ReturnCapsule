package com.curiats.returncapsule.guard.context;
import com.curiats.returncapsule.guard.context.EffectTickContext;


import net.minecraft.world.entity.LivingEntity;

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

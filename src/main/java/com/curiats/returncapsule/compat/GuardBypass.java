package com.curiats.returncapsule.compat;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class GuardBypass {

    private static final TagKey<DamageType> DAMAGE_TAG =
            TagKey.create(Registries.DAMAGE_TYPE,
                    new ResourceLocation("returncapsule", "bypasses_equipment_guard"));

    private static final TagKey<EntityType<?>> ENTITY_TAG =
            TagKey.create(Registries.ENTITY_TYPE,
                    new ResourceLocation("returncapsule", "equipment_guard_bypass"));

    public static boolean isBypassed(DamageSource source) {
        if (source == null) {
            return false;
        }
        if (source.is(DAMAGE_TAG)) {
            return true;
        }
        return isBypassed(source.getDirectEntity()) || isBypassed(source.getEntity());
    }

    public static boolean isBypassed(Entity entity) {
        return entity != null && entity.getType().is(ENTITY_TAG);
    }

    private GuardBypass() {
    }
}

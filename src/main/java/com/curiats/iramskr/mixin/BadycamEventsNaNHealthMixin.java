package com.curiats.iramskr.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.github.gorilla.badycam.client.BodycamEvents", remap = false)
public abstract class BadycamEventsNaNHealthMixin {
    @Redirect(
            method = "update",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;m_21223_()F"),
            remap = false,
            require = 0)
    private static float iramskr$finiteHealth(LivingEntity entity) {
        float health = entity.getHealth();
        if (!Float.isNaN(health)) {
            return health;
        }
        float max = entity.getMaxHealth();
        return Float.isFinite(max) && max > 0.0F ? max : 20.0F;
    }

    @Redirect(
            method = "update",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;m_21233_()F"),
            remap = false,
            require = 0)
    private static float iramskr$finiteMaxHealth(LivingEntity entity) {
        float max = entity.getMaxHealth();
        return Float.isFinite(max) && max > 0.0F ? max : 20.0F;
    }
}

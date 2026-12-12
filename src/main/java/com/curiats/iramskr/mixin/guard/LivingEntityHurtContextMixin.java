package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.guard.context.ServerHurtContext;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityHurtContextMixin {
    @Inject(method = "hurt", at = @At("HEAD"))
    private void iramskr$enterHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> info) {
        ServerHurtContext.enter();
    }

    @Inject(method = "hurt", at = @At("RETURN"))
    private void iramskr$exitHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> info) {
        ServerHurtContext.exit();
    }
}

package com.curiats.returncapsule.mixin.guard;
import com.curiats.returncapsule.guard.context.ServerHurtContext;


import com.curiats.returncapsule.guard.context.ServerHurtContext;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityHurtContextMixin {
    @Inject(method = "hurt", at = @At("HEAD"))
    private void returncapsule$enterHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> info) {
        ServerHurtContext.enter();
    }

    @Inject(method = "hurt", at = @At("RETURN"))
    private void returncapsule$exitHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> info) {
        ServerHurtContext.exit();
    }
}

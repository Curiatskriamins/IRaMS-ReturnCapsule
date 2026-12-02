package com.curiats.returncapsule.mixin.guard;
import com.curiats.returncapsule.guard.conversion.ConversionGuard;


import com.curiats.returncapsule.guard.conversion.ConversionGuard;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class ConversionEffectGuardMixin {
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z", at = @At("HEAD"),
            cancellable = true, require = 1)
    private void returncapsule$blockConversionEffect(MobEffectInstance instance, CallbackInfoReturnable<Boolean> info) {
        if (blocked(instance)) {
            info.setReturnValue(false);
        }
    }

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$blockConversionEffectSource(MobEffectInstance instance,
            net.minecraft.world.entity.Entity source, CallbackInfoReturnable<Boolean> info) {
        if (blocked(instance)) {
            info.setReturnValue(false);
        }
    }

    @Inject(method = "forceAddEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$forceBlockConversionEffect(MobEffectInstance instance,
            net.minecraft.world.entity.Entity source, CallbackInfo info) {
        if (blocked(instance)) {
            info.cancel();
        }
    }

    private boolean blocked(MobEffectInstance instance) {
        return ConversionGuard.blocksEffect((LivingEntity) (Object) this, instance);
    }
}

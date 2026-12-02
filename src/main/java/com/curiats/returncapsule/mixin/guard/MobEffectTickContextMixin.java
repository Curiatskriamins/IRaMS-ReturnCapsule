package com.curiats.returncapsule.mixin.guard;
import com.curiats.returncapsule.guard.context.EffectTickContext;


import com.curiats.returncapsule.guard.context.EffectTickContext;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectInstance.class)
public abstract class MobEffectTickContextMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void returncapsule$enterEffectTick(LivingEntity entity, Runnable onExpire, CallbackInfoReturnable<Boolean> info) {
        EffectTickContext.enter(entity);
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void returncapsule$exitEffectTick(LivingEntity entity, Runnable onExpire, CallbackInfoReturnable<Boolean> info) {
        EffectTickContext.exit();
    }
}

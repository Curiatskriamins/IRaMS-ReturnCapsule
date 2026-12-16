package com.curiats.iramskr.mixin.guard;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class NanHealthLifeStateMixin {
    @Inject(method = "isAlive", at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$nanHealthIsAlive(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (Float.isNaN(self.getHealth())) {
            cir.setReturnValue(!self.isRemoved());
        }
    }

    @Inject(method = "isDeadOrDying", at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$nanHealthIsNotDeath(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (Float.isNaN(self.getHealth())) {
            cir.setReturnValue(false);
        }
    }
}

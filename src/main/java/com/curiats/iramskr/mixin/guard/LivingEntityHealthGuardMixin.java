package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.Config;
import com.curiats.iramskr.event.DownedState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityHealthGuardMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void iramskr$killInvalidHealth(CallbackInfo ci) {
        if (!Config.HEALTH_GUARD.get()) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide || self.isRemoved() || self.isDeadOrDying()) {
            return;
        }
        if (self.tickCount % 10 != 0) {
            return;
        }
        if (DownedState.isDowned(self)) {
            return;
        }
        float health = self.getHealth();
        if (Float.isNaN(health)) {
            return;
        }
        if (health <= 0.0F) {
            self.invulnerableTime = 0;
            self.die(self.damageSources().generic());
        }
    }
}

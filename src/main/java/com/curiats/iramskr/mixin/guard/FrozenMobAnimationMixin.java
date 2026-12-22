package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.registry.ModEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class FrozenMobAnimationMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void iramskr$freezeClientTick(CallbackInfo info) {
        if ((Object) this instanceof Mob mob && mob.level().isClientSide
                && mob.isNoAi() && mob.hasEffect(ModEffects.INHIBITED.get())) {
            info.cancel();
        }
    }
}

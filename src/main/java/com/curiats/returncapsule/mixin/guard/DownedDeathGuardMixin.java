package com.curiats.returncapsule.mixin.guard;

import com.curiats.returncapsule.event.DownedState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class DownedDeathGuardMixin {
    @Inject(method = "isDeadOrDying", at = @At("HEAD"), cancellable = true)
    private void returncapsule$downedIsAlive(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && DownedState.isDowned(player)) {
            cir.setReturnValue(false);
        }
    }
}

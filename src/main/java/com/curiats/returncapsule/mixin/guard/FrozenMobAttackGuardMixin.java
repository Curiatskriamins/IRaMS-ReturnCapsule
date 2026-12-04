package com.curiats.returncapsule.mixin.guard;

import com.curiats.returncapsule.event.InhibitorRemains;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class FrozenMobAttackGuardMixin {
    @Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$blockFrozenAttack(Entity target, CallbackInfoReturnable<Boolean> info) {
        if (InhibitorRemains.isFrozen((Mob) (Object) this)) {
            info.setReturnValue(false);
        }
    }
}

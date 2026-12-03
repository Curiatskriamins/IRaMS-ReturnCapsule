package com.curiats.returncapsule.mixin.guard;

import com.curiats.returncapsule.event.InhibitorRemains;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobServerAiStepGuardMixin {

    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$freezeAiStep(CallbackInfo info) {
        if (InhibitorRemains.isFrozen((Mob) (Object) this)) {
            info.cancel();
        }
    }
}

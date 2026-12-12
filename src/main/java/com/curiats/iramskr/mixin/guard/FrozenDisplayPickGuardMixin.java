package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.guard.motion.FrozenDisplay;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class FrozenDisplayPickGuardMixin {

    @Inject(method = "isPickable", at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$unpickableDisplay(CallbackInfoReturnable<Boolean> info) {
        if (FrozenDisplay.isDisplay((Entity) (Object) this)) {
            info.setReturnValue(false);
        }
    }
}

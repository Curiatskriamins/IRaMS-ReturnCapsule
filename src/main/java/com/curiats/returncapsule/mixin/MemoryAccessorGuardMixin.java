package com.curiats.returncapsule.mixin;

import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MemoryAccessor.class)
public class MemoryAccessorGuardMixin {
    @Inject(method = "set", at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$ignoreNull(Object value, CallbackInfo ci) {
        if (value == null) {
            ci.cancel();
        }
    }

    @Inject(method = "setWithExpiry", at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$ignoreNullWithExpiry(Object value, long expiry, CallbackInfo ci) {
        if (value == null) {
            ci.cancel();
        }
    }
}

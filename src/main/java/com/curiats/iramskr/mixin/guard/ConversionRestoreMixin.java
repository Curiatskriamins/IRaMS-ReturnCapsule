package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.guard.conversion.ConversionGuard;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Entity.class, priority = 500)
public abstract class ConversionRestoreMixin {
    @Inject(method = "setRemoved", at = @At("HEAD"), require = 0)
    private void iramskr$snapshotConversionSource(Entity.RemovalReason reason, CallbackInfo info) {
        ConversionGuard.onRemoved((Entity) (Object) this, reason);
    }
}

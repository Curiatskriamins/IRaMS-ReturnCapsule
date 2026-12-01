package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.event.ConversionGuard;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fallback only: a conversion removes the original mob after spawning the replacement. If a replacement was actually
 * observed nearby, snapshot the mob (the removal itself is allowed to succeed) and restore it afterwards.
 */
@Mixin(value = Entity.class, priority = 500)
public abstract class ConversionRestoreMixin {

    @Inject(method = "setRemoved", at = @At("HEAD"), require = 0)
    private void returncapsule$snapshotConversionSource(Entity.RemovalReason reason, CallbackInfo info) {
        ConversionGuard.onRemoved((Entity) (Object) this, reason);
    }
}

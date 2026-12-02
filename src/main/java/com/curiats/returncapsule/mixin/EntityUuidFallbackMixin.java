package com.curiats.returncapsule.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(Entity.class)
public abstract class EntityUuidFallbackMixin {
    @Shadow
    protected UUID uuid;

    @Inject(method = "getUUID", at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$neverNullUuid(CallbackInfoReturnable<UUID> info) {
        if (uuid == null) {
            ((Entity) (Object) this).setUUID(UUID.randomUUID());
        }
        info.setReturnValue(uuid);
    }
}

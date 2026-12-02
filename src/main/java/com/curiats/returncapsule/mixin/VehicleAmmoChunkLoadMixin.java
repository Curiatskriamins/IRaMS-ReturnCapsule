package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.compat.vehicle.VehicleAmmoGate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "org.ywzj.vehicle.util.EntityUtil", remap = false)
public class VehicleAmmoChunkLoadMixin {
    @Inject(method = "keepChunkLoaded", at = @At("HEAD"), cancellable = true, require = 0)
    private static void returncapsule$gateAmmoChunkLoad(Entity entity, Vec3 position, CallbackInfo ci) {
        if (VehicleAmmoGate.shouldFreeze(entity)) {
            ci.cancel();
        }
    }
}

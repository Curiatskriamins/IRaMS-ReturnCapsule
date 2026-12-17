package com.curiats.iramskr.mixin;

import com.curiats.iramskr.compat.SpatialGuiCompat;
import net.minecraftforge.client.event.ViewportEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.gorilla.badycam.client.BodycamClient", remap = false)
public abstract class BadycamSpatialGuiCameraMixin {
    @Inject(method = "onCameraAngles", at = @At("HEAD"), cancellable = true, require = 0)
    private static void iramskr$keepSpatialFirstPersonAngles(ViewportEvent.ComputeCameraAngles event,
            CallbackInfo ci) {
        if (SpatialGuiCompat.isFirstPersonMode()) {
            ci.cancel();
        }
    }
}

package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.guard.context.ClientMovementContext;
import com.curiats.iramskr.guard.motion.VelocityGuard;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class ClientEntityMotionGuardMixin {
    @Inject(method = "setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"),
            cancellable = true, require = 0)
    private void iramskr$clientGuardMotionVec(Vec3 motion, CallbackInfo info) {
        if (iramskr$blockedClient()) {
            info.cancel();
        }
    }

    @Inject(method = "setDeltaMovement(DDD)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void iramskr$clientGuardMotion(double x, double y, double z, CallbackInfo info) {
        if (iramskr$blockedClient()) {
            info.cancel();
        }
    }

    private boolean iramskr$blockedClient() {
        if (!((Object) this instanceof LocalPlayer player)) {
            return false;
        }
        if (ClientMovementContext.inside()) {
            return false;
        }
        return VelocityGuard.shouldBlockClient(player);
    }
}

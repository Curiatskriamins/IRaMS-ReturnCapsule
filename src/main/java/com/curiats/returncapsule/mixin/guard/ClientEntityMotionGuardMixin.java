package com.curiats.returncapsule.mixin.guard;
import com.curiats.returncapsule.guard.context.ClientMovementContext;
import com.curiats.returncapsule.guard.motion.VelocityGuard;


import com.curiats.returncapsule.guard.motion.VelocityGuard;
import com.curiats.returncapsule.guard.context.ClientMovementContext;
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
    private void returncapsule$clientGuardMotionVec(Vec3 motion, CallbackInfo info) {
        if (returncapsule$blockedClient()) {
            info.cancel();
        }
    }

    @Inject(method = "setDeltaMovement(DDD)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$clientGuardMotion(double x, double y, double z, CallbackInfo info) {
        if (returncapsule$blockedClient()) {
            info.cancel();
        }
    }

    private boolean returncapsule$blockedClient() {
        if (!((Object) this instanceof LocalPlayer player)) {
            return false;
        }
        if (ClientMovementContext.inside()) {
            return false;
        }
        return VelocityGuard.shouldBlockClient(player);
    }
}

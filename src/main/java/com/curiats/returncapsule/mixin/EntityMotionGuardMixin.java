package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.event.VelocityGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Server side of the velocity guard; the client side lives in a client-only mixin. */
@Mixin(Entity.class)
public abstract class EntityMotionGuardMixin {

    @Inject(method = "setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"),
            cancellable = true, require = 1)
    private void returncapsule$commonGuardMotionVec(Vec3 motion, CallbackInfo info) {
        if (returncapsule$blockedServer()) {
            info.cancel();
        }
    }

    @Inject(method = "setDeltaMovement(DDD)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$commonGuardMotion(double x, double y, double z, CallbackInfo info) {
        if (returncapsule$blockedServer()) {
            info.cancel();
        }
    }

    private boolean returncapsule$blockedServer() {
        if (!((Object) this instanceof ServerPlayer player) || player.level().isClientSide) {
            return false;
        }
        if (!VelocityGuard.shouldBlockServer(player)) {
            return false;
        }
        // Do not leave the velocity packet flag behind when the pull is refused.
        player.hurtMarked = false;
        return true;
    }
}

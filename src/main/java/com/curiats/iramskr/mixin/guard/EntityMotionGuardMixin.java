package com.curiats.iramskr.mixin.guard;

import com.curiats.iramskr.guard.motion.VelocityGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMotionGuardMixin {
    @Inject(method = "setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"),
            cancellable = true, require = 1)
    private void iramskr$commonGuardMotionVec(Vec3 motion, CallbackInfo info) {
        if (iramskr$blockedServer()) {
            info.cancel();
        }
    }

    @Inject(method = "setDeltaMovement(DDD)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void iramskr$commonGuardMotion(double x, double y, double z, CallbackInfo info) {
        if (iramskr$blockedServer()) {
            info.cancel();
        }
    }

    private boolean iramskr$blockedServer() {
        if (!((Object) this instanceof ServerPlayer player) || player.level().isClientSide) {
            return false;
        }
        if (!VelocityGuard.shouldBlockServer(player)) {
            return false;
        }

        player.hurtMarked = false;
        return true;
    }
}

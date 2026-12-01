package com.curiats.returncapsule.mixin;

import com.curiats.returncapsule.event.AnchorTeleportGuard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.RelativeMovement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/** Blocks every teleport attempt by mobs inside an anchor field and kills the mob on the spot. */
@Mixin(Entity.class)
public abstract class AnchorTeleportGuardMixin {

    @Inject(method = "teleportTo(DDD)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void returncapsule$guardTeleport(double x, double y, double z, CallbackInfo info) {
        Entity self = (Entity) (Object) this;
        if (AnchorTeleportGuard.shouldBlockTeleport(self, x, y, z)) {
            info.cancel();
            AnchorTeleportGuard.punish(self);
        }
    }

    @Inject(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void returncapsule$guardLevelTeleport(ServerLevel level, double x, double y, double z,
                                                  Set<RelativeMovement> relatives, float yaw, float pitch,
                                                  CallbackInfoReturnable<Boolean> info) {
        Entity self = (Entity) (Object) this;
        if (AnchorTeleportGuard.shouldBlockTeleport(self, x, y, z)) {
            info.setReturnValue(false);
            AnchorTeleportGuard.punish(self);
        }
    }
}
